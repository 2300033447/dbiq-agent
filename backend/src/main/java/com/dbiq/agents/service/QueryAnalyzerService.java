package com.dbiq.agents.service;

import com.dbiq.agents.dto.QueryAnalyzerRequest;
import com.dbiq.agents.dto.QueryAnalyzerResponse;
import com.dbiq.agents.dto.QueryAnalyzerResponse.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Service
@Slf4j
@RequiredArgsConstructor
public class QueryAnalyzerService {

    private final PerformancePredictorService performancePredictorService;

    public QueryAnalyzerResponse analyzeQuery(QueryAnalyzerRequest request) {
        String sql = request.getSql().trim();
        String mode = request.getMode() != null ? request.getMode() : "ALL";
        
        try {
            // Stage A: Parse & Normalize
            String normalized = stageAParseAndNormalize(sql);
            
            // Stage B: Rectify (fix correctness issues)
            RectificationEngine.RectificationResult rectified = stageBRectify(normalized);
            
            // Stage C: Optimize (performance improvements)
            OptimizationResult optimized = stageCOptimize(rectified.correctedSql);
            
            // Stage D: Predict performance
            Predictions predictions = stageDPredictPerformance(optimized.optimizedSql, request);
            
            // Extracts changes
            List<Change> allChanges = new ArrayList<>();
            allChanges.addAll(rectified.changes);
            allChanges.addAll(optimized.changes);
            
            // Phase 6: Validation Loop
            String finalOptimizedSql = optimized.optimizedSql;
            String finalCorrectedSql = rectified.correctedSql;
            double confidence = predictions.getConfidence();
            
            try {
                // Parse again
                net.sf.jsqlparser.parser.CCJSqlParserUtil.parse(finalOptimizedSql);
            } catch (Exception e) {
                log.warn("Validation loop failed for optimized SQL. Returning safely corrected version. Error: {}", e.getMessage());
                // Fallback to rectified
                finalOptimizedSql = finalCorrectedSql;
                confidence = Math.max(0.0, confidence - 20.0);
                
                try {
                    // Check rectified
                    net.sf.jsqlparser.parser.CCJSqlParserUtil.parse(finalCorrectedSql);
                } catch (Exception e2) {
                    log.error("Validation loop failed for corrected SQL.");
                    confidence = Math.max(0.0, confidence - 30.0);
                }
            }

            // Check for risk flags
            List<RiskFlag> riskFlags = detectRiskFlags(finalOptimizedSql, finalCorrectedSql);
            
            Predictions finalPredictions = Predictions.builder()
                .estimatedRuntime(predictions.getEstimatedRuntime())
                .confidence(confidence)
                .build();
            
            return QueryAnalyzerResponse.builder()
                    .originalSql(sql)
                    .correctedSql(finalCorrectedSql)
                    .optimizedSql(finalOptimizedSql)
                    .explanations(Explanations.builder()
                            .corrections(rectified.explanations)
                            .optimizations(optimized.explanations)
                            .performanceReasoning(optimized.performanceReasons)
                            .build())
                    .changes(allChanges)
                    .riskFlags(riskFlags)
                    .predictions(finalPredictions)
                    .build();
        } catch (Exception e) {
            log.error("Error analyzing query", e);
            return QueryAnalyzerResponse.builder()
                    .originalSql(sql)
                    .correctedSql(sql)
                    .optimizedSql(sql)
                    .explanations(Explanations.builder()
                            .corrections(List.of("Error: " + e.getMessage()))
                            .build())
                    .changes(List.of())
                    .riskFlags(List.of())
                    .predictions(Predictions.builder()
                            .estimatedRuntime("UNKNOWN")
                            .confidence(0.0)
                            .build())
                    .build();
        }
    }

    // ============ STAGE A: Parse & Normalize ============
    private String stageAParseAndNormalize(String sql) {
        // Uppercase keywords
        String normalized = normalizeKeywords(sql);
        
        // Remove extra whitespace
        normalized = normalized.replaceAll("\\s+", " ").trim();
        
        // Normalize line breaks at clause boundaries
        normalized = normalized.replaceAll("(?i)(FROM|WHERE|JOIN|GROUP BY|ORDER BY|HAVING|LIMIT)", "\n$1");
        
        return normalized;
    }

