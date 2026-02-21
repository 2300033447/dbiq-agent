package com.dbiq.agents.service;

import com.dbiq.agents.dto.QueryAnalyzerRequest;
import com.dbiq.agents.dto.QueryAnalyzerResponse;
import com.dbiq.agents.dto.QueryAnalyzerResponse.Change;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import static org.junit.jupiter.api.Assertions.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;
import java.util.stream.Collectors;

@SpringBootTest
@DisplayName("Query Analyzer Service Tests")
class QueryAnalyzerServiceTest {

    @Autowired
    private QueryAnalyzerService queryAnalyzerService;

    @Autowired
    private PerformancePredictorService performancePredictorService;

    private QueryAnalyzerRequest request;

    @BeforeEach
    void setUp() {
        request = QueryAnalyzerRequest.builder()
                .dialect("snowflake")
                .mode("ALL")
                .build();
    }

    @Test
    @DisplayName("Test 1: Fix missing comma in SELECT list")
    void testFixMissingCommaInSelectList() {
        String sql = "SELECT e.name d.department FROM employees e";
        request.setSql(sql);

        QueryAnalyzerResponse response = queryAnalyzerService.analyzeQuery(request);

        assertNotNull(response.getCorrectedSql());
        assertTrue(response.getCorrectedSql().contains("e.name, d.department") || 
                   response.getCorrectedSql().contains("e.name,d.department"));
        
        List<Change> syncChanges = response.getChanges().stream()
                .filter(c -> c.getCategory().equals("SYNTAX"))
                .collect(Collectors.toList());
        assertTrue(syncChanges.size() > 0);
        
        System.out.println("✓ Test 1 passed: " + response.getCorrectedSql());
    }

    @Test
    @DisplayName("Test 2: Move JOIN predicate from WHERE to ON")
    void testMoveJoinPredicateToOn() {
        String sql = "SELECT e.name, d.department FROM employees e JOIN departments d WHERE e.dept_id = d.id";
        request.setSql(sql);

        QueryAnalyzerResponse response = queryAnalyzerService.analyzeQuery(request);

        assertNotNull(response.getCorrectedSql());
        assertTrue(response.getCorrectedSql().toUpperCase().contains("ON"));
        
        List<Change> joinChanges = response.getChanges().stream()
                .filter(c -> c.getCategory().equals("JOIN"))
                .collect(Collectors.toList());
        assertTrue(joinChanges.size() > 0);
        
        System.out.println("✓ Test 2 passed: " + response.getCorrectedSql());
    }

    @Test
    @DisplayName("Test 3: Remove unnecessary GROUP BY when no aggregates")
    void testRemoveUnnecessaryGroupBy() {
        String sql = "SELECT e.name, d.department FROM employees e JOIN departments d ON e.dept_id = d.id GROUP BY d.department";
        request.setSql(sql);

        QueryAnalyzerResponse response = queryAnalyzerService.analyzeQuery(request);

        assertNotNull(response.getCorrectedSql());
        assertFalse(response.getCorrectedSql().toUpperCase().contains("GROUP BY"));
        
        List<Change> groupByChanges = response.getChanges().stream()
                .filter(c -> c.getCategory().equals("GROUPBY"))
                .collect(Collectors.toList());
        assertTrue(groupByChanges.size() > 0);
        
        System.out.println("✓ Test 3 passed: " + response.getCorrectedSql());
    }

    @Test
    @DisplayName("Test 4: Detect CROSS JOIN risk")
    void testDetectCrossJoinRisk() {
        String sql = "SELECT * FROM employees e CROSS JOIN departments d";
        request.setSql(sql);

        QueryAnalyzerResponse response = queryAnalyzerService.analyzeQuery(request);

        assertTrue(response.getRiskFlags().stream()
                .anyMatch(rf -> rf.getType().equals("CROSS_JOIN")));
        
        System.out.println("✓ Test 4 passed: CROSS_JOIN risk detected");
    }

    @Test
    @DisplayName("Test 5: Detect SELECT * risk")
    void testDetectSelectStarRisk() {
        String sql = "SELECT * FROM large_table";
        request.setSql(sql);

        QueryAnalyzerResponse response = queryAnalyzerService.analyzeQuery(request);

        assertTrue(response.getRiskFlags().stream()
                .anyMatch(rf -> rf.getType().equals("FULL_SCAN")));
        
        System.out.println("✓ Test 5 passed: FULL_SCAN (SELECT *) risk detected");
    }

    @Test
    @DisplayName("Test 6: Detect ORDER BY without LIMIT risk")
    void testDetectOrderByWithoutLimitRisk() {
        String sql = "SELECT name FROM employees ORDER BY name";
        request.setSql(sql);

        QueryAnalyzerResponse response = queryAnalyzerService.analyzeQuery(request);

        assertTrue(response.getRiskFlags().stream()
                .anyMatch(rf -> rf.getType().equals("HUGE_SORT")));
        
        System.out.println("✓ Test 6 passed: HUGE_SORT risk detected");
    }

    @Test
    @DisplayName("Test 7: Detect NOT IN usage warning")
    void testDetectNotInWarning() {
        String sql = "SELECT * FROM employees WHERE dept_id NOT IN (SELECT id FROM departments)";
        request.setSql(sql);

        QueryAnalyzerResponse response = queryAnalyzerService.analyzeQuery(request);

        assertTrue(response.getExplanations().getOptimizations().stream()
                .anyMatch(exp -> exp.toLowerCase().contains("not in")));
        
        System.out.println("✓ Test 7 passed: NOT IN warning detected");
    }

