package org.example.ml;

import org.example.model.ProcurementItem;

import java.util.List;
import java.util.Map;

public class MLClusteringResult {
    private final String status;
    private final Map<Integer, List<ProcurementItem>> clusters;
    private final List<String> insights;

    public MLClusteringResult(String status, Map<Integer, List<ProcurementItem>> clusters, List<String> insights) {
        this.status = status;
        this.clusters = clusters;
        this.insights = insights;
    }

    public String getStatus() {
        return status;
    }

    public Map<Integer, List<ProcurementItem>> getClusters() {
        return clusters;
    }

    public List<String> getInsights() {
        return insights;
    }
}