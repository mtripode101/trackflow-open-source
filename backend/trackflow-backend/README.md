# trackflow-backend

This project contains the main TrackFlow backend application for MVP.

## Responsibilities

- runtime record creation
- status persistence
- note persistence
- timeline assembly
- audit log persistence
- event log persistence

## Current Status

Implemented:

- create application
- list application records
- change record status
- add record note
- read record timeline
- persist `application.created`
- persist `application.status_changed`
- persist `note.created`

Not implemented yet:

- authentication
- full template-driven status configuration
- advanced template logic

## Requirements

- Java 21
- Maven 3.9+
- PostgreSQL running on port `5433` locally by default

## Install

There is no separate installation step besides Java and Maven.

## Compile

```powershell
.\mvnw clean compile
```

## Run

### Local profile

```powershell
.\mvnw spring-boot:run "-Dspring-boot.run.profiles=local"
```

### Package

```powershell
.\mvnw clean package
```

### Run packaged jar

```powershell
java -jar target/trackflow-backend-0.0.1-SNAPSHOT.jar
```

## Database

This app uses Flyway and expects PostgreSQL.

Start PostgreSQL with:

```powershell
docker compose -f ..\..\docker-compose.local.yml up -d
```

Default local database values:

- host: `localhost`
- port: `5433`
- database: `trackflow`
- user: `trackflow`
- password: `trackflow`

## API Docs

Swagger UI:

```text
http://localhost:8096/swagger-ui/index.html
```

## Internal Endpoints

```text
GET  http://localhost:8096/api/v1/internal/records
POST http://localhost:8096/api/v1/internal/records/{recordId}/status-changes
POST http://localhost:8096/api/v1/internal/records/{recordId}/notes
GET  http://localhost:8096/api/v1/internal/records/{recordId}/timeline
POST http://localhost:8096/api/v1/internal/job-search/applications
GET  http://localhost:8096/api/v1/internal/job-search/applications
```

## Notes

- The backend remains generic and runtime-oriented for status, notes, and timeline behavior.
- Event storage is internal and PostgreSQL-based in the `event_log` schema.
- The MVP timeline is hybrid: domain events describe business actions, while note content comes from the notes table.
- Job Search-specific public language belongs at the BFF/frontend edge.
- Kafka, Kubernetes, and a separate event service are not part of the MVP implementation.
- For local validation on this machine, run the backend with `JAVA_TOOL_OPTIONS=-Duser.timezone=UTC`.
