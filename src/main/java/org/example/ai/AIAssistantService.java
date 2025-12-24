package org.example.ai;

import org.example.model.CpvCode;
import org.example.model.DataModel;
import org.example.model.ProcurementItem;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.*;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

public class AIAssistantService {
    private static final Logger logger = LoggerFactory.getLogger(AIAssistantService.class);

    private DataModel dataModel;
    private Map<String, CpvCode> cpvCodeMap;
    private QueryProcessor queryProcessor;
    private AnomalyDetector anomalyDetector;
    private RecommendationEngine recommendationEngine;

    private static final Pattern TOP_PATTERN = Pattern.compile("(?i)\\btop\\s+(\\d+)\\b");
    private static final Pattern CATEGORY_PATTERN = Pattern.compile("(?i)\\bcategor(y|ies)\\b");
    private static final Pattern SECTOR_PATTERN = Pattern.compile("(?i)\\bsector(s)?\\b");
    private static final Pattern TREND_PATTERN = Pattern.compile("(?i)\\btrend(s)?\\b");
    private static final Pattern ANOMALY_PATTERN = Pattern.compile("(?i)\\b(anomal(y|ies)|unusual|strange|unexpected)\\b");
    private static final Pattern SUMMARY_PATTERN = Pattern.compile("(?i)\\b(summar(y|ize)|overview)\\b");
    private static final Pattern VALUE_PATTERN = Pattern.compile("(?i)\\b(value|cost|amount|spend(ing)?)\\b");
    private static final Pattern CPV_CODE_PATTERN = Pattern.compile("(?i)\\b(\\d{8}(-\\d)?|cpv\\s*\\d+)\\b");

    public AIAssistantService() {
        this.queryProcessor = new QueryProcessor();
        this.anomalyDetector = new AnomalyDetector();
        this.recommendationEngine = new RecommendationEngine();
        logger.info("AI Assistant Service initialized");
    }

    public void setDataModel(DataModel dataModel) {
        this.dataModel = dataModel;
        if (dataModel != null) {
            this.cpvCodeMap = dataModel.getCpvCodeMap();
        }

        this.anomalyDetector.setDataModel(dataModel);
        this.recommendationEngine.setDataModel(dataModel);

        logger.info("AI Assistant data model updated");
    }

    public String processQuery(String query) {
        if (query == null || query.trim().isEmpty()) {
            return "Please enter a question about your procurement data.";
        }

        if (dataModel == null || dataModel.getProcurementItems().isEmpty()) {
            return "No procurement data is loaded. Please load PAAP data first.";
        }

        logger.info("Processing AI query: {}", query);
        query = query.trim();

        try {
            if (isTopQuery(query)) {
                return handleTopQuery(query);
            } else if (isSummaryQuery(query)) {
                return generateSummary();
            } else if (isAnomalyQuery(query)) {
                return detectAnomalies();
            } else if (isCpvSpecificQuery(query)) {
                return handleCpvSpecificQuery(query);
            } else if (isGeneralCategoryQuery(query)) {
                return handleCategoryQuery(query);
            } else {
                return "I'm not sure how to answer that question. " +
                        "Here's a recommendation instead:\n\n" +
                        generateRecommendation();
            }
        } catch (Exception e) {
            logger.error("Error processing AI query: {}", e.getMessage(), e);
            return "I encountered an error processing your question: " + e.getMessage();
        }
    }

    public String generateSummary() {
        if (dataModel == null || dataModel.getProcurementItems().isEmpty()) {
            return "No procurement data is loaded.";
        }

        try {
            StringBuilder summary = new StringBuilder();

            int totalItems = dataModel.getProcurementItems().size();
            double totalValue = dataModel.getTotalValueWithoutTVA();

            Map<String, Double> valueByCategory = dataModel.getValueByCpvCategory();
            List<Map.Entry<String, Double>> topCategories = valueByCategory.entrySet().stream()
                    .sorted(Map.Entry.<String, Double>comparingByValue().reversed())
                    .limit(3)
                    .collect(Collectors.toList());

            Map<String, List<ProcurementItem>> itemsByRange = dataModel.getProcurementItemsByValueRange();
            Map<String, Double> valueByRange = new HashMap<>();
            for (Map.Entry<String, List<ProcurementItem>> entry : itemsByRange.entrySet()) {
                double rangeValue = entry.getValue().stream()
                        .mapToDouble(ProcurementItem::getValueWithoutTVA)
                        .sum();
                valueByRange.put(entry.getKey(), rangeValue);
            }

            summary.append("Procurement Data Summary:\n\n");
            summary.append(String.format("The data contains %d procurement items with a total value of %.2f RON.\n\n",
                    totalItems, totalValue));

            if (!topCategories.isEmpty()) {
                summary.append("Top spending categories:\n");
                for (int i = 0; i < topCategories.size(); i++) {
                    Map.Entry<String, Double> category = topCategories.get(i);
                    String categoryName = getCategoryName(category.getKey());
                    double percentage = (category.getValue() / totalValue) * 100;
                    summary.append(String.format("%d. %s (%s): %.2f RON (%.1f%%)\n",
                            i + 1, categoryName, category.getKey(), category.getValue(), percentage));
                }

                double topThreePercentage = topCategories.stream()
                        .mapToDouble(e -> e.getValue())
                        .sum() / totalValue * 100;

                summary.append(String.format("\nThe top %d categories represent %.1f%% of total spending.\n",
                        topCategories.size(), topThreePercentage));

                if (topThreePercentage > 70) {
                    summary.append("This indicates a high concentration of spending in few categories.\n");
                } else if (topThreePercentage < 30) {
                    summary.append("This indicates spending is well distributed across many categories.\n");
                }
            }

            if (!valueByRange.isEmpty()) {
                summary.append("\nValue distribution:\n");
                String highestRange = valueByRange.entrySet().stream()
                        .max(Map.Entry.comparingByValue())
                        .map(Map.Entry::getKey)
                        .orElse("");

                int highValueCount = itemsByRange.getOrDefault("100,000+", Collections.emptyList()).size();
                int lowValueCount = itemsByRange.getOrDefault("0-10,000", Collections.emptyList()).size();

                if (highValueCount > 0) {
                    summary.append(String.format("- %d high-value items (>100,000 RON)\n", highValueCount));
                }

                if (lowValueCount > 0) {
                    double lowValuePercentage = (double) lowValueCount / totalItems * 100;
                    summary.append(String.format("- %.1f%% of items are low-value (<10,000 RON)\n", lowValuePercentage));
                }

                summary.append(String.format("- Most items fall in the %s RON range\n", highestRange));
            }

            summary.append("\n" + generateRecommendation());

            return summary.toString();
        } catch (Exception e) {
            logger.error("Error generating summary: {}", e.getMessage(), e);
            return "Error generating summary: " + e.getMessage();
        }
    }

    public String generateRecommendation() {
        if (dataModel == null) {
            return "No data available for recommendations.";
        }

        return recommendationEngine.generateRecommendation();
    }

    public String detectAnomalies() {
        if (dataModel == null) {
            return "No data available for anomaly detection.";
        }

        return anomalyDetector.detectAnomalies();
    }

    private String handleTopQuery(String query) {
        int topCount = 5;
        java.util.regex.Matcher matcher = TOP_PATTERN.matcher(query);
        if (matcher.find()) {
            try {
                topCount = Integer.parseInt(matcher.group(1));
            } catch (NumberFormatException e) {
            }
        }

        if (CATEGORY_PATTERN.matcher(query).find() || SECTOR_PATTERN.matcher(query).find()) {
            return getTopCategories(topCount);
        } else {
            return getTopItems(topCount);
        }
    }

    private String handleCpvSpecificQuery(String query) {
        java.util.regex.Matcher matcher = CPV_CODE_PATTERN.matcher(query);
        if (matcher.find()) {
            String cpvCode = matcher.group(1);
            cpvCode = cpvCode.replaceAll("(?i)cpv\\s*", "");

            String finalCpvCode = cpvCode;
            Optional<String> matchedCode = cpvCodeMap.keySet().stream()
                    .filter(code -> code.startsWith(finalCpvCode) || code.equals(finalCpvCode))
                    .findFirst();

            if (matchedCode.isPresent()) {
                return analyzeCpvCode(matchedCode.get());
            } else {
                return "I couldn't find information about CPV code " + cpvCode + ".";
            }
        }

        return "Please specify a valid CPV code.";
    }

    private String handleCategoryQuery(String query) {
        if (TREND_PATTERN.matcher(query).find()) {
            return getCategoryTrends();
        } else if (VALUE_PATTERN.matcher(query).find()) {
            return getTopCategories(5);
        } else {
            return getCategoryOverview();
        }
    }

    private String getTopItems(int count) {
        List<ProcurementItem> topItems = dataModel.getTopProcurementItemsByValue(count);

        if (topItems.isEmpty()) {
            return "No items found with valid values.";
        }

        StringBuilder result = new StringBuilder();
        result.append(String.format("Top %d Procurement Items by Value:\n\n", count));

        for (int i = 0; i < topItems.size(); i++) {
            ProcurementItem item = topItems.get(i);
            result.append(String.format("%d. %s\n", i + 1, item.getObjectName()));
            result.append(String.format("   Value: %,.2f RON\n", item.getValueWithoutTVA()));

            if (item.getCpvField() != null && !item.getCpvField().isEmpty()) {
                result.append(String.format("   CPV: %s\n", item.getCpvField()));
            }

            result.append("\n");
        }
        double totalTopValue = topItems.stream()
                .mapToDouble(ProcurementItem::getValueWithoutTVA)
                .sum();
        double totalValue = dataModel.getTotalValueWithoutTVA();
        double percentage = (totalTopValue / totalValue) * 100;

        result.append(String.format("These top %d items represent %.1f%% of total procurement value.\n",
                count, percentage));

        return result.toString();
    }

    private String getTopCategories(int count) {
        Map<String, Double> valueByCategory = dataModel.getValueByCpvCategory();

        if (valueByCategory.isEmpty()) {
            return "No categories found with valid values.";
        }

        StringBuilder result = new StringBuilder();
        result.append(String.format("Top %d CPV Categories by Value:\n\n", count));

        List<Map.Entry<String, Double>> topCategories = valueByCategory.entrySet().stream()
                .sorted(Map.Entry.<String, Double>comparingByValue().reversed())
                .limit(count)
                .collect(Collectors.toList());

        double totalValue = dataModel.getTotalValueWithoutTVA();

        for (int i = 0; i < topCategories.size(); i++) {
            Map.Entry<String, Double> entry = topCategories.get(i);
            String category = entry.getKey();
            double value = entry.getValue();
            double percentage = (value / totalValue) * 100;

            String categoryName = getCategoryName(category);

            result.append(String.format("%d. %s (%s)\n", i + 1, categoryName, category));
            result.append(String.format("   Value: %,.2f RON (%.1f%% of total)\n", value, percentage));

            int itemCount = dataModel.getProcurementItemsByCategory()
                    .getOrDefault(category, Collections.emptyList())
                    .size();

            result.append(String.format("   Items: %d\n", itemCount));
            result.append("\n");
        }

        double topValue = topCategories.stream()
                .mapToDouble(Map.Entry::getValue)
                .sum();
        double topPercentage = (topValue / totalValue) * 100;

        result.append(String.format("The top %d categories represent %.1f%% of total procurement value.\n",
                topCategories.size(), topPercentage));

        return result.toString();
    }

    private String getCategoryOverview() {
        Map<String, List<ProcurementItem>> itemsByCategory = dataModel.getProcurementItemsByCategory();

        if (itemsByCategory.isEmpty()) {
            return "No categories found with valid values.";
        }

        StringBuilder result = new StringBuilder();
        result.append("CPV Category Overview:\n\n");

        result.append(String.format("Total Categories: %d\n\n", itemsByCategory.size()));

        List<Map.Entry<String, List<ProcurementItem>>> categoriesByItemCount = itemsByCategory.entrySet().stream()
                .sorted((e1, e2) -> Integer.compare(e2.getValue().size(), e1.getValue().size()))
                .limit(3)
                .collect(Collectors.toList());

        result.append("Categories with most items:\n");
        for (int i = 0; i < categoriesByItemCount.size(); i++) {
            Map.Entry<String, List<ProcurementItem>> entry = categoriesByItemCount.get(i);
            String category = entry.getKey();
            int itemCount = entry.getValue().size();

            String categoryName = getCategoryName(category);

            result.append(String.format("%d. %s (%s): %d items\n",
                    i + 1, categoryName, category, itemCount));
        }

        result.append("\n" + getTopCategories(3));

        return result.toString();
    }

    private String getCategoryTrends() {

        StringBuilder result = new StringBuilder();
        result.append("Category Trends Analysis:\n\n");

        result.append("Note: Comprehensive trend analysis requires historical data. ");
        result.append("The following insights are based on the current data snapshot.\n\n");

        Map<String, List<ProcurementItem>> itemsByCategory = dataModel.getProcurementItemsByCategory();
        Map<String, Double> avgValueByCategory = new HashMap<>();

        for (Map.Entry<String, List<ProcurementItem>> entry : itemsByCategory.entrySet()) {
            String category = entry.getKey();
            List<ProcurementItem> items = entry.getValue();

            if (!items.isEmpty()) {
                double totalValue = items.stream()
                        .mapToDouble(ProcurementItem::getValueWithoutTVA)
                        .sum();
                double avgValue = totalValue / items.size();

                avgValueByCategory.put(category, avgValue);
            }
        }

        List<Map.Entry<String, Double>> topAvgCategories = avgValueByCategory.entrySet().stream()
                .sorted(Map.Entry.<String, Double>comparingByValue().reversed())
                .limit(3)
                .collect(Collectors.toList());

        result.append("Categories with highest average item value:\n");
        for (int i = 0; i < topAvgCategories.size(); i++) {
            Map.Entry<String, Double> entry = topAvgCategories.get(i);
            String category = entry.getKey();
            double avgValue = entry.getValue();

            String categoryName = getCategoryName(category);

            result.append(String.format("%d. %s (%s): %,.2f RON average per item\n",
                    i + 1, categoryName, category, avgValue));
        }

        result.append("\n" + detectAnomalies());

        return result.toString();
    }

    private String analyzeCpvCode(String cpvCode) {
        CpvCode code = cpvCodeMap.get(cpvCode);
        List<ProcurementItem> items = findItemsByCpvCode(cpvCode);

        if (items.isEmpty()) {
            return "No procurement items found with CPV code " + cpvCode + ".";
        }

        StringBuilder result = new StringBuilder();
        String codeName = code != null ? code.getRomanianName() : "Unknown";

        result.append(String.format("Analysis of CPV Code %s - %s:\n\n", cpvCode, codeName));

        int itemCount = items.size();
        double totalValue = items.stream()
                .mapToDouble(ProcurementItem::getValueWithoutTVA)
                .sum();
        double avgValue = totalValue / itemCount;

        result.append(String.format("Total Items: %d\n", itemCount));
        result.append(String.format("Total Value: %,.2f RON\n", totalValue));
        result.append(String.format("Average Value: %,.2f RON per item\n\n", avgValue));

        double totalProcurementValue = dataModel.getTotalValueWithoutTVA();
        double percentage = (totalValue / totalProcurementValue) * 100;

        result.append(String.format("This CPV code represents %.1f%% of total procurement value.\n\n", percentage));

        result.append("Top items in this category:\n");
        items.stream()
                .sorted(Comparator.comparingDouble(ProcurementItem::getValueWithoutTVA).reversed())
                .limit(3)
                .forEach(item -> {
                    result.append(String.format("- %s: %,.2f RON\n",
                            item.getObjectName(), item.getValueWithoutTVA()));
                });

        return result.toString();
    }

    private List<ProcurementItem> findItemsByCpvCode(String cpvCode) {
        List<ProcurementItem> result = new ArrayList<>();

        for (ProcurementItem item : dataModel.getProcurementItems()) {
            for (String itemCpvCode : item.getCpvCodes()) {
                if (itemCpvCode.equals(cpvCode) || itemCpvCode.startsWith(cpvCode)) {
                    result.add(item);
                    break;
                }
            }
        }

        return result;
    }

    private String getCategoryName(String category) {
        if (category == null || category.isEmpty()) {
            return "Unknown";
        }

        if (category.equals("00")) {
            return "Uncategorized";
        }

        for (CpvCode cpvCode : cpvCodeMap.values()) {
            String code = cpvCode.getCode();
            if (code != null && code.startsWith(category)) {
                String romanianName = cpvCode.getRomanianName();
                if (romanianName != null && !romanianName.isEmpty()) {
                    String[] words = romanianName.split("\\s+");

                    if (words.length > 0) {
                        if (words.length > 1 && words[0].length() + words[1].length() < 20) {
                            return words[0] + " " + words[1];
                        } else {
                            return words[0];
                        }
                    }
                    return romanianName;
                }
            }
        }

        return "Category " + category;
    }

    private boolean isTopQuery(String query) {
        return TOP_PATTERN.matcher(query).find();
    }
    private boolean isSummaryQuery(String query) {
        return SUMMARY_PATTERN.matcher(query).find();
    }
    private boolean isAnomalyQuery(String query) {
        return ANOMALY_PATTERN.matcher(query).find();
    }
    private boolean isCpvSpecificQuery(String query) {
        return CPV_CODE_PATTERN.matcher(query).find();
    }
    private boolean isGeneralCategoryQuery(String query) {
        return CATEGORY_PATTERN.matcher(query).find() || SECTOR_PATTERN.matcher(query).find();
    }
    private class QueryProcessor {
        private Map<String, List<String>> queryPatterns;

        public QueryProcessor() {
            initializePatterns();
        }

        private void initializePatterns() {
            queryPatterns = new HashMap<>();

            queryPatterns.put("top", Arrays.asList(
                    "top", "highest", "largest", "biggest", "most", "maximum", "greatest", "major"
            ));

            queryPatterns.put("category", Arrays.asList(
                    "category", "categories", "sector", "sectors", "group", "groups", "type", "types"
            ));

            queryPatterns.put("value", Arrays.asList(
                    "value", "cost", "amount", "price", "spending", "spend", "expensive", "money", "budget"
            ));

            queryPatterns.put("item", Arrays.asList(
                    "item", "items", "contract", "contracts", "purchase", "purchases", "procurement", "procurements"
            ));

            queryPatterns.put("summary", Arrays.asList(
                    "summary", "summarize", "overview", "summarise", "brief", "describe", "tell me about", "tell about"
            ));

            queryPatterns.put("anomaly", Arrays.asList(
                    "anomaly", "anomalies", "unusual", "strange", "weird", "odd", "outlier", "outliers",
                    "unexpected", "abnormal", "suspicious", "different", "out of ordinary"
            ));

            queryPatterns.put("trend", Arrays.asList(
                    "trend", "trends", "change", "changes", "increasing", "decreasing", "growing", "falling",
                    "evolution", "development", "movement", "progress", "shift", "variation"
            ));
        }

        public boolean matchesPattern(String query, String patternType) {
            List<String> patterns = queryPatterns.get(patternType);
            if (patterns == null) {
                return false;
            }

            String lowerQuery = query.toLowerCase();
            return patterns.stream().anyMatch(lowerQuery::contains);
        }

        public Map<String, Boolean> analyzeQuery(String query) {
            Map<String, Boolean> matches = new HashMap<>();

            for (String patternType : queryPatterns.keySet()) {
                matches.put(patternType, matchesPattern(query, patternType));
            }

            return matches;
        }
    }

    private class AnomalyDetector {
        private DataModel dataModel;

        public void setDataModel(DataModel dataModel) {
            this.dataModel = dataModel;
        }

        public String detectAnomalies() {
            if (dataModel == null || dataModel.getProcurementItems().isEmpty()) {
                return "No data available for anomaly detection.";
            }

            StringBuilder result = new StringBuilder();
            result.append("Anomaly Detection Analysis:\n\n");

            List<ProcurementItem> items = dataModel.getProcurementItems();
            double mean = items.stream()
                    .filter(i -> i.getValueWithoutTVA() > 0)
                    .mapToDouble(ProcurementItem::getValueWithoutTVA)
                    .average()
                    .orElse(0);

            double stdDev = calculateStandardDeviation(items, mean);
            double threshold = mean + (stdDev * 2);

            List<ProcurementItem> unusualItems = items.stream()
                    .filter(i -> i.getValueWithoutTVA() > threshold)
                    .sorted(Comparator.comparingDouble(ProcurementItem::getValueWithoutTVA).reversed())
                    .limit(3)
                    .collect(Collectors.toList());

            if (!unusualItems.isEmpty()) {
                result.append("Unusually high-value items detected:\n");
                for (ProcurementItem item : unusualItems) {
                    result.append(String.format("- %s: %,.2f RON (%.1fx average)\n",
                            item.getObjectName(),
                            item.getValueWithoutTVA(),
                            item.getValueWithoutTVA() / mean));
                }
                result.append("\n");
            }

            Map<String, Double> valueByCategory = dataModel.getValueByCpvCategory();
            double totalValue = dataModel.getTotalValueWithoutTVA();

            List<Map.Entry<String, Double>> highConcentrationCategories = valueByCategory.entrySet().stream()
                    .filter(e -> (e.getValue() / totalValue) > 0.3)
                    .sorted(Map.Entry.<String, Double>comparingByValue().reversed())
                    .collect(Collectors.toList());

            if (!highConcentrationCategories.isEmpty()) {
                result.append("Categories with unusually high concentration:\n");
                for (Map.Entry<String, Double> entry : highConcentrationCategories) {
                    String category = entry.getKey();
                    double value = entry.getValue();
                    double percentage = (value / totalValue) * 100;

                    String categoryName = getCategoryName(category);

                    result.append(String.format("- %s (%s): %.1f%% of total value\n",
                            categoryName, category, percentage));
                }
                result.append("\n");
            }
            if (unusualItems.isEmpty() && highConcentrationCategories.isEmpty()) {
                result.append("No significant anomalies detected in the current dataset.\n\n");
                result.append("For more advanced anomaly detection, consider:\n");
                result.append("- Adding historical data to detect unusual trends over time\n");
                result.append("- Setting category-specific baseline values for comparison\n");
                result.append("- Implementing seasonal adjustment for cyclical procurement patterns\n");
            }

            return result.toString();
        }

        private double calculateStandardDeviation(List<ProcurementItem> items, double mean) {
            return Math.sqrt(items.stream()
                    .filter(i -> i.getValueWithoutTVA() > 0)
                    .mapToDouble(i -> Math.pow(i.getValueWithoutTVA() - mean, 2))
                    .average()
                    .orElse(0));
        }
    }
    private class RecommendationEngine {
        private DataModel dataModel;
        private Random random = new Random();

        public void setDataModel(DataModel dataModel) {
            this.dataModel = dataModel;
        }

        public String generateRecommendation() {
            if (dataModel == null || dataModel.getProcurementItems().isEmpty()) {
                return "No data available for recommendations.";
            }

            List<String> recommendations = new ArrayList<>();

            Map<String, Double> valueByCategory = dataModel.getValueByCpvCategory();
            double totalValue = dataModel.getTotalValueWithoutTVA();

            if (!valueByCategory.isEmpty()) {
                Map.Entry<String, Double> topCategory = valueByCategory.entrySet().stream()
                        .max(Map.Entry.comparingByValue())
                        .orElse(null);

                if (topCategory != null) {
                    double percentage = (topCategory.getValue() / totalValue) * 100;
                    if (percentage > 25) {
                        String categoryName = getCategoryName(topCategory.getKey());
                        recommendations.add(String.format(
                                "Recommendation: Consider diversifying suppliers in the %s category (CPV %s), which represents %.1f%% of your total procurement value.",
                                categoryName, topCategory.getKey(), percentage));
                    }
                }
            }

            Map<String, List<ProcurementItem>> itemsByRange = dataModel.getProcurementItemsByValueRange();
            List<ProcurementItem> smallItems = itemsByRange.getOrDefault("0-10,000", Collections.emptyList());

            if (!smallItems.isEmpty()) {
                int totalItems = dataModel.getProcurementItems().size();
                double smallItemsPercentage = (double) smallItems.size() / totalItems * 100;
                if (smallItemsPercentage > 50) {
                    recommendations.add(String.format(
                            "Recommendation: Consider implementing framework agreements for small purchases. %.1f%% of your items are under 10,000 RON, which could be consolidated to reduce administrative overhead.",
                            smallItemsPercentage));
                }
            }

            List<ProcurementItem> largeItems = itemsByRange.getOrDefault("100,000+", Collections.emptyList());

            if (!largeItems.isEmpty()) {
                recommendations.add(String.format(
                        "Recommendation: Implement enhanced monitoring for your %d high-value procurements (above 100,000 RON) to ensure best value and reduce risks.",
                        largeItems.size()));
            }

            int itemsWithoutCpv = 0;
            for (ProcurementItem item : dataModel.getProcurementItems()) {
                if (item.getCpvCodes().isEmpty()) {
                    itemsWithoutCpv++;
                }
            }

            if (itemsWithoutCpv > 0) {
                double percentageWithoutCpv = (double) itemsWithoutCpv / dataModel.getProcurementItems().size() * 100;
                if (percentageWithoutCpv > 10) {
                    recommendations.add(String.format(
                            "Recommendation: Improve CPV code classification in your procurement data. Currently, %.1f%% of items lack proper CPV codes, which limits analysis capabilities.",
                            percentageWithoutCpv));
                }
            }

            recommendations.add(
                    "Recommendation: Consider developing category-specific procurement strategies for your top spending areas to achieve better value for money and streamline the procurement process.");

            if (!recommendations.isEmpty()) {
                return recommendations.get(random.nextInt(recommendations.size()));
            } else {
                return "Recommendation: Consider implementing a more detailed procurement coding system to enable better analytics and insights from your procurement data.";
            }
        }
    }
}