package com.example.aitraining.repository;

import com.example.aitraining.domain.FeatureSet;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FeatureSetRepository extends JpaRepository<FeatureSet, Long> {
}
