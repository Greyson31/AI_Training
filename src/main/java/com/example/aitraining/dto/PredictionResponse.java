package com.example.aitraining.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
@AllArgsConstructor
public class PredictionResponse {
    private Long modelVersionId;
    private double prediction;
    private Double probability; // populated for classification models, null for regression
}
