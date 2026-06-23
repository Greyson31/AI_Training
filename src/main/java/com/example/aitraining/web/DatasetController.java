package com.example.aitraining.web;

import com.example.aitraining.domain.Dataset;
import com.example.aitraining.dto.DatasetUploadRequest;
import com.example.aitraining.service.DatasetService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/datasets")
@RequiredArgsConstructor
@Tag(name = "Datasets", description = "Upload raw tabular data for use in feature engineering")
public class DatasetController {

    private final DatasetService datasetService;

    @PostMapping
    @Operation(summary = "Upload a dataset (list of row objects)")
    public ResponseEntity<Dataset> upload(@Valid @RequestBody DatasetUploadRequest request) {
        Dataset created = datasetService.upload(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping("/{id}")
    public ResponseEntity<Dataset> get(@PathVariable Long id) {
        return ResponseEntity.ok(datasetService.getOrThrow(id));
    }
}
