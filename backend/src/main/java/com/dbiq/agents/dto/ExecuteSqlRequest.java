package com.dbiq.agents.dto;

import lombok.Data;

@Data
public class ExecuteSqlRequest {
    private Long connectionId;
    private String sql;
    private boolean dryRun = true;
}
