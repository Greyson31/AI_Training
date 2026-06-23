package com.example.aitraining.web;

import com.example.aitraining.domain.ModelVersion;
import com.example.aitraining.service.ModelRegistryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/models")
@RequiredArgsConstructor
@Tag(name = "Model Registry", description = "Browse trained model versions and promote/retire them")
public class ModelController {

    private final ModelRegistryService modelRegistryService;

    @GetMapping
    public ResponseEntity<List<ModelVersion>> list() {
        return ResponseEntity.ok(modelRegistryService.list());
    }

    @GetMapping("/{id}")
    public ResponseEntity<ModelVersion> get(@PathVariable Long id) {
        return ResponseEntity.ok(modelRegistryService.getOrThrow(id));
    }

    @PostMapping("/{id}/activate")
    @Operation(summary = "Promote this model version to ACTIVE (serves all future predictions); archives the previous active version")
    public ResponseEntity<ModelVersion> activate(@PathVariable Long id) {
        return ResponseEntity.ok(modelRegistryService.activate(id));
    }

    @PostMapping("/{id}/archive")
    public ResponseEntity<ModelVersion> archive(@PathVariable Long id) {
        return ResponseEntity.ok(modelRegistryService.archive(id));
    }
}