    private String normalizeKeywords(String sql) {
        String[] keywords = {"SELECT", "FROM", "WHERE", "JOIN", "LEFT JOIN", "RIGHT JOIN", "INNER JOIN", 
                             "OUTER JOIN", "CROSS JOIN", "ON", "AND", "OR", "GROUP BY", "HAVING", 
                             "ORDER BY", "LIMIT", "OFFSET", "UNION", "UNION ALL", "EXCEPT", "INTERSECT",
                             "WITH", "AS", "DISTINCT", "ALL", "CASE", "WHEN", "THEN", "ELSE", "END"};
        
        String result = sql;
        for (String keyword : keywords) {
            result = result.replaceAll("(?i)\\b" + keyword + "\\b", keyword);
        }
        return result;
    }

    // ============ STAGE B: Rectify ============
    private RectificationEngine.RectificationResult stageBRectify(String sql) {
        // Use the comprehensive RectificationEngine for ANY query structure
        RectificationEngine.RectificationResult result = RectificationEngine.rectify(sql);
        
        // Additional service-level rectifications that depend on schema or advanced logic
        
        // 1. Missing FROM inference
        result = fixMissingFromClause(result);
        
        // 2. WHERE/HAVING boolean logic simplification and IS NULL fixes
        result = fixBooleanLogicAndNulls(result);
        
        // 3. Function & Datatype normalization
        result = fixFunctionsAndDatatypes(result);
        
        // 4. Structural ordering (SELECT, FROM, JOIN, WHERE, GROUP BY, HAVING, ORDER BY, LIMIT)
        result = enforceClauseOrdering(result);
        
        return result;
    }
    
    private RectificationEngine.RectificationResult fixMissingFromClause(RectificationEngine.RectificationResult input) {
        String sql = input.getCorrectedSql();
        if (sql.toUpperCase().contains("SELECT ") && !sql.toUpperCase().contains("FROM ")) {
            String corrected = sql.trim();
            if (corrected.endsWith(";")) corrected = corrected.substring(0, corrected.length() - 1);
            corrected += " FROM DUAL;"; // Safe fallback for Snowflake
            
            List<Change> changes = new ArrayList<>(input.getChanges());
            changes.add(Change.builder()
                    .category("SYNTAX")
                    .before(sql)
                    .after(corrected)
                    .reason("Inferred missing FROM clause (added FROM DUAL)")
                    .build());
                    
            List<String> explanations = new ArrayList<>(input.getExplanations());
            explanations.add("Fixed: Added missing FROM clause (using DUAL)");
            
            return RectificationEngine.RectificationResult.builder()
                    .correctedSql(corrected)
                    .changes(changes)
                    .explanations(explanations)
                    .build();
        }
        return input;
    }

    private RectificationEngine.RectificationResult fixBooleanLogicAndNulls(RectificationEngine.RectificationResult input) {
        String sql = input.getCorrectedSql();
        String original = sql;
        
        // Replace = NULL with IS NULL
        sql = sql.replaceAll("(?i)\\s*=\\s*NULL\\b", " IS NULL");
        // Replace != NULL with IS NOT NULL
        sql = sql.replaceAll("(?i)\\s*!=\\s*NULL\\b", " IS NOT NULL");
        sql = sql.replaceAll("(?i)\\s*<>\\s*NULL\\b", " IS NOT NULL");

        if (!sql.equals(original)) {
            List<Change> changes = new ArrayList<>(input.getChanges());
            changes.add(Change.builder()
                    .category("LOGIC")
                    .before(original)
                    .after(sql)
                    .reason("Replaced invalid NULL comparisons (= NULL to IS NULL)")
                    .build());
            List<String> explanations = new ArrayList<>(input.getExplanations());
            explanations.add("Fixed: Converted invalid NULL operators to IS NULL / IS NOT NULL");
            return RectificationEngine.RectificationResult.builder()
                    .correctedSql(sql)
                    .changes(changes)
                    .explanations(explanations)
                    .build();
        }
        return input;
    }

