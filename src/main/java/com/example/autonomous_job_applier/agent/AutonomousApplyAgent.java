package com.example.autonomous_job_applier.agent;


import com.example.autonomous_job_applier.entity.CandidateProfile;
import com.example.autonomous_job_applier.entity.JobListing;
import com.example.autonomous_job_applier.entity.JobStatus;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import java.nio.file.Files;
import java.nio.file.Path;

@Service
public class AutonomousApplyAgent {

    private final ChatClient chatClient;

    public record ExecutionOutcome(
            JobStatus finalStatus,
            String notes
    ) {}

    public AutonomousApplyAgent(@Qualifier("browserAgentChatClient") ChatClient chatClient) {
        this.chatClient = chatClient;
    }

    public ExecutionOutcome applyToJob(CandidateProfile profile, JobListing job, String absoluteResumePath) {
        try {
            Path proofsDir = Path.of("./proofs").toAbsolutePath().normalize();
            Files.createDirectories(proofsDir);
            Path screenshotPath = proofsDir.resolve("job-" + job.getId() + ".png");

            String submitDirective = profile.isAutoSubmitEnabled()
                    ? """
                      6. Once all required fields are filled and verified without validation errors, click the final
                         'Submit' / 'Submit Application' button, wait 3 seconds, capture a confirmation screenshot
                         using browser_take_screenshot saved to '%s', and return finalStatus = SUBMITTED.
                      """.formatted(screenshotPath)
                    : """
                      6. Auto-submit is disabled: fill all fields and upload the resume, STOP before clicking Submit,
                         and return finalStatus = NEEDS_ATTENTION.
                      """;

            String systemPrompt = """
                    You are an autonomous job application agent controlling Chromium via Playwright MCP tools.
                    
                    Execute these steps carefully:
                    1. Call getCandidateProfile() first to load candidate details.
                    2. Navigate to the job URL with browser_navigate and inspect the page with browser_snapshot.
                       If a job description page appears first, click 'Apply' / 'Apply for this job' and snapshot again.
                    3. Fill all personal, contact, experience, CTC, notice period, and screening fields accurately.
                       For screening questions, call lookupScreeningAnswer first; if none exists, craft a truthful
                       concise answer from the candidate profile and persist it via saveNewScreeningAnswer.
                    4. Upload the PDF resume from the exact path provided using browser_file_upload.
                    5. If you encounter an unsolvable image CAPTCHA, SMS OTP, or mandatory new account password creation,
                       do NOT loop endlessly—stop immediately and return finalStatus = NEEDS_ATTENTION with the exact blocker reason.
                    %s
                    """.formatted(submitDirective);

            ExecutionOutcome outcome = chatClient.prompt()
                    .system(systemPrompt)
                    .user("""
                            Job ID: %d
                            Company: %s
                            Role: %s
                            Apply URL: %s
                            Tailored Resume PDF Path: %s
                            """.formatted(
                            job.getId(),
                            job.getCompanyName(),
                            job.getRoleTitle(),
                            job.getJobUrl(),
                            absoluteResumePath
                    ))
                    .call()
                    .entity(ExecutionOutcome.class);

            if (outcome != null && outcome.finalStatus() == JobStatus.SUBMITTED) {
                job.setProofScreenshotPath(screenshotPath.toString());
            }
            return outcome != null
                    ? outcome
                    : new ExecutionOutcome(JobStatus.NEEDS_ATTENTION, "Agent returned empty outcome");

        } catch (Exception e) {
            return new ExecutionOutcome(JobStatus.FAILED, "Execution error: " + e.getMessage());
        }
    }
}
