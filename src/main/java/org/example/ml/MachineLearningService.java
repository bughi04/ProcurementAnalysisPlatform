package org.example.ml;

import org.example.model.DataModel;
import org.example.model.ProcurementItem;
import org.example.model.CpvCode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.*;
import java.util.stream.Collectors;

public class MachineLearningService {
    private static final Logger logger = LoggerFactory.getLogger(MachineLearningService.class);

    private DataModel dataModel;
    private MLDataPreprocessor preprocessor;
    private RegressionModel regressionModel;
    private ClassificationModel classificationModel;
    private ClusteringModel clusteringModel;
    private AnomalyDetectionModel anomalyModel;

    public MachineLearningService() {
        this.preprocessor = new MLDataPreprocessor();
        this.regressionModel = new RegressionModel();
        this.classificationModel = new ClassificationModel();
        this.clusteringModel = new ClusteringModel();
        this.anomalyModel = new AnomalyDetectionModel();
        logger.info("Machine Learning Service initialized");
    }

    public void setDataModel(DataModel dataModel) {
        this.dataModel = dataModel;
        if (dataModel != null && !dataModel.getProcurementItems().isEmpty()) {
            preprocessor.preprocessData(dataModel);
            logger.info("Data preprocessed for ML analysis: {} items",
                    dataModel.getProcurementItems().size());
        }
    }

    public MLPredictionResult predictProcurementValue(String cpvCode, String objectDescription,
                                                      String source, int estimatedDuration) {
        if (dataModel == null) {
            return new MLPredictionResult("Error: No data loaded", 0.0, 0.0);
        }

        try {
            double[] features = preprocessor.extractFeaturesForPrediction(
                    cpvCode, objectDescription, source, estimatedDuration, dataModel);

            double predictedValue = regressionModel.predict(features);
            double confidence = regressionModel.getConfidence(features);

            logger.info("Value prediction: {} RON (confidence: {}%)",
                    predictedValue, confidence * 100);

            return new MLPredictionResult("Success", predictedValue, confidence);

        } catch (Exception e) {
            logger.error("Error in value prediction: {}", e.getMessage(), e);
            return new MLPredictionResult("Error: " + e.getMessage(), 0.0, 0.0);
        }
    }

    public MLClassificationResult classifyRiskLevel(List<ProcurementItem> items) {
        if (dataModel == null || items.isEmpty()) {
            return new MLClassificationResult("Error: No data available", Collections.emptyMap());
        }

        try {
            Map<ProcurementItem, String> classifications = new HashMap<>();

            for (ProcurementItem item : items) {
                double[] features = preprocessor.extractFeaturesForClassification(item, dataModel);
                String riskLevel = classificationModel.classifyRisk(features);
                classifications.put(item, riskLevel);
            }

            logger.info("Risk classification completed for {} items", items.size());
            return new MLClassificationResult("Success", classifications);

        } catch (Exception e) {
            logger.error("Error in risk classification: {}", e.getMessage(), e);
            return new MLClassificationResult("Error: " + e.getMessage(), Collections.emptyMap());
        }
    }

    public MLClusteringResult performClustering(int numberOfClusters) {
        if (dataModel == null) {
            return new MLClusteringResult("Error: No data loaded", Collections.emptyMap(), Collections.emptyList());
        }

        try {
            List<ProcurementItem> items = dataModel.getProcurementItems();

            double[][] features = preprocessor.extractFeaturesForClustering(items, dataModel);

            Map<Integer, List<ProcurementItem>> clusters = clusteringModel.performKMeansClustering(
                    items, features, numberOfClusters);

            List<String> insights = generateClusterInsights(clusters);

            logger.info("Clustering completed: {} clusters generated", numberOfClusters);
            return new MLClusteringResult("Success", clusters, insights);

        } catch (Exception e) {
            logger.error("Error in clustering: {}", e.getMessage(), e);
            return new MLClusteringResult("Error: " + e.getMessage(),
                    Collections.emptyMap(), Collections.emptyList());
        }
    }