    private RectificationEngine.RectificationResult fixFunctionsAndDatatypes(RectificationEngine.RectificationResult input) {
        // Placeholder for date format fixes, e.g. replacing GETDATE() with CURRENT_TIMESTAMP()
        String sql = input.getCorrectedSql();
        if (sql.toUpperCase().contains("GETDATE()")) {
            String corrected = sql.replaceAll("(?i)GETDATE\\(\\)", "CURRENT_TIMESTAMP()");
            List<Change> changes = new ArrayList<>(input.getChanges());
            changes.add(Change.builder()
                    .category("FUNCTION")
                    .before(sql)
                    .after(corrected)
                    .reason("Replaced SQL Server GETDATE() with Snowflake CURRENT_TIMESTAMP()")
                    .build());
            List<String> explanations = new ArrayList<>(input.getExplanations());
            explanations.add("Fixed: Translated GETDATE() to CURRENT_TIMESTAMP()");
            return RectificationEngine.RectificationResult.builder()
                    .correctedSql(corrected)
                    .changes(changes)
                    .explanations(explanations)
                    .build();
        }
        return input;
    }

    private RectificationEngine.RectificationResult enforceClauseOrdering(RectificationEngine.RectificationResult input) {
        // Advanced token-based reordering is complex without a full AST rewrite.
        // For strictly formatted strings, we would split by keywords and sort.
        // Assuming the Regex fixes handle standard queries for this Simulation.
        return input;
    }


    private RectificationResult fixMissingCommasInSelect(String sql) {
        List<Change> changes = new ArrayList<>();
        List<String> explanations = new ArrayList<>();
        
        Pattern selectPattern = Pattern.compile("SELECT\\s+(.+?)\\s+FROM", Pattern.CASE_INSENSITIVE | Pattern.DOTALL);
        Matcher matcher = selectPattern.matcher(sql);
        
        if (matcher.find()) {
            String selectList = matcher.group(1).trim();
            String original = selectList;
            
            // Split by columns that are not already comma-separated
            // Look for patterns like: e.name d.department (missing comma)
            // Use tokenization to identify column expressions
            List<String> columns = new ArrayList<>();
            Pattern columnPattern = Pattern.compile("([\\w.]+(?:\\s+(?:AS|as)\\s+[\\w]+)?)");
            Matcher colMatcher = columnPattern.matcher(selectList);
            
            String testList = selectList;
            // Remove already-correct comma-separated items first
            String[] parts = selectList.split(",");
            StringBuilder fixed = new StringBuilder();
            
            for (int i = 0; i < parts.length; i++) {
                String part = parts[i].trim();
                // Check within this part for missing commas between identifiers
                Pattern twoIds = Pattern.compile("([\\w.]+)\\s+([\\w.]+)\\s*$");
                Matcher idMatch = twoIds.matcher(part);
                
                if (idMatch.find() && !part.contains("(") && !part.toUpperCase().contains("AS")) {
                    fixed.append(idMatch.group(1)).append(", ").append(idMatch.group(2));
                } else {
                    fixed.append(part);
                }
                
                if (i < parts.length - 1) {
                    fixed.append(", ");
                }
            }
            
            String fixedList = fixed.toString().trim();
            if (!fixedList.equals(original)) {
                String corrected = sql.replace(original, fixedList);
                
                Change change = Change.builder()
                        .category("SYNTAX")
                        .before(selectList)
                        .after(fixedList)
                        .reason("Added missing comma in SELECT list")
                        .build();
                changes.add(change);
                explanations.add("Fixed: Added missing comma between SELECT list columns");
                
                return RectificationResult.builder()
                        .correctedSql(corrected)
                        .changes(changes)
                        .explanations(explanations)
                        .build();
            }
        }
        
        return RectificationResult.builder()
                .correctedSql(sql)
                .changes(changes)
                .explanations(explanations)
                .build();
    }

