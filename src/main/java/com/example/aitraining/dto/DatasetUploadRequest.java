package com.example.aitraining.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import lombok.Getter;
import lombok.Setter;

import java.util.List;
import java.util.Map;

@Getter
@Setter
public class DatasetUploadRequest {

    @NotBlank
    private String name;

    private String description;

    @NotEmpty(message = "rows must contain at least one record")
    private List<Map<String, Object>> rows;
}
