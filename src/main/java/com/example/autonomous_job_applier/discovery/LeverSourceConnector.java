package com.example.autonomous_job_applier.discovery;

import com.example.autonomous_job_applier.entity.CandidateProfile;
import com.fasterxml.jackson.databind.JsonNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

@Component
public class LeverSourceConnector implements JobSourceConnector {

    private static final Logger log = LoggerFactory.getLogger(LeverSourceConnector.class);
    private final RestClient restClient;

    @Value("${app.discovery.lever-companies:}")
    private List<String> companies;

    public LeverSourceConnector(RestClient.Builder restClientBuilder) {
        this.restClient = restClientBuilder.build();
    }

    @Override
    public String sourceName() {
        return "LEVER";
    }

    @Override
    public List<RawJobPosting> fetchJobs(CandidateProfile profile) {
        List<RawJobPosting> results = new ArrayList<>();
        if (companies == null || companies.isEmpty()) {
            log.warn("Lever: No companies configured under app.discovery.lever-companies");
            return results;
        }

        for (String company : companies) {
            String slug = company.trim();
            if (slug.isEmpty()) continue;

            String apiUrl = "https://api.lever.co/v0/postings/" + slug + "?mode=json";
            try {
                JsonNode postings = restClient.get()
                        .uri(apiUrl)
                        .retrieve()
                        .body(JsonNode.class);

                if (postings == null || !postings.isArray()) {
                    log.info("Lever [{}]: 0 raw jobs returned", slug);
                    continue;
                }

                int matchedCount = 0;
                for (JsonNode job : postings) {
                    String title = job.path("text").asText("");
                    String location = job.path("categories").path("location").asText("Remote");
                    String applyUrl = job.path("applyUrl").asText(job.path("hostedUrl").asText(""));
                    String description = job.path("descriptionPlain").asText("");

                    if (matchesTargetRole(title, profile.getTargetRoles())
                            && matchesLocation(location, profile.getLocation())) {
                        results.add(new RawJobPosting(
                                sourceName(),
                                capitalize(slug),
                                title,
                                location,
                                applyUrl,
                                description
                        ));
                        matchedCount++;
                    }
                }
                log.info("Lever [{}]: fetched {} raw jobs, {} matched title/location filters",
                        slug, postings.size(), matchedCount);
            } catch (Exception e) {
                log.warn("Lever [{}] failed: {}", slug, e.getMessage());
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