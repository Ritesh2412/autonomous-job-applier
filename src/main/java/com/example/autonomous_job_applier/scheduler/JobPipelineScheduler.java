package com.example.autonomous_job_applier.scheduler;


import com.example.autonomous_job_applier.agent.AutonomousApplyAgent;
import com.example.autonomous_job_applier.discovery.JobSourceConnector;
import com.example.autonomous_job_applier.discovery.RawJobPosting;
import com.example.autonomous_job_applier.entity.CandidateProfile;
import com.example.autonomous_job_applier.entity.JobListing;
import com.example.autonomous_job_applier.entity.JobStatus;
import com.example.autonomous_job_applier.matcher.AiJobMatcherService;
import com.example.autonomous_job_applier.matcher.ExperienceFilter;
import com.example.autonomous_job_applier.repository.CandidateProfileRepository;
import com.example.autonomous_job_applier.repository.JobListingRepository;
import com.example.autonomous_job_applier.resume.ResumeTailorService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;

@Service
public class JobPipelineScheduler {

    private static final Logger log = LoggerFactory.getLogger(JobPipelineScheduler.class);

    private final CandidateProfileRepository profileRepo;
    private final JobListingRepository jobRepo;
    private final List<JobSourceConnector> connectors;
    private final ExperienceFilter experienceFilter;
    private final AiJobMatcherService aiMatcher;
    private final ResumeTailorService resumeTailor;
    private final AutonomousApplyAgent applyAgent;

    private final AtomicBoolean running = new AtomicBoolean(false);

    @Value("${app.scheduler.enabled:true}")
    private boolean schedulerEnabled;

    @Value("${app.scheduler.max-applications-per-run:5}")
    private int maxApplicationsPerRun;

    public JobPipelineScheduler(
            CandidateProfileRepository profileRepo,
            JobListingRepository jobRepo,
            List<JobSourceConnector> connectors,
            ExperienceFilter experienceFilter,
            AiJobMatcherService aiMatcher,
            ResumeTailorService resumeTailor,
            AutonomousApplyAgent applyAgent) {
        this.profileRepo = profileRepo;
        this.jobRepo = jobRepo;
        this.connectors = connectors;
        this.experienceFilter = experienceFilter;
        this.aiMatcher = aiMatcher;
        this.resumeTailor = resumeTailor;
        this.applyAgent = applyAgent;
    }

    @Scheduled(fixedDelayString = "${app.scheduler.interval-ms:7200000}", initialDelay = 30000)
    public void scheduledRun() {
        if (!schedulerEnabled) return;
        runFullPipelineNow();
    }

    public String runFullPipelineNow() {
        if (!running.compareAndSet(false, true)) {
            return "Pipeline already running in background.";
        }
        try {
            Optional<CandidateProfile> profileOpt = profileRepo.findById(1L);
            if (profileOpt.isEmpty()) {
                log.info("Skipping autonomous pipeline: CandidateProfile not configured yet.");
                return "Candidate profile not configured yet.";
            }
            CandidateProfile profile = profileOpt.get();

            int discoveredCount = discoverNewJobs(profile);
            int matchedCount = filterAndScoreJobs(profile);
            int processedCount = applyToMatchedJobs(profile);

            String summary = "Pipeline completed -> Discovered: %d, Matched: %d, Processed: %d"
                    .formatted(discoveredCount, matchedCount, processedCount);
            log.info(summary);
            return summary;
        } finally {
            running.set(false);
        }
    }

    private int discoverNewJobs(CandidateProfile profile) {
        int added = 0;
        for (JobSourceConnector connector : connectors) {
            for (RawJobPosting raw : connector.fetchJobs(profile)) {
                String canonicalUrl = canonicalizeUrl(raw.applyUrl());
                if (canonicalUrl.isBlank() || jobRepo.existsByJobUrl(canonicalUrl)) {
                    continue;
                }
                JobListing listing = new JobListing();
                listing.setSourcePlatform(raw.sourcePlatform());
                listing.setCompanyName(raw.companyName());
                listing.setRoleTitle(raw.roleTitle());
                listing.setLocation(raw.location());
                listing.setJobUrl(canonicalUrl);
                listing.setJobDescription(raw.descriptionText());
                listing.setStatus(JobStatus.DISCOVERED);
                jobRepo.save(listing);
                added++;
            }
        }
        return added;
    }

    private int filterAndScoreJobs(CandidateProfile profile) {
        int matched = 0;
        List<JobListing> discovered = jobRepo.findByStatusOrderByCreatedAtAsc(JobStatus.DISCOVERED);

        for (JobListing job : discovered) {
            // Stage 1: Fast YoE regex & title filter (0.5 yr tolerance)
            ExperienceFilter.FilterDecision yoeCheck = experienceFilter.evaluate(
                    job.getRoleTitle(),
                    job.getJobDescription(),
                    profile.getYearsOfExperience(),
                    0.5
            );
            if (!yoeCheck.eligible()) {
                job.setStatus(JobStatus.SKIPPED);
                job.setStatusNotes(yoeCheck.reason());
                jobRepo.save(job);
                continue;
            }

            // Stage 2: AI semantic tech-stack match
            try {
                AiJobMatcherService.MatchEvaluation eval =
                        aiMatcher.evaluate(profile, job.getRoleTitle(), job.getJobDescription());
                job.setMatchScore(eval.matchScore());
                if (eval.eligible() && eval.matchScore() >= profile.getMinMatchScore()) {
                    job.setStatus(JobStatus.MATCHED);
                    job.setStatusNotes("Score " + eval.matchScore() + "% | Matched: " + eval.matchedSkills());
                    matched++;
                } else {
                    job.setStatus(JobStatus.SKIPPED);
                    job.setStatusNotes("Score " + eval.matchScore() + "% below threshold: " + eval.summaryReason());
                }
            } catch (Exception e) {
                job.setStatus(JobStatus.FAILED);
                job.setStatusNotes("AI matcher error: " + e.getMessage());
            }
            jobRepo.save(job);
        }
        return matched;
    }

    private int applyToMatchedJobs(CandidateProfile profile) {
        List<JobListing> queue = jobRepo.findByStatusOrderByMatchScoreDescCreatedAtAsc(
                JobStatus.MATCHED, PageRequest.of(0, maxApplicationsPerRun));

        int processed = 0;
        for (JobListing job : queue) {
            job.setStatus(JobStatus.APPLYING);
            jobRepo.save(job);

            String resumePath = resumeTailor.generateTailoredResumePdf(profile, job);
            job.setTailoredResumePath(resumePath);

            AutonomousApplyAgent.ExecutionOutcome outcome = applyAgent.applyToJob(profile, job, resumePath);
            job.setStatus(outcome.finalStatus());
            job.setStatusNotes(outcome.notes());
            jobRepo.save(job);
            processed++;
        }
        return processed;
    }

    private String canonicalizeUrl(String rawUrl) {
        if (rawUrl == null || rawUrl.isBlank()) return "";
        try {
            URI uri = URI.create(rawUrl.trim());
            String base = uri.getScheme() + "://" + uri.getHost()
                    + (uri.getPort() != -1 ? ":" + uri.getPort() : "")
                    + uri.getPath();
            return base.endsWith("/") ? base.substring(0, base.length() - 1) : base;
        } catch (Exception e) {
            return rawUrl.trim();
        }
    }
}
