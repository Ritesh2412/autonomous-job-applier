package com.example.autonomous_job_applier.repository;


import com.example.autonomous_job_applier.entity.CandidateProfile;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CandidateProfileRepository extends JpaRepository<CandidateProfile, Long> {
}
