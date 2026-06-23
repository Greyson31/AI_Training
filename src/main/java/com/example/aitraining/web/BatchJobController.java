package com.example.aitraining.web;

import com.example.aitraining.domain.BatchJob;
import com.example.aitraining.dto.BatchInferenceRequest;
import com.example.aitraining.service.BatchJobService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * Submit-now, poll-later batch scoring for large record sets. Scoring runs on a dedicated
 * bounded thread pool (see AsyncConfig.batchJobExecutor / BatchJobExecutionService) so it never
 * ties up an HTTP request thread.
 */
@RestController
@RequestMapping("/api/v1/batch-jobs")
@RequiredArgsConstructor
@Tag(name = "Batch Jobs", description = "Submit and poll asynchronous batch scoring jobs")
public class BatchJobController {

    private final BatchJobService batchJobService;

    @PostMapping
    @Operation(summary = "Submit a batch of records for scoring. Returns immediately with status PENDING; scoring runs asynchronously.")
    public ResponseEntity<BatchJob> submit(@Valid @RequestBody BatchInferenceRequest request) {
        BatchJob job = batchJobService.submit(request.getRecords());
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(job);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Poll the status of a batch job (PENDING/RUNNING/COMPLETED/FAILED). Once COMPLETED, resultDataJson holds the predictions.")
    public ResponseEntity<BatchJob> get(@PathVariable Long id) {
        return ResponseEntity.ok(batchJobService.getOrThrow(id));
    }
}
