-- Schema for ai-training-backend, matching the JPA entities under com.example.aitraining.domain.
-- Applied automatically by Flyway when running with the "prod" profile (see application.yml).
-- Safe to run manually with psql against a fresh database if you'd rather not use Flyway.
--
-- Notes on type choices (these match what Hibernate 6 expects on Postgres - ddl-auto:validate
-- will fail at startup if they drift):
--   - All free-text/JSON fields use TEXT (not VARCHAR(n)) and the entities declare
--     columnDefinition = "TEXT" explicitly, rather than @Lob - a @Lob String maps to JDBC CLOB,
--     which Hibernate resolves to Postgres' "oid" large-object type, not "text".
--   - Enum columns (algorithm, status) are VARCHAR(255), Hibernate's default length for
--     @Enumerated(EnumType.STRING) columns with no explicit @Column(length=...).
--   - Instant columns are TIMESTAMP WITH TIME ZONE - Hibernate 6 maps java.time.Instant to
--     timestamptz on Postgres, not plain timestamp.

CREATE TABLE datasets (
    id            BIGSERIAL PRIMARY KEY,
    name          VARCHAR(255) NOT NULL,
    description   VARCHAR(255),
    raw_data_json TEXT                     NOT NULL,
    row_count     INTEGER                  NOT NULL,
    created_at    TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE TABLE feature_sets (
    id                     BIGSERIAL PRIMARY KEY,
    dataset_id             BIGINT       NOT NULL,
    name                   VARCHAR(255) NOT NULL,
    target_column          VARCHAR(255) NOT NULL,
    feature_columns_json   TEXT                     NOT NULL,
    fitted_pipeline_json   TEXT                     NOT NULL,
    transformed_data_json  TEXT                     NOT NULL,
    created_at             TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE TABLE training_runs (
    id                     BIGSERIAL PRIMARY KEY,
    feature_set_id         BIGINT       NOT NULL,
    algorithm              VARCHAR(255) NOT NULL,
    hyperparameters_json   TEXT                     NOT NULL,
    status                 VARCHAR(255) NOT NULL,
    final_metrics_json     TEXT,
    error_message          TEXT,
    model_version_id       BIGINT,
    created_at             TIMESTAMP WITH TIME ZONE NOT NULL,
    started_at             TIMESTAMP WITH TIME ZONE,
    completed_at           TIMESTAMP WITH TIME ZONE
);

CREATE TABLE metric_records (
    id               BIGSERIAL PRIMARY KEY,
    training_run_id  BIGINT                   NOT NULL,
    epoch            INTEGER                  NOT NULL,
    metric_name      VARCHAR(255)             NOT NULL,
    metric_value     DOUBLE PRECISION         NOT NULL,
    recorded_at      TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE INDEX idx_metric_run ON metric_records (training_run_id);

CREATE TABLE model_versions (
    id                    BIGSERIAL PRIMARY KEY,
    training_run_id       BIGINT       NOT NULL,
    feature_set_id        BIGINT       NOT NULL,
    algorithm             VARCHAR(255) NOT NULL,
    artifact_json         TEXT                     NOT NULL,
    fitted_pipeline_json  TEXT                     NOT NULL,
    final_metrics_json    TEXT,
    status                VARCHAR(255) NOT NULL,
    created_at            TIMESTAMP WITH TIME ZONE NOT NULL,
    activated_at          TIMESTAMP WITH TIME ZONE
);

CREATE TABLE batch_jobs (
    id                  BIGSERIAL PRIMARY KEY,
    status              VARCHAR(255) NOT NULL,
    total_records       INTEGER      NOT NULL,
    processed_records   INTEGER      NOT NULL,
    result_data_json    TEXT,
    error_message       TEXT,
    submitted_at        TIMESTAMP WITH TIME ZONE NOT NULL,
    completed_at        TIMESTAMP WITH TIME ZONE
);
