package com.example.aitraining.ml;

import com.example.aitraining.domain.Algorithm;

import java.util.Map;
import java.util.function.Consumer;

/**
 * Strategy interface for a trainable algorithm. TrainingService depends only on this interface,
 * never on a concrete implementation - so adding a new algorithm (e.g. a decision tree, or a
 * client that delegates to an external Python/TensorFlow training service over REST) means
 * writing one new class and registering it in {@link TrainingEngineFactory}; nothing else in the
 * codebase changes. This is the Strategy pattern, and it's what "iteration" looks like at the
 * code level: today it's two engines, tomorrow it might be ten.
 */
public interface TrainingEngine {

    Algorithm supports();

    /**
     * @param features    row-major feature matrix, features[i] is the i-th training example
     * @param targets     target value for each row (0/1 for classification, continuous for regression)
     * @param hyperparams e.g. {"learningRate":0.05,"epochs":200,"l2":0.001}
     * @param onEpoch     callback invoked after each epoch so the caller can persist live metrics
     */
    TrainingResult train(double[][] features, double[] targets, Map<String, Object> hyperparams,
                          Consumer<EpochMetric> onEpoch);
}
