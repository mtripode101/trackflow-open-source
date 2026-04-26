# trackflow-bff

This project contains the frontend-facing BFF for TrackFlow MVP.

## Responsibilities

- receive frontend requests
- inject MVP user context
- create correlation ids
- call the backend

## Requirements

- Java 21
- Maven 3.9+
- `trackflow-backend` running locally or reachable through the configured backend URL

## Compile

```powershell
mvn clean compile
```

## Run

### Local profile

```powershell
mvn spring-boot:run "-Dspring-boot.run.profiles=local"
```

### Package

```powershell
mvn clean package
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
http://localhost:8090/swagger-ui.html
```

## First Public Endpoint

```text
POST http://localhost:8090/api/v1/job-search/applications
```
