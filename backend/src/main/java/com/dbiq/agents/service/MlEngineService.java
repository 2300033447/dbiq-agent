package com.dbiq.agents.service;

import com.dbiq.agents.dto.AiPredictRequest;
import com.dbiq.agents.dto.AiPredictResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Random;

@Service
@RequiredArgsConstructor
public class MlEngineService {

    private final SqlParserService sqlParserService;
    private final Random random = new Random();

    public AiPredictResponse predictPerformance(AiPredictRequest request) {
        String sql = request.getSql() == null ? "" : request.getSql().toUpperCase();
        
        SqlParserService.ParsedSqlInfo parseResult = sqlParserService.parseSql(sql);
        
        // Base features
        int tableCount = parseResult.getTables().size();
        boolean hasJoins = sql.contains(" JOIN ");
        boolean hasCrossJoin = sql.contains("CROSS JOIN");
        boolean hasFilters = sql.contains("WHERE ");
        boolean hasSelectStar = sql.contains("SELECT *");
        
        // Heuristic scoring for the ML Simulator
        int riskScore = 0;
        if (hasCrossJoin) riskScore += 50;
        if (hasSelectStar && !hasFilters) riskScore += 30;
        if (tableCount > 3) riskScore += (tableCount * 5);
        if (!hasFilters) riskScore += 20;

        // Add some "realistic" noise
        riskScore += random.nextInt(15);
        
        String runtimeCategory = "FAST";
        String scanSizeCategory = "SMALL";
        double spillProbability = 0.0;
        double estimatedCredits = 0.01;

        if (riskScore > 60) {
            runtimeCategory = "SLOW";
            scanSizeCategory = "MASSIVE";
            spillProbability = Math.min(0.95, (riskScore / 100.0) + 0.2);
            estimatedCredits = 0.5 + (random.nextDouble() * 2.0);
        } else if (riskScore > 30) {
            runtimeCategory = "MEDIUM";
            scanSizeCategory = "MEDIUM";
            spillProbability = 0.15 + (random.nextDouble() * 0.2);
            estimatedCredits = 0.1 + (random.nextDouble() * 0.3);
        } else {
            spillProbability = 0.01 + (random.nextDouble() * 0.05);
            estimatedCredits = 0.01 + (random.nextDouble() * 0.05);
        }

        return new AiPredictResponse(
                runtimeCategory,
                scanSizeCategory,
                Math.round(spillProbability * 100.0) / 100.0,
                Math.round(estimatedCredits * 100.0) / 100.0,
                "v2.1-xgboost-sim"
        );
    }
}
