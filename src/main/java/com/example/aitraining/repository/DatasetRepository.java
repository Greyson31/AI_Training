package com.example.aitraining.repository;

import com.example.aitraining.domain.Dataset;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DatasetRepository extends JpaRepository<Dataset, Long> {
}
