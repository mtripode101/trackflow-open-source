# Local Run Validation

## Purpose

This document records the validated local run flow for the current TrackFlow MVP baseline.

## Final Ports Used

- frontend: `5173`
- BFF: `8095`
- backend: `8096`
- PostgreSQL: `5433`

## Why These Ports Were Used

The original machine already had other Docker projects using ports such as `8080`, `8082`, `8090`, and `8092`.

Only TrackFlow configuration was changed.

No existing non-TrackFlow Docker containers were modified.

## Start PostgreSQL

From the repository root:

```powershell
docker compose -f docker-compose.local.yml up -d postgres
```

Expected container:

```text
trackflow-postgres-local
```

## Run trackflow-backend

From:

```text
backend/trackflow-backend
```

Use:

```powershell
$env:BACKEND_PORT='8096'
$env:POSTGRES_PORT='5433'
$env:POSTGRES_DB='trackflow'
$env:POSTGRES_USER='trackflow'
$env:POSTGRES_PASSWORD='trackflow'
$env:JAVA_TOOL_OPTIONS='-Duser.timezone=UTC'
.\mvnw spring-boot:run "-Dspring-boot.run.profiles=local"
```

Backend Swagger:

```text
http://localhost:8096/swagger-ui/index.html
```

## Run trackflow-bff

From:

```text
backend/trackflow-bff
```

Use:

```powershell
$env:BFF_PORT='8095'
$env:BACKEND_BASE_URL='http://localhost:8096'
.\mvnw spring-boot:run "-Dspring-boot.run.profiles=local"
```

BFF Swagger:

```text
http://localhost:8095/swagger-ui/index.html
```

## Run frontend

From:

```text
frontend/web-app
```

Install dependencies:

```powershell
npm install
```

Run dev server:

```powershell
npm run dev -- --host 0.0.0.0
```

Frontend URL:

```text
http://localhost:5173
```

## First Endpoint Test

Use the BFF endpoint:

```text
POST http://localhost:8095/api/v1/job-search/applications
```

Example request:

```json
{
  "company": "Acme",
  "role": "Backend Engineer",
  "jobLink": "https://example.com/job",
  "notes": "Apply this week"
}
```

Expected result:

- response contains `applicationId`
- one row in `module_runtime.records`
- one row in `module_runtime.record_statuses`
- one row in `module_runtime.audit_logs`
- one row in `event_log.domain_events`

## Verified Result

The local validation confirmed:

- PostgreSQL started successfully in Docker
- backend compiled successfully
- BFF compiled successfully
- frontend dependencies installed successfully
- frontend production build succeeded
- backend Swagger is reachable
- BFF Swagger is reachable
- application creation through BFF succeeded
- database rows were created in the expected MVP tables

## Known Limitations

The following items are intentionally not implemented yet:

- status change endpoint
- notes as a dedicated feature flow
- timeline read endpoint
- pipeline list endpoint
- authentication
- advanced template logic

The backend currently requires:

```text
JAVA_TOOL_OPTIONS=-Duser.timezone=UTC
```

for local execution on this machine because PostgreSQL rejected the local JVM timezone during startup.
