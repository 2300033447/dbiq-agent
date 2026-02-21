package com.dbiq.agents.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AiPredictResponse {
    private String runtimeCategory; // FAST, MEDIUM, SLOW
    private String scanSizeCategory; // SMALL, MEDIUM, LARGE, MASSIVE
    private double spillRiskProbability; // 0.0 to 1.0
    private double estimatedCredits;
    private String modelVersion;
}
