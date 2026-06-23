package com.example.aitraining.domain;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/**
 * A trained, deployable model artifact + the feature pipeline it depends on, versioned and
 * tracked through STAGED -> ACTIVE -> ARCHIVED. InferenceService only ever reads the ACTIVE row,
 * so promoting a new model is a single DB update, not a deploy.
 */
@Entity
@Table(name = "model_versions")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ModelVersion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long trainingRunId;

    @Column(nullable = false)
    private Long featureSetId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Algorithm algorithm;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String artifactJson; // {"coefficients":[...],"intercept":0.12,"featureColumns":[...]}

    @Column(nullable = false, columnDefinition = "TEXT")
    private String fittedPipelineJson; // copied from the FeatureSet used, bundled with the model

    @Column(columnDefinition = "TEXT")
    private String finalMetricsJson;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ModelStatus status;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    private Instant activatedAt;

    @PrePersist
    void onCreate() {
        this.createdAt = Instant.now();
    }
}
