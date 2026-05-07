param (
    [Parameter(Mandatory = $true)]
    [string] $InputFile,
    [string] $ComposeFile = "docker-compose.prod.yml",
    [string] $ServiceName = "postgres",
    [string] $Database = $(if ($env:PROD_POSTGRES_DB) { $env:PROD_POSTGRES_DB } else { "trackflow_prod" }),
    [string] $DatabaseUser = $(if ($env:PROD_POSTGRES_USER) { $env:PROD_POSTGRES_USER } else { "trackflow" }),
    [string] $DatabasePassword = $(if ($env:PROD_POSTGRES_PASSWORD) { $env:PROD_POSTGRES_PASSWORD } else { "change-me" }),
    [switch] $Force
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

function Resolve-ExistingInput {
    param ([string] $Path)

    if (Test-Path -LiteralPath $Path) {
        return (Resolve-Path -LiteralPath $Path).Path
    }

    $repoPath = Resolve-RepoPath $Path
    if (Test-Path -LiteralPath $repoPath) {
        return (Resolve-Path -LiteralPath $repoPath).Path
    }

    throw "Input dump not found: $Path"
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

$resolvedInputFile = Resolve-ExistingInput $InputFile

Write-Host "TrackFlow prod-like PostgreSQL restore"
Write-Host "Compose file: $composePath"
Write-Host "Service: $ServiceName"
Write-Host "Database: $Database"
Write-Host "Input: $resolvedInputFile"
Write-Host ""
Write-Host "WARNING: this restore uses pg_restore --clean --if-exists."
Write-Host "Existing database objects may be dropped before being restored."

if (-not $Force) {
    $confirmation = Read-Host "Type RESTORE to continue"
    if ($confirmation -ne "RESTORE") {
        throw "Restore cancelled."
    }
}

$runId = Get-Date -Format "yyyyMMddHHmmss"
$containerDumpPath = "/tmp/trackflow-prod-restore-$runId.dump"
$containerTarget = "${ServiceName}:$containerDumpPath"

try {
    Invoke-CheckedNative "docker" @(
        "compose", "-f", $composePath,
        "cp", $resolvedInputFile, $containerTarget
    )

    Invoke-CheckedNative "docker" @(
        "compose", "-f", $composePath,
        "exec", "-T", "-e", "PGPASSWORD=$DatabasePassword",
        $ServiceName,
        "pg_restore",
        "--clean",
        "--if-exists",
        "--no-owner",
        "--no-privileges",
        "-U", $DatabaseUser,
        "-d", $Database,
        $containerDumpPath
    )

    Write-Host "Restore completed from: $resolvedInputFile"
}
finally {
    & docker compose -f $composePath exec -T $ServiceName rm -f $containerDumpPath | Out-Null
}
