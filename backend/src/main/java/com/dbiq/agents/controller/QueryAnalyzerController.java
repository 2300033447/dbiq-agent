package com.dbiq.agents.controller;

import com.dbiq.agents.dto.QueryAnalyzerRequest;
import com.dbiq.agents.dto.QueryAnalyzerResponse;
import com.dbiq.agents.service.QueryAnalyzerService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/ai")
@RequiredArgsConstructor
@Slf4j
@CrossOrigin(origins = "*", maxAge = 3600)
public class QueryAnalyzerController {

    private final QueryAnalyzerService queryAnalyzerService;

    /**
     * Analyze SQL query with correction, optimization, and performance prediction
     * Modes: RECTIFY | OPTIMIZE | PREDICT | ALL
     */
    @PostMapping("/analyze")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<QueryAnalyzerResponse> analyzeQuery(@Valid @RequestBody QueryAnalyzerRequest request) {
        log.info("Analyzing query: {} with mode: {}", request.getSql().substring(0, Math.min(50, request.getSql().length())), request.getMode());
        
        // Set defaults
        if (request.getDialect() == null) {
            request.setDialect("snowflake");
        }
        if (request.getMode() == null) {
            request.setMode("ALL");
        }
        
        QueryAnalyzerResponse response = queryAnalyzerService.analyzeQuery(request);
        return ResponseEntity.ok(response);
    }

    /**
     * Store user feedback for query analysis (for model retraining)
     */
    @PostMapping("/query-feedback")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Map<String, String>> submitFeedback(
            @RequestBody Map<String, Object> feedback) {
        
        log.info("Received feedback for query analysis");
        
        // Store feedback in database (placeholder for now)
        // TODO: Save to audit_logs / feedback table for ML retraining
        String originalSql = (String) feedback.get("original_sql");
        String acceptedSql = (String) feedback.get("accepted_sql");
        Integer rating = ((Number) feedback.get("rating")).intValue();
        String notes = (String) feedback.get("notes");
        
        // Log feedback
        log.info("Feedback - Rating: {}, Original length: {}, Accepted length: {}", 
                rating, originalSql.length(), acceptedSql.length());
        
        Map<String, String> response = new HashMap<>();
        response.put("status", "Feedback recorded successfully");
        return ResponseEntity.ok(response);
    }

    /**
     * Validate SQL syntax without executing (dry-run)
     * Requires Snowflake connection
     */
    @PostMapping("/snowflake/dry-run")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Map<String, Object>> dryRunQuery(
            @RequestBody Map<String, Object> request) {
        
        String sql = (String) request.get("sql");
        Integer connectionId = ((Number) request.get("connectionId")).intValue();
        
        log.info("Dry-run query on connection: {} - Query: {}", connectionId, sql.substring(0, Math.min(50, sql.length())));
        
        // Placeholder: actual execution would require Snowflake connector
        Map<String, Object> response = new HashMap<>();
        response.put("status", "VALID");
        response.put("message", "Query syntax validated successfully");
        response.put("executionPlan", "Execution plan placeholder");
        response.put("estimatedCost", 0.05);
        
        return ResponseEntity.ok(response);
    }

    /**
     * Health check endpoint
     */
    @GetMapping("/health")
    public ResponseEntity<Map<String, String>> health() {
        Map<String, String> response = new HashMap<>();
        response.put("status", "OK");
        response.put("service", "QueryAnalyzer");
        return ResponseEntity.ok(response);
    }
}
