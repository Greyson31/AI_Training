package com.example.aitraining.domain;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/**
 * A single (epoch, metricName, value) data point captured during a TrainingRun. Persisting these
 * as they happen - rather than only the final summary - is what lets a client poll
 * GET /training-runs/{id}/metrics and render a live loss curve while training is still RUNNING.
 */
@Entity
@Table(name = "metric_records", indexes = @Index(name = "idx_metric_run", columnList = "trainingRunId"))
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MetricRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long trainingRunId;

    @Column(nullable = false)
    private Integer epoch;

    @Column(nullable = false)
    private String metricName; // "loss", "val_loss", "accuracy", ...

    @Column(nullable = false)
    private Double metricValue;

    @Column(nullable = false, updatable = false)
    private Instant recordedAt;

    @PrePersist
    void onCreate() {
        this.recordedAt = Instant.now();
    }
}
