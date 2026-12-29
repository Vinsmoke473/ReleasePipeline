# Changelog

All notable changes to ReleasePipeline are documented here.
The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

## [0.1.0] - 2026-12-29

### Added

- Spring Boot 3 / Java 17 REST service with `GET /api/health`,
  `GET /api/config`, `GET /api/releases`, `GET /api/releases/{id}` and
  `POST /api/releases`.
- Environment profiles (`dev`, `test`, `prod`) with externalised non-secret
  configuration; app version injectable via the `APP_VERSION` environment
  variable.
- Release validation: semantic versioning, environment whitelist
  (`dev`/`test`/`prod`), required notes, duplicate version+environment
  protection (HTTP 409), field-level validation errors (HTTP 400).
- Seeded in-memory release history for v0.1.0 across dev, test and prod.
- JUnit/MockMvc API tests covering health, config, seeded history, valid
  release creation and invalid input.
- Multi-stage Dockerfile with non-root runtime user and health check.
- GitHub Actions CI (build + test on push/PR, jar artifact) and release
  workflow (tagged `v*.*.*` builds publish a GitHub Release with the jar).
- Release process documentation: branching, versioning, tagging, deployment,
  rollback and configuration-change checklist.
