package com.example.aitraining.web;

import com.example.aitraining.domain.FeatureSet;
import com.example.aitraining.dto.FeatureSetRequest;
import com.example.aitraining.service.FeatureSetService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/feature-sets")
@RequiredArgsConstructor
@Tag(name = "Feature Engineering", description = "Fit and apply reproducible feature transformation pipelines")
public class FeatureSetController {

    private final FeatureSetService featureSetService;

    @PostMapping
    @Operation(summary = "Fit a transformation pipeline against a dataset and produce a FeatureSet")
    public ResponseEntity<FeatureSet> create(@Valid @RequestBody FeatureSetRequest request) {
        FeatureSet created = featureSetService.create(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping("/{id}")
    public ResponseEntity<FeatureSet> get(@PathVariable Long id) {
        return ResponseEntity.ok(featureSetService.getOrThrow(id));
    }
}
