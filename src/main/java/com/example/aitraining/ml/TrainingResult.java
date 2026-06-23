package com.example.aitraining.ml;

import java.util.Map;

/**
 * @param weights     learned coefficients, one per feature column (same order as the feature matrix)
 * @param intercept   learned bias term
 * @param finalMetrics e.g. {"mse": 0.04, "r2": 0.87} or {"accuracy": 0.91, "logLoss": 0.21}
 */
public record TrainingResult(double[] weights, double intercept, Map<String, Double> finalMetrics) {
}
