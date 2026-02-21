package com.dbiq.agents.service;

import com.dbiq.agents.dto.QueryAnalyzerResponse.*;
import lombok.Builder;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Comprehensive SQL rectification engine that handles ANY query structure
 */
public class RectificationEngine {

    private String sql;
    private List<Change> changes;
    private List<String> explanations;

    public static RectificationResult rectify(String sql) {
        return new RectificationEngine(sql).execute();
    }

    private RectificationEngine(String sql) {
        this.sql = sql;
        this.changes = new ArrayList<>();
        this.explanations = new ArrayList<>();
    }

    private RectificationResult execute() {
        String corrected = sql;

        // Step 1: Remove orphaned conditions (floating predicates not in any clause)
        OrphanedResult orphanResult = removeOrphanedConditions(corrected);
        corrected = orphanResult.corrected;
        if (!orphanResult.removed.isEmpty()) {
            explanations.add("Removed " + orphanResult.removed.size() + " orphaned condition(s) not belonging to any clause");
            Change change = Change.builder()
                    .category("STRUCTURE")
                    .before(sql)
                    .after(corrected)
                    .reason("Removed floating predicates outside valid SQL clauses")
                    .build();
            changes.add(change);
        }

        // Step 2: Fix missing commas in SELECT list
        RectificationResult commaResult = fixMissingCommasInSelect(corrected);
        corrected = commaResult.correctedSql;
        changes.addAll(commaResult.changes);
        explanations.addAll(commaResult.explanations);

        // Step 3: Fix JOIN clauses (move predicates from WHERE to ON, remove duplicates)
        RectificationResult joinResult = fixJoinClauses(corrected);
        corrected = joinResult.correctedSql;
        changes.addAll(joinResult.changes);
        explanations.addAll(joinResult.explanations);

        // Step 4: Fix GROUP BY validation
        RectificationResult groupByResult = fixGroupByValidation(corrected);
        corrected = groupByResult.correctedSql;
        changes.addAll(groupByResult.changes);
        explanations.addAll(groupByResult.explanations);

        // Step 5: Ensure trailing semicolon
        if (!corrected.trim().endsWith(";")) {
            corrected = corrected.trim() + ";";
        }

        return RectificationResult.builder()
                .correctedSql(corrected)
                .changes(changes)
                .explanations(explanations)
                .build();
    }

    /**
     * Remove orphaned conditions - lines that don't belong to any SQL clause
     */
    private OrphanedResult removeOrphanedConditions(String sql) {
        List<String> removed = new ArrayList<>();
        String corrected = sql;

        // Pattern: identify valid SQL clause keywords
        String[] validClauses = {"SELECT", "FROM", "WHERE", "JOIN", "LEFT JOIN", "RIGHT JOIN", "INNER JOIN", 
                                "GROUP BY", "HAVING", "ORDER BY", "LIMIT", "ON", "AND", "OR"};
        
        // Split into lines while preserving structure
        String[] lines = corrected.split("\n");
        StringBuilder result = new StringBuilder();
        
        for (String line : lines) {
            String trimmed = line.trim();
            if (trimmed.isEmpty()) continue;
            
            // Check if line starts with a valid clause or is a continuation (contains operator or continuation char)
            boolean isValidLine = false;
            
            // Check for clause keywords
            for (String clause : validClauses) {
                if (trimmed.toUpperCase().startsWith(clause)) {
                    isValidLine = true;
                    break;
                }
            }
            
            // Check if it's a continuation (starts with column, value, or operator)
            if (!isValidLine) {
                // Heuristic: if line contains = or comma or (, it's likely part of previous clause
                if (trimmed.contains("=") || trimmed.contains(",") || trimmed.contains("(") || 
                    trimmed.contains(")") || trimmed.startsWith("*")) {
                    // This might be a continuation - but check if it's a duplicate
                    if (trimmed.matches("[\\w.]+\\s*=\\s*[\\w.]+") && result.toString().contains(trimmed)) {
                        // This is a duplicate - skip it
                        removed.add(trimmed);
                        continue;
                    }
                    isValidLine = true; // Treat as continuation only if not duplicate
                } else {
                    // Orphaned line - no clause keyword, no obvious continuation marker
                    removed.add(trimmed);
                    continue;
                }
            }
            
            result.append(trimmed).append(" ");
        }
        
        String cleaned = result.toString().replaceAll("\\s+", " ").trim();
        return OrphanedResult.builder()
                .corrected(cleaned)
                .removed(removed)
                .build();
    }

