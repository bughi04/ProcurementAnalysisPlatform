package org.example.ml;

import org.example.model.DataModel;
import org.example.model.ProcurementItem;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.*;
import java.util.stream.Collectors;

class MLDataPreprocessor {
    private static final Logger logger = LoggerFactory.getLogger(MLDataPreprocessor.class);

    private Map<String, Integer> cpvCategoryEncoder = new HashMap<>();
    private Map<String, Integer> sourceEncoder = new HashMap<>();
    private double valueMin, valueMax, valueStd, valueMean;
    private boolean isPreprocessed = false;

    public void preprocessData(DataModel dataModel) {
        List<ProcurementItem> items = dataModel.getProcurementItems();

        buildCpvCategoryEncoder(items);
        buildSourceEncoder(items);

        calculateValueStatistics(items);

        isPreprocessed = true;
        logger.info("Data preprocessing completed");
    }

    public double[] extractFeaturesForPrediction(String cpvCode, String objectDescription,
                                                 String source, int estimatedDuration, DataModel dataModel) {
        if (!isPreprocessed) {
            throw new IllegalStateException("Data must be preprocessed first");
        }

        String category = cpvCode.length() >= 2 ? cpvCode.substring(0, 2) : "00";

        return new double[] {
                cpvCategoryEncoder.getOrDefault(category, 0),
                sourceEncoder.getOrDefault(source, 0),
                objectDescription.length(),
                estimatedDuration,
                objectDescription.toLowerCase().split("\\s+").length
        };
    }

    public double[] extractFeaturesForClassification(ProcurementItem item, DataModel dataModel) {
        String category = item.getCpvCodes().isEmpty() ? "00" :
                item.getCpvCodes().get(0).substring(0, 2);

        return new double[] {
                normalizeValue(item.getValueWithoutTVA()),
                cpvCategoryEncoder.getOrDefault(category, 0),
                sourceEncoder.getOrDefault(item.getSource(), 0),
                item.getObjectName() != null ? item.getObjectName().length() : 0,
                calculateDuration(item.getInitiationDate(), item.getCompletionDate())
        };
    }

    public double[][] extractFeaturesForClustering(List<ProcurementItem> items, DataModel dataModel) {
        return items.stream()
                .map(item -> extractFeaturesForClassification(item, dataModel))
                .toArray(double[][]::new);
    }
    public double[][] extractFeaturesForClassificationBatch(List<ProcurementItem> items, DataModel dataModel) {
        return items.stream()
                .map(item -> extractFeaturesForClassification(item, dataModel))
                .toArray(double[][]::new);
    }

    public double[][] extractFeaturesForAnomalyDetection(List<ProcurementItem> items, DataModel dataModel) {
        return extractFeaturesForClustering(items, dataModel);
    }

    public double[][] extractFeaturesForRegression(List<ProcurementItem> items, DataModel dataModel) {
        return items.stream()
                .map(item -> {
                    String category = item.getCpvCodes().isEmpty() ? "00" :
                            item.getCpvCodes().get(0).substring(0, 2);

                    return new double[] {
                            cpvCategoryEncoder.getOrDefault(category, 0),
                            sourceEncoder.getOrDefault(item.getSource(), 0),
                            item.getObjectName() != null ? item.getObjectName().length() : 0,
                            calculateDuration(item.getInitiationDate(), item.getCompletionDate())
                    };
                })
                .toArray(double[][]::new);
    }

    private void buildCpvCategoryEncoder(List<ProcurementItem> items) {
        Set<String> categories = items.stream()
                .flatMap(item -> item.getCpvCodes().stream())
                .map(code -> code.length() >= 2 ? code.substring(0, 2) : "00")
                .collect(Collectors.toSet());

        int index = 0;
        for (String category : categories) {
            cpvCategoryEncoder.put(category, index++);
        }

        logger.debug("Built CPV category encoder with {} categories", categories.size());
    }

    private void buildSourceEncoder(List<ProcurementItem> items) {
        Set<String> sources = items.stream()
                .map(ProcurementItem::getSource)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        int index = 0;
        for (String source : sources) {
            sourceEncoder.put(source, index++);
        }

        logger.debug("Built source encoder with {} sources", sources.size());
    }

    private void calculateValueStatistics(List<ProcurementItem> items) {
        double[] values = items.stream()
                .mapToDouble(ProcurementItem::getValueWithoutTVA)
                .filter(v -> v > 0)
                .toArray();

        if (values.length == 0) {
            valueMin = valueMax = valueMean = valueStd = 0;
            return;
        }

        valueMean = Arrays.stream(values).average().orElse(0);
        valueMin = Arrays.stream(values).min().orElse(0);
        valueMax = Arrays.stream(values).max().orElse(0);

        double variance = Arrays.stream(values)
                .map(v -> Math.pow(v - valueMean, 2))
                .average().orElse(0);
        valueStd = Math.sqrt(variance);

        logger.debug("Value statistics: mean={}, std={}, min={}, max={}",
                valueMean, valueStd, valueMin, valueMax);
    }

