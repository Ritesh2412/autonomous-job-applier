package com.example.autonomous_job_applier.discovery;


import com.example.autonomous_job_applier.entity.CandidateProfile;
import com.fasterxml.jackson.databind.JsonNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

@Component
public class AggregatorApiConnector implements JobSourceConnector {

    private static final Logger log = LoggerFactory.getLogger(AggregatorApiConnector.class);
    private final RestClient restClient;

    @Value("${app.discovery.aggregator.enabled:false}")
    private boolean enabled;

    @Value("${app.discovery.aggregator.api-url:}")
    private String apiUrl;

    @Value("${app.discovery.aggregator.api-key:}")
    private String apiKey;

    @Value("${app.discovery.aggregator.api-host:}")
    private String apiHost;

    public AggregatorApiConnector(RestClient restClient) {
        this.restClient = restClient;
    }

    @Override
    public String sourceName() {
        return "AGGREGATOR_API";
    }

    @Override
    public List<RawJobPosting> fetchJobs(CandidateProfile profile) {
        List<RawJobPosting> results = new ArrayList<>();
        if (!enabled || apiKey == null || apiKey.isBlank()) return results;

        String primaryRole = profile.getTargetRoles().split(",")[0].trim();
        String query = URLEncoder.encode(primaryRole + " in " + profile.getLocation(), StandardCharsets.UTF_8);

        try {
            JsonNode root = restClient.get()
                    .uri(apiUrl + "?query=" + query + "&num_pages=1")
                    .header("X-RapidAPI-Key", apiKey)
                    .header("X-RapidAPI-Host", apiHost)
                    .retrieve()
                    .body(JsonNode.class);

            if (root != null && root.has("data")) {
                for (JsonNode item : root.get("data")) {
                    String applyLink = item.path("job_apply_link").asText("");
                    if (!applyLink.isBlank()) {
                        results.add(new RawJobPosting(
                                sourceName(),
                                item.path("employer_name").asText("Unknown"),
                                item.path("job_title").asText(primaryRole),
                                item.path("job_city").asText(profile.getLocation()),
                                applyLink,
                                item.path("job_description").asText("")
                        ));
                    }
                }
            }
        } catch (Exception e) {
            log.warn("Aggregator API fetch failed: {}", e.getMessage());
        }
        return results;
    }
}
