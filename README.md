# ReleasePipeline

A small Spring Boot service that demonstrates **configuration management** and
**release management** — the practices behind safely shipping software:
environment-specific configuration, semantic versioning, documented releases,
CI on every change, and tagged releases with a rollback plan.

It exposes a REST API to check service health and active configuration, view
release history, and record new releases (with validation). The same codebase
runs unchanged in `dev`, `test` and `prod`; only configuration differs.

## Why this project

In real teams, most production incidents are not code bugs — they are
configuration mistakes and unplanned releases. This project shows the
guardrails that prevent them:

- **Profiles per environment** (`dev` / `test` / `prod`) with non-secret
  settings externalised in YAML and overridable by environment variables.
- **Semantic versioning** enforced by API validation (`1.2.3`, not
  "final-version-2").
- **Release records** with environment, notes and duplicate protection, so
  "what is running where, and when did it change?" always has an answer.
- **CI/CD with GitHub Actions**: build + tests on every push/PR, and a
  published GitHub Release when a version tag is pushed.
- **A written release process** including rollback — see
  [docs/RELEASE_PROCESS.md](docs/RELEASE_PROCESS.md).

## Tech stack

| Area | Technology |
|---|---|
| Language / runtime | Java 17 |
| Framework | Spring Boot 3.3 (Web, Validation) |
| Build | Maven (wrapper included: `./mvnw`) |
| Tests | JUnit 5 + MockMvc (`spring-boot-starter-test`) |
| Container | Docker (multi-stage build, non-root runtime) |
| CI/CD | GitHub Actions (`ci.yml`, `release.yml`) |

## Run locally

Prerequisite: JDK 17. Maven is provided by the wrapper.

```bash
# Default profile (environment: local), http://localhost:8080
./mvnw spring-boot:run

# Pick an environment profile
./mvnw spring-boot:run -Dspring-boot.run.profiles=dev
SPRING_PROFILES_ACTIVE=prod APP_VERSION=0.1.0 ./mvnw spring-boot:run

# Build the jar and run tests
./mvnw verify
java -jar target/release-pipeline-0.1.0.jar
```

### Run with Docker

```bash
docker build -t release-pipeline:0.1.0 .
docker run --rm -p 8080:8080 release-pipeline:0.1.0

# Override version/profile at deploy time — no rebuild needed
docker run --rm -p 8080:8080 \
  -e APP_VERSION=0.1.0 -e SPRING_PROFILES_ACTIVE=test \
  release-pipeline:0.1.0
```

## API

| Method | Endpoint | Description |
|---|---|---|
| GET | `/api/health` | Status, app name, version, environment, active profiles |
| GET | `/api/config` | Non-secret configuration summary for the active profile |
| GET | `/api/releases` | Release history, newest first (seeded with v0.1.0) |
| GET | `/api/releases/{id}` | One release record |
| POST | `/api/releases` | Record a release (validated; 201 on success) |

```bash
curl http://localhost:8080/api/health
curl http://localhost:8080/api/config
curl http://localhost:8080/api/releases

curl -X POST http://localhost:8080/api/releases \
  -H "Content-Type: application/json" \
  -d '{"version": "v0.2.0", "environment": "dev",
       "notes": "Adds config summary endpoint."}'

# Invalid input is rejected with field-level errors (HTTP 400):
curl -X POST http://localhost:8080/api/releases \
  -H "Content-Type: application/json" \
  -d '{"version": "latest", "environment": "staging", "notes": "oops"}'
```

Validation rules: `version` must be semantic versioning (optional leading
`v`); `environment` must be `dev`, `test` or `prod`; `notes` are required
(max 500 characters). Recording the same version twice for one environment
returns HTTP 409.

## Configuration

| File | Purpose |
|---|---|
| `application.yml` | Base settings; version from `APP_VERSION` env var (default `0.1.0`) |
| `application-dev.yml` | Dev: debug logging |
| `application-test.yml` | Test: port 8081 |
| `application-prod.yml` | Prod: quieter logging |

Only non-secret settings live in these files. `/api/config` returns a fixed
whitelist — it never reflects environment variables or credentials.

## CI/CD

- **`.github/workflows/ci.yml`** — on push/PR to `main`: JDK 17 setup,
  `mvn verify` (compile + tests), jar uploaded as a build artifact.
- **`.github/workflows/release.yml`** — on a `v*.*.*` tag: build + tests,
  then a GitHub Release with generated notes and the jar attached.
- **[CHANGELOG.md](CHANGELOG.md)** follows Keep a Changelog; the release
  process, tagging rules and rollback procedure are documented in
  [docs/RELEASE_PROCESS.md](docs/RELEASE_PROCESS.md).

## Project structure

```
src/main/java/com/nithin/releasepipeline/
  ReleasePipelineApplication.java   entry point
  config/AppProperties.java         typed app.* configuration
  controller/                       REST endpoints + error handling
  service/ReleaseService.java       release rules (duplicates, flags)
  repository/ReleaseRepository.java in-memory store with seeded history
  model/                            ReleaseRecord, CreateReleaseRequest
src/main/resources/                 application*.yml per environment
src/test/java/...                   MockMvc API tests (test profile)
.github/workflows/                  ci.yml, release.yml
docs/RELEASE_PROCESS.md             branching, tagging, rollback, checklists
Dockerfile                          multi-stage build, non-root runtime
```

## Honest scope and limitations

- **In-memory store**: release records reset on restart. A production system
  would use a database; the repository class is the seam where it would go.
- **No authentication/authorisation**: anyone who can reach the API can
  record a release. A real deployment would protect `POST /api/releases`.
- **Single instance**: no clustering, metrics or tracing. Health is a simple
  JSON endpoint, not a full actuator setup.
- This is a focused demonstration of configuration/release practices, built
  to be read, run and explained — not a claim of production traffic or users.
