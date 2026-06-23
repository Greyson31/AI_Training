package com.example.aitraining.service;

import com.example.aitraining.domain.Algorithm;
import com.example.aitraining.domain.ModelVersion;
import com.example.aitraining.dto.PredictionResponse;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

/**
 * Loads the currently ACTIVE model and serves predictions for raw, untransformed input. Crucially,
 * it applies the *same fitted pipeline* (mean/std etc.) that was used at training time - bundled
 * with the model artifact - rather than recomputing it. This is the inference-side half of the
 * training/serving consistency guarantee described in FeatureEngineeringService.
 */
@Service
@RequiredArgsConstructor
public class InferenceService {

    private final ModelRegistryService modelRegistryService;
    private final FeatureEngineeringService featureEngineeringService;
    private final ObjectMapper objectMapper;

    public PredictionResponse predict(Map<String, Object> rawFeatures) {
        ModelVersion model = modelRegistryService.getActiveOrThrow();
        return predictWith(model, rawFeatures);
    }

    public List<PredictionResponse> predictBatch(List<Map<String, Object>> rawRecords) {
        ModelVersion model = modelRegistryService.getActiveOrThrow();
        return rawRecords.stream().map(r -> predictWith(model, r)).toList();
    }

    private PredictionResponse predictWith(ModelVersion model, Map<String, Object> rawFeatures) {
        try {
            List<FittedTransformStep> pipeline = objectMapper.readValue(
                    model.getFittedPipelineJson(), new TypeReference<List<FittedTransformStep>>() {});
            Map<String, Object> transformed = featureEngineeringService.applyToRecord(rawFeatures, pipeline);

            Map<String, Object> artifact = objectMapper.readValue(
                    model.getArtifactJson(), new TypeReference<Map<String, Object>>() {});

            @SuppressWarnings("unchecked")
            List<String> featureColumns = (List<String>) artifact.get("featureColumns");
            @SuppressWarnings("unchecked")
            List<Double> weightsList = (List<Double>) artifact.get("weights");
            double intercept = ((Number) artifact.get("intercept")).doubleValue();

            double z = intercept;
            for (int i = 0; i < featureColumns.size(); i++) {
                double x = toDouble(transformed.get(featureColumns.get(i)));
                z += weightsList.get(i) * x;
            }

            if (model.getAlgorithm() == Algorithm.LOGISTIC_REGRESSION) {
                double probability = 1.0 / (1.0 + Math.exp(-z));
                return PredictionResponse.builder()
                        .modelVersionId(model.getId())
                        .prediction(probability >= 0.5 ? 1.0 : 0.0)
                        .probability(probability)
                        .build();
            }

            return PredictionResponse.builder()
                    .modelVersionId(model.getId())
                    .prediction(z)
                    .probability(null)
                    .build();

        } catch (Exception e) {
            throw new RuntimeException("Failed to run inference with model " + model.getId(), e);
        }
    }

    private double toDouble(Object value) {
        if (value == null) return 0.0;
        if (value instanceof Number n) return n.doubleValue();
        return Double.parseDouble(value.toString());
    }
}
