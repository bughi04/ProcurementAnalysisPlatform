package org.example.ml;

import org.example.model.ProcurementItem;

import java.util.Map;

public class MLClassificationResult {
    private final String status;
    private final Map<ProcurementItem, String> classifications;

    public MLClassificationResult(String status, Map<ProcurementItem, String> classifications) {
        this.status = status;
        this.classifications = classifications;
    }

    public String getStatus() {
        return status;
    }

    public Map<ProcurementItem, String> getClassifications() {
        return classifications;
    }
}