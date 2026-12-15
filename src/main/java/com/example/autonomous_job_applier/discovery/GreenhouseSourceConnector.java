package com.example.autonomous_job_applier.discovery;

import com.example.autonomous_job_applier.entity.CandidateProfile;
import com.fasterxml.jackson.databind.JsonNode;
import org.jsoup.Jsoup;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

@Component
public class GreenhouseSourceConnector implements JobSourceConnector {

    private static final Logger log = LoggerFactory.getLogger(GreenhouseSourceConnector.class);
    private final RestClient restClient;

    @Value("${app.discovery.greenhouse-boards:}")
    private List<String> boards;

    public GreenhouseSourceConnector(RestClient.Builder restClientBuilder) {
        this.restClient = restClientBuilder.build();
    }

    @Override
    public String sourceName() {
        return "GREENHOUSE";
    }

    @Override
    public List<RawJobPosting> fetchJobs(CandidateProfile profile) {
        List<RawJobPosting> results = new ArrayList<>();
        if (boards == null || boards.isEmpty()) {
            log.warn("Greenhouse: No boards configured under app.discovery.greenhouse-boards");
            return results;
        }

        for (String board : boards) {
            String slug = board.trim();
            if (slug.isEmpty()) continue;

            String apiUrl = "https://boards-api.greenhouse.io/v1/boards/" + slug + "/jobs?content=true";
            try {
                JsonNode root = restClient.get()
                        .uri(apiUrl)
                        .retrieve()
                        .body(JsonNode.class);

                JsonNode jobs = (root != null) ? root.path("jobs") : null;
                if (jobs == null || !jobs.isArray()) {
                    log.info("Greenhouse [{}]: 0 raw jobs returned", slug);
                    continue;
                }

                int matchedCount = 0;
                for (JsonNode job : jobs) {
                    String title = job.path("title").asText("");
                    String location = job.path("location").path("name").asText("Remote");
                    String applyUrl = job.path("absolute_url").asText("");
                    String htmlContent = job.path("content").asText("");
                    String plainText = Jsoup.parse(htmlContent).text();

                    if (matchesTargetRole(title, profile.getTargetRoles())
                            && matchesLocation(location, profile.getLocation())) {
                        results.add(new RawJobPosting(
                                sourceName(),
                                capitalize(slug),
                                title,
                                location,
                                applyUrl,
                                plainText
                        ));
                        matchedCount++;
                    }
                }
                log.info("Greenhouse [{}]: fetched {} raw jobs, {} matched title/location filters",
                        slug, jobs.size(), matchedCount);
            } catch (Exception e) {
                log.warn("Greenhouse [{}] failed: {}", slug, e.getMessage());
            }
        }
        return results;
    }

    private boolean matchesTargetRole(String title, String targetRolesCsv) {
        if (targetRolesCsv == null || targetRolesCsv.isBlank()) return true;
        String lowerTitle = title.toLowerCase();
        return Arrays.stream(targetRolesCsv.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .anyMatch(role -> lowerTitle.contains(role.toLowerCase()));
    }

    private boolean matchesLocation(String jobLocation, String preferredLocation) {
        if (preferredLocation == null || preferredLocation.isBlank()
                || preferredLocation.equalsIgnoreCase("ALL")) {
            return true;
        }
        String lowerJobLoc = jobLocation.toLowerCase();
        String lowerPref = preferredLocation.toLowerCase().trim();

        if (lowerJobLoc.contains(lowerPref) || lowerJobLoc.contains("remote") || lowerJobLoc.contains("anywhere")) {
            return true;
        }
        // Match major Indian tech hubs when candidate is based in India
        List<String> indiaHubs = List.of(
                "india", "bengaluru", "bangalore", "hyderabad", "pune",
                "mumbai", "delhi", "ncr", "gurgaon", "gurugram", "noida", "chennai"
        );
        boolean candidateInIndia = indiaHubs.stream().anyMatch(lowerPref::contains);
        return candidateInIndia && indiaHubs.stream().anyMatch(lowerJobLoc::contains);
    }

    private String capitalize(String s) {
        return s.substring(0, 1).toUpperCase() + s.substring(1);
    }
}