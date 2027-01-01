# TrackFlow backend

Java 21 / Spring Boot backend for TrackFlow's generic template-driven process runtime.

## Implemented

- Create, update, validate and publish template definitions with configurable fields and statuses.
- Create, list, retrieve and edit records; change statuses; add notes and build timelines.
- Persist audit entries and internal domain events in PostgreSQL using Flyway-managed schemas.
- Provide internal authentication support and per-user runtime contexts, invoked by the BFF.

**Security boundary:** `/api/v1/internal/**` is intended only for trusted service-to-service calls, not direct internet access. Browser-facing JWT authentication resides in the BFF. This MVP is not a hardened public multi-tenant deployment.

## Run on macOS/Linux

Requirements: Java 21 and Docker Compose. From the repository root:

```sh
docker compose -f docker-compose.local.yml up -d postgres
```

From `backend/trackflow-backend`:

```sh
POSTGRES_PORT=5433 JAVA_TOOL_OPTIONS="-Duser.timezone=UTC" sh ./mvnw spring-boot:run -Dspring-boot.run.profiles=local
```

Tests:

```sh
sh ./mvnw test
```

Local Swagger UI: `http://localhost:8096/swagger-ui/index.html`. The local example database credentials are development-only. Kafka, Kubernetes and standalone event services are not implemented in this MVP.

See the [root README](../../README.md) and [architecture decisions](../../docs/architecture.md).
