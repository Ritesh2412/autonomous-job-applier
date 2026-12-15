package com.example.autonomous_job_applier.matcher;

import org.springframework.stereotype.Component;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class ExperienceFilter {

    private static final Pattern RANGE_PATTERN =
            Pattern.compile("(\\d+(?:\\.\\d+)?)\\s*(?:-|to|–)\\s*(\\d+(?:\\.\\d+)?)\\s*(?:years?|yrs?)", Pattern.CASE_INSENSITIVE);

    private static final Pattern MIN_ONLY_PATTERN =
            Pattern.compile("(?:minimum|min|at least)?\\s*(\\d+(?:\\.\\d+)?)\\s*\\+?\\s*(?:years?|yrs?)", Pattern.CASE_INSENSITIVE);

    private static final List<String> SENIOR_TITLE_WORDS =
            List.of("senior", "sr.", "lead", "principal", "staff", "architect", "manager", "director");

    public record FilterDecision(boolean eligible, String reason) {}

    public FilterDecision evaluate(String roleTitle, String jdText, double candidateYears, double tolerance) {
        // 1. Title seniority check for early-career candidates (< 2.5 yrs)
        if (candidateYears < 2.5 && roleTitle != null) {
            String lowerTitle = roleTitle.toLowerCase();
            for (String word : SENIOR_TITLE_WORDS) {
                if (lowerTitle.contains(word)) {
                    return new FilterDecision(false, "Skipped senior title '" + roleTitle + "' for " + candidateYears + " YoE");
                }
            }
        }

        if (jdText == null || jdText.isBlank()) {
            return new FilterDecision(true, "No JD text; forwarding to AI matcher");
        }

        // 2. Explicit range check (e.g., "0-2 years", "1 to 3 yrs")
        Matcher rangeMatcher = RANGE_PATTERN.matcher(jdText);
        if (rangeMatcher.find()) {
            double minExp = Double.parseDouble(rangeMatcher.group(1));
            double maxExp = Double.parseDouble(rangeMatcher.group(2));
            boolean ok = candidateYears >= (minExp - tolerance) && candidateYears <= maxExp;
            return new FilterDecision(ok, ok
                    ? "Matched YoE range " + minExp + "-" + maxExp + " yrs"
                    : "YoE " + candidateYears + " outside range " + minExp + "-" + maxExp + " yrs");
        }

        // 3. Open-ended minimum check (e.g., "1+ years", "minimum 2 years")
        Matcher minMatcher = MIN_ONLY_PATTERN.matcher(jdText);
        if (minMatcher.find()) {
            double minExp = Double.parseDouble(minMatcher.group(1));
            boolean ok = candidateYears >= (minExp - tolerance) && candidateYears <= (minExp + 3.0);
            return new FilterDecision(ok, ok
                    ? "Matched minimum YoE " + minExp + "+ yrs"
                    : "YoE " + candidateYears + " did not meet " + minExp + "+ yrs");
        }

        return new FilterDecision(true, "No explicit YoE constraint; forwarding to AI matcher");
    }
}
