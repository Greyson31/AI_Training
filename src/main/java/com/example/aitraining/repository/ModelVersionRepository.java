package com.example.aitraining.repository;

import com.example.aitraining.domain.ModelStatus;
import com.example.aitraining.domain.ModelVersion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ModelVersionRepository extends JpaRepository<ModelVersion, Long> {
    Optional<ModelVersion> findFirstByStatus(ModelStatus status);
    List<ModelVersion> findAllByStatus(ModelStatus status);
}
