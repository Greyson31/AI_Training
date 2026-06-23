package com.example.aitraining.domain;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/**
 * A registered dataset. For this demo, rows are stored as a JSON array directly in the row
 * (rawDataJson) so the whole pipeline runs without external infra. In a production system this
 * would instead be a pointer to object storage (S3/GCS) or a feature store (Feast), with this
 * table holding only metadata - you do not want multi-GB blobs sitting in a relational DB row.
 */
@Entity
@Table(name = "datasets")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Dataset {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    private String description;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String rawDataJson; // JSON array of row objects, e.g. [{"sqft":1200,"price":300000}, ...]

    @Column(nullable = false)
    private Integer rowCount;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    void onCreate() {
        this.createdAt = Instant.now();
    }
}
