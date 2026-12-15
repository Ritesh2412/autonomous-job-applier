package com.example.autonomous_job_applier.resume;


import com.example.autonomous_job_applier.entity.CandidateProfile;
import com.example.autonomous_job_applier.entity.JobListing;
import com.openhtmltopdf.pdfboxout.PdfRendererBuilder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import java.io.FileOutputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;

@Service
public class ResumeTailorService {

    private static final Logger log = LoggerFactory.getLogger(ResumeTailorService.class);
    private final ChatClient chatClient;

    public ResumeTailorService(@Qualifier("matcherChatClient") ChatClient chatClient) {
        this.chatClient = chatClient;
    }

    public String generateTailoredResumePdf(CandidateProfile profile, JobListing job) {
        try {
            Path outputDir = Path.of("./resumes/generated").toAbsolutePath().normalize();
            Files.createDirectories(outputDir);
            Path pdfPath = outputDir.resolve("resume-job-" + job.getId() + ".pdf");

            String jdSnippet = (job.getJobDescription() != null && job.getJobDescription().length() > 4000)
                    ? job.getJobDescription().substring(0, 4000)
                    : (job.getJobDescription() != null ? job.getJobDescription() : "");

            String xhtml = chatClient.prompt()
                    .system("""
                            Generate a clean, single-page ATS-friendly resume in strict valid XHTML 1.0 format.
                            Rules:
                            - Output ONLY raw XHTML starting with <!DOCTYPE html> and <html xmlns="http://www.w3.org/1999/xhtml">.
                            - Do NOT wrap in markdown code fences.
                            - Close all tags properly (<br/>, <hr/>, <meta .../>).
                            - Tailor the professional summary and project bullet emphasis to match keywords from the target job,
                              using ONLY truthful facts from the candidate's profile. Never invent fake companies or degrees.
                            - Use clean inline CSS (Arial/Helvetica, 10pt font, dark headings, crisp margins).
                            """)
                    .user("""
                            Candidate Details:
                            Name: %s | Email: %s | Phone: %s | Location: %s
                            LinkedIn: %s | GitHub: %s
                            Experience: %.1f years
                            Tech Stack: %s
                            Projects & Experience Summary:
                            %s

                            Target Role: %s at %s
                            Target Job Description:
                            %s
                            """.formatted(
                            profile.getFullName(), profile.getEmail(), profile.getPhone(), profile.getLocation(),
                            profile.getLinkedinUrl(), profile.getGithubUrl(),
                            profile.getYearsOfExperience(),
                            profile.getPrimaryTechStack(),
                            profile.getMasterResumeSummary(),
                            job.getRoleTitle(), job.getCompanyName(),
                            jdSnippet
                    ))
                    .call()
                    .content();

            String cleanedXhtml = stripMarkdownFences(xhtml);

            try (OutputStream os = new FileOutputStream(pdfPath.toFile())) {
                PdfRendererBuilder builder = new PdfRendererBuilder();
                builder.useFastMode();
                builder.withHtmlContent(cleanedXhtml, pdfPath.toUri().toString());
                builder.toStream(os);
                builder.run();
            }

            return pdfPath.toString();
        } catch (Exception e) {
            log.warn("Tailored PDF generation failed for job {}, falling back to base resume: {}",
                    job.getId(), e.getMessage());
            return Path.of(profile.getBaseResumePath()).toAbsolutePath().normalize().toString();
        }
    }

    private String stripMarkdownFences(String text) {
        if (text == null) return "";
        return text.replaceAll("(?s)^```(?:html|xhtml|xml)?\\s*", "")
                .replaceAll("(?s)\\s*```$", "")
                .trim();
    }
}
