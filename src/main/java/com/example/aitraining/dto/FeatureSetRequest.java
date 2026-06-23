package com.example.aitraining.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
public class FeatureSetRequest {

    @NotNull
    private Long datasetId;

    @NotBlank
    private String name;

    @NotBlank
    private String targetColumn;

    @NotEmpty
    private List<String> featureColumns;

    @Valid
    private List<TransformStepRequest> transformations;
}