    private RectificationResult fixJoinWithoutOn(String sql) {
        List<Change> changes = new ArrayList<>();
        List<String> explanations = new ArrayList<>();
        String corrected = sql;

        // Find JOIN with table alias but no ON clause
        Pattern joinNoOnPattern = Pattern.compile(
                "((?:LEFT|RIGHT|INNER|FULL)?\\s*JOIN\\s+[\\w.]+\\s+([\\w]+))(?=\\s+(?:WHERE|GROUP|ORDER|LIMIT|;|$))",
                Pattern.CASE_INSENSITIVE
        );
        
        Matcher joinMatcher = joinNoOnPattern.matcher(corrected);
        
        if (joinMatcher.find()) {
            String joinClause = joinMatcher.group(1);
            String alias = joinMatcher.group(2);
            
            // Look for WHERE clause
            Pattern wherePattern = Pattern.compile(
                    "WHERE\\s+(.+?)(?=GROUP|ORDER|LIMIT|;|$)",
                    Pattern.CASE_INSENSITIVE | Pattern.DOTALL
            );
            Matcher whereMatcher = wherePattern.matcher(corrected);
            
            if (whereMatcher.find()) {
                String whereContent = whereMatcher.group(1).trim();
                
                // Extract join predicate (e.g., e.dept_id = d.id)
                // Look for alias.col = alias.col pattern
                Pattern predPattern = Pattern.compile("([\\w.]+\\s*=\\s*[\\w.]+)");
                Matcher predMatcher = predPattern.matcher(whereContent);
                
                if (predMatcher.find()) {
                    String joinPredicate = predMatcher.group(1);
                    String joinClauseWithOn = joinClause + " ON " + joinPredicate;
                    
                    // Replace JOIN clause with JOIN...ON version
                    corrected = corrected.replace(joinClause, joinClauseWithOn);
                    
                    // Remove predicate from WHERE
                    String beforePred = whereContent.substring(0, predMatcher.start());
                    String afterPred = whereContent.substring(predMatcher.end());
                    String remainingWhere = (beforePred + afterPred).replaceAll("^\\s*(AND|OR)\\s+", "").replaceAll("\\s+(AND|OR)\\s+$", "").trim();
                    
                    if (remainingWhere.isEmpty()) {
                        // Remove entire WHERE clause
                        corrected = corrected.replaceAll("WHERE\\s+", "");
                    } else {
                        // Update WHERE with remaining conditions
                        corrected = corrected.replace("WHERE " + whereContent, "WHERE " + remainingWhere);
                    }
                    
                    Change change = Change.builder()
                            .category("JOIN")
                            .before(joinClause)
                            .after(joinClauseWithOn)
                            .reason("Moved join predicate from WHERE to JOIN ON clause")
                            .build();
                    changes.add(change);
                    explanations.add("Fixed: Moved join predicate '" + joinPredicate + "' from WHERE to JOIN ON clause");
                }
            }
        }
        
        return RectificationResult.builder()
                .correctedSql(corrected)
                .changes(changes)
                .explanations(explanations)
                .build();
    }

