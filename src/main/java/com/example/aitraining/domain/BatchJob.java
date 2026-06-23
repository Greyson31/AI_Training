package com.example.aitraining.domain;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/**
 * An asynchronous batch scoring job, e.g. "score these 50,000 records against the active model
 * tonight." The client submits and gets a jobId back immediately; results are fetched later by
 * polling. This is the pattern used for any inference workload too large or too slow to fit in a
 * single synchronous HTTP request/response cycle.
 */
@Entity
@Table(name = "batch_jobs")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BatchJob {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private BatchJobStatus status;

    @Column(nullable = false)
    private Integer totalRecords;

    @Column(nullable = false)
    private Integer processedRecords;

    @Column(columnDefinition = "TEXT")
    private String resultDataJson; // JSON array of {input, prediction} - populated when COMPLETED

    @Column(columnDefinition = "TEXT")
    private String errorMessage;

    @Column(nullable = false, updatable = false)
    private Instant submittedAt;

    private Instant completedAt;

    @PrePersist
    void onCreate() {
        this.submittedAt = Instant.now();
    }
}
