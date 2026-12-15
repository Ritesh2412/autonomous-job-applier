package com.example.autonomous_job_applier.discovery;


import com.example.autonomous_job_applier.entity.CandidateProfile;

import java.util.List;

public interface JobSourceConnector {
    String sourceName();
    List<RawJobPosting> fetchJobs(CandidateProfile profile);
}
