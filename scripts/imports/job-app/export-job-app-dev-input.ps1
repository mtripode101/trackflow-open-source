param(
    [string]$Container = "jobapp-mysql-dev",

    [string]$Database = "jobapp_db",

    [string[]]$Tables = @("job_application", "company", "position"),

    [string]$OutputDir = ".local/imports/job-app/import-input"
)

$ErrorActionPreference = "Stop"

if ($Container -ne "jobapp-mysql-dev") {
    throw "Sprint 7 export must use Docker dev container jobapp-mysql-dev. Refusing container: $Container"
}

if ($Database -ne "jobapp_db") {
    throw "Sprint 7 export must use Docker dev database jobapp_db. Refusing database: $Database"
}

$runningContainer = docker ps --filter "name=jobapp-mysql-dev" --format "{{.Names}}"
if ($runningContainer -ne "jobapp-mysql-dev") {
    throw "jobapp-mysql-dev is not running. Do not fall back to Docker local."
}

New-Item -ItemType Directory -Force -Path $OutputDir | Out-Null

$mysqlDatabase = docker exec $Container printenv MYSQL_DATABASE

if ($mysqlDatabase -ne $Database) {
    throw "Running Docker dev database is $mysqlDatabase, expected $Database."
}

foreach ($table in $Tables) {
    if ($table -notmatch "^[A-Za-z0-9_]+$") {
        throw "Unsafe table name: $table"
    }

    $outputFile = Join-Path $OutputDir "$table.tsv"

    # MySQL batch mode is naturally tab-delimited. We do not use --raw so embedded
    # newlines and tabs stay escaped instead of breaking the physical TSV rows.
    $query = "SELECT * FROM $table;"
    $shellCommand = "MYSQL_PWD=`"`$MYSQL_PASSWORD`" mysql --batch --quick --default-character-set=utf8mb4 -u`"`$MYSQL_USER`" `"`$MYSQL_DATABASE`" -e '$query'"
    $dockerArgs = @(
        "exec",
        $Container,
        "sh",
        "-lc",
        $shellCommand
    )

    $rows = & docker @dockerArgs
    if ($LASTEXITCODE -ne 0) {
        throw "Docker dev TSV export failed for table $table."
    }

    $rows | Set-Content -Path $outputFile -Encoding UTF8

    Write-Host "Exported TSV from Docker dev: $outputFile"
}

Write-Host "Sprint 7 Docker dev TSV export completed."
Write-Host "Source environment: Docker dev"
Write-Host "Source container: $Container"
Write-Host "Source database: $Database"
Write-Host "Docker local was not used."
