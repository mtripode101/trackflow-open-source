# TrackFlow architecture and engineering decisions

TrackFlow is an MVP of a template-driven process platform. Job Search is the initial use case; templates, records, status transitions, notes and timelines are designed as reusable runtime capabilities.

## System boundaries

```text
React / TypeScript / Vite
           |
           v
Spring Boot BFF (JWT, client APIs, user context)
           |
           v
Spring Boot backend (templates, records, validation, audit)
           |
           v
PostgreSQL + Flyway (schema migrations and event log)
```

The browser calls the BFF; backend `/api/v1/internal/**` endpoints are service-to-service APIs, **not publicly authenticated**. Keep backend and database inaccessible from untrusted networks. The production-like Docker Compose file is an evaluation example, not a complete internet-facing deployment.

## Design choices

| Choice | Trade-off |
| --- | --- |
| BFF plus generic backend | Separate UI semantics from reusable runtime logic; adds one deployable application. |
| Draft/validate/publish lifecycle | Validate metadata before activation; concurrency and version transitions warrant more tests. |
| Facades between controllers and services | Keep HTTP contracts separate from orchestration and persistence. |
| PostgreSQL and Flyway | Transactional storage and explicit, version-controlled schema changes. |
| Events stored in PostgreSQL | Retain an event history without claiming a Kafka-based architecture. |
| JWT at the BFF | Authenticates browser traffic; object-level authorization and tenant isolation need additional review. |
| CI with Java and frontend tests | Detect regression/build failures, not a substitute for penetration testing or deployment certification. |

## Existing capabilities

- Registration and login; JWT-protected BFF application endpoints.
- Template drafts, field/status validation and publication.
- Runtime record creation, listing, detail, editing and status transitions.
- Notes, activity timelines, audits and internally persisted events.
- GitHub Actions checks for backend, BFF and frontend.

## Work that would demonstrate further engineering skill

1. **Security**: object-ownership authorization, tenant boundaries, negative tests and private service networking.
2. **Maintainability**: split responsibilities of `GenericRecordRuntimeServiceImpl` while protecting transactions and domain events.
3. **Concurrency**: test simultaneous template publication and status changes; define idempotency/conflict handling.
4. **Operations**: add integration smoke tests, observability and hardened production configurations.

These are **proposed improvements**, not implemented features. Kafka, Kubernetes and separate event services are not part of the current MVP.

See [README](../README.md) for local startup, repository structure and automated checks.