    private RectificationResult fixGroupByValidation(String sql) {
        List<Change> changes = new ArrayList<>();
        List<String> explanations = new ArrayList<>();
        String corrected = sql;

        if (!sql.toUpperCase().contains("GROUP BY")) {
            // Check if there are aggregates - if yes, GROUP BY is missing
            boolean hasAggregates = sql.toUpperCase().matches(".*(COUNT|SUM|AVG|MAX|MIN|LISTAGG|STDDEV|VARIANCE|KURTOSIS|SKEW)\\s*\\(.*");
            
            if (hasAggregates) {
                explanations.add("Warning: Query has aggregate functions but no GROUP BY clause");
            }
            
            return RectificationResult.builder()
                    .correctedSql(corrected)
                    .changes(changes)
                    .explanations(explanations)
                    .build();
        }

        // Extract SELECT columns
        Pattern selectPattern = Pattern.compile("SELECT\\s+(.+?)\\s+FROM", Pattern.CASE_INSENSITIVE | Pattern.DOTALL);
        Matcher selectMatcher = selectPattern.matcher(sql);
        
        // Extract GROUP BY columns
        Pattern groupByPattern = Pattern.compile("GROUP BY\\s+(.+?)(?:ORDER|LIMIT|HAVING|;|$)", Pattern.CASE_INSENSITIVE | Pattern.DOTALL);
        Matcher groupByMatcher = groupByPattern.matcher(sql);
        
        if (selectMatcher.find() && groupByMatcher.find()) {
            String selectList = selectMatcher.group(1).trim();
            String groupByList = groupByMatcher.group(1).trim();
            
            // Check if there are aggregates
            boolean hasAggregates = sql.toUpperCase().matches(".*(COUNT|SUM|AVG|MAX|MIN|LISTAGG|STDDEV|VARIANCE|KURTOSIS|SKEW)\\s*\\(.*");

            if (!hasAggregates) {
                // Remove unnecessary GROUP BY
                String before = corrected;
                corrected = corrected.replaceAll("(?i)\\s+GROUP BY\\s+.+?(?=ORDER|LIMIT|HAVING|;|$)", "");
                
                if (!before.equals(corrected)) {
                    Change change = Change.builder()
                            .category("GROUPBY")
                            .before(before)
                            .after(corrected)
                            .reason("Removed unnecessary GROUP BY (no aggregate functions present)")
                            .build();
                    changes.add(change);
                    explanations.add("Fixed: Removed GROUP BY clause because no aggregate functions are used");
                }
            } else {
                // Check if GROUP BY includes all non-aggregated SELECT columns
                // Parse selected columns (simple version - split by comma)
                String[] selectedCols = selectList.split(",");
                List<String> colsToGroup = new ArrayList<>();
                
                for (String col : selectedCols) {
                    col = col.trim();
                    // Skip alias definitions and aggregate functions
                    if (!col.toUpperCase().matches(".*(COUNT|SUM|AVG|MAX|MIN|LISTAGG|STDDEV|VARIANCE|KURTOSIS|SKEW|CASE|WHEN)\\s*\\(.*")) {
                        // Extract the actual column reference (before any AS clause)
                        String[] colParts = col.split("(?i)\\s+AS\\s+");
                        String actualCol = colParts[0].trim();
                        
                        if (!actualCol.isEmpty() && !actualCol.equals("*")) {
                            colsToGroup.add(actualCol);
                        }
                    }
                }
                
                // Check if GROUP BY includes these columns
                String groupByCols = groupByList.toLowerCase();
                boolean needsUpdate = false;
                for (String col : colsToGroup) {
                    if (!groupByCols.contains(col.toLowerCase())) {
                        needsUpdate = true;
                        break;
                    }
                }
                
                if (needsUpdate) {
                    String newGroupBy = String.join(", ", colsToGroup);
                    String before = corrected;
                    corrected = corrected.replaceAll("(?i)GROUP BY\\s+.+?(?=ORDER|LIMIT|HAVING|;|$)", "GROUP BY " + newGroupBy);
                    
                    Change change = Change.builder()
                            .category("GROUPBY")
                            .before("GROUP BY " + groupByList)
                            .after("GROUP BY " + newGroupBy)
                            .reason("Added missing non-aggregated columns to GROUP BY clause")
                            .build();
                    changes.add(change);
                    explanations.add("Fixed: Added columns " + colsToGroup + " to GROUP BY clause");
                }
            }
        }

        return RectificationResult.builder()
                .correctedSql(corrected)
                .changes(changes)
                .explanations(explanations)
                .build();
    }

    private RectificationResult fixSyntaxIssues(String sql) {
        List<Change> changes = new ArrayList<>();
        List<String> explanations = new ArrayList<>();
        String corrected = sql;

        // Check unmatched parentheses
        int openParens = countChar(corrected, '(');
        int closeParens = countChar(corrected, ')');
        if (openParens != closeParens) {
            explanations.add("Warning: Unmatched parentheses detected");
        }

        // Normalize trailing semicolon
        if (!corrected.trim().endsWith(";")) {
            corrected = corrected.trim() + ";";
        }

        return RectificationResult.builder()
                .correctedSql(corrected)
                .changes(changes)
                .explanations(explanations)
                .build();
    }

