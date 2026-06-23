package com.example.aitraining.service;

import com.example.aitraining.domain.Dataset;
import com.example.aitraining.domain.FeatureSet;
import com.example.aitraining.dto.FeatureSetRequest;
import com.example.aitraining.exception.ResourceNotFoundException;
import com.example.aitraining.repository.FeatureSetRepository;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class FeatureSetService {

    private final DatasetService datasetService;
    private final FeatureEngineeringService featureEngineeringService;
    private final FeatureSetRepository featureSetRepository;
    private final ObjectMapper objectMapper;

    @Transactional
    public FeatureSet create(FeatureSetRequest request) {
        Dataset dataset = datasetService.getOrThrow(request.getDatasetId());

        List<Map<String, Object>> rawRows = readJsonRows(dataset.getRawDataJson());

        List<FeatureEngineeringService.RawStep> rawSteps = request.getTransformations() == null
                ? List.of()
                : request.getTransformations().stream()
                    .map(t -> new FeatureEngineeringService.RawStep(t.getColumn(), t.getType()))
                    .toList();

        List<FittedTransformStep> fittedPipeline = featureEngineeringService.fit(rawRows, rawSteps);
        List<Map<String, Object>> transformedRows =
                featureEngineeringService.apply(rawRows, fittedPipeline, request.getTargetColumn());

        try {
            FeatureSet featureSet = FeatureSet.builder()
                    .datasetId(dataset.getId())
                    .name(request.getName())
                    .targetColumn(request.getTargetColumn())
                    .featureColumnsJson(objectMapper.writeValueAsString(request.getFeatureColumns()))
                    .fittedPipelineJson(objectMapper.writeValueAsString(fittedPipeline))
                    .transformedDataJson(objectMapper.writeValueAsString(transformedRows))
                    .build();
            return featureSetRepository.save(featureSet);
        } catch (Exception e) {
            throw new RuntimeException("Failed to persist feature set", e);
        }
    }

    public FeatureSet getOrThrow(Long id) {
        return featureSetRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Feature set not found: " + id));
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> readJsonRows(String json) {
        try {
            return objectMapper.readValue(json, new TypeReference<List<Map<String, Object>>>() {});
        } catch (Exception e) {
            throw new RuntimeException("Failed to parse dataset rows", e);
        }
    }
}
