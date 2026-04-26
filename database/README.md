# Database

This folder is reserved for database-related assets and future helpers.

## Current MVP State

At the moment, Flyway migrations live inside:

```text
backend/trackflow-backend/src/main/resources/db/migration
```

## Current Schemas

- `core_platform`
- `module_runtime`
- `event_log`

## Local Database

Start PostgreSQL with:

```powershell
docker compose -f ..\docker-compose.local.yml up -d
```

Default local values:

- host: `localhost`
- port: `5433`
- database: `trackflow`
- user: `trackflow`
- password: `trackflow`

## Future Use

This folder can later store:

- SQL helpers
- seed data
- operational scripts
- export and restore utilities
