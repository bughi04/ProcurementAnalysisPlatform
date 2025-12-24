package org.example.ml;

import org.example.model.ProcurementItem;

import java.util.List;

public class MLAnomalyResult {
    private final String status;
    private final List<ProcurementItem> anomalies;
    private final List<String> explanations;

    public MLAnomalyResult(String status, List<ProcurementItem> anomalies, List<String> explanations) {
        this.status = status;
        this.anomalies = anomalies;
        this.explanations = explanations;
    }

    public String getStatus() {
        return status;
    }

    public List<ProcurementItem> getAnomalies() {
        return anomalies;
    }

    public List<String> getExplanations() {
        return explanations;
    }
}