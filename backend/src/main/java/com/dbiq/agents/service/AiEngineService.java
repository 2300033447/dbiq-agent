package com.dbiq.agents.service;

import com.dbiq.agents.dto.AiAnalyzeRequest;
import com.dbiq.agents.dto.AiAnalyzeResponse;
import com.dbiq.agents.dto.AiPredictRequest;
import com.dbiq.agents.dto.AiPredictResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AiEngineService {

    private final SqlParserService sqlParserService;
    private final MlEngineService mlEngineService;

    public AiAnalyzeResponse analyzeSql(AiAnalyzeRequest request) {
        String sql = request.getSql() != null ? request.getSql().trim() : "";
        String upperSql = sql.toUpperCase();
        
        AiAnalyzeResponse response = new AiAnalyzeResponse();
        response.setOriginalSql(sql);
        
        String correctedSql = sql;
        String optimizedSql = sql;

        SqlParserService.ParsedSqlInfo parseResult = sqlParserService.parseSql(sql);
        if (!parseResult.isSyntaxValid()) {
            response.getRiskFlags().add(new AiAnalyzeResponse.RiskFlag("SYNTAX_ERROR", "HIGH", "Syntax Error detected: " + parseResult.getSyntaxError()));
            response.getExplanations().getCorrections().add("Attempting best-effort correction due to syntax error.");
        }

        // 1. Guardrails (Destructive Queries)
        // 1. Guardrails (Destructive Queries)
        if (upperSql.contains("DROP ") || upperSql.contains("TRUNCATE ") || 
            upperSql.contains("DELETE FROM ") || upperSql.contains("UPDATE ") ||
            upperSql.contains("INSERT ") || upperSql.contains("MERGE ") || upperSql.contains("ALTER ")) {
            response.getRiskFlags().add(new AiAnalyzeResponse.RiskFlag("DESTRUCTIVE", "HIGH", "This query modifies or deletes data. Execution is blocked in safe mode."));
        }

        // 2. Rectify Logic
        // 2. Rectify Logic
        if ("RECTIFY".equals(request.getMode()) || "BOTH".equals(request.getMode()) || "ALL".equals(request.getMode())) {
            if (upperSql.startsWith("SELEC ")) {
                correctedSql = correctedSql.replaceFirst("(?i)SELEC ", "SELECT ");
                response.getChanges().add(new AiAnalyzeResponse.ChangeItem("SYNTAX", "SELEC", "SELECT", "Fixed misspelled keyword."));
                response.getExplanations().getCorrections().add("Fixed typo 'SELEC' to 'SELECT'.");
            }
            if (upperSql.contains(" FORM ")) {
                correctedSql = correctedSql.replaceAll("(?i) FORM ", " FROM ");
                response.getChanges().add(new AiAnalyzeResponse.ChangeItem("SYNTAX", " FORM ", " FROM ", "Fixed misspelled keyword."));
                response.getExplanations().getCorrections().add("Fixed typo 'FORM' to 'FROM'.");
            }
            // Missing comma heuristic
            if (upperSql.matches(".*SELECT\\s+\\w+\\s+\\w+\\s+FROM.*")) {
                // Simplified regex to catch "SELECT id name FROM"
                correctedSql = correctedSql.replaceFirst("(?i)(SELECT\\s+\\w+)(\\s+)(\\w+\\s+FROM)", "$1, $3");
                response.getChanges().add(new AiAnalyzeResponse.ChangeItem("SYNTAX", "Missing Comma", "Added Comma", "Added missing comma between select items."));
                response.getExplanations().getCorrections().add("Added missing comma in SELECT clause.");
            }
            // Invalid GROUP BY heuristic
            if (upperSql.contains("GROUP BY") && upperSql.contains("SELECT") && !upperSql.contains("COUNT")) {
                response.getRiskFlags().add(new AiAnalyzeResponse.RiskFlag("SYNTAX_ERROR", "MEDIUM", "Ensure all non-aggregated columns are in GROUP BY."));
                response.getExplanations().getCorrections().add("Flagged potential GROUP BY mismatch.");
            }
        }

        // 3. Optimize Logic
        // 3. Optimize Logic
        if ("OPTIMIZE".equals(request.getMode()) || "BOTH".equals(request.getMode()) || "ALL".equals(request.getMode())) {
            // Unfiltered Select *
            if (upperSql.contains("SELECT *") && !upperSql.contains("WHERE") && !upperSql.contains("LIMIT")) {
                optimizedSql = optimizedSql.replaceAll("(?i)SELECT \\*", "SELECT id, created_at"); 
                response.getRiskFlags().add(new AiAnalyzeResponse.RiskFlag("FULL_SCAN", "MEDIUM", "Unfiltered SELECT * will cause a full table scan."));
                response.getChanges().add(new AiAnalyzeResponse.ChangeItem("PERFORMANCE", "SELECT *", "SELECT id, created_at", "Reduce scan size by requesting specific columns."));
                response.getExplanations().getOptimizations().add("Replaced 'SELECT *' with specific columns to reduce bytes scanned.");
            }
            // Cross Join Warning
            if (upperSql.contains("CROSS JOIN") || parseResult.getRiskFlags().contains("CROSS_JOIN")) {
                response.getRiskFlags().add(new AiAnalyzeResponse.RiskFlag("CROSS_JOIN", "ACTIVE", "Ensure this is intentional; causes massive data explosion."));
            }
            // NOT IN -> NOT EXISTS suggestion
            if (upperSql.contains("NOT IN (") && (upperSql.contains("SELECT") || upperSql.contains("select"))) {
                optimizedSql = optimizedSql.replaceAll("(?i)NOT IN \\(", "NOT EXISTS (");
                response.getChanges().add(new AiAnalyzeResponse.ChangeItem("PERFORMANCE", "NOT IN", "NOT EXISTS", "Null-safe performance optimization limit."));
                response.getExplanations().getOptimizations().add("Replaced NOT IN with NOT EXISTS for better performance and NULL-safety in Snowflake.");
            }
            // Redundant DISTINCT
            if (upperSql.contains("SELECT DISTINCT") && upperSql.contains("GROUP BY")) {
                optimizedSql = optimizedSql.replaceAll("(?i)SELECT DISTINCT", "SELECT");
                response.getChanges().add(new AiAnalyzeResponse.ChangeItem("STYLE", "SELECT DISTINCT", "SELECT", "DISTINCT is redundant when using GROUP BY."));
                response.getExplanations().getOptimizations().add("Removed redundant DISTINCT keyword since GROUP BY already ensures uniqueness.");
            }
        }

        // Populate final response
        response.setCorrectedSql(correctedSql);
        response.setOptimizedSql(optimizedSql);

        // Call ML Engine for predictions
        AiPredictRequest predictRequest = new AiPredictRequest(sql, request.getDatabase(), request.getSchema(), request.getWarehouse());
        AiPredictResponse prediction = mlEngineService.predictPerformance(predictRequest);

        response.getPredictions().setEstimatedRuntime(prediction.getRuntimeCategory());
        response.getPredictions().setSpillRiskPercent((int) (prediction.getSpillRiskProbability() * 100));
        response.getPredictions().setScanRiskPercent("MASSIVE".equals(prediction.getScanSizeCategory()) ? 85 : 20);
        response.getPredictions().setQueueRiskPercent(10);
        response.getPredictions().setConfidence(response.getRiskFlags().isEmpty() ? 95 : 78);

        return response;
    }
}
