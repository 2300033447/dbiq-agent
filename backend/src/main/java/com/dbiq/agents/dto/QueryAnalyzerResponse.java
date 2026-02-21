package com.dbiq.agents.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.util.List;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class QueryAnalyzerResponse {
    private String originalSql;
    private String correctedSql;
    private String optimizedSql;
    
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Explanations {
        private List<String> corrections;
        private List<String> optimizations;
        private List<String> performanceReasoning;
    }
    private Explanations explanations;
    
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Change {
        private String category; // SYNTAX|SEMANTIC|JOIN|FILTER|GROUPBY|WINDOW|STYLE|SAFETY
        private String before;
        private String after;
        private String reason;
    }
    private List<Change> changes;
    
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RiskFlag {
        private String type; // DESTRUCTIVE|WRITE|FULL_SCAN|CROSS_JOIN|CARTESIAN|MISSING_FILTER|HUGE_SORT|SPILL_RISK|LOCKING_RISK
        private String severity; // LOW|MEDIUM|HIGH
        private String message;
    }
    private List<RiskFlag> riskFlags;
    
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Predictions {
        private String estimatedRuntime; // FAST|MEDIUM|SLOW|VERY_SLOW
        private double spillRiskPercent;
        private double scanRiskPercent;
        private double queueRiskPercent;
        private double confidence;
    }
    private Predictions predictions;
}
