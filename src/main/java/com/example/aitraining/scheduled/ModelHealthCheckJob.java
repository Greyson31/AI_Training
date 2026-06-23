package com.example.aitraining.scheduled;

import com.example.aitraining.domain.ModelVersion;
import com.example.aitraining.dto.PredictionResponse;
import com.example.aitraining.exception.ResourceNotFoundException;
import com.example.aitraining.repository.ModelVersionRepository;
import com.example.aitraining.service.InferenceService;
import com.example.aitraining.domain.ModelStatus;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * Periodic self-check that the serving path is actually healthy: an ACTIVE model exists and can
 * still produce a prediction end-to-end (deserialize artifact, apply pipeline, run inference).
 * This catches "silent" failures - e.g. a corrupted artifact JSON - before a real request does,
 * and is the kind of lightweight job a real deployment would extend into a proper drift/quality
 * monitor (recomputing metrics against a held-out validation set on a schedule).
 */
@Component
@RequiredArgsConstructor
public class ModelHealthCheckJob {

    private static final Logger log = LoggerFactory.getLogger(ModelHealthCheckJob.class);

    private final ModelVersionRepository modelVersionRepository;
    private final InferenceService inferenceService;

    @Scheduled(cron = "${app.scheduling.model-health-check-cron:0 0 * * * *}")
    public void checkActiveModelHealth() {
        try {
            ModelVersion active = modelVersionRepository.findFirstByStatus(ModelStatus.ACTIVE)
                    .orElseThrow(() -> new ResourceNotFoundException("no active model"));

            // a synthetic all-zero feature vector is enough to confirm the prediction path doesn't throw
            Map<String, Object> probe = java.util.Collections.emptyMap();
            PredictionResponse response = inferenceService.predict(probe);

            log.info("Health check OK - active model {} responded with prediction={}",
                    active.getId(), response.getPrediction());
        } catch (ResourceNotFoundException e) {
            log.warn("Health check skipped - no active model is currently registered");
        } catch (Exception e) {
            // in production this would page on-call / raise an alert metric, not just log
            log.error("Health check FAILED - active model could not serve a prediction", e);
        }
    }
}
