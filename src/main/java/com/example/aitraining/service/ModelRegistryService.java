package com.example.aitraining.service;

import com.example.aitraining.domain.ModelStatus;
import com.example.aitraining.domain.ModelVersion;
import com.example.aitraining.exception.ResourceNotFoundException;
import com.example.aitraining.repository.ModelVersionRepository;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

/**
 * The model registry: every trained model is STAGED here first, and exactly one model per
 * deployment can be ACTIVE at a time (the one InferenceService actually serves). Promoting a
 * model is a single transactional update, not a code deploy - this is what makes rollback ("the
 * new model regressed, go back to the previous one") a one-line operation instead of a redeploy.
 */
@Service
@RequiredArgsConstructor
public class ModelRegistryService {

    private static final Logger log = LoggerFactory.getLogger(ModelRegistryService.class);

    private final ModelVersionRepository modelVersionRepository;

    public List<ModelVersion> list() {
        return modelVersionRepository.findAll();
    }

    public ModelVersion getOrThrow(Long id) {
        return modelVersionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Model version not found: " + id));
    }

    public ModelVersion getActiveOrThrow() {
        return modelVersionRepository.findFirstByStatus(ModelStatus.ACTIVE)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No active model. Train a model and POST /api/v1/models/{id}/activate first."));
    }

    @Transactional
    public ModelVersion activate(Long id) {
        ModelVersion target = getOrThrow(id);

        // demote whatever is currently active - only one ACTIVE model at a time, by design
        modelVersionRepository.findAllByStatus(ModelStatus.ACTIVE)
                .forEach(m -> {
                    m.setStatus(ModelStatus.ARCHIVED);
                    modelVersionRepository.save(m);
                    log.info("Model version {} archived (superseded by {})", m.getId(), id);
                });

        target.setStatus(ModelStatus.ACTIVE);
        target.setActivatedAt(Instant.now());
        modelVersionRepository.save(target);
        log.info("Model version {} activated", id);
        return target;
    }

    @Transactional
    public ModelVersion archive(Long id) {
        ModelVersion target = getOrThrow(id);
        target.setStatus(ModelStatus.ARCHIVED);
        return modelVersionRepository.save(target);
    }
}
