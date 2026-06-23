package com.example.aitraining.repository;

import com.example.aitraining.domain.TrainingRun;
import com.example.aitraining.domain.TrainingStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TrainingRunRepository extends JpaRepository<TrainingRun, Long> {
    Page<TrainingRun> findByStatus(TrainingStatus status, Pageable pageable);
}
