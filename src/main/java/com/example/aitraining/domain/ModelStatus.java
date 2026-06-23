package com.example.aitraining.domain;

/**
 * STAGED   - trained, available, not yet serving live traffic
 * ACTIVE   - currently serving predictions for InferenceService
 * ARCHIVED - retired, kept for audit/rollback
 */
public enum ModelStatus {
    STAGED,
    ACTIVE,
    ARCHIVED
}
