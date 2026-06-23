package com.example.aitraining.ml;

import com.example.aitraining.domain.Algorithm;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;

/** Binary logistic regression trained with batch gradient descent on log loss. */
@Component
public class LogisticRegressionEngine implements TrainingEngine {

    @Override
    public Algorithm supports() {
        return Algorithm.LOGISTIC_REGRESSION;
    }

    @Override
    public TrainingResult train(double[][] X, double[] y, Map<String, Object> hyperparams,
                                 Consumer<EpochMetric> onEpoch) {
        int n = X.length;
        int p = X[0].length;

        double learningRate = asDouble(hyperparams.get("learningRate"), 0.1);
        int epochs = asInt(hyperparams.get("epochs"), 100);

        double[] weights = new double[p];
        double intercept = 0.0;

        for (int epoch = 1; epoch <= epochs; epoch++) {
            double[] gradW = new double[p];
            double gradB = 0.0;
            double logLossSum = 0.0;
            int correct = 0;

            for (int i = 0; i < n; i++) {
                double z = intercept;
                for (int j = 0; j < p; j++) z += weights[j] * X[i][j];
                double prediction = sigmoid(z);

                double error = prediction - y[i];
                for (int j = 0; j < p; j++) gradW[j] += error * X[i][j];
                gradB += error;

                double clipped = Math.min(Math.max(prediction, 1e-12), 1 - 1e-12);
                logLossSum += -(y[i] * Math.log(clipped) + (1 - y[i]) * Math.log(1 - clipped));
                if ((prediction >= 0.5 ? 1 : 0) == (int) y[i]) correct++;
            }

            for (int j = 0; j < p; j++) {
                weights[j] -= learningRate * (gradW[j] / n);
            }
            intercept -= learningRate * (gradB / n);

            onEpoch.accept(new EpochMetric(epoch, "log_loss", logLossSum / n));
            onEpoch.accept(new EpochMetric(epoch, "accuracy", (double) correct / n));
        }

        Map<String, Double> finalMetrics = new HashMap<>();
        finalMetrics.put("accuracy", accuracy(X, y, weights, intercept));

        return new TrainingResult(weights, intercept, finalMetrics);
    }

    private double accuracy(double[][] X, double[] y, double[] weights, double intercept) {
        int correct = 0;
        for (int i = 0; i < X.length; i++) {
            double z = intercept;
            for (int j = 0; j < weights.length; j++) z += weights[j] * X[i][j];
            int prediction = sigmoid(z) >= 0.5 ? 1 : 0;
            if (prediction == (int) y[i]) correct++;
        }
        return (double) correct / X.length;
    }

    private double sigmoid(double z) {
        return 1.0 / (1.0 + Math.exp(-z));
    }

    private double asDouble(Object value, double fallback) {
        return value == null ? fallback : Double.parseDouble(value.toString());
    }

    private int asInt(Object value, int fallback) {
        return value == null ? fallback : Integer.parseInt(value.toString());
    }
}
