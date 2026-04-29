# trackflow-bff

This project contains the frontend-facing BFF for TrackFlow MVP.

## Responsibilities

- receive frontend requests
- inject MVP user context
- create correlation ids
- call the backend
- expose Job Search-friendly APIs
- expose MVP status options
- validate unsupported Job Search statuses before calling the backend
- shape clearer JSON error responses for the frontend

## Current Status

Implemented:

- create application
- list applications
- change application status
- add application note
- read application timeline
- status options endpoint
- invalid status validation
- BFF-level error response shape

Not implemented yet:

- authentication
- full template-driven status configuration

## Requirements

- Java 21
- Maven 3.9+
- `trackflow-backend` running locally or reachable through the configured backend URL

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
java -jar target/trackflow-bff-0.0.1-SNAPSHOT.jar
```

## Configuration

Default local backend URL:

```text
http://localhost:8096
```

You can override it with:

```text
BACKEND_BASE_URL
```

## API Docs

Swagger UI:

```text
http://localhost:8095/swagger-ui/index.html
```

## Public Endpoints

```text
GET  http://localhost:8095/api/v1/job-search/applications
POST http://localhost:8095/api/v1/job-search/applications
GET  http://localhost:8095/api/v1/job-search/status-options
POST http://localhost:8095/api/v1/job-search/applications/{applicationId}/status-changes
POST http://localhost:8095/api/v1/job-search/applications/{applicationId}/notes
GET  http://localhost:8095/api/v1/job-search/applications/{applicationId}/timeline
```

## Notes

- The BFF is the frontend entry point for the MVP.
- The frontend should not call backend internal endpoints directly.
- The BFF keeps Job Search product language at the edge while the backend stays runtime-oriented.
- Kafka, Kubernetes, and a separate event service are not part of the MVP implementation.
