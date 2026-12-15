package com.example.autonomous_job_applier.controller;

import com.example.autonomous_job_applier.entity.JobListing;
import com.example.autonomous_job_applier.entity.JobStatus;
import com.example.autonomous_job_applier.repository.JobListingRepository;
import com.example.autonomous_job_applier.scheduler.JobPipelineScheduler;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

    private final JobListingRepository jobRepo;
    private final JobPipelineScheduler scheduler;
    private final ExecutorService executor;

    public record StatusMessage(String message) {}

    public DashboardController(
            JobListingRepository jobRepo,
            JobPipelineScheduler scheduler,
            @Qualifier("pipelineExecutor") ExecutorService executor) {
        this.jobRepo = jobRepo;
        this.scheduler = scheduler;
        this.executor = executor;
    }

    @GetMapping("/stats")
    public Map<String, Long> getStats() {
        return Map.of(
                "DISCOVERED", jobRepo.countByStatus(JobStatus.DISCOVERED),
                "MATCHED", jobRepo.countByStatus(JobStatus.MATCHED),
                "SUBMITTED", jobRepo.countByStatus(JobStatus.SUBMITTED),
                "NEEDS_ATTENTION", jobRepo.countByStatus(JobStatus.NEEDS_ATTENTION),
                "SKIPPED", jobRepo.countByStatus(JobStatus.SKIPPED),
                "FAILED", jobRepo.countByStatus(JobStatus.FAILED)
        );
    }

    @GetMapping("/jobs")
    public List<JobListing> getJobs(@RequestParam(required = false) JobStatus status) {
        return (status != null)
                ? jobRepo.findByStatusOrderByUpdatedAtDesc(status)
                : jobRepo.findAllByOrderByUpdatedAtDesc();
    }

    @PostMapping("/run-now")
    public ResponseEntity<StatusMessage> triggerNow() {
        executor.submit(() -> scheduler.runFullPipelineNow());
        return ResponseEntity.accepted().body(
                new StatusMessage("Autonomous discovery & auto-apply pipeline started in background.")
        );
    }

    @PatchMapping("/jobs/{id}/status")
    public ResponseEntity<JobListing> updateJobStatus(@PathVariable Long id, @RequestParam JobStatus status) {
        JobListing job = jobRepo.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Job not found: " + id));
        job.setStatus(status);
        return ResponseEntity.ok(jobRepo.save(job));
    }
}