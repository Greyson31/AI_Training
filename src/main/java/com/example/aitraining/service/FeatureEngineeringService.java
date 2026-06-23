package com.example.aitraining.service;

import com.example.aitraining.exception.InvalidRequestException;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Fits a transformation pipeline against raw training data (learning each column's mean/std,
 * min/max, etc.) and applies it to produce transformed rows. The *same* fitted pipeline is later
 * reused, unchanged, by InferenceService against new raw records - that reuse is what keeps
 * training-time and serving-time feature values consistent.
 */
@Service
public class FeatureEngineeringService {

    /** Fits each step's parameters from rawRows, then returns the fitted steps (no row data here). */
    public List<FittedTransformStep> fit(List<Map<String, Object>> rawRows, List<RawStep> steps) {
        List<FittedTransformStep> fitted = new ArrayList<>();
        for (RawStep step : steps) {
            List<Double> values = numericColumnValues(rawRows, step.column());
            FittedTransformStep.FittedTransformStepBuilder builder = FittedTransformStep.builder()
                    .column(step.column())
                    .type(step.type());

            switch (step.type()) {
                case "STANDARDIZE" -> {
                    double mean = mean(values);
                    double std = stdDev(values, mean);
                    builder.mean(mean).std(std == 0 ? 1.0 : std);
                }
                case "MIN_MAX" -> {
                    double min = values.stream().min(Double::compareTo).orElse(0.0);
                    double max = values.stream().max(Double::compareTo).orElse(1.0);
                    builder.min(min).max(max == min ? min + 1 : max);
                }
                case "MEAN_FILL" -> builder.fillValue(mean(values));
                case "ONE_HOT" -> { /* handled at apply-time per distinct value; no fit params needed here */ }
                default -> throw new InvalidRequestException("Unknown transform type: " + step.type());
            }
            fitted.add(builder.build());
        }
        return fitted;
    }

    /** Applies a fitted pipeline to raw rows, returning transformed rows. Target column passes through untouched. */
    public List<Map<String, Object>> apply(List<Map<String, Object>> rawRows, List<FittedTransformStep> pipeline,
                                             String targetColumn) {
        List<Map<String, Object>> output = new ArrayList<>();
        for (Map<String, Object> row : rawRows) {
            Map<String, Object> transformed = new HashMap<>(row);
            for (FittedTransformStep step : pipeline) {
                applyStep(transformed, step);
            }
            output.add(transformed);
        }
        return output;
    }

    /** Applies a fitted pipeline to a single raw record at inference time. */
    public Map<String, Object> applyToRecord(Map<String, Object> rawRecord, List<FittedTransformStep> pipeline) {
        Map<String, Object> transformed = new HashMap<>(rawRecord);
        for (FittedTransformStep step : pipeline) {
            applyStep(transformed, step);
        }
        return transformed;
    }

    private void applyStep(Map<String, Object> row, FittedTransformStep step) {
        switch (step.getType()) {
            case "STANDARDIZE" -> {
                double v = toDouble(row.get(step.getColumn()), step.getMean());
                row.put(step.getColumn(), (v - step.getMean()) / step.getStd());
            }
            case "MIN_MAX" -> {
                double v = toDouble(row.get(step.getColumn()), step.getMin());
                row.put(step.getColumn(), (v - step.getMin()) / (step.getMax() - step.getMin()));
            }
            case "MEAN_FILL" -> {
                if (row.get(step.getColumn()) == null) {
                    row.put(step.getColumn(), step.getFillValue());
                }
            }
            case "ONE_HOT" -> {
                // demo-scope simplification: encode the raw category string as a stable hash bucket
                // in [0,1) so the pipeline stays purely numeric without needing a fitted vocabulary.
                Object raw = row.get(step.getColumn());
                double encoded = raw == null ? 0.0 : (Math.abs(raw.toString().hashCode()) % 1000) / 1000.0;
                row.put(step.getColumn(), encoded);
            }
            default -> throw new InvalidRequestException("Unknown transform type: " + step.getType());
        }
    }

    private List<Double> numericColumnValues(List<Map<String, Object>> rows, String column) {
        List<Double> values = new ArrayList<>();
        for (Map<String, Object> row : rows) {
            Object v = row.get(column);
            if (v != null) {
                values.add(toDouble(v, 0.0));
            }
        }
        if (values.isEmpty()) {
            throw new InvalidRequestException("Column has no numeric values to fit on: " + column);
        }
        return values;
    }

    private double mean(List<Double> values) {
        return values.stream().mapToDouble(Double::doubleValue).average().orElse(0.0);
    }

    private double stdDev(List<Double> values, double mean) {
        double variance = values.stream().mapToDouble(v -> Math.pow(v - mean, 2)).average().orElse(0.0);
        return Math.sqrt(variance);
    }

    private double toDouble(Object value, double fallback) {
        if (value == null) return fallback;
        if (value instanceof Number n) return n.doubleValue();
        try {
            return Double.parseDouble(value.toString());
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    public record RawStep(String column, String type) {
    }
}
