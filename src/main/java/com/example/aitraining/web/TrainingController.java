package com.example.aitraining.web;

import com.example.aitraining.domain.MetricRecord;
import com.example.aitraining.domain.TrainingRun;
import com.example.aitraining.dto.TrainingRunRequest;
import com.example.aitraining.service.TrainingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/training-runs")
@RequiredArgsConstructor
@Tag(name = "Training", description = "Submit and monitor model training runs")
public class TrainingController {

    private final TrainingService trainingService;

    @PostMapping
    @Operation(summary = "Submit a training run. Returns immediately with status PENDING; training runs asynchronously.")
    public ResponseEntity<TrainingRun> submit(@Valid @RequestBody TrainingRunRequest request) {
        TrainingRun run = trainingService.submit(request);
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(run);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Poll the status of a training run (PENDING/RUNNING/COMPLETED/FAILED)")
    public ResponseEntity<TrainingRun> get(@PathVariable Long id) {
        return ResponseEntity.ok(trainingService.getOrThrow(id));
    }

    @GetMapping("/{id}/metrics")
    @Operation(summary = "Per-epoch metric history for a training run, e.g. for plotting a live loss curve")
    public ResponseEntity<List<MetricRecord>> metrics(@PathVariable Long id) {
        return ResponseEntity.ok(trainingService.getMetrics(id));
    }
}
