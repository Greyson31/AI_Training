package com.example.aitraining.repository;

import com.example.aitraining.domain.MetricRecord;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MetricRecordRepository extends JpaRepository<MetricRecord, Long> {
    List<MetricRecord> findByTrainingRunIdOrderByEpochAsc(Long trainingRunId);
}
