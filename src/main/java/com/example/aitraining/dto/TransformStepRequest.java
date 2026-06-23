package com.example.aitraining.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class TransformStepRequest {

    @NotBlank
    private String column;

    @NotBlank
    private String type; // STANDARDIZE | MIN_MAX | MEAN_FILL | ONE_HOT
}
