package com.dbiq.agents.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class QueryAnalyzerRequest {
    private String sql;
    private String mode; // RECTIFY | OPTIMIZE | PREDICT | ALL
    private String dialect; // Default: snowflake
    private String warehouse;
    private String database;
    private String schema;
    private String userRole; // USER | DBA | ADMIN
    private Map<String, Object> metadata; // Optional table/column metadata
}
