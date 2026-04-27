# trackflow-bff

This project contains the frontend-facing BFF for TrackFlow MVP.

## Responsibilities

- receive frontend requests
- inject MVP user context
- create correlation ids
- call the backend

## Current Status

Implemented:

- create application

Not implemented yet:

- status change
- notes
- timeline
- pipeline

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
http://localhost:8092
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

## First Public Endpoint

```text
POST http://localhost:8095/api/v1/job-search/applications
```
