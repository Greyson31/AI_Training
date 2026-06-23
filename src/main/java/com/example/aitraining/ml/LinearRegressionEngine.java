package com.example.aitraining.ml;

import com.example.aitraining.domain.Algorithm;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Linear regression trained with batch gradient descent on mean-squared-error, with optional L2
 * regularization. Deliberately implemented from scratch (no external ML library) so the whole
 * training loop - forward pass, loss, gradient, weight update - is visible and auditable in
 * ~50 lines. For larger-scale or deep learning workloads, this class would instead become a thin
 * client that submits the job to a Python/TensorFlow training service and streams back metrics;
 * see the README for that variant.
 */
@Component
public class LinearRegressionEngine implements TrainingEngine {

    @Override
    public Algorithm supports() {
        return Algorithm.LINEAR_REGRESSION;
    }

    @Override
    public TrainingResult train(double[][] X, double[] y, Map<String, Object> hyperparams,
                                 Consumer<EpochMetric> onEpoch) {
        int n = X.length;
        int p = X[0].length;

        double learningRate = asDouble(hyperparams.get("learningRate"), 0.05);
        int epochs = asInt(hyperparams.get("epochs"), 100);
        double l2 = asDouble(hyperparams.get("l2"), 0.0);

        double[] weights = new double[p];
        double intercept = 0.0;

        for (int epoch = 1; epoch <= epochs; epoch++) {
            double[] predictions = new double[n];
            for (int i = 0; i < n; i++) {
                predictions[i] = predict(X[i], weights, intercept);
            }

            // gradients of mean squared error w.r.t weights and intercept
            double[] gradW = new double[p];
            double gradB = 0.0;
            double sumSquaredError = 0.0;

            for (int i = 0; i < n; i++) {
                double error = predictions[i] - y[i];
                sumSquaredError += error * error;
                for (int j = 0; j < p; j++) {
                    gradW[j] += error * X[i][j];
                }
                gradB += error;
            }

            for (int j = 0; j < p; j++) {
                double regularization = l2 * weights[j];
                weights[j] -= learningRate * ((gradW[j] / n) + regularization);
            }
            intercept -= learningRate * (gradB / n);

            double mse = sumSquaredError / n;
            onEpoch.accept(new EpochMetric(epoch, "loss_mse", mse));
        }

        double finalMse = meanSquaredError(X, y, weights, intercept);
        double r2 = rSquared(X, y, weights, intercept);

        Map<String, Double> finalMetrics = new HashMap<>();
        finalMetrics.put("mse", finalMse);
        finalMetrics.put("r2", r2);

        return new TrainingResult(weights, intercept, finalMetrics);
    }

    private double predict(double[] x, double[] weights, double intercept) {
        double sum = intercept;
        for (int j = 0; j < x.length; j++) {
            sum += weights[j] * x[j];
        }
        return sum;
    }

    private double meanSquaredError(double[][] X, double[] y, double[] weights, double intercept) {
        double sum = 0;
        for (int i = 0; i < X.length; i++) {
            double error = predict(X[i], weights, intercept) - y[i];
            sum += error * error;
        }
        return sum / X.length;
    }

    private double rSquared(double[][] X, double[] y, double[] weights, double intercept) {
        double meanY = 0;
        for (double v : y) meanY += v;
        meanY /= y.length;

        double ssRes = 0, ssTot = 0;
        for (int i = 0; i < X.length; i++) {
            double prediction = predict(X[i], weights, intercept);
            ssRes += Math.pow(y[i] - prediction, 2);
            ssTot += Math.pow(y[i] - meanY, 2);
        }
        return ssTot == 0 ? 0 : 1 - (ssRes / ssTot);
    }

    private double asDouble(Object value, double fallback) {
        return value == null ? fallback : Double.parseDouble(value.toString());
    }

    private int asInt(Object value, int fallback) {
        return value == null ? fallback : Integer.parseInt(value.toString());
    }
}
