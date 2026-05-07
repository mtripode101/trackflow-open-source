# Scripts

This folder contains helper scripts for TrackFlow development.

## Current Scripts

- `run-local.ps1`
- `backup-prod-postgres.ps1`
- `restore-prod-postgres.ps1`
- `check-prod-stack.ps1`
- `smoke-prod-stack.ps1`

## Run Local Helper

```powershell
.\run-local.ps1
```

This script prints the recommended local startup sequence for:

- PostgreSQL
- backend
- BFF
- frontend

## Notes

- The script does not start services automatically yet.
- It is a lightweight helper for the MVP baseline.

## Prod-Like Operations Helpers

```powershell
.\backup-prod-postgres.ps1
.\restore-prod-postgres.ps1 -InputFile ".local\backups\prod\trackflow-prod-postgres-YYYYMMDD-HHMMSS.dump"
.\check-prod-stack.ps1
.\smoke-prod-stack.ps1
```

- Backup and restore target `docker-compose.prod.yml`.
- Restore requires confirmation unless `-Force` is passed.
- Check and smoke scripts are manual operator helpers for the prod-like stack.
