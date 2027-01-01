# TrackFlow

TrackFlow is a modular personal process tracking platform.

This repository contains the TrackFlow MVP implementation:

- `frontend/web-app`
- `backend/trackflow-bff`
- `backend/trackflow-backend`
- `database`
- `scripts`
- `docs`
- `agents`

The current MVP flow supports:

`Create application -> list applications -> change status -> add note -> view timeline`

## Project Guides

Detailed setup and run instructions are available in:

- `backend/README.md`
- `backend/trackflow-backend/README.md`
- `backend/trackflow-bff/README.md`
- `frontend/README.md`
- `frontend/web-app/README.md`
- `database/README.md`
- `scripts/README.md`

## Current Scope

Implemented now:

- repository structure
- BFF and backend baseline
- PostgreSQL and Flyway setup
- create application
- list applications
- change status
- add note
- view timeline
- BFF status options
- BFF validation and clearer error responses
- internal event storage without Kafka

Also implemented:

- authentication and protected frontend routes
- template administration and runtime functionality
- frontend automated tests using Vitest

Ongoing work:

- advanced template logic and full template-driven status configuration

## Current Architecture

- The backend remains a generic runtime-oriented Spring Boot application.
- The BFF exposes client-facing APIs and mediates access to the backend.
- The frontend is a React/Vite app and communicates only with the BFF.
- The MVP timeline is hybrid: domain events describe business actions, while note content comes from the notes table.
- Kafka, Kubernetes, and a separate event service are not part of the MVP implementation.

## Quick Start

1. Copy `.env.example` into `.env` if you want a local environment file.
2. Start PostgreSQL:

```powershell
docker compose -f docker-compose.local.yml up -d
```

3. Start the backend:

```powershell
cd backend/trackflow-backend
$env:BACKEND_PORT='8096'
$env:POSTGRES_PORT='5433'
$env:POSTGRES_DB='trackflow'
$env:POSTGRES_USER='trackflow'
$env:POSTGRES_PASSWORD='trackflow'
$env:JAVA_TOOL_OPTIONS='-Duser.timezone=UTC'
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=local"
```

4. Start the BFF:

```powershell
cd backend/trackflow-bff
$env:BFF_PORT='8095'
$env:BACKEND_BASE_URL='http://localhost:8096'
$env:FRONTEND_ALLOWED_ORIGIN='http://localhost:5173'
$env:TRACKFLOW_JWT_SECRET='<replace-with-a-unique-random-secret>'
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=local"
```

5. Start the frontend:

```powershell
cd frontend/web-app
npm install
npm run dev
```

## Configuration and Security

Requirements include Java 21, Node.js, Docker and Docker Compose.
The Quick Start above uses Windows PowerShell syntax. On macOS/Linux, use shell environment variables and `./mvnw` instead of `./mvnw.cmd`.

`TRACKFLOW_JWT_SECRET` is required to start the BFF. Generate a unique cryptographically random secret; for example, run `openssl rand -hex 32` locally. Never commit the generated value.

For production Docker Compose, set both `PROD_POSTGRES_PASSWORD` and `TRACKFLOW_JWT_SECRET` through a secure external configuration mechanism. The production configuration has no fallback passwords or JWT signing keys. Local PostgreSQL example credentials are for development only and must never be reused in production.

## First Endpoint

Useful BFF endpoints:

```text
GET  http://localhost:8095/api/v1/job-search/applications
POST http://localhost:8095/api/v1/job-search/applications
GET  http://localhost:8095/api/v1/job-search/status-options
POST http://localhost:8095/api/v1/job-search/applications/{applicationId}/status-changes
POST http://localhost:8095/api/v1/job-search/applications/{applicationId}/notes
GET  http://localhost:8095/api/v1/job-search/applications/{applicationId}/timeline
```

## License

This project is distributed under the MIT License. See [LICENSE](LICENSE) for details.
