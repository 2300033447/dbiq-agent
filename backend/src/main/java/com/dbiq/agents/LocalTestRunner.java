package com.dbiq.agents;

import com.dbiq.agents.dto.QueryAnalyzerRequest;
import com.dbiq.agents.dto.QueryAnalyzerResponse;
import com.dbiq.agents.service.AiEngineService;
import com.dbiq.agents.service.MlEngineService;
import com.dbiq.agents.service.PerformancePredictorService;
import com.dbiq.agents.service.QueryAnalyzerService;
import com.dbiq.agents.service.SnowflakeMonitorSimulator;
import com.dbiq.agents.service.SqlParserService;

public class LocalTestRunner {

    public static void main(String[] args) {
        SqlParserService parser = new SqlParserService();
        MlEngineService mlEngine = new MlEngineService(parser);
        SnowflakeMonitorSimulator monitor = new SnowflakeMonitorSimulator();
        PerformancePredictorService predictor = new PerformancePredictorService(mlEngine, monitor);
        QueryAnalyzerService analyzer = new QueryAnalyzerService(predictor);

        String[] testQueries = {
            "SELECT id name FROM users", // Missing comma
            "SELECT * WHERE id = 1", // Missing FROM (should infer DUAL)
            "FROM users, orders WHERE users.id = orders.user_id", // Implicit JOIN
            "SELECT * FROM users WHERE status = NULL", // = NULL to IS NULL
            "SELECT * FROM users JOIN orders WHERE users.id = orders.user_id", // JOIN without ON
            "SELECT department, count(*) FROM emp" // Missing GROUP BY (will warn or remove if no grouping)
        };

        for (String q : testQueries) {
            System.out.println("====== ORIGINAL ======");
            System.out.println(q);
            QueryAnalyzerRequest req = new QueryAnalyzerRequest();
            req.setSql(q);
            req.setMode("ALL");
            req.setDatabase("DB");
            req.setSchema("SCHEMA");
            req.setWarehouse("WH");
            
            QueryAnalyzerResponse resp = analyzer.analyzeQuery(req);
            System.out.println("====== RECTIFIED ======");
            System.out.println(resp.getCorrectedSql());
            System.out.println("====== EXPLANATIONS ======");
            System.out.println(resp.getExplanations().getCorrections());
            System.out.println("\n");
        }
    }
}