    private double normalizeValue(double value) {
        if (valueStd == 0) return 0;
        return (value - valueMean) / valueStd;
    }

    private int calculateDuration(String initiationDate, String completionDate) {
        if (initiationDate == null || completionDate == null) {
            return 30; // Default 30 days
        }

        int initMonth = extractMonth(initiationDate);
        int compMonth = extractMonth(completionDate);

        if (initMonth >= 0 && compMonth >= 0) {
            return Math.max(1, Math.abs(compMonth - initMonth) * 30);
        }

        return 30;
    }

    private int extractMonth(String dateStr) {
        if (dateStr == null) return -1;

        String lowerDate = dateStr.toLowerCase();
        String[] months = {"ian", "feb", "mar", "apr", "mai", "iun",
                "iul", "aug", "sep", "oct", "noi", "dec"};

        for (int i = 0; i < months.length; i++) {
            if (lowerDate.contains(months[i])) {
                return i + 1;
            }
        }

        return -1;
    }
}

class RegressionModel {
    private static final Logger logger = LoggerFactory.getLogger(RegressionModel.class);

    private double[] weights;
    private double bias;
    private boolean isTrained = false;

    public void train(double[][] features, double[] targets) {
        if (features.length == 0 || features.length != targets.length) {
            throw new IllegalArgumentException("Invalid training data");
        }

        int numFeatures = features[0].length;
        weights = new double[numFeatures];
        bias = 0.0;

        double learningRate = 0.01;
        int epochs = 1000;

        for (int epoch = 0; epoch < epochs; epoch++) {
            double totalError = 0;

            for (int i = 0; i < features.length; i++) {
                double prediction = predict(features[i]);
                double error = targets[i] - prediction;
                totalError += error * error;

                for (int j = 0; j < numFeatures; j++) {
                    weights[j] += learningRate * error * features[i][j];
                }
                bias += learningRate * error;
            }

            if (epoch % 100 == 0) {
                logger.debug("Epoch {}: MSE = {}", epoch, totalError / features.length);
            }
        }

        isTrained = true;
        logger.info("Regression model trained successfully");
    }

    public double predict(double[] features) {
        if (!isTrained) {
            return 50000;
        }

        double prediction = bias;
        for (int i = 0; i < Math.min(features.length, weights.length); i++) {
            prediction += weights[i] * features[i];
        }

        return Math.max(0, prediction);
    }

    public double getConfidence(double[] features) {
        return 0.7 + (Math.random() * 0.2);
    }
}

class ClassificationModel {
    private static final Logger logger = LoggerFactory.getLogger(ClassificationModel.class);

    private Map<String, Double> classThresholds = new HashMap<>();
    private boolean isTrained = false;

    public void train(double[][] features, String[] labels) {
        if (features.length == 0 || features.length != labels.length) {
            throw new IllegalArgumentException("Invalid training data");
        }

        Map<String, List<Double>> classFeatures = new HashMap<>();

        for (int i = 0; i < features.length; i++) {
            String label = labels[i];
            double normalizedValue = features[i][0];

            classFeatures.computeIfAbsent(label, k -> new ArrayList<>()).add(normalizedValue);
        }

        classFeatures.forEach((className, values) -> {
            double avgValue = values.stream().mapToDouble(Double::doubleValue).average().orElse(0);
            classThresholds.put(className, avgValue);
        });

        isTrained = true;
        logger.info("Classification model trained with {} classes", classThresholds.size());
    }

    public String classifyRisk(double[] features) {
        if (!isTrained) {
            double normalizedValue = features[0];
            if (normalizedValue > 2.0) return "HIGH";
            if (normalizedValue > 0.5) return "MEDIUM";
            return "LOW";
        }

        double normalizedValue = features[0];

        if (normalizedValue > 2.0) {
            return "HIGH";
        } else if (normalizedValue > 0.0) {
            return "MEDIUM";
        } else {
            return "LOW";
        }
    }
}

class ClusteringModel {
    private static final Logger logger = LoggerFactory.getLogger(ClusteringModel.class);

