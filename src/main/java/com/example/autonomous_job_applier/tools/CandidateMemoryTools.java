package com.example.autonomous_job_applier.tools;


import com.example.autonomous_job_applier.entity.CandidateProfile;
import com.example.autonomous_job_applier.entity.ScreeningQaBank;
import com.example.autonomous_job_applier.repository.CandidateProfileRepository;
import com.example.autonomous_job_applier.repository.ScreeningQaBankRepository;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.stream.Collectors;

@Component
public class CandidateMemoryTools {

    private final CandidateProfileRepository profileRepo;
    private final ScreeningQaBankRepository qaRepo;

    public CandidateMemoryTools(CandidateProfileRepository profileRepo, ScreeningQaBankRepository qaRepo) {
        this.profileRepo = profileRepo;
        this.qaRepo = qaRepo;
    }

    @Tool(description = "Fetch the candidate's complete profile including contact details, years of experience, tech stack, CTC, notice period, and work authorization.")
    public String getCandidateProfile() {
        CandidateProfile p = profileRepo.findById(1L)
                .orElseThrow(() -> new IllegalStateException("Candidate profile not configured yet."));
        return """
                Full Name: %s
                Email: %s
                Phone: %s
                Location: %s
                LinkedIn: %s
                GitHub: %s
                Portfolio: %s
                Years of Experience: %.1f
                Tech Stack: %s
                Current CTC: %s
                Expected CTC: %s
                Notice Period (days): %s
                Work Authorization: %s
                Summary: %s
                """.formatted(
                p.getFullName(), p.getEmail(), p.getPhone(), p.getLocation(),
                p.getLinkedinUrl(), p.getGithubUrl(), p.getPortfolioUrl(),
                p.getYearsOfExperience(), p.getPrimaryTechStack(),
                p.getCurrentCtc(), p.getExpectedCtc(), p.getNoticePeriodDays(),
                p.getWorkAuthorization(), p.getMasterResumeSummary()
        );
    }

    @Tool(description = "Search previously saved screening question answers from the database by keyword before generating a new answer.")
    public String lookupScreeningAnswer(
            @ToolParam(description = "Keyword or short phrase from the form question, e.g. 'notice period' or 'relocate'") String keyword) {
        List<ScreeningQaBank> matches = qaRepo.findTop10ByQuestionPatternContainingIgnoreCase(keyword);
        if (matches.isEmpty()) {
            return "NO_SAVED_ANSWER_FOUND";
        }
        return matches.stream()
                .map(q -> "Q: " + q.getQuestionPattern() + " -> A: " + q.getAnswerText())
                .collect(Collectors.joining("\n"));
    }

    @Tool(description = "Save a newly answered form screening question into the database so future applications can reuse it automatically.")
    public String saveNewScreeningAnswer(
            @ToolParam(description = "The form question text") String question,
            @ToolParam(description = "The concise, truthful answer entered in the form") String answer) {
        ScreeningQaBank entry = new ScreeningQaBank();
        entry.setQuestionPattern(question.length() > 490 ? question.substring(0, 490) : question);
        entry.setAnswerText(answer);
        qaRepo.save(entry);
        return "SAVED_TO_QA_BANK";
    }
}
