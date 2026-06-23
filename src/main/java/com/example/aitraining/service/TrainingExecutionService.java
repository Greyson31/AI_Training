package com.example.aitraining.service;

import com.example.aitraining.domain.*;
import com.example.aitraining.ml.EpochMetric;
import com.example.aitraining.ml.TrainingEngineFactory;
import com.example.aitraining.ml.TrainingResult;
import com.example.aitraining.repository.MetricRecordRepository;
import com.example.aitraining.repository.ModelVersionRepository;
import com.example.aitraining.repository.TrainingRunRepository;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.Map;

/**
 * Runs the actual training loop off the request thread, on the "trainingExecutor" pool defined in
 * AsyncConfig. Each call is its own unit of work: load the feature set, build matrices, train,
 * persist per-epoch metrics as they're produced, register a ModelVersion on success, and always
 * leave the TrainingRun row in a terminal, queryable state (COMPLETED or FAILED) - a crashed
 * training run should never leave a record permanently stuck in RUNNING.
 */
@Service
@RequiredArgsConstructor
public class TrainingExecutionService {

    private static final Logger log = LoggerFactory.getLogger(TrainingExecutionService.class);

    private final FeatureSetService featureSetService;
    private final TrainingRunRepository trainingRunRepository;
    private final MetricRecordRepository metricRecordRepository;
    private final ModelVersionRepository modelVersionRepository;
    private final TrainingEngineFactory trainingEngineFactory;
    private final ObjectMapper objectMapper;

    @Async("trainingExecutor")
    public void runAsync(Long trainingRunId) {
        TrainingRun run = trainingRunRepository.findById(trainingRunId).orElseThrow();
        run.setStatus(TrainingStatus.RUNNING);
        run.setStartedAt(Instant.now());
        trainingRunRepository.save(run);
        log.info("Training run {} started (algorithm={})", run.getId(), run.getAlgorithm());

        try {
            FeatureSet featureSet = featureSetService.getOrThrow(run.getFeatureSetId());
            List<Map<String, Object>> rows = readJsonRows(featureSet.getTransformedDataJson());
            List<String> featureColumns = objectMapper.readValue(
                    featureSet.getFeatureColumnsJson(), new TypeReference<List<String>>() {});

            double[][] X = toFeatureMatrix(rows, featureColumns);
            double[] y = toTargetVector(rows, featureSet.getTargetColumn());

            Map<String, Object> hyperparams = objectMapper.readValue(
                    run.getHyperparametersJson(), new TypeReference<Map<String, Object>>() {});

            TrainingResult result = trainingEngineFactory.get(run.getAlgorithm()).train(
                    X, y, hyperparams,
                    (EpochMetric m) -> persistMetric(run.getId(), m));

            ModelVersion modelVersion = ModelVersion.builder()
                    .trainingRunId(run.getId())
                    .featureSetId(featureSet.getId())
                    .algorithm(run.getAlgorithm())
                    .artifactJson(objectMapper.writeValueAsString(Map.of(
                            "weights", result.weights(),
                            "intercept", result.intercept(),
                            "featureColumns", featureColumns)))
                    .fittedPipelineJson(featureSet.getFittedPipelineJson())
                    .finalMetricsJson(objectMapper.writeValueAsString(result.finalMetrics()))
                    .status(ModelStatus.STAGED)
                    .build();
            modelVersion = modelVersionRepository.save(modelVersion);

            run.setStatus(TrainingStatus.COMPLETED);
            run.setFinalMetricsJson(objectMapper.writeValueAsString(result.finalMetrics()));
            run.setModelVersionId(modelVersion.getId());
            run.setCompletedAt(Instant.now());
            trainingRunRepository.save(run);
            log.info("Training run {} completed -> model version {}", run.getId(), modelVersion.getId());

        } catch (Exception e) {
            log.error("Training run {} failed", run.getId(), e);
            run.setStatus(TrainingStatus.FAILED);
            run.setErrorMessage(e.getMessage());
            run.setCompletedAt(Instant.now());
            trainingRunRepository.save(run);
        }
    }

    private void persistMetric(Long trainingRunId, EpochMetric m) {
        metricRecordRepository.save(MetricRecord.builder()
                .trainingRunId(trainingRunId)
                .epoch(m.epoch())
                .metricName(m.name())
                .metricValue(m.value())
                .build());
    }

    private double[][] toFeatureMatrix(List<Map<String, Object>> rows, List<String> featureColumns) {
        double[][] X = new double[rows.size()][featureColumns.size()];
        for (int i = 0; i < rows.size(); i++) {
            for (int j = 0; j < featureColumns.size(); j++) {
                X[i][j] = toDouble(rows.get(i).get(featureColumns.get(j)));
            }
        }
        return X;
    }

    private double[] toTargetVector(List<Map<String, Object>> rows, String targetColumn) {
        double[] y = new double[rows.size()];
        for (int i = 0; i < rows.size(); i++) {
            y[i] = toDouble(rows.get(i).get(targetColumn));
        }
        return y;
    }

    private double toDouble(Object value) {
        if (value == null) return 0.0;
        if (value instanceof Number n) return n.doubleValue();
        return Double.parseDouble(value.toString());
    }

    private List<Map<String, Object>> readJsonRows(String json) {
        try {
            return objectMapper.readValue(json, new TypeReference<List<Map<String, Object>>>() {});
        } catch (Exception e) {
            throw new RuntimeException("Failed to parse feature set data", e);
        }
    }
}
