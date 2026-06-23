package com.example.aitraining.domain;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/**
 * One training attempt: which feature set + algorithm + hyperparameters went in, what came out.
 * This is the experiment-tracking record - every run is kept (including failed ones) so model
 * behavior is reproducible and auditable later ("why did v7 perform worse than v6?").
 */
@Entity
@Table(name = "training_runs")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TrainingRun {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long featureSetId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Algorithm algorithm;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String hyperparametersJson; // e.g. {"learningRate":0.05,"epochs":100,"l2":0.001}

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TrainingStatus status;

    @Column(columnDefinition = "TEXT")
    private String finalMetricsJson; // e.g. {"mse":0.041,"r2":0.87} - null until COMPLETED

    @Column(columnDefinition = "TEXT")
    private String errorMessage; // populated only if status == FAILED

    private Long modelVersionId; // populated only if status == COMPLETED

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    private Instant startedAt;

    private Instant completedAt;

    @PrePersist
    void onCreate() {
        this.createdAt = Instant.now();
    }
}
