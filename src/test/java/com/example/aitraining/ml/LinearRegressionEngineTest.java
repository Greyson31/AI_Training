package com.example.aitraining.ml;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LinearRegressionEngineTest {

    @Test
    void learnsKnownLinearRelationship() {
        // y = 2x + 1, noise-free, so gradient descent should converge close to weight=2, intercept=1
        double[][] X = {{0}, {1}, {2}, {3}, {4}, {5}};
        double[] y = {1, 3, 5, 7, 9, 11};

        LinearRegressionEngine engine = new LinearRegressionEngine();
        Map<String, Object> hyperparams = Map.of("learningRate", 0.05, "epochs", 2000, "l2", 0.0);

        TrainingResult result = engine.train(X, y, hyperparams, epochMetric -> {
            // no-op: we only care about the final result here
        });

        assertEquals(2.0, result.weights()[0], 0.05);
        assertEquals(1.0, result.intercept(), 0.05);
        assertTrue(result.finalMetrics().get("r2") > 0.99);
        assertTrue(result.finalMetrics().get("mse") < 0.01);
    }

    @Test
    void reportsSupportedAlgorithm() {
        LinearRegressionEngine engine = new LinearRegressionEngine();
        assertEquals(com.example.aitraining.domain.Algorithm.LINEAR_REGRESSION, engine.supports());
    }
}