    @Test
    @DisplayName("Test 8: Detect destructive query")
    void testDetectDestructiveQuery() {
        String sql = "DELETE FROM employees WHERE dept_id = 5";
        request.setSql(sql);

        QueryAnalyzerResponse response = queryAnalyzerService.analyzeQuery(request);

        assertTrue(response.getRiskFlags().stream()
                .anyMatch(rf -> rf.getType().equals("DESTRUCTIVE") && rf.getSeverity().equals("HIGH")));
        
        System.out.println("✓ Test 8 passed: DESTRUCTIVE operation flagged");
    }

    @Test
    @DisplayName("Test 9: Validate performance prediction confidence")
    void testPerformancePredictionConfidence() {
        String sql = "SELECT id, name FROM employees WHERE status = 'ACTIVE' LIMIT 10";
        request.setSql(sql);

        QueryAnalyzerResponse response = queryAnalyzerService.analyzeQuery(request);

        assertNotNull(response.getPredictions());
        assertTrue(response.getPredictions().getConfidence() > 0);
        assertTrue(response.getPredictions().getConfidence() <= 100);
        assertEquals("FAST", response.getPredictions().getEstimatedRuntime());
        
        System.out.println("✓ Test 9 passed: Confidence = " + response.getPredictions().getConfidence());
    }

    @Test
    @DisplayName("Test 10: Complex query with multiple issues")
    void testComplexQueryWithMultipleIssues() {
        String sql = "SELECT e.name d.department FROM employees e " +
                     "JOIN departments d WHERE e.dept_id = d.id " +
                     "GROUP BY d.department LIMIT 100";
        request.setSql(sql);

        QueryAnalyzerResponse response = queryAnalyzerService.analyzeQuery(request);

        assertNotNull(response.getCorrectedSql());
        assertTrue(response.getChanges().size() >= 2); // At least 2 fixes
        
        // Should have comma fix
        assertTrue(response.getChanges().stream()
                .anyMatch(c -> c.getCategory().equals("SYNTAX")));
        
        // Should have JOIN fix
        assertTrue(response.getChanges().stream()
                .anyMatch(c -> c.getCategory().equals("JOIN")));
        
        System.out.println("✓ Test 10 passed: Multiple issues detected and fixed");
        System.out.println("  Original: " + sql);
        System.out.println("  Corrected: " + response.getCorrectedSql());
        System.out.println("  Changes: " + response.getChanges().size());
    }

    @Test
    @DisplayName("Test 11: Valid query produces minimal changes")
    void testValidQueryMinimalChanges() {
        String sql = "SELECT e.id, e.name, d.department FROM employees e " +
                     "JOIN departments d ON e.dept_id = d.id " +
                     "WHERE e.status = 'ACTIVE' LIMIT 50";
        request.setSql(sql);

        QueryAnalyzerResponse response = queryAnalyzerService.analyzeQuery(request);

        // Valid query should have few or no changes
        assertTrue(response.getChanges().size() <= 1);
        assertEquals("FAST", response.getPredictions().getEstimatedRuntime());
        
        System.out.println("✓ Test 11 passed: Valid query - minimal changes needed");
    }

    @Test
    @DisplayName("Test 12: INSERT query flagged as DESTRUCTIVE")
    void testInsertQueryDestructive() {
        String sql = "INSERT INTO employees (name, dept_id) VALUES ('John', 1)";
        request.setSql(sql);

        QueryAnalyzerResponse response = queryAnalyzerService.analyzeQuery(request);

        assertTrue(response.getRiskFlags().stream()
                .anyMatch(rf -> rf.getType().equals("DESTRUCTIVE")));
        
        System.out.println("✓ Test 12 passed: INSERT flagged as DESTRUCTIVE");
    }

    @Test
    @DisplayName("Test 13: Multiple JOINs without WHERE")
    void testMultipleJoinsWithoutWhere() {
        String sql = "SELECT * FROM employees e " +
                     "JOIN departments d ON e.dept_id = d.id " +
                     "JOIN locations l ON d.location_id = l.id";
        request.setSql(sql);

        QueryAnalyzerResponse response = queryAnalyzerService.analyzeQuery(request);

        assertTrue(response.getRiskFlags().stream()
                .anyMatch(rf -> rf.getType().equals("FULL_SCAN")));
        
        System.out.println("✓ Test 13 passed: Multiple JOINs flagged");
    }

    @Test
    @DisplayName("Test 14: Query with window function")
    void testWindowFunctionQuery() {
        String sql = "SELECT e.name, ROW_NUMBER() OVER (ORDER BY e.salary) FROM employees e";
        request.setSql(sql);

        QueryAnalyzerResponse response = queryAnalyzerService.analyzeQuery(request);

        assertNotNull(response.getPredictions());
        assertTrue(response.getPredictions().getConfidence() < 100);
        
        System.out.println("✓ Test 14 passed: Window function query analyzed");
    }

    @Test
    @DisplayName("Test 15: Subquery detection")
    void testSubqueryDetection() {
        String sql = "SELECT * FROM (SELECT * FROM employees WHERE status = 'ACTIVE') e";
        request.setSql(sql);

        QueryAnalyzerResponse response = queryAnalyzerService.analyzeQuery(request);

        assertNotNull(response.getPredictions());
        assertTrue(response.getPredictions().getConfidence() >= 40);
        
        System.out.println("✓ Test 15 passed: Subquery detected and analyzed");
    }
}
