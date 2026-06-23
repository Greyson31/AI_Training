package com.example.aitraining.web;

import com.example.aitraining.dto.BatchInferenceRequest;
import com.example.aitraining.dto.PredictionRequest;
import com.example.aitraining.dto.PredictionResponse;
import com.example.aitraining.service.InferenceService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Synchronous, low-latency inference against whichever ModelVersion is currently ACTIVE.
 * This is the "APIs" half of "integrate trained models into applications (APIs or batch jobs)" -
 * for offline/large-volume scoring see BatchJobController instead.
 */
@RestController
@RequestMapping("/api/v1/predict")
@RequiredArgsConstructor
@Tag(name = "Inference", description = "Synchronous online predictions against the active model")
public class InferenceController {

    private final InferenceService inferenceService;

    @PostMapping
    @Operation(summary = "Score a single record against the currently active model")
    public ResponseEntity<PredictionResponse> predict(@Valid @RequestBody PredictionRequest request) {
        return ResponseEntity.ok(inferenceService.predict(request.getFeatures()));
    }

    @PostMapping("/batch")
    @Operation(summary = "Score a small list of records synchronously (low volume; for large volumes use /api/v1/batch-jobs instead)")
    public ResponseEntity<List<PredictionResponse>> predictBatch(@Valid @RequestBody BatchInferenceRequest request) {
        return ResponseEntity.ok(inferenceService.predictBatch(request.getRecords()));
    }
}
