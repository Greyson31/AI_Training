package com.example.aitraining.service;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class FeatureEngineeringServiceTest {

    @Test
    void standardizeFitsOnTrainingDataAndReplaysSameParamsAtServingTime() {
        FeatureEngineeringService service = new FeatureEngineeringService();

        List<Map<String, Object>> trainingRows = List.of(
                Map.of("age", 20.0),
                Map.of("age", 30.0),
                Map.of("age", 40.0)
        ); // mean=30, std=8.16...

        List<FittedTransformStep> pipeline = service.fit(
                trainingRows, List.of(new FeatureEngineeringService.RawStep("age", "STANDARDIZE")));

        // training-time transform
        List<Map<String, Object>> transformedTraining = service.apply(trainingRows, pipeline, "age");
        double trainingMeanRowValue = (double) transformedTraining.get(1).get("age"); // age=30 -> z=0
        assertEquals(0.0, trainingMeanRowValue, 1e-9);

        // serving-time transform on a brand-new record must reuse the SAME fitted mean/std,
        // not recompute them from this single record (which would always yield z=0 and silently
        // discard the actual signal - the classic training/serving skew bug)
        Map<String, Object> servingRecord = Map.of("age", 38.0);
        Map<String, Object> transformedServing = service.applyToRecord(servingRecord, pipeline);

        double std = pipeline.get(0).getStd();
        double expectedZ = (38.0 - 30.0) / std;
        assertEquals(expectedZ, (double) transformedServing.get("age"), 1e-9);
    }

    @Test
    void meanFillUsesTrainingMeanForMissingServingValue() {
        FeatureEngineeringService service = new FeatureEngineeringService();

        List<Map<String, Object>> trainingRows = List.of(
                Map.of("income", 100.0),
                Map.of("income", 200.0)
        ); // mean = 150

        List<FittedTransformStep> pipeline = service.fit(
                trainingRows, List.of(new FeatureEngineeringService.RawStep("income", "MEAN_FILL")));

        Map<String, Object> servingRecordMissingValue = new java.util.HashMap<>();
        servingRecordMissingValue.put("income", null);

        Map<String, Object> transformed = service.applyToRecord(servingRecordMissingValue, pipeline);
        assertEquals(150.0, (double) transformed.get("income"), 1e-9);
    }
}
