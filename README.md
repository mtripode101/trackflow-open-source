# TrackFlow

TrackFlow is a modular personal process tracking platform.

This repository contains the MVP baseline implementation:

- `frontend/web-app`
- `backend/trackflow-bff`
- `backend/trackflow-backend`
- `database`
- `scripts`
- `docs`
- `agents`

The first MVP slice focuses on:

`Create application -> change status -> add note -> view timeline`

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
- first MVP endpoint for application creation
- internal event storage without Kafka

Not implemented yet:

- status change endpoint
- note creation endpoint
- timeline read endpoint
- pipeline list endpoint
- authentication
- advanced template logic

## Quick Start

1. Copy `.env.example` into `.env` if you want a local environment file.
2. Start PostgreSQL:

```powershell
docker compose -f docker-compose.local.yml up -d
```

3. Start the backend:

```powershell
cd backend/trackflow-backend
mvn spring-boot:run "-Dspring-boot.run.profiles=local"
```

4. Start the BFF:

```powershell
cd backend/trackflow-bff
mvn spring-boot:run "-Dspring-boot.run.profiles=local"
```

5. Start the frontend:

```powershell
cd frontend/web-app
npm install
npm run dev
```

## First Endpoint

The first endpoint to test is:

```text
POST http://localhost:8090/api/v1/job-search/applications
```