    public MLAnomalyResult detectAnomalies(double sensitivityThreshold) {
        if (dataModel == null) {
            return new MLAnomalyResult("Error: No data loaded", Collections.emptyList(), Collections.emptyList());
        }

        try {
            List<ProcurementItem> items = dataModel.getProcurementItems();

            double[][] features = preprocessor.extractFeaturesForAnomalyDetection(items, dataModel);

            List<ProcurementItem> anomalies = anomalyModel.detectAnomalies(
                    items, features, sensitivityThreshold);

            List<String> explanations = generateAnomalyExplanations(anomalies);

            logger.info("Anomaly detection completed: {} anomalies found", anomalies.size());
            return new MLAnomalyResult("Success", anomalies, explanations);

        } catch (Exception e) {
            logger.error("Error in anomaly detection: {}", e.getMessage(), e);
            return new MLAnomalyResult("Error: " + e.getMessage(),
                    Collections.emptyList(), Collections.emptyList());
        }
    }

    public String generateMLAnalysisReport() {
        if (dataModel == null || dataModel.getProcurementItems().isEmpty()) {
            return "No data available for ML analysis.";
        }

        StringBuilder report = new StringBuilder();
        report.append("MACHINE LEARNING ANALYSIS REPORT\n");
        report.append("=" .repeat(50)).append("\n\n");

        try {
            List<ProcurementItem> items = dataModel.getProcurementItems();

            report.append("1. RISK CLASSIFICATION ANALYSIS\n");
            report.append("-".repeat(30)).append("\n");

            MLClassificationResult riskResult = classifyRiskLevel(items);
            if ("Success".equals(riskResult.getStatus())) {
                Map<String, Integer> riskCounts = new HashMap<>();
                riskResult.getClassifications().values().forEach(risk ->
                        riskCounts.merge(risk, 1, Integer::sum));

                riskCounts.forEach((risk, count) ->
                        report.append(String.format("%s Risk: %d items (%.1f%%)\n",
                                risk, count, (count * 100.0) / items.size())));
            }
            report.append("\n");

            report.append("2. CLUSTERING ANALYSIS\n");
            report.append("-".repeat(30)).append("\n");

            MLClusteringResult clusterResult = performClustering(5);
            if ("Success".equals(clusterResult.getStatus())) {
                clusterResult.getClusters().forEach((clusterId, clusterItems) -> {
                    double avgValue = clusterItems.stream()
                            .mapToDouble(ProcurementItem::getValueWithoutTVA)
                            .average().orElse(0);
                    report.append(String.format("Cluster %d: %d items, avg value: %.2f RON\n",
                            clusterId + 1, clusterItems.size(), avgValue));
                });

                report.append("\nCluster Insights:\n");
                clusterResult.getInsights().forEach(insight ->
                        report.append("• ").append(insight).append("\n"));
            }
            report.append("\n");

            report.append("3. ANOMALY DETECTION\n");
            report.append("-".repeat(30)).append("\n");

            MLAnomalyResult anomalyResult = detectAnomalies(0.1);
            if ("Success".equals(anomalyResult.getStatus())) {
                report.append(String.format("Found %d anomalous items (%.1f%% of total)\n",
                        anomalyResult.getAnomalies().size(),
                        (anomalyResult.getAnomalies().size() * 100.0) / items.size()));

                if (!anomalyResult.getAnomalies().isEmpty()) {
                    report.append("\nTop anomalies:\n");
                    anomalyResult.getAnomalies().stream()
                            .limit(5)
                            .forEach(item -> report.append(String.format("• %s (%.2f RON)\n",
                                    item.getObjectName(), item.getValueWithoutTVA())));
                }
            }
            report.append("\n");

            report.append("4. PREDICTIVE INSIGHTS\n");
            report.append("-".repeat(30)).append("\n");

            generatePredictiveInsights(report);

        } catch (Exception e) {
            logger.error("Error generating ML analysis report: {}", e.getMessage(), e);
            report.append("Error generating analysis: ").append(e.getMessage());
        }

        return report.toString();
    }

