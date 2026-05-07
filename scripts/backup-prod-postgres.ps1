param (
    [string] $ComposeFile = "docker-compose.prod.yml",
    [string] $ServiceName = "postgres",
    [string] $Database = $(if ($env:PROD_POSTGRES_DB) { $env:PROD_POSTGRES_DB } else { "trackflow_prod" }),
    [string] $DatabaseUser = $(if ($env:PROD_POSTGRES_USER) { $env:PROD_POSTGRES_USER } else { "trackflow" }),
    [string] $DatabasePassword = $(if ($env:PROD_POSTGRES_PASSWORD) { $env:PROD_POSTGRES_PASSWORD } else { "change-me" }),
    [string] $OutputDir = ".local\backups\prod",
    [string] $OutputFile = ""
)

Set-StrictMode -Version Latest
$ErrorActionPreference = "Stop"

function Resolve-RepoPath {
    param ([string] $Path)

    if ([System.IO.Path]::IsPathRooted($Path)) {
        return $Path
    }

    $repoRoot = Resolve-Path (Join-Path $PSScriptRoot "..")
    return Join-Path $repoRoot $Path
}

function Invoke-CheckedNative {
    param (
        [string] $Command,
        [string[]] $Arguments
    )

    & $Command @Arguments
    if ($LASTEXITCODE -ne 0) {
        throw "Command failed with exit code ${LASTEXITCODE}: $Command $($Arguments -join ' ')"
    }
}

$composePath = Resolve-RepoPath $ComposeFile
if (-not (Test-Path -LiteralPath $composePath)) {
    throw "Compose file not found: $composePath"
}

$resolvedOutputDir = Resolve-RepoPath $OutputDir
New-Item -ItemType Directory -Force -Path $resolvedOutputDir | Out-Null

if ([string]::IsNullOrWhiteSpace($OutputFile)) {
    $timestamp = Get-Date -Format "yyyyMMdd-HHmmss"
    $resolvedOutputFile = Join-Path $resolvedOutputDir "trackflow-prod-postgres-$timestamp.dump"
}
elseif ([System.IO.Path]::IsPathRooted($OutputFile)) {
    $resolvedOutputFile = $OutputFile
}
else {
    $resolvedOutputFile = Join-Path $resolvedOutputDir $OutputFile
}

Write-Host "TrackFlow prod-like PostgreSQL backup"
Write-Host "Compose file: $composePath"
Write-Host "Service: $ServiceName"
Write-Host "Database: $Database"
Write-Host "Output: $resolvedOutputFile"

$runId = Get-Date -Format "yyyyMMddHHmmss"
$containerDumpPath = "/tmp/trackflow-prod-backup-$runId.dump"
$containerSource = "${ServiceName}:$containerDumpPath"

try {
    Invoke-CheckedNative "docker" @(
        "compose", "-f", $composePath,
        "exec", "-T", "-e", "PGPASSWORD=$DatabasePassword",
        $ServiceName,
        "pg_dump",
        "--format=custom",
        "--no-owner",
        "--no-privileges",
        "-U", $DatabaseUser,
        "-d", $Database,
        "--file=$containerDumpPath"
    )

    Invoke-CheckedNative "docker" @(
        "compose", "-f", $composePath,
        "cp", $containerSource, $resolvedOutputFile
    )

    Write-Host "Backup completed: $resolvedOutputFile"
}
finally {
    & docker compose -f $composePath exec -T $ServiceName rm -f $containerDumpPath | Out-Null
}
