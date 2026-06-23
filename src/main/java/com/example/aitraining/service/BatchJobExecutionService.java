package com.example.aitraining.service;

import com.example.aitraining.domain.BatchJob;
import com.example.aitraining.domain.BatchJobStatus;
import com.example.aitraining.dto.PredictionResponse;
import com.example.aitraining.repository.BatchJobRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.Map;

/** Runs batch scoring on the "batchJobExecutor" pool (see AsyncConfig), off the request thread. */
@Service
@RequiredArgsConstructor
public class BatchJobExecutionService {

    private static final Logger log = LoggerFactory.getLogger(BatchJobExecutionService.class);

    private final BatchJobRepository batchJobRepository;
    private final InferenceService inferenceService;
    private final ObjectMapper objectMapper;

    @Async("batchJobExecutor")
    public void runAsync(Long jobId, List<Map<String, Object>> records) {
        BatchJob job = batchJobRepository.findById(jobId).orElseThrow();
        job.setStatus(BatchJobStatus.RUNNING);
        batchJobRepository.save(job);
        log.info("Batch job {} started ({} records)", jobId, records.size());

        try {
            List<PredictionResponse> results = inferenceService.predictBatch(records);

            job.setResultDataJson(objectMapper.writeValueAsString(results));
            job.setProcessedRecords(results.size());
            job.setStatus(BatchJobStatus.COMPLETED);
            job.setCompletedAt(Instant.now());
            batchJobRepository.save(job);
            log.info("Batch job {} completed", jobId);

        } catch (Exception e) {
            log.error("Batch job {} failed", jobId, e);
            job.setStatus(BatchJobStatus.FAILED);
            job.setErrorMessage(e.getMessage());
            job.setCompletedAt(Instant.now());
            batchJobRepository.save(job);
        }
    }
}
