package com.dbiq.agents.dto;

import lombok.Data;

@Data
public class AiAnalyzeRequest {
    private String sql;
    private String mode; // RECTIFY, OPTIMIZE, BOTH
    private String database;
    private String schema;
    private String warehouse;
}