    public void trainModels() {
        if (dataModel == null || dataModel.getProcurementItems().isEmpty()) {
            logger.warn("No data available for model training");
            return;
        }

        try {
            logger.info("Training ML models with {} items", dataModel.getProcurementItems().size());

            List<ProcurementItem> items = dataModel.getProcurementItems();

            double[][] regressionFeatures = preprocessor.extractFeaturesForRegression(items, dataModel);
            double[] targetValues = items.stream()
                    .mapToDouble(ProcurementItem::getValueWithoutTVA)
                    .toArray();
            regressionModel.train(regressionFeatures, targetValues);

            double[][] classificationFeatures = preprocessor.extractFeaturesForClassificationBatch(items, dataModel);
            String[] riskLabels = generateRiskLabels(items);
            classificationModel.train(classificationFeatures, riskLabels);

            double[][] anomalyFeatures = preprocessor.extractFeaturesForAnomalyDetection(items, dataModel);
            anomalyModel.train(anomalyFeatures);

            logger.info("ML models training completed successfully");

        } catch (Exception e) {
            logger.error("Error training ML models: {}", e.getMessage(), e);
        }
    }

    private List<String> generateClusterInsights(Map<Integer, List<ProcurementItem>> clusters) {
        List<String> insights = new ArrayList<>();

        clusters.forEach((clusterId, items) -> {
            if (!items.isEmpty()) {
                double avgValue = items.stream()
                        .mapToDouble(ProcurementItem::getValueWithoutTVA)
                        .average().orElse(0);

                Map<String, Long> cpvDistribution = items.stream()
                        .flatMap(item -> item.getCpvCodes().stream())
                        .collect(Collectors.groupingBy(code -> code.substring(0, 2),
                                Collectors.counting()));

                String dominantCategory = cpvDistribution.entrySet().stream()
                        .max(Map.Entry.comparingByValue())
                        .map(Map.Entry::getKey)
                        .orElse("Unknown");

                insights.add(String.format("Cluster %d focuses on category %s with average value %.2f RON",
                        clusterId + 1, dominantCategory, avgValue));
            }
        });

        return insights;
    }

    private List<String> generateAnomalyExplanations(List<ProcurementItem> anomalies) {
        List<String> explanations = new ArrayList<>();

        double avgValue = dataModel.getProcurementItems().stream()
                .mapToDouble(ProcurementItem::getValueWithoutTVA)
                .average().orElse(0);

        for (ProcurementItem anomaly : anomalies) {
            double value = anomaly.getValueWithoutTVA();
            if (value > avgValue * 5) {
                explanations.add(String.format("%s: Extremely high value (%.2f RON, %.1fx average)",
                        anomaly.getObjectName(), value, value / avgValue));
            } else if (value < avgValue * 0.1 && value > 0) {
                explanations.add(String.format("%s: Unusually low value (%.2f RON)",
                        anomaly.getObjectName(), value));
            } else {
                explanations.add(String.format("%s: Anomalous pattern detected",
                        anomaly.getObjectName()));
            }
        }

        return explanations;
    }

    private String[] generateRiskLabels(List<ProcurementItem> items) {
        double avgValue = items.stream()
                .mapToDouble(ProcurementItem::getValueWithoutTVA)
                .average().orElse(0);

        return items.stream()
                .map(item -> {
                    double value = item.getValueWithoutTVA();
                    if (value > avgValue * 3) {
                        return "HIGH";
                    } else if (value > avgValue) {
                        return "MEDIUM";
                    } else {
                        return "LOW";
                    }
                })
                .toArray(String[]::new);
    }

    private void generatePredictiveInsights(StringBuilder report) {
        Map<String, Long> categoryFrequency = dataModel.getProcurementItems().stream()
                .flatMap(item -> item.getCpvCodes().stream())
                .collect(Collectors.groupingBy(code -> code.substring(0, 2),
                        Collectors.counting()));

        String topCategory = categoryFrequency.entrySet().stream()
                .max(Map.Entry.comparingByValue())
                .map(Map.Entry::getKey)
                .orElse("45");

        MLPredictionResult prediction = predictProcurementValue(
                topCategory + "000000-0", "Sample project", "Budget", 30);

        if ("Success".equals(prediction.getStatus())) {
            report.append(String.format("Sample prediction for category %s: %.2f RON (confidence: %.1f%%)\n",
                    topCategory, prediction.getPredictedValue(), prediction.getConfidence() * 100));
        }

        report.append("\nKey Insights:\n");
        report.append("• ML models can predict values with reasonable accuracy\n");
        report.append("• Risk classification helps prioritize procurement oversight\n");
        report.append("• Clustering reveals natural groupings in procurement patterns\n");
        report.append("• Anomaly detection identifies items requiring investigation\n");
    }
}