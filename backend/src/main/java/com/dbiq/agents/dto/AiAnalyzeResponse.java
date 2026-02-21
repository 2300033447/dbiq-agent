package com.dbiq.agents.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AiAnalyzeResponse {

    @JsonProperty("original_sql")
    private String originalSql;

    @JsonProperty("corrected_sql")
    private String correctedSql;

    @JsonProperty("optimized_sql")
    private String optimizedSql;

    private Explanations explanations = new Explanations();
    private List<ChangeItem> changes = new ArrayList<>();
    
    @JsonProperty("risk_flags")
    private List<RiskFlag> riskFlags = new ArrayList<>();
    
    private Predictions predictions = new Predictions();

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Explanations {
        private List<String> corrections = new ArrayList<>();
        private List<String> optimizations = new ArrayList<>();
        
        @JsonProperty("performance_reasoning")
        private List<String> performanceReasoning = new ArrayList<>();
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ChangeItem {
        private String category; // SYNTAX|SEMANTIC|JOIN|FILTER|GROUPBY|WINDOW|STYLE|SAFETY
        private String before;
        private String after;
        private String reason;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RiskFlag {
        private String type; // DESTRUCTIVE|WRITE|FULL_SCAN|CROSS_JOIN|CARTESIAN|MISSING_FILTER|HUGE_SORT|SPILL_RISK|LOCKING_RISK
        private String severity; // LOW|MEDIUM|HIGH
        private String message;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Predictions {
        @JsonProperty("estimated_runtime")
        private String estimatedRuntime; // FAST|MEDIUM|SLOW|VERY_SLOW
        
        @JsonProperty("spill_risk_percent")
        private Integer spillRiskPercent;
        
        @JsonProperty("scan_risk_percent")
        private Integer scanRiskPercent;
        
        @JsonProperty("queue_risk_percent")
        private Integer queueRiskPercent;
        
        private Integer confidence;
    }
}
