package com.example.aitraining.service;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * A transformation step plus whatever parameters were learned from the training data while
 * fitting it (mean/std for standardization, min/max for min-max scaling, fill value for
 * imputation). Serialized to JSON and stored alongside both the FeatureSet and the ModelVersion
 * so the exact same transformation can be replayed at inference time on brand-new raw input.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FittedTransformStep {
    private String column;
    private String type; // STANDARDIZE | MIN_MAX | MEAN_FILL | ONE_HOT
    private Double mean;
    private Double std;
    private Double min;
    private Double max;
    private Double fillValue;
}