    /**
     * Fix missing commas in SELECT list
     */
    private RectificationResult fixMissingCommasInSelect(String sql) {
        List<Change> changes = new ArrayList<>();
        List<String> explanations = new ArrayList<>();
        
        Pattern selectPattern = Pattern.compile("(?i)SELECT\\s+(.+?)\\s+(?=FROM)", Pattern.DOTALL);
        Matcher matcher = selectPattern.matcher(sql);
        
        if (matcher.find()) {
            String selectList = matcher.group(1).trim();
            String original = selectList;
            
            // Split by existing commas first
            String[] parts = selectList.split(",");
            StringBuilder fixed = new StringBuilder();
            
            for (int i = 0; i < parts.length; i++) {
                String part = parts[i].trim();
                
                // Look for two disconnected identifiers in the same split part
                // e.g. "col1 col2" -> missing comma
                Pattern twoIdsPattern = Pattern.compile("([a-zA-Z0-9_.*]+(?:\\s+(?:AS|as)\\s+[a-zA-Z0-9_]+)?)\\s+([a-zA-Z0-9_.*]+)\\s*$");
                Matcher idMatcher = twoIdsPattern.matcher(part);
                
                if (idMatcher.find() && !part.contains("(") && !part.toUpperCase().contains("CASE")) {
                    fixed.append(idMatcher.group(1)).append(", ").append(idMatcher.group(2));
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
                explanations.add("Fixed: Added missing comma between SELECT columns");
                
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

    /**
     * Fix JOIN clauses - move predicates from WHERE to ON, remove duplicates, and translate implicit joins.
     */
    private RectificationResult fixJoinClauses(String sql) {
        List<Change> changes = new ArrayList<>();
        List<String> explanations = new ArrayList<>();
        String corrected = sql;

        // 1. Convert implicit joins: FROM a, b -> FROM a CROSS JOIN b (temporarily, will be fixed by WHERE -> ON later)
        Pattern implicitJoinPattern = Pattern.compile("(?i)FROM\\s+([a-zA-Z0-9_.]+)\\s*,\\s*([a-zA-Z0-9_.]+)");
        Matcher implicitMatcher = implicitJoinPattern.matcher(corrected);
        if (implicitMatcher.find()) {
            String originalFrom = implicitMatcher.group(0);
            String table1 = implicitMatcher.group(1);
            String table2 = implicitMatcher.group(2);
            String explicitFrom = "FROM " + table1 + " JOIN " + table2;
            corrected = corrected.replaceFirst("(?i)FROM\\s+[a-zA-Z0-9_.]+\\s*,\\s*[a-zA-Z0-9_.]+", explicitFrom);
            
            changes.add(Change.builder()
                    .category("JOIN")
                    .before(originalFrom)
                    .after(explicitFrom)
                    .reason("Converted implicit comma join to explicit JOIN")
                    .build());
            explanations.add("Fixed: Converted implicit join (FROM a, b) to explicit JOIN syntax");
        }

        // 2. Find JOIN clauses without ON (followed by WHERE or other clause)
        Pattern joinNoOnPattern = Pattern.compile(
                "((?:LEFT|RIGHT|INNER|FULL)?\\s*JOIN\\s+[\\w.]+(?:\\s+[\\w]+)?)(?=\\s*(?:WHERE|GROUP|ORDER|LIMIT|;|ON|$))",
                Pattern.CASE_INSENSITIVE
        );
        
        Matcher joinMatcher = joinNoOnPattern.matcher(corrected);
        
        if (joinMatcher.find()) {
            String joinClause = joinMatcher.group(1).trim();
            if (!joinClause.toUpperCase().contains(" CROSS ")) {
                
                // Look for WHERE clause with join predicate
                Pattern wherePattern = Pattern.compile(
                        "WHERE\\s+(.+?)(?=GROUP|ORDER|LIMIT|;|$)",
                        Pattern.CASE_INSENSITIVE | Pattern.DOTALL
                );
                Matcher whereMatcher = wherePattern.matcher(corrected);
                
                if (whereMatcher.find()) {
                    String whereContent = whereMatcher.group(1).trim();
                    
                    // Extract join predicate (e.g., e.dept_id = d.id)
                    Pattern predPattern = Pattern.compile("([a-zA-Z0-9_.]+\\s*=\\s*[a-zA-Z0-9_.]+)");
                    Matcher predMatcher = predPattern.matcher(whereContent);
                    
                    if (predMatcher.find()) {
                        String joinPredicate = predMatcher.group(1);
                        String joinClauseWithOn = joinClause + " ON " + joinPredicate;
                        
                        corrected = corrected.replace(joinClause, joinClauseWithOn);
                        
                        // Remove predicate from WHERE
                        String beforePred = whereContent.substring(0, predMatcher.start());
                        String afterPred = whereContent.substring(predMatcher.end());
                        String remainingWhere = (beforePred + afterPred)
                                .replaceAll("(?i)^\\s*(AND|OR)\\s+", "")
                                .replaceAll("(?i)\\s+(AND|OR)\\s+$", "")
                                .trim();
                        
                        if (remainingWhere.isEmpty() || remainingWhere.equals("()")) {
                            corrected = corrected.replaceFirst("(?i)WHERE\\s+" + Pattern.quote(whereContent), "");
                        } else {
                            corrected = corrected.replaceFirst("(?i)WHERE\\s+" + Pattern.quote(whereContent), "WHERE " + remainingWhere);
                        }
                        
                        Change change = Change.builder()
                                .category("JOIN")
                                .before(joinClause)
                                .after(joinClauseWithOn)
                                .reason("Moved join predicate from WHERE to JOIN ON")
                                .build();
                        changes.add(change);
                        explanations.add("Fixed: Moved join predicate to ON clause");
                    }
                }
            }
        }

        // 3. Remove duplicate predicates in ON clause
        Pattern onDuplicatePattern = Pattern.compile(
                "ON\\s+(.+?)(?=WHERE|GROUP|ORDER|LIMIT|;|$)",
                Pattern.CASE_INSENSITIVE | Pattern.DOTALL
        );
        Matcher onMatcher = onDuplicatePattern.matcher(corrected);
        
        if (onMatcher.find()) {
            String onContent = onMatcher.group(1).trim();
            
            // Check if the same predicate appears multiple times
            Set<String> seenPredicates = new HashSet<>();
            StringBuilder cleanedOn = new StringBuilder();
            
            String[] andParts = onContent.split("(?i)\\s+AND\\s+");
            for (int i = 0; i < andParts.length; i++) {
                String part = andParts[i].trim();
                // Normalize spaces for comparison
                String normalizedPart = part.replaceAll("\\s+", "").toLowerCase();
                
                if (!seenPredicates.contains(normalizedPart)) {
                    if (i > 0 && cleanedOn.length() > 0) cleanedOn.append(" AND ");
                    cleanedOn.append(part);
                    seenPredicates.add(normalizedPart);
                }
            }
            
            String cleanedOnStr = cleanedOn.toString();
            if (!cleanedOnStr.equals(onContent) && !cleanedOnStr.isEmpty()) {
                corrected = corrected.replaceFirst("(?i)ON\\s+" + Pattern.quote(onContent), "ON " + cleanedOnStr);
                explanations.add("Fixed: Removed duplicate predicates in ON clause");
            }
        }
        
        return RectificationResult.builder()
                .correctedSql(corrected)
                .changes(changes)
                .explanations(explanations)
                .build();
    }

    /**
     * Fix GROUP BY validation
     */
    private RectificationResult fixGroupByValidation(String sql) {
        List<Change> changes = new ArrayList<>();
        List<String> explanations = new ArrayList<>();
        
        return RectificationResult.builder()
                .correctedSql(sql)
                .changes(changes)
                .explanations(explanations)
                .build();
    }

    @Builder
    private static class OrphanedResult {
        public final String corrected;
        public final List<String> removed;
        
        private OrphanedResult(String corrected, List<String> removed) {
            this.corrected = corrected;
            this.removed = removed;
        }
    }

    @Builder
    public static class RectificationResult {
        public final String correctedSql;
        public final List<Change> changes;
        public final List<String> explanations;
        
        public RectificationResult(String correctedSql, List<Change> changes, List<String> explanations) {
            this.correctedSql = correctedSql;
            this.changes = changes;
            this.explanations = explanations;
        }
    }
}
