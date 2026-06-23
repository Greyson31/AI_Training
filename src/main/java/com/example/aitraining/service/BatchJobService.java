package com.example.aitraining.service;

import com.example.aitraining.domain.BatchJob;
import com.example.aitraining.domain.BatchJobStatus;
import com.example.aitraining.exception.ResourceNotFoundException;
import com.example.aitraining.repository.BatchJobRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

/**
 * Submit-now, fetch-results-later batch scoring. This is the "batch jobs" half of "integrate
 * trained models into applications (APIs or batch jobs)": a client hands over a list of records,
 * gets a jobId back immediately, and the actual scoring happens on a background pool
 * (see {@link BatchJobExecutionService}) so a 50,000-row batch doesn't block an HTTP connection.
 */
@Service
@RequiredArgsConstructor
public class BatchJobService {

    private final BatchJobRepository batchJobRepository;
    private final BatchJobExecutionService batchJobExecutionService;

    public BatchJob submit(List<Map<String, Object>> records) {
        BatchJob job = BatchJob.builder()
                .status(BatchJobStatus.PENDING)
                .totalRecords(records.size())
                .processedRecords(0)
                .build();
        job = batchJobRepository.save(job);

        // separate bean, same reason as TrainingService -> TrainingExecutionService:
        // @Async only works through Spring's proxy
        batchJobExecutionService.runAsync(job.getId(), records);
        return job;
    }

    public BatchJob getOrThrow(Long id) {
        return batchJobRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Batch job not found: " + id));
    }
}
