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

This folder is ignored by Git so schema and CSV exports do not get committed by accident.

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

### Export selected table data to CSV

```powershell
.\export-job-app-data.ps1 -Host localhost -Port 3306 -Database jobapp_db -User jobapp -Table job_application -OutputDir .local/imports/job-app/
```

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

For Sprint 6, Docker-based export is preferred over installing extra local tooling if the old Job App stack is already running.
