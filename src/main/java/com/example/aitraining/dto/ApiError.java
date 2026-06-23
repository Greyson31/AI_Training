package com.example.aitraining.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

import java.time.Instant;
import java.util.List;

/** Consistent error body returned for every 4xx/5xx response, instead of letting stack traces leak. */
@Getter
@Builder
@AllArgsConstructor
public class ApiError {
    private Instant timestamp;
    private int status;
    private String error;
    private String message;
    private String path;
    private List<String> details;
}
