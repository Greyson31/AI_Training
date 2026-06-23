package com.example.aitraining.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

import java.util.Map;

@Getter
@Setter
public class TrainingRunRequest {

    @NotNull
    private Long featureSetId;

    @NotNull
    private String algorithm; // LINEAR_REGRESSION | LOGISTIC_REGRESSION

    private Map<String, Object> hyperparameters;
}
