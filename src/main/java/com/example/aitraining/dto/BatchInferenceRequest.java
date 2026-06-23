package com.example.aitraining.dto;

import jakarta.validation.constraints.NotEmpty;
import lombok.Getter;
import lombok.Setter;

import java.util.List;
import java.util.Map;

@Getter
@Setter
public class BatchInferenceRequest {

    @NotEmpty
    private List<Map<String, Object>> records;
}
