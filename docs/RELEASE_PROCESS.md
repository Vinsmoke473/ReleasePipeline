# Release Process

How ReleasePipeline is versioned, released, deployed and rolled back.
The goal: any release can be answered with *what changed, where it went,
and how to undo it* — before it ships, not after an incident.

## Branching

- `main` is always releasable. CI (`.github/workflows/ci.yml`) must be green
  before merging.
- Work happens on short-lived branches named `feature/<short-name>` or
  `fix/<short-name>`, merged into `main` through a pull request.
- No direct commits to `main` for features; the PR is where configuration
  changes get reviewed (see the checklist below).

## Versioning

Semantic Versioning `MAJOR.MINOR.PATCH`:

- **PATCH** (`0.1.1`): bug fixes, no new behaviour.
- **MINOR** (`0.2.0`): new backward-compatible features.
- **MAJOR** (`1.0.0`): breaking API or configuration changes.

The version lives in three places that must agree at release time:
`pom.xml` (`<version>`), `CHANGELOG.md` (the release heading), and the git
tag (`v0.1.0`). At deploy time the running app reports its version from the
`APP_VERSION` environment variable, so the same jar can be promoted across
environments without rebuilding.

## Cutting a release

1. Merge the release PR into `main` with CI green.
2. Move the `CHANGELOG.md` *Unreleased* notes under a new
   `## [x.y.z] - YYYY-MM-DD` heading; bump `pom.xml` to `x.y.z` if needed.
3. Tag and push:

   ```bash
   git tag -a v0.2.0 -m "ReleasePipeline 0.2.0"
   git push origin main v0.2.0
   ```

4. The `release.yml` workflow builds and tests the tagged code and
   publishes a GitHub Release with generated notes and the jar attached.
5. Record the release in the service itself (or your release tracker):

   ```bash
   curl -X POST http://localhost:8080/api/releases \
     -H "Content-Type: application/json" \
     -d '{"version": "0.2.0", "environment": "prod",
          "notes": "What changed and why, in one or two lines."}'
   ```

## Deployment per environment

Promote the **same artifact** through environments; only configuration
changes. Never rebuild between test and prod — a rebuilt jar is a different
release.

| Environment | Profile | How it runs | Notes |
|---|---|---|---|
| dev | `dev` | `./mvnw spring-boot:run -Dspring-boot.run.profiles=dev` | Debug logging, fast feedback |
| test | `test` | CI `mvn verify`; jar with `SPRING_PROFILES_ACTIVE=test` | Port 8081, automated tests |
| prod | `prod` | Docker image / jar with `SPRING_PROFILES_ACTIVE=prod`, `APP_VERSION=x.y.z` | Quieter logging, tagged artifact only |

After deploying anywhere, verify before declaring success:

```bash
curl http://localhost:8080/api/health   # version + environment as expected?
curl http://localhost:8080/api/config   # non-secret settings as expected?
```

If `/api/health` reports the wrong version or environment, stop — the
deployment did not take the configuration you intended.

## Rollback procedure

Rollback means redeploying the previous known-good artifact, not patching
forward under pressure.

1. Identify the last good version from `GET /api/releases` / GitHub Releases.
2. Redeploy that exact artifact with its version:
   `docker run -e APP_VERSION=<last-good> -e SPRING_PROFILES_ACTIVE=prod ...`
   (or check out the tag and rebuild only if the artifact is unavailable).
3. Verify `/api/health` shows the rolled-back version and environment.
4. Record what happened: add a release note entry and a CHANGELOG note
   describing the rollback and root cause. A rollback that is not documented
   will be repeated.
5. Fix forward on a branch, with a test that reproduces the failure, and
   ship it as a new PATCH release. Never reuse a version number.

## Configuration change checklist

Configuration changes are releases too. Before merging one, confirm:

- [ ] The change is in the right profile file (`dev`/`test`/`prod`), not
      copied into all of them by habit.
- [ ] No secret is being committed. Secrets come from environment variables
      or a secret manager; `/api/config` must never expose them.
- [ ] The same change has been tried in `dev`, then `test`, before `prod`.
- [ ] Defaults are safe: if the variable is missing, the app still starts
      with a sensible value (see `APP_VERSION` default in `application.yml`).
- [ ] The PR description says what changes, in which environment, and how to
      revert it.
- [ ] After deploy, `/api/health` and `/api/config` were checked and match
      the intended change.

## Troubleshooting common configuration / release issues

| Symptom | Likely cause | Check |
|---|---|---|
| Health shows `environment: local` in prod | Profile not activated | `SPRING_PROFILES_ACTIVE=prod` set? Container env passed through? |
| Health shows old version after deploy | Old artifact still running, or `APP_VERSION` not updated | Compare tag, jar name and `APP_VERSION`; restart the service |
| App fails to start after config change | YAML typo or invalid value | Startup logs name the property; validate YAML indentation |
| CI green locally, red in GitHub Actions | JDK version or uncommitted file | CI uses Temurin 17; check `git status` for untracked files |
| Release workflow did not run | Tag format | Tags must match `v*.*.*` (e.g. `v0.2.0`, not `0.2.0`) |
| `POST /api/releases` returns 409 | Same version already recorded for that environment | Intended duplicate protection — bump the version |
| `POST /api/releases` returns 400 | Validation failed | Response `fields` map names the invalid field and rule |
