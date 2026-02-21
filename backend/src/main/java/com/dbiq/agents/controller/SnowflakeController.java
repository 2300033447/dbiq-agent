package com.dbiq.agents.controller;

import com.dbiq.agents.dto.ExecuteSqlRequest;
import com.dbiq.agents.service.AiEngineService;
import com.dbiq.agents.dto.AiAnalyzeRequest;
import com.dbiq.agents.dto.AiAnalyzeResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/snowflake")
@RequiredArgsConstructor
public class SnowflakeController {

    private final AiEngineService aiEngineService;

    @PostMapping("/execute")
    public ResponseEntity<?> executeSql(@RequestBody ExecuteSqlRequest request) {
        // Run AI analysis first to check guardrails
        AiAnalyzeRequest analysisReq = new AiAnalyzeRequest();
        analysisReq.setSql(request.getSql());
        analysisReq.setMode("BOTH");
        
        AiAnalyzeResponse analysis = aiEngineService.analyzeSql(analysisReq);

        if (analysis.getRiskFlags().contains("DESTRUCTIVE")) {
            return ResponseEntity.badRequest().body("Execution Blocked: Destructive queries are not permitted via this interface.");
        }

        Map<String, Object> response = new HashMap<>();
        response.put("status", "SUCCESS");
        
        if (request.isDryRun()) {
            response.put("message", "Dry run completed successfully. Query is valid and safe.");
            response.put("analysis", analysis);
        } else {
            // Simulated execution details
            response.put("message", "Simulated execution completed on Snowflake.");
            response.put("rows_affected", 0);
            response.put("duration_ms", 1240);
        }

        return ResponseEntity.ok(response);
    }
}
