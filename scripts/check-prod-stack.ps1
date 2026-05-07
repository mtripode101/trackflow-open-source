param (
    [string] $ComposeFile = "docker-compose.prod.yml",
    [string] $BackendHealthUrl = "http://localhost:8296/actuator/health",
    [string] $BffHealthUrl = "http://localhost:8295/actuator/health",
    [int] $TimeoutSeconds = 10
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

function Test-HealthEndpoint {
    param (
        [string] $Name,
        [string] $Url
    )

    $response = Invoke-WebRequest -Uri $Url -UseBasicParsing -TimeoutSec $TimeoutSeconds
    if ($response.StatusCode -ne 200 -or $response.Content -notmatch '"status"\s*:\s*"UP"') {
        throw "$Name health check failed at $Url. Response: $($response.Content)"
    }

    Write-Host "$Name health: UP"
}

$composePath = Resolve-RepoPath $ComposeFile
if (-not (Test-Path -LiteralPath $composePath)) {
    throw "Compose file not found: $composePath"
}

Write-Host "TrackFlow prod-like stack check"
Write-Host "Compose file: $composePath"
Write-Host ""

docker compose -f $composePath ps
if ($LASTEXITCODE -ne 0) {
    throw "docker compose ps failed."
}

Write-Host ""
Test-HealthEndpoint "Backend" $BackendHealthUrl
Test-HealthEndpoint "BFF" $BffHealthUrl
Write-Host "Prod-like stack check completed."
