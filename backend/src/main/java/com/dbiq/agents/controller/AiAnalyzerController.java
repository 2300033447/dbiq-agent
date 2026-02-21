package com.dbiq.agents.controller;

import com.dbiq.agents.dto.AiAnalyzeRequest;
import com.dbiq.agents.dto.AiAnalyzeResponse;
import com.dbiq.agents.dto.AiPredictRequest;
import com.dbiq.agents.dto.AiPredictResponse;
import com.dbiq.agents.dto.AiFeedbackRequest;
import com.dbiq.agents.service.AiEngineService;
import com.dbiq.agents.service.MlEngineService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/ai")
@RequiredArgsConstructor
public class AiAnalyzerController {

    private final AiEngineService aiEngineService;
    private final MlEngineService mlEngineService;

    @PostMapping("/analyze-sql")
    public ResponseEntity<AiAnalyzeResponse> analyzeSql(@RequestBody AiAnalyzeRequest request) {
        if (request.getSql() == null || request.getSql().trim().isEmpty()) {
            return ResponseEntity.badRequest().build();
        }
        return ResponseEntity.ok(aiEngineService.analyzeSql(request));
    }

    @PostMapping("/predict-performance")
    public ResponseEntity<AiPredictResponse> predictPerformance(@RequestBody AiPredictRequest request) {
        if (request.getSql() == null || request.getSql().trim().isEmpty()) {
            return ResponseEntity.badRequest().build();
        }
        return ResponseEntity.ok(mlEngineService.predictPerformance(request));
    }

    @PostMapping("/optimize-sql")
    public ResponseEntity<AiAnalyzeResponse> optimizeSql(@RequestBody AiAnalyzeRequest request) {
        request.setMode("OPTIMIZE");
        return analyzeSql(request);
    }

    @PostMapping("/feedback")
    public ResponseEntity<Void> submitFeedback(@RequestBody AiFeedbackRequest request) {
        // In a real app, this would persist to the DB for ML retraining.
        // For now, we accept it and return 200 OK.
        System.out.println("Received AI Feedback - Rating: " + request.getRating());
        return ResponseEntity.ok().build();
    }
}
