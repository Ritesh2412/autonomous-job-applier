package com.example.autonomous_job_applier.discovery;

public record RawJobPosting(
        String sourcePlatform,
        String companyName,
        String roleTitle,
        String location,
        String applyUrl,
        String descriptionText
) {}
