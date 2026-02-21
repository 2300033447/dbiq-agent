package com.dbiq.agents.dto;

import lombok.Data;

@Data
public class AiFeedbackRequest {
    private String originalSql;
    private String acceptedSql;
    private Integer rating; // 1-5
    private String notes;
}
