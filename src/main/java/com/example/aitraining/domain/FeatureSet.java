package com.example.aitraining.domain;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/**
 * The output of feature engineering: a dataset with transformations applied (scaling, imputation,
 * encoding), plus the *fitted parameters* of that pipeline (e.g. the mean/std used to standardize
 * each column). Storing the fitted parameters - not just the step names - is what lets
 * InferenceService apply the exact same transformation to a new raw record at prediction time.
 * This is the single most common source of "training/serving skew" bugs in real ML systems, so the
 * pipeline is treated as part of the model's contract, not a throwaway preprocessing script.
 */
@Entity
@Table(name = "feature_sets")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FeatureSet {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long datasetId;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private String targetColumn;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String featureColumnsJson; // JSON array of feature column names, in matrix-column order

    @Column(nullable = false, columnDefinition = "TEXT")
    private String fittedPipelineJson; // JSON array of fitted TransformStep (includes learned mean/std/min/max)

    @Column(nullable = false, columnDefinition = "TEXT")
    private String transformedDataJson; // JSON array of transformed rows incl. passthrough target column

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    void onCreate() {
        this.createdAt = Instant.now();
    }
}
