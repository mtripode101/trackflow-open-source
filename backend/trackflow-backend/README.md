# trackflow-backend

This project contains the main TrackFlow backend application for MVP.

## Responsibilities

- runtime record creation
- status persistence
- audit log persistence
- event log persistence

## Requirements

- Java 21
- Maven 3.9+
- PostgreSQL running on port `5433` locally by default

## Install

There is no separate installation step besides Java and Maven.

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
http://localhost:8092/swagger-ui.html
```

## First Internal Endpoint

```text
POST http://localhost:8092/internal/job-search/applications
```

## Notes

- The backend currently uses fixed MVP values for `moduleInstanceId` and `templateId`.
- Event storage is internal and PostgreSQL-based.
