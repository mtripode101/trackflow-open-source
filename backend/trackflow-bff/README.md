# TrackFlow BFF

The Java 21 / Spring Boot BFF is the browser-facing API boundary for TrackFlow. It authenticates users with JWT bearer tokens, resolves user runtime context and adapts the generic backend runtime to client-facing APIs.

## Implemented capabilities

- Registration, login and authenticated `/api/v1/auth/me`.
- Job Search application records, status changes, notes and timelines.
- Template catalog, draft administration, validation and publication.
- Generic template-driven record listing, creation, editing, status transitions and timelines.
- Request validation, structured errors and frontend CORS configuration.

**Authentication is implemented**, but deeper authorization and object-ownership isolation must be reviewed before public multi-tenant deployment. Backend internal APIs remain outside this JWT boundary and must be network-restricted.

## Run locally

Requirements: Java 21; the backend and PostgreSQL must already be running. From `backend/trackflow-bff`:

```sh
TRACKFLOW_JWT_SECRET="$(openssl rand -hex 32)" BACKEND_BASE_URL=http://localhost:8096 sh ./mvnw spring-boot:run -Dspring-boot.run.profiles=local
```

Test:

```sh
TRACKFLOW_JWT_SECRET="$(openssl rand -hex 32)" sh ./mvnw test
```

Windows PowerShell uses `mvnw.cmd` and `$env:TRACKFLOW_JWT_SECRET` instead. The secret must be independently generated and kept out of Git; never reuse examples in a public environment.

Default BFF URL: `http://localhost:8095`. Swagger UI (local only): `http://localhost:8095/swagger-ui/index.html`.

## Architecture and limitations

The frontend communicates with the BFF; the BFF calls the private backend over internal HTTP. See [architecture](../../docs/architecture.md) and the [root quick start](../../README.md). This is an MVP, not a production-hardened gateway.
