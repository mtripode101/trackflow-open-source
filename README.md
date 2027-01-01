# TrackFlow

[![CI](https://github.com/mtripode101/trackflow-open-source/actions/workflows/ci.yml/badge.svg)](https://github.com/mtripode101/trackflow-open-source/actions/workflows/ci.yml)
[![License: MIT](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)

**A modular, template-driven process tracking platform.** TrackFlow models different workflows with reusable templates, configurable fields and statuses, versioned template definitions, runtime records, notes, and activity timelines. Job-search tracking is the first concrete use case—not the boundary of the underlying runtime.

This repository contains an **MVP / work in progress**, not a production-hosted service or a finished multi-tenant SaaS product.

## What you can inspect

- **Generic runtime:** create, list, view and edit records associated with an active template; update statuses, add notes, and inspect timelines.
- **Template lifecycle:** draft templates, edit fields/statuses, validate, and publish a template version.
- **Authentication:** user registration/login, JWT-protected BFF application routes, and persisted user runtime contexts.
- **Persistence and auditability:** PostgreSQL, Flyway migrations, record status history, audit logs, and internal domain-event persistence.
- **Automated validation:** Java tests, frontend component/API tests, and a GitHub Actions CI pipeline for backend, BFF, and frontend.

## Architecture

```text
React + TypeScript + Vite
          |
          | HTTP / JWT
          v
Spring Boot BFF (client-facing APIs, auth, context)
          |
          | HTTP / internal APIs
          v
Spring Boot backend (templates, runtime, validation, audit/events)
          |
          v
PostgreSQL (Flyway-managed schemas)
```

The frontend calls the BFF, not the backend's internal APIs. The backend currently persists domain events in PostgreSQL; Kafka, Kubernetes and separate microservices are **not** part of this MVP.

Read [Architecture and engineering decisions](docs/architecture.md) for responsibilities, trade-offs and limitations.

## Repository map

| Path | Purpose |
| --- | --- |
| `frontend/web-app` | React, TypeScript, Vite, TanStack Query, Vitest |
| `backend/trackflow-bff` | Spring Boot API gateway/BFF, JWT and client-facing application logic |
| `backend/trackflow-backend` | Template lifecycle, generic runtime, persistence, audit/events |
| `database` | Database guidance; migrations are in the backend resources |
| `scripts` | Local/PowerShell tooling and smoke-test helpers |
| `docs` | Architecture, development and implementation notes |
| `.github/workflows/ci.yml` | Backend, BFF and frontend checks |

## Quick start — macOS / Linux

Requirements: **Java 21**, **Node.js 22+**, **npm**, **Docker with Compose**, and **OpenSSL**. Commands assume a POSIX shell and start processes in separate terminals from the repository root. Local database credentials below are examples **for development only**.

**1. Start PostgreSQL:**

```sh
docker compose -f docker-compose.local.yml up -d postgres
```

**2. Start the backend** (terminal 1):

```sh
cd backend/trackflow-backend
POSTGRES_PORT=5433 JAVA_TOOL_OPTIONS="-Duser.timezone=UTC" sh ./mvnw spring-boot:run -Dspring-boot.run.profiles=local
```

**3. Start the BFF** (terminal 2):

```sh
cd backend/trackflow-bff
TRACKFLOW_JWT_SECRET="$(openssl rand -hex 32)" BACKEND_BASE_URL=http://localhost:8096 sh ./mvnw spring-boot:run -Dspring-boot.run.profiles=local
```

**4. Start the frontend** (terminal 3):

```sh
cd frontend/web-app
npm ci
npm run dev
```

Open **http://localhost:5173**. Register a local test user to explore the MVP. PostgreSQL listens on `localhost:5433`, the backend on `localhost:8096`, and the BFF on `localhost:8095`. Do not use the generated JWT secret or example database passwords in real deployments.

Windows PowerShell setup and extended run options are documented in the [component guides](backend/README.md) and [frontend guide](frontend/web-app/README.md).

## Run checks

```sh
(cd backend/trackflow-backend && sh ./mvnw test)
(cd backend/trackflow-bff && TRACKFLOW_JWT_SECRET="$(openssl rand -hex 32)" sh ./mvnw test)
(cd frontend/web-app && npm ci && npm test && npm run build)
```

GitHub Actions also checks both Java modules and the frontend on pushes and pull requests. A green CI run verifies the configured builds/tests; it does not constitute a penetration test or production-readiness certification.

## Security and deployment boundaries

- Set `TRACKFLOW_JWT_SECRET` to a cryptographically random secret; do not commit secrets. Production Docker Compose also requires `PROD_POSTGRES_PASSWORD`.
- The backend exposes **internal** endpoints without the BFF's JWT boundary. Keep the backend and PostgreSQL private; only expose an appropriately secured BFF through a controlled ingress.
- Production-like Compose settings are for local evaluation and are **not a hardened internet-facing deployment**. Review TLS, network segmentation, authorization, observability and secret management before production use.
- This is an MVP. Tenant isolation, authorization depth and operational hardening require further review.

## Engineering notes and roadmap

See [Architecture and engineering decisions](docs/architecture.md). Areas for further work include deeper authorization/tenant-isolation checks, lifecycle concurrency handling, more focused service boundaries, additional integration tests and deployment hardening.

## License

Distributed under the [MIT License](LICENSE).