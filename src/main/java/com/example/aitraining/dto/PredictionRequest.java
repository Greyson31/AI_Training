package com.example.aitraining.dto;

import jakarta.validation.constraints.NotEmpty;
import lombok.Getter;
import lombok.Setter;

import java.util.Map;

@Getter
@Setter
public class PredictionRequest {

    @NotEmpty(message = "features must contain at least one key/value pair")
    private Map<String, Object> features; // raw, untransformed feature values keyed by column name
}
