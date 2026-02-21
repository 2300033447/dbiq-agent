package com.dbiq.agents.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AiPredictRequest {
    private String sql;
    private String database;
    private String schema;
    private String warehouse;
}
