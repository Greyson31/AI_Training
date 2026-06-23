# AI Training Backend

A Spring Boot service for the full lifecycle of a simple ML model: upload data, engineer
features, run training, track metrics, register/activate model versions, and serve predictions
either synchronously (REST) or asynchronously (batch jobs).

## Running it

Requirements: Java 17+, Maven 3.9+.

```bash
mvn spring-boot:run
```

The app starts on `http://localhost:8080` with an in-memory H2 database (no setup needed).

- Swagger UI (interactive API docs): `http://localhost:8080/swagger-ui.html`
- H2 console: `http://localhost:8080/h2-console` (JDBC URL `jdbc:h2:mem:aitraining`)
- Health/metrics: `http://localhost:8080/actuator/health`, `/actuator/metrics`

Run the test suite with `mvn test`.

### Running against Postgres (the `prod` profile)

1. Create the database and a role for it:
   ```sql
   CREATE DATABASE aitraining;
   CREATE USER aitraining WITH PASSWORD 'changeme';
   GRANT ALL PRIVILEGES ON DATABASE aitraining TO aitraining;
   ```
2. Edit `.env` with your real connection details:
   ```
   DB_URL=jdbc:postgresql://localhost:5432/aitraining
   DB_USERNAME=aitraining
   DB_PASSWORD=changeme
   ```
3. Load `.env` into your shell, then run with the `prod` profile:
   ```bash
   Get-Content .env | ForEach-Object {
      if ($_ -match '^\s*([^#][^=]*)=(.*)$') {
         $name = $matches[1].Trim()
         $value = $matches[2].Trim()
         Set-Item -Path "Env:$name" -Value $value
      }
   }

   check with: *************
   $env:DB_URL
   $env:DB_USERNAME
   $env:DB_PASSWORD

   mvn spring-boot:run "-Dspring-boot.run.profiles=prod"
   ```
   Spring Boot does not read `.env` files on its own — the `export` line above is what actually
   gets `DB_URL`/`DB_USERNAME`/`DB_PASSWORD` into the environment so `${DB_URL:...}` etc. in
   `application.yml` pick them up. (If you'd rather not export them into your shell, pass them as
   `-D` system properties or via your platform's secret manager instead.)

The schema itself is created by Flyway, not Hibernate — on prod startup it runs
`src/main/resources/db/migration/V1__init_schema.sql` automatically (`ddl-auto: validate` makes
sure the entities match exactly what Flyway created, instead of silently auto-altering tables).
If you'd rather create the schema yourself, that same SQL file is plain, runnable DDL — point
`psql` at it directly: `psql -U aitraining -d aitraining -f src/main/resources/db/migration/V1__init_schema.sql`.

## End-to-end flow

1. **Upload a dataset** — `POST /api/v1/datasets` with a name and a list of raw JSON rows.
2. **Create a feature set** — `POST /api/v1/feature-sets`, pointing at the dataset, naming a
   target column, and listing transform steps (`STANDARDIZE`, `MIN_MAX`, `MEAN_FILL`, `ONE_HOT`)
   per feature column. This *fits* the pipeline (learns mean/std/min/max from the data) and stores
   the fitted parameters alongside the transformed rows.
3. **Submit a training run** — `POST /api/v1/training-runs` with the feature set id, an algorithm
   (`LINEAR_REGRESSION` or `LOGISTIC_REGRESSION`), and hyperparameters (`learningRate`, `epochs`,
   `l2`). Returns `202 Accepted` immediately with status `PENDING`; training runs on a background
   thread pool.
4. **Poll status and metrics** — `GET /api/v1/training-runs/{id}` for status, and
   `GET /api/v1/training-runs/{id}/metrics` for the per-epoch loss curve. On completion, a new
   `ModelVersion` is created with status `STAGED`.
5. **Iterate** — repeat steps 2–4 with different transforms or hyperparameters to compare
   `ModelVersion`s by their `finalMetrics` (`r2`/`mse` for regression, `accuracy`/`log_loss` for
   classification).
6. **Activate a model** — `POST /api/v1/models/{id}/activate`. Only one model is ever `ACTIVE`;
   activating a new one automatically archives whichever was active before.
7. **Predict** — `POST /api/v1/predict` (single record) or `POST /api/v1/predict/batch` (small
   list) for low-latency synchronous scoring against the active model.
8. **Batch score** — `POST /api/v1/batch-jobs` for larger volumes: returns a job id immediately
   (`202 Accepted`), scores on a background pool, and `GET /api/v1/batch-jobs/{id}` reports
   progress and, once `COMPLETED`, the results.

Inference always reuses the *exact* fitted pipeline bundled with the active model — the same
mean/std/min-max learned at training time — so a raw input is transformed identically whether it's
flowing through training or serving. This is the standard guard against training/serving skew.

## Reliability and maintainability choices

- Training and batch scoring run on dedicated, bounded thread pools (`AsyncConfig`) instead of
  request threads, so a slow training job can't exhaust the web server's capacity.
- Every async job (training run, batch job) always reaches a terminal state — `COMPLETED` or
  `FAILED` with an error message — there's no way for the system to leave a job silently stuck.
- A scheduled health check (`ModelHealthCheckJob`, hourly by default) runs a synthetic prediction
  against the active model so artifact corruption is caught proactively, not just on the next
  real user request.
- Centralized exception handling (`GlobalExceptionHandler`) returns consistent, client-safe error
  payloads and never leaks internal stack traces.
- Actuator exposes health/metrics for hooking into standard monitoring (Prometheus, CloudWatch,
  etc.) without custom code.

## Where this is intentionally simplified (and what production would add)

This is a demonstration of the *orchestration* layer — the workflow and the engineering
discipline (fit-once/serve-many pipelines, async job tracking, model registry, observability) —
not a production ML platform. Specifically:

- **Training algorithms** are batch gradient descent implemented from scratch in plain Java
  (`LinearRegressionEngine`, `LogisticRegressionEngine`) so the loop is fully visible. A real
  system would have this service submit the job to a dedicated Python/TensorFlow/PyTorch training
  service (over REST or a message queue) and just track status/metrics here, or call out to a
  managed training platform (SageMaker, Vertex AI).
- **Storage** uses JSON blobs in relational columns (`rawDataJson`, `artifactJson`, etc.) for
  simplicity. Production would use object storage (S3/GCS) for datasets and model artifacts, with
  the database holding only metadata and pointers — plus a real feature store for feature
  pipelines shared across models.
- **Schema management** uses a single Flyway migration (`V1__init_schema.sql`) to get you started.
  It's enough to run the app end-to-end, but a real project would add a migration per schema
  change over time rather than editing `V1` in place once it's been applied anywhere.
- **One-hot encoding** is simplified to a stable hash bucket rather than a fitted vocabulary, to
  keep the pipeline purely numeric without extra bookkeeping.

## Project layout

```
domain/      JPA entities + enums
repository/  Spring Data repositories
dto/         Request/response payloads (validated with jakarta.validation)
ml/          Training algorithms (TrainingEngine strategy + factory)
service/     Business logic — feature engineering, training orchestration, registry, inference
scheduled/   Background health checks
web/         REST controllers
config/      Async executor + OpenAPI configuration
exception/   Centralized error handling
```
