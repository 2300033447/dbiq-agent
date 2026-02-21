package com.dbiq.agents.service;

import com.dbiq.agents.dto.AiAnalyzeRequest;
import com.dbiq.agents.dto.AiAnalyzeResponse;
import com.dbiq.agents.dto.AiPredictRequest;
import com.dbiq.agents.dto.AiPredictResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentMatchers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Collections;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class AiEngineServiceTest {

    private AiEngineService aiEngineService;
    
    @Mock
    private SqlParserService sqlParserService;
    
    @Mock
    private MlEngineService mlEngineService;

    @BeforeEach
    void setUp() {
        aiEngineService = new AiEngineService(sqlParserService, mlEngineService);
        
        // Mock default ML prediction
        AiPredictResponse mockPrediction = new AiPredictResponse("FAST", "SMALL", 0.05, 0.1, "v2.1");
        when(mlEngineService.predictPerformance(ArgumentMatchers.any(AiPredictRequest.class))).thenReturn(mockPrediction);
    }

    @Test
    void testMissingCommaRectification() {
        // Setup mock parser
        SqlParserService.ParsedSqlInfo mockInfo = new SqlParserService.ParsedSqlInfo();
        mockInfo.setSyntaxValid(true);
        when(sqlParserService.parseSql(ArgumentMatchers.anyString())).thenReturn(mockInfo);

        AiAnalyzeRequest req = new AiAnalyzeRequest();
        req.setSql("SELECT id name FROM users");
        req.setMode("RECTIFY");

        AiAnalyzeResponse res = aiEngineService.analyzeSql(req);
        
        assertEquals("SELECT id, name FROM users", res.getCorrectedSql());
        assertTrue(res.getChanges().stream().anyMatch(c -> c.getCategory().equals("SYNTAX")));
    }

    @Test
    void testGuardrailsDetectDestructiveDropTable() {
        SqlParserService.ParsedSqlInfo mockInfo = new SqlParserService.ParsedSqlInfo();
        mockInfo.setSyntaxValid(true);
        when(sqlParserService.parseSql(ArgumentMatchers.anyString())).thenReturn(mockInfo);

        AiAnalyzeRequest req = new AiAnalyzeRequest();
        req.setSql("DROP TABLE users");
        req.setMode("OPTIMIZE");

        AiAnalyzeResponse res = aiEngineService.analyzeSql(req);
        
        boolean hasDestructiveFlag = res.getRiskFlags().stream()
                .anyMatch(f -> "DESTRUCTIVE".equals(f.getType()));
                
        assertTrue(hasDestructiveFlag, "Should flag DROP TABLE as destructive");
    }

    @Test
    void testOptimizeSelectStar() {
        SqlParserService.ParsedSqlInfo mockInfo = new SqlParserService.ParsedSqlInfo();
        mockInfo.setSyntaxValid(true);
        when(sqlParserService.parseSql(ArgumentMatchers.anyString())).thenReturn(mockInfo);

        AiAnalyzeRequest req = new AiAnalyzeRequest();
        req.setSql("SELECT * FROM large_table");
        req.setMode("OPTIMIZE");

        AiAnalyzeResponse res = aiEngineService.analyzeSql(req);
        
        assertTrue(res.getOptimizedSql().contains("SELECT id, created_at"), "Should replace SELECT *");
        assertTrue(res.getRiskFlags().stream().anyMatch(f -> "FULL_SCAN".equals(f.getType())));
        assertTrue(res.getPredictions().getEstimatedRuntime().equals("FAST"));
    }
}
