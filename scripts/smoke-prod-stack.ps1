param (
    [string] $ComposeFile = "docker-compose.prod.yml",
    [string] $BackendHealthUrl = "http://localhost:8296/actuator/health",
    [string] $BffHealthUrl = "http://localhost:8295/actuator/health",
    [string] $BffApplicationsUrl = "http://localhost:8295/api/v1/job-search/applications",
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

function Assert-ServiceRunning {
    param (
        [string[]] $RunningServices,
        [string] $ServiceName
    )

    if ($RunningServices -notcontains $ServiceName) {
        throw "Expected compose service is not running: $ServiceName"
    }

    Write-Host "Service running: $ServiceName"
}

function Assert-HealthEndpoint {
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

function Assert-HttpOk {
    param (
        [string] $Name,
        [string] $Url
    )

    $response = Invoke-WebRequest -Uri $Url -UseBasicParsing -TimeoutSec $TimeoutSeconds
    if ($response.StatusCode -ne 200) {
        throw "$Name smoke check failed at $Url with status $($response.StatusCode)."
    }

    Write-Host "$Name responded with HTTP 200"
}

$composePath = Resolve-RepoPath $ComposeFile
if (-not (Test-Path -LiteralPath $composePath)) {
    throw "Compose file not found: $composePath"
}

Write-Host "TrackFlow prod-like smoke validation"
Write-Host "Compose file: $composePath"
Write-Host ""

Invoke-CheckedNative "docker" @("compose", "-f", $composePath, "ps")

$runningServices = & docker compose -f $composePath ps --services --filter "status=running"
if ($LASTEXITCODE -ne 0) {
    throw "docker compose ps --services failed."
}

Assert-ServiceRunning -RunningServices $runningServices -ServiceName "postgres"
Assert-ServiceRunning -RunningServices $runningServices -ServiceName "backend"
Assert-ServiceRunning -RunningServices $runningServices -ServiceName "bff"

Assert-HealthEndpoint -Name "Backend" -Url $BackendHealthUrl
Assert-HealthEndpoint -Name "BFF" -Url $BffHealthUrl
Assert-HttpOk -Name "BFF application list" -Url $BffApplicationsUrl

Write-Host "Prod-like smoke validation completed."
