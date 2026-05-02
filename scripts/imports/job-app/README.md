# Job App Export Helpers

These scripts help inspect the old Job App MySQL database in a read-only way.

They are stored in the TrackFlow repository on purpose so Sprint 6 can document and control the discovery process without modifying the old source project.

## Safety rules

- Read-only only
- No `DELETE`
- No `UPDATE`
- No `DROP`
- No `TRUNCATE`
- No `ALTER`
- No credentials are hardcoded
- Output should go to a local ignored folder such as `.local/imports/job-app/`

## Requirements

- PowerShell 5.1 or later
- `mysql` CLI available on the local machine for query-based exports
- `mysqldump` available on the local machine for schema exports

## Recommended output folder

```powershell
.local/imports/job-app/
```

This folder is ignored by Git so schema and import input exports do not get committed by accident.

## Password handling

The scripts support two safe patterns:

1. interactive password prompt
2. environment variable `JOBAPP_MYSQL_PASSWORD`

The interactive prompt is recommended when possible.

## Scripts

### Export schema

```powershell
.\export-job-app-schema.ps1 -Host localhost -Port 3306 -Database jobapp_db -User jobapp -OutputDir .local/imports/job-app/
```

### Export table list and columns

```powershell
.\export-job-app-table.ps1 -Host localhost -Port 3306 -Database jobapp_db -User jobapp -Table job_application -OutputDir .local/imports/job-app/
```

### Export small samples

```powershell
.\export-job-app-sample.ps1 -Host localhost -Port 3306 -Database jobapp_db -User jobapp -OutputDir .local/imports/job-app/ -Limit 20
```

### Export selected table data to TSV

```powershell
.\export-job-app-data.ps1 -Host localhost -Port 3306 -Database jobapp_db -User jobapp -Table job_application -OutputDir .local/imports/job-app/
```

This helper writes TSV and must not perform tab-to-comma replacement.

---

## Sprint 7 import input source of truth

Sprint 7 must use Docker dev only:

```text
container: jobapp-mysql-dev
database: jobapp_db
environment: Docker dev
```

Do not use Docker local:

```text
container: jobapp-mysql-local
database: jobapp_db_local
environment: Docker local
```

Docker local may contain different or less representative data and must be intentionally ignored for Sprint 7 input preparation.

## Safe Sprint 7 TSV export

Use this helper to create safe import input from Docker dev for the import prototype default path:

```powershell
cd C:\internalProject\trackflow
.\scripts\imports\job-app\export-job-app-dev-input.ps1 -OutputDir ".local/imports/job-app"
```

Expected local outputs:

```text
.local/imports/job-app/job_application.tsv
.local/imports/job-app/company.tsv
.local/imports/job-app/position.tsv
```

The script uses MySQL batch output as TSV. It does not use fake CSV conversion and does not replace tabs with commas.

## Safe Sprint 7 TSV validation

Run:

```powershell
cd C:\internalProject\trackflow
.\scripts\imports\job-app\Test-JobAppImportInput.ps1
```

Expected Docker dev row counts:

```text
job_application: 148
company: 128
position: 154
```

The validator reports file, source environment, source container, source database, expected columns, logical rows parsed, and invalid rows.

## Sprint 7 dry-run import prototype

Run the prototype in dry-run mode:

```powershell
cd C:\internalProject\trackflow
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\scripts\imports\job-app\import-job-app-sample.ps1
```

Default behavior:

```text
DryRun: true
Limit: 5
InputDir: C:\internalProject\trackflow\.local\imports\job-app
OutputDir: C:\internalProject\trackflow\.local\imports\job-app\results
```

Dry-run reads TSV, joins company and position, maps statuses, builds the same payloads as real import, prints planned `WOULD_IMPORT` actions, and writes a local result report. It makes zero BFF write calls.

Real import requires explicit opt-in:

```powershell
.\scripts\imports\job-app\import-job-app-sample.ps1 -DryRun:$false
```

Do not run real import until the dry-run report has been reviewed.

## Notes

- If the database is not available, Sprint 6 can still proceed with structure analysis from source code and `dump.sql`.
- In that case, the analysis must be marked:

```text
INFERRED FROM CODE — NEEDS DATABASE CONFIRMATION
```

## Docker-based execution

If `mysql` and `mysqldump` are not available in the local Windows PATH, a running Docker MySQL container can still be used safely.

Example read-only checks:

```powershell
docker exec jobapp-mysql-dev mysql -uroot -p<password> jobapp_db -e "SHOW TABLES;"
docker exec jobapp-mysql-dev mysqldump -uroot -p<password> --no-data jobapp_db
```

For Sprint 7, Docker dev is mandatory for import input preparation. Do not fall back to Docker local.
