package com.example.aitraining.ml;

import com.example.aitraining.domain.Algorithm;
import com.example.aitraining.exception.InvalidRequestException;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * Spring injects every TrainingEngine bean here automatically; we index them by the Algorithm
 * they support. TrainingService asks this factory for an engine instead of switching on the enum
 * itself, so the if/else logic for "which engine handles which algorithm" lives in exactly one place.
 */
@Component
public class TrainingEngineFactory {

    private final Map<Algorithm, TrainingEngine> enginesByAlgorithm;

    public TrainingEngineFactory(List<TrainingEngine> engines) {
        this.enginesByAlgorithm = engines.stream()
                .collect(java.util.stream.Collectors.toMap(TrainingEngine::supports, e -> e));
    }

    public TrainingEngine get(Algorithm algorithm) {
        TrainingEngine engine = enginesByAlgorithm.get(algorithm);
        if (engine == null) {
            throw new InvalidRequestException("No training engine registered for algorithm: " + algorithm);
        }
        return engine;
    }
}
