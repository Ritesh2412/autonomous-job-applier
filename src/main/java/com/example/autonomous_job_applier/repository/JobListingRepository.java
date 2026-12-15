package com.example.autonomous_job_applier.repository;


import com.example.autonomous_job_applier.entity.JobListing;
import com.example.autonomous_job_applier.entity.JobStatus;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface JobListingRepository extends JpaRepository<JobListing, Long> {
    boolean existsByJobUrl(String jobUrl);
    List<JobListing> findByStatusOrderByCreatedAtAsc(JobStatus status);
    List<JobListing> findByStatusOrderByMatchScoreDescCreatedAtAsc(JobStatus status, Pageable pageable);
    List<JobListing> findAllByOrderByUpdatedAtDesc();
    List<JobListing> findByStatusOrderByUpdatedAtDesc(JobStatus status);
    long countByStatus(JobStatus status);
}
