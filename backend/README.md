# Backend

This folder contains the Java backend applications used by TrackFlow MVP.

## Modules

- `trackflow-backend`
- `trackflow-bff`

## Requirements

- Java 21
- Maven 3.9+
- PostgreSQL

## Local Development

For local development, the recommended flow is:

1. Start PostgreSQL with Docker:

```powershell
docker compose -f ..\docker-compose.local.yml up -d
```

2. Run `trackflow-backend` with `.\mvnw`
3. Run `trackflow-bff` with `.\mvnw`

Each subproject contains its own detailed README.