    public Map<Integer, List<ProcurementItem>> performKMeansClustering(
            List<ProcurementItem> items, double[][] features, int k) {

        if (features.length == 0 || k <= 0) {
            return Collections.emptyMap();
        }

        int numFeatures = features[0].length;
        int numItems = features.length;

        double[][] centroids = new double[k][numFeatures];
        Random random = new Random();

        for (int i = 0; i < k; i++) {
            for (int j = 0; j < numFeatures; j++) {
                centroids[i][j] = random.nextGaussian();
            }
        }

        int[] assignments = new int[numItems];
        boolean converged = false;
        int maxIterations = 100;

        for (int iteration = 0; iteration < maxIterations && !converged; iteration++) {
            int[] newAssignments = new int[numItems];

            for (int i = 0; i < numItems; i++) {
                double minDistance = Double.MAX_VALUE;
                int closestCentroid = 0;

                for (int c = 0; c < k; c++) {
                    double distance = euclideanDistance(features[i], centroids[c]);
                    if (distance < minDistance) {
                        minDistance = distance;
                        closestCentroid = c;
                    }
                }

                newAssignments[i] = closestCentroid;
            }

            double[][] newCentroids = new double[k][numFeatures];
            int[] counts = new int[k];

            for (int i = 0; i < numItems; i++) {
                int cluster = newAssignments[i];
                counts[cluster]++;

                for (int j = 0; j < numFeatures; j++) {
                    newCentroids[cluster][j] += features[i][j];
                }
            }

            for (int c = 0; c < k; c++) {
                if (counts[c] > 0) {
                    for (int j = 0; j < numFeatures; j++) {
                        newCentroids[c][j] /= counts[c];
                    }
                }
            }

            converged = Arrays.equals(assignments, newAssignments);
            assignments = newAssignments;
            centroids = newCentroids;
        }

        Map<Integer, List<ProcurementItem>> clusters = new HashMap<>();
        for (int i = 0; i < numItems; i++) {
            int cluster = assignments[i];
            clusters.computeIfAbsent(cluster, c -> new ArrayList<>()).add(items.get(i));
        }

        logger.info("K-means clustering completed with {} clusters", clusters.size());
        return clusters;
    }

    private double euclideanDistance(double[] point1, double[] point2) {
        double sum = 0;
        for (int i = 0; i < Math.min(point1.length, point2.length); i++) {
            double diff = point1[i] - point2[i];
            sum += diff * diff;
        }
        return Math.sqrt(sum);
    }
}

class AnomalyDetectionModel {
    private static final Logger logger = LoggerFactory.getLogger(AnomalyDetectionModel.class);

    private double[][] trainingData;
    private double[] featureMeans;
    private double[] featureStds;
    private boolean isTrained = false;

    public void train(double[][] features) {
        if (features.length == 0) {
            throw new IllegalArgumentException("Empty training data");
        }

        this.trainingData = Arrays.copyOf(features, features.length);
        int numFeatures = features[0].length;

        featureMeans = new double[numFeatures];
        featureStds = new double[numFeatures];

        for (int j = 0; j < numFeatures; j++) {
            double sum = 0;
            for (int i = 0; i < features.length; i++) {
                sum += features[i][j];
            }
            featureMeans[j] = sum / features.length;
        }

        for (int j = 0; j < numFeatures; j++) {
            double sumSquaredDiffs = 0;
            for (int i = 0; i < features.length; i++) {
                double diff = features[i][j] - featureMeans[j];
                sumSquaredDiffs += diff * diff;
            }
            featureStds[j] = Math.sqrt(sumSquaredDiffs / features.length);
        }

        isTrained = true;
        logger.info("Anomaly detection model trained with {} samples", features.length);
    }

    public List<ProcurementItem> detectAnomalies(List<ProcurementItem> items,
                                                 double[][] features, double threshold) {
        if (!isTrained) {
            return detectStatisticalOutliers(items, features, threshold);
        }

        List<ProcurementItem> anomalies = new ArrayList<>();

        for (int i = 0; i < features.length; i++) {
            double anomalyScore = calculateAnomalyScore(features[i]);

            if (anomalyScore > threshold) {
                anomalies.add(items.get(i));
            }
        }

        logger.info("Detected {} anomalies with threshold {}", anomalies.size(), threshold);
        return anomalies;
    }

    private double calculateAnomalyScore(double[] features) {
        double score = 0;

        for (int j = 0; j < Math.min(features.length, featureMeans.length); j++) {
            if (featureStds[j] > 0) {
                double normalizedDiff = Math.abs(features[j] - featureMeans[j]) / featureStds[j];
                score += normalizedDiff;
            }
        }

        return score / features.length;
    }


    private List<ProcurementItem> detectStatisticalOutliers(List<ProcurementItem> items,
                                                            double[][] features, double threshold) {
        List<ProcurementItem> outliers = new ArrayList<>();

        if (features.length == 0) return outliers;

        double[] values = new double[features.length];
        for (int i = 0; i < features.length; i++) {
            values[i] = features[i][0];
        }

        double mean = Arrays.stream(values).average().orElse(0);
        double std = Math.sqrt(Arrays.stream(values)
                .map(v -> Math.pow(v - mean, 2))
                .average().orElse(0));

        for (int i = 0; i < values.length; i++) {
            double zScore = std > 0 ? Math.abs(values[i] - mean) / std : 0;

            if (zScore > 2.5) {
                outliers.add(items.get(i));
            }
        }

        return outliers;
    }
}