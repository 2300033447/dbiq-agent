package com.dbiq.agents.service;

import com.dbiq.agents.dto.QueryAnalyzerRequest;
import com.dbiq.agents.dto.QueryAnalyzerResponse.Predictions;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Service
@Slf4j
public class PerformancePredictorService {

    public Predictions predictPerformance(String sql, QueryAnalyzerRequest request) {
        // Extract query features for heuristic-based prediction
        QueryFeatures features = extractFeatures(sql);
        
        // Calculate risk percentages
        double spillRiskPercent = calculateSpillRisk(features);
        double scanRiskPercent = calculateScanRisk(features);
        double queueRiskPercent = calculateQueueRisk(features);
        
        // Estimate runtime
        String runtime = estimateRuntime(features, spillRiskPercent, scanRiskPercent);
        
        // Overall confidence based on feature clarity
        double confidence = calculateConfidence(features);
        
        return Predictions.builder()
                .estimatedRuntime(runtime)
                .spillRiskPercent(spillRiskPercent)
                .scanRiskPercent(scanRiskPercent)
                .queueRiskPercent(queueRiskPercent)
                .confidence(confidence)
                .build();
    }

    private QueryFeatures extractFeatures(String sql) {
        String upper = sql.toUpperCase();
        
        QueryFeatures features = QueryFeatures.builder()
                .hasSelectStar(upper.contains("SELECT *"))
                .joinCount(countOccurrences(upper, "JOIN"))
                .hasCrossJoin(upper.contains("CROSS JOIN"))
                .hasSubquery(upper.contains("(SELECT"))
                .hasWindowFunction(upper.matches(".*(ROW_NUMBER|RANK|DENSE_RANK|LAG|LEAD|SUM\\s*\\(.*OVER|AVG\\s*\\(.*OVER|COUNT\\s*\\(.*OVER).*"))
                .hasGroupBy(upper.contains("GROUP BY"))
                .hasOrderBy(upper.contains("ORDER BY"))
                .hasLimit(upper.contains("LIMIT"))
                .hasDistinct(upper.contains("DISTINCT"))
                .estimatedRowsInvolved(estimateRows(sql))
                .queryLength(sql.length())
                .build();
        
        return features;
    }

    private double calculateSpillRisk(QueryFeatures features) {
        double risk = 0.0;
        
        // SELECT * increases spill risk
        if (features.hasSelectStar) risk += 15.0;
        
        // Multiple joins without filter
        if (features.joinCount > 2) risk += 20.0;
        else if (features.joinCount > 1) risk += 10.0;
        
        // Cross join = high spill risk
        if (features.hasCrossJoin) risk += 50.0;
        
        // Window functions + no limit = spill risk
        if (features.hasWindowFunction && !features.hasLimit) risk += 25.0;
        
        // Subqueries add complexity
        if (features.hasSubquery) risk += 10.0;
        
        // GROUP BY on large cardinality = spill risk
        if (features.hasGroupBy) risk += 15.0;
        
        // Sort without limit
        if (features.hasOrderBy && !features.hasLimit) risk += 20.0;
        
        // Normalize to 0-100%
        return Math.min(100.0, risk);
    }

    private double calculateScanRisk(QueryFeatures features) {
        double risk = 0.0;
        
        // SELECT * = full scan
        if (features.hasSelectStar) risk += 40.0;
        
        // No WHERE clause (inferred from having joins without filter context)
        // This is harder to detect without full parsing, so we add a baseline
        risk += 10.0;
        
        // Multiple joins = potential for full table scans
        if (features.joinCount > 2) risk += 20.0;
        
        // Subqueries may cause full scans
        if (features.hasSubquery) risk += 15.0;
        
        return Math.min(100.0, risk);
    }

    private double calculateQueueRisk(QueryFeatures features) {
        double risk = 5.0; // Baseline queue risk
        
        // Large, complex queries more likely to queue
        if (features.queryLength > 1000) risk += 10.0;
        if (features.queryLength > 5000) risk += 15.0;
        
        // Multiple joins + window functions = complex
        if (features.joinCount > 2 && features.hasWindowFunction) risk += 15.0;
        
        // Aggregate on large sets = queue risk
        if (features.hasGroupBy && features.joinCount > 1) risk += 10.0;
        
        return Math.min(100.0, risk);
    }

    private String estimateRuntime(QueryFeatures features, double spillRiskPercent, double scanRiskPercent) {
        double risk = (spillRiskPercent + scanRiskPercent) / 2.0;
        
        // Simple heuristic: if low risk, likely FAST; else MEDIUM/SLOW/VERY_SLOW
        if (features.hasLimit && risk < 20.0) return "FAST";
        if (risk < 30.0) return "MEDIUM";
        if (risk < 60.0) return "SLOW";
        return "VERY_SLOW";
    }

    private double calculateConfidence(QueryFeatures features) {
        // Confidence decreases with query complexity
        double confidence = 85.0; // Baseline
        
        if (features.hasSubquery) confidence -= 10.0;
        if (features.hasWindowFunction) confidence -= 5.0;
        if (features.joinCount > 3) confidence -= 10.0;
        if (features.hasSelectStar) confidence -= 5.0;
        
        return Math.max(40.0, confidence);
    }

    private int estimateRows(String sql) {
        // Very rough heuristic: estimate row count based on query structure
        String upper = sql.toUpperCase();
        
        // If LIMIT present, use that
        if (upper.contains("LIMIT")) {
            try {
                String[] parts = upper.split("LIMIT");
                if (parts.length > 1) {
                    String limitPart = parts[1].trim().split("[^0-9]")[0];
                    return Integer.parseInt(limitPart);
                }
            } catch (Exception e) {
                log.debug("Could not parse LIMIT clause");
            }
        }
        
        // Otherwise estimate: default to "unknown large set"
        return 1000000; // 1M rows as baseline estimate
    }

    private int countOccurrences(String str, String substr) {
        return (str.length() - str.replace(substr, "").length()) / substr.length();
    }

    // Inner class to hold query features
    @lombok.Data
    @lombok.Builder
    private static class QueryFeatures {
        private boolean hasSelectStar;
        private int joinCount;
        private boolean hasCrossJoin;
        private boolean hasSubquery;
        private boolean hasWindowFunction;
        private boolean hasGroupBy;
        private boolean hasOrderBy;
        private boolean hasLimit;
        private boolean hasDistinct;
        private int estimatedRowsInvolved;
        private int queryLength;
    }
}
