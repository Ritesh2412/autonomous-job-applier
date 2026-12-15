package com.example.autonomous_job_applier.matcher;


import com.example.autonomous_job_applier.entity.CandidateProfile;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class AiJobMatcherService {

    private final ChatClient chatClient;

    public record MatchEvaluation(
            int matchScore,
            boolean eligible,
            List<String> matchedSkills,
            List<String> missingMustHaveSkills,
            String summaryReason
    ) {}

    public AiJobMatcherService(@Qualifier("matcherChatClient") ChatClient chatClient) {
        this.chatClient = chatClient;
    }

    public MatchEvaluation evaluate(CandidateProfile profile, String roleTitle, String jdText) {
        String truncatedJd = (jdText != null && jdText.length() > 6000)
                ? jdText.substring(0, 6000)
                : (jdText != null ? jdText : "");

        return chatClient.prompt()
                .system("""
                        You are a technical recruiter evaluating candidate eligibility for a job.
                        Score how well the candidate's tech stack and years of experience match the job description (0 to 100).
                        Be fair to candidates with 1-2 years of experience applying to entry/junior/mid-level roles
                        (0-2 yrs, 1-3 yrs, SDE-1) when their core tech stack aligns.
                        Mark eligible=false if the job strictly requires technologies the candidate completely lacks
                        or requires significantly higher experience.
                        """)
                .user("""
                        Candidate Profile:
                        - Experience: %.1f years
                        - Tech Stack: %s
                        - Target Roles: %s
                        - Summary: %s

                        Job Title: %s
                        Job Description:
                        %s
                        """.formatted(
                        profile.getYearsOfExperience(),
                        profile.getPrimaryTechStack(),
                        profile.getTargetRoles(),
                        profile.getMasterResumeSummary(),
                        roleTitle,
                        truncatedJd
                ))
                .call()
                .entity(MatchEvaluation.class);
    }
}