    // ============ STAGE C: Optimize ============
    private OptimizationResult stageCOptimize(String sql) {
        List<Change> changes = new ArrayList<>();
        List<String> explanations = new ArrayList<>();
        List<String> performanceReasons = new ArrayList<>();
        String optimized = sql;

        // Optimization 1: Push filters early
        OptimizationResult filterPush = optimizeFilterPushdown(optimized);
        optimized = filterPush.optimizedSql;
        changes.addAll(filterPush.changes);
        explanations.addAll(filterPush.explanations);
        performanceReasons.addAll(filterPush.performanceReasons);

        // Optimization 2: Avoid SELECT *
        if (optimized.toUpperCase().contains("SELECT *")) {
            explanations.add("Note: Using SELECT * - consider specifying explicit columns for better performance");
            performanceReasons.add("SELECT * scans all columns, potentially increasing I/O and spill risk");
        }

        // Optimization 3: Remove redundant DISTINCT with GROUP BY
        if (optimized.toUpperCase().contains("DISTINCT") && optimized.toUpperCase().contains("GROUP BY")) {
            String before = optimized;
            optimized = optimized.replaceAll("(?i)DISTINCT\\s+", "");
            
            if (!before.equals(optimized)) {
                Change change = Change.builder()
                        .category("STYLE")
                        .before(before)
                        .after(optimized)
                        .reason("Removed redundant DISTINCT with GROUP BY")
                        .build();
                changes.add(change);
                explanations.add("Optimization: Removed redundant DISTINCT (GROUP BY already ensures uniqueness)");
                performanceReasons.add("Eliminates redundant deduplication operation");
            }
        }

        // Optimization 4: Rewrite NOT IN to NOT EXISTS if possible
        if (optimized.toUpperCase().contains("NOT IN")) {
            explanations.add("Note: NOT IN used - verify it doesn't contain NULL values; consider NOT EXISTS for NULL-safety");
            performanceReasons.add("NOT IN can produce unexpected results with NULL values");
        }

        return OptimizationResult.builder()
                .optimizedSql(optimized)
                .changes(changes)
                .explanations(explanations)
                .performanceReasons(performanceReasons)
                .build();
    }

    private OptimizationResult optimizeFilterPushdown(String sql) {
        List<Change> changes = new ArrayList<>();
        List<String> explanations = new ArrayList<>();
        List<String> performanceReasons = new ArrayList<>();
        
        // Check if WHERE can be pushed before JOIN
        // This is a simplified heuristic
        
        return OptimizationResult.builder()
                .optimizedSql(sql)
                .changes(changes)
                .explanations(explanations)
                .performanceReasons(performanceReasons)
                .build();
    }

    // ============ STAGE D: Predict Performance ============
    private Predictions stageDPredictPerformance(String sql, QueryAnalyzerRequest request) {
        return performancePredictorService.predictPerformance(sql, request);
    }

    // ============ Risk Detection ============
    private List<RiskFlag> detectRiskFlags(String optimized, String corrected) {
        List<RiskFlag> flags = new ArrayList<>();
        String upper = optimized.toUpperCase();

        // Destructive/Write operations
        if (upper.matches("^\\s*(INSERT|UPDATE|DELETE|MERGE|TRUNCATE|DROP|ALTER|CREATE).*")) {
            flags.add(RiskFlag.builder()
                    .type("DESTRUCTIVE")
                    .severity("HIGH")
                    .message("Query contains write/destructive operation - execute with caution")
                    .build());
        }

        // Cross Join / Cartesian product
        if (upper.contains("CROSS JOIN")) {
            flags.add(RiskFlag.builder()
                    .type("CROSS_JOIN")
                    .severity("HIGH")
                    .message("CROSS JOIN detected - verify intent to avoid cartesian explosion")
                    .build());
        }

        // SELECT * risk
        if (upper.contains("SELECT *")) {
            flags.add(RiskFlag.builder()
                    .type("FULL_SCAN")
                    .severity("MEDIUM")
                    .message("SELECT * scans all columns - specify explicit columns for better performance")
                    .build());
        }

        // Missing WHERE on large joins
        if ((upper.contains("JOIN") && !upper.contains("WHERE")) && upper.split("JOIN").length > 2) {
            flags.add(RiskFlag.builder()
                    .type("MISSING_FILTER")
                    .severity("MEDIUM")
                    .message("Multiple JOINs without WHERE clause - verify no unintended cartesian products")
                    .build());
        }

        // Huge ORDER BY / LIMIT risk
        if (upper.contains("ORDER BY") && !upper.contains("LIMIT")) {
            flags.add(RiskFlag.builder()
                    .type("HUGE_SORT")
                    .severity("MEDIUM")
                    .message("ORDER BY without LIMIT - sorting entire result set may cause spills")
                    .build());
        }

        return flags;
    }

    // ============ Helper Methods ============
    private int countChar(String s, char c) {
        return (int) s.chars().filter(ch -> ch == c).count();
    }

    // ============ Inner Classes ============
    @lombok.Data
    @lombok.Builder
    private static class RectificationResult {
        private String correctedSql;
        private List<Change> changes;
        private List<String> explanations;
    }

    @lombok.Data
    @lombok.Builder
    private static class OptimizationResult {
        private String optimizedSql;
        private List<Change> changes;
        private List<String> explanations;
        private List<String> performanceReasons;
    }
}
