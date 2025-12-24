package org.example.ml;

public class MLPredictionResult {
    private final String status;
    private final double predictedValue;
    private final double confidence;

    public MLPredictionResult(String status, double predictedValue, double confidence) {
        this.status = status;
        this.predictedValue = predictedValue;
        this.confidence = confidence;
    }

    public String getStatus() {
        return status;
    }

    public double getPredictedValue() {
        return predictedValue;
    }

    public double getConfidence() {
        return confidence;
    }
}
