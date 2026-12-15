package com.example.autonomous_job_applier.repository;


import com.example.autonomous_job_applier.entity.ScreeningQaBank;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ScreeningQaBankRepository extends JpaRepository<ScreeningQaBank, Long> {
    List<ScreeningQaBank> findTop10ByQuestionPatternContainingIgnoreCase(String keyword);
}
