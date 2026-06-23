package com.example.aitraining.service;

import com.example.aitraining.domain.Algorithm;
import com.example.aitraining.domain.MetricRecord;
import com.example.aitraining.domain.TrainingRun;
import com.example.aitraining.domain.TrainingStatus;
import com.example.aitraining.dto.TrainingRunRequest;
import com.example.aitraining.exception.InvalidRequestException;
import com.example.aitraining.exception.ResourceNotFoundException;
import com.example.aitraining.repository.MetricRecordRepository;
import com.example.aitraining.repository.TrainingRunRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

/**
 * Public-facing half of the training workflow: validates and records a new TrainingRun, then
 * hands off the actual execution to {@link TrainingExecutionService}. Read-side queries
 * (status, metrics) live here too. The execution itself is intentionally a separate bean - see
 * the comment in {@code submit} for why.
 */
@Service
@RequiredArgsConstructor
public class TrainingService {

    private final FeatureSetService featureSetService;
    private final TrainingRunRepository trainingRunRepository;
    private final MetricRecordRepository metricRecordRepository;
    private final TrainingExecutionService trainingExecutionService;
    private final ObjectMapper objectMapper;

    @Transactional
    public TrainingRun submit(TrainingRunRequest request) {
        // fail fast on a bad feature set id / algorithm before we ever touch the async pool
        featureSetService.getOrThrow(request.getFeatureSetId());
        Algorithm algorithm = parseAlgorithm(request.getAlgorithm());

        try {
            TrainingRun run = TrainingRun.builder()
                    .featureSetId(request.getFeatureSetId())
                    .algorithm(algorithm)
                    .hyperparametersJson(objectMapper.writeValueAsString(
                            request.getHyperparameters() == null ? Map.of() : request.getHyperparameters()))
                    .status(TrainingStatus.PENDING)
                    .build();
            run = trainingRunRepository.save(run);

            // Calling through a different bean is deliberate: @Async only takes effect when the
            // call passes through Spring's proxy. Calling an @Async method on `this` from another
            // method in the same class bypasses that proxy and would run synchronously, blocking
            // this request for the full duration of training.
            trainingExecutionService.runAsync(run.getId());
            return run;
        } catch (Exception e) {
            throw new RuntimeException("Failed to submit training run", e);
        }
    }

    public TrainingRun getOrThrow(Long id) {
        return trainingRunRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Training run not found: " + id));
    }

    public List<MetricRecord> getMetrics(Long trainingRunId) {
        getOrThrow(trainingRunId); // 404s if the run doesn't exist
        return metricRecordRepository.findByTrainingRunIdOrderByEpochAsc(trainingRunId);
    }

    private Algorithm parseAlgorithm(String raw) {
        try {
            return Algorithm.valueOf(raw);
        } catch (IllegalArgumentException e) {
            throw new InvalidRequestException("Unknown algorithm: " + raw
                    + ". Supported: " + java.util.Arrays.toString(Algorithm.values()));
        }
    }
}
