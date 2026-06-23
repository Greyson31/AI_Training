package com.example.aitraining.service;

import com.example.aitraining.domain.Dataset;
import com.example.aitraining.dto.DatasetUploadRequest;
import com.example.aitraining.exception.ResourceNotFoundException;
import com.example.aitraining.repository.DatasetRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class DatasetService {

    private final DatasetRepository datasetRepository;
    private final ObjectMapper objectMapper;

    @Transactional
    public Dataset upload(DatasetUploadRequest request) {
        try {
            String rawJson = objectMapper.writeValueAsString(request.getRows());
            Dataset dataset = Dataset.builder()
                    .name(request.getName())
                    .description(request.getDescription())
                    .rawDataJson(rawJson)
                    .rowCount(request.getRows().size())
                    .build();
            return datasetRepository.save(dataset);
        } catch (Exception e) {
            throw new RuntimeException("Failed to serialize dataset rows", e);
        }
    }

    public Dataset getOrThrow(Long id) {
        return datasetRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Dataset not found: " + id));
    }
}
