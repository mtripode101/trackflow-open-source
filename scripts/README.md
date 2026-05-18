# Scripts

This folder contains helper scripts for TrackFlow development, validation, and operations.

## Local Debug Helper

```powershell
.\scripts\run-local.ps1
```

This prints the recommended local startup sequence for:

- PostgreSQL
- backend
- BFF
- frontend

Local debug remains first-class:
- Postgres in Docker
- backend via Maven/Spring Boot
- BFF via Maven/Spring Boot
- frontend via Vite/npm

## Local Debug Smoke Validation

```powershell
powershell -ExecutionPolicy Bypass -File .\scripts\smoke-local-debug.ps1
```

Default checks:

- local Postgres readiness through `docker-compose.local.yml`
- backend health endpoint is `UP`
- BFF health endpoint is `UP`
- frontend responds with HTTP 200 on `http://localhost:5173/`

Run this after starting local debug services manually.

## Dev Docker Smoke Validation

```powershell
powershell -ExecutionPolicy Bypass -File .\scripts\smoke-dev-stack.ps1
```

Default checks:

- `docker-compose.dev.yml` config is valid
- dev compose services are running
- Postgres service is running
- backend service is running and health is `UP`
- BFF service is running and health is `UP`
- frontend responds with HTTP 200

The script includes retry support for service startup timing.

Optional parameters:

```powershell
powershell -ExecutionPolicy Bypass -File .\scripts\smoke-dev-stack.ps1 `
  -ComposeFile "docker-compose.dev.yml" `
  -EnvFile ".env.dev.example" `
  -BackendHealthUrl "http://localhost:8096/actuator/health" `
  -BffHealthUrl "http://localhost:8095/actuator/health" `
  -FrontendUrl "http://localhost:5174/" `
  -Retries 12 `
  -RetryDelaySeconds 5
```

## Facade Convention Check

```powershell
powershell -ExecutionPolicy Bypass -File .\scripts\check-facade-conventions.ps1
```

Checks that runtime facades follow the Sprint 13 convention:

- backend facade interface exists
- backend facade implementation service exists
- BFF facade interface exists
- BFF facade implementation service exists
- implementations are Spring services
- implementations are not controllers

## Prod-Like Operations Helpers

```powershell
.\scripts\backup-prod-postgres.ps1
.\scripts\restore-prod-postgres.ps1 -InputFile ".local\backups\prod\trackflow-prod-postgres-YYYYMMDD-HHMMSS.dump"
.\scripts\check-prod-stack.ps1
.\scripts\smoke-prod-stack.ps1
```

- Backup and restore target `docker-compose.prod.yml`.
- Restore requires confirmation unless `-Force` is passed.
- Check and smoke scripts are manual operator helpers for the prod-like stack.
