param (
    [string] $PostgresComposeFile = "docker-compose.local.yml",
    [string] $PostgresService = "postgres",
    [string] $PostgresUser = "trackflow",
    [string] $PostgresDatabase = "trackflow",
    [string] $BackendHealthUrl = "http://localhost:8096/actuator/health",
    [string] $BffHealthUrl = "http://localhost:8095/actuator/health",
    [string] $FrontendUrl = "http://localhost:5173/",
    [int] $TimeoutSeconds = 10,
    [int] $Retries = 12,
    [int] $RetryDelaySeconds = 5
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

function Convert-ResponseContentToString {
    param ($Content)

    if ($Content -is [byte[]]) {
        return [System.Text.Encoding]::UTF8.GetString($Content)
    }

    return [string] $Content
}

function Invoke-WithRetry {
    param (
        [string] $Description,
        [scriptblock] $Action
    )

    for ($attempt = 1; $attempt -le $Retries; $attempt++) {
        try {
            & $Action
            return
        } catch {
            if ($attempt -eq $Retries) {
                throw "$Description failed after $Retries attempts. Last error: $($_.Exception.Message)"
            }

            Write-Host "$Description not ready yet. Attempt $attempt/$Retries failed; retrying in ${RetryDelaySeconds}s..."
            Start-Sleep -Seconds $RetryDelaySeconds
        }
    }
}

function Assert-HealthEndpoint {
    param (
        [string] $Name,
        [string] $Url
    )

    Invoke-WithRetry "$Name health check" {
        $response = Invoke-WebRequest -Uri $Url -UseBasicParsing -TimeoutSec $TimeoutSeconds
        $content = Convert-ResponseContentToString $response.Content

        if ($response.StatusCode -ne 200 -or $content -notmatch '"status"\s*:\s*"UP"') {
            throw "$Name health check failed at $Url. Response: $content"
        }

        Write-Host "$Name health: UP"
    }
}

function Assert-HttpOk {
    param (
        [string] $Name,
        [string] $Url
    )

    Invoke-WithRetry "$Name availability check" {
        $response = Invoke-WebRequest -Uri $Url -UseBasicParsing -TimeoutSec $TimeoutSeconds

        if ($response.StatusCode -ne 200) {
            throw "$Name smoke check failed at $Url with status $($response.StatusCode)."
        }

        Write-Host "$Name responded with HTTP 200"
    }
}

$composePath = Resolve-RepoPath $PostgresComposeFile

if (-not (Test-Path -LiteralPath $composePath)) {
    throw "Compose file not found: $composePath"
}

Write-Host "TrackFlow local debug smoke validation"
Write-Host "Postgres compose file: $composePath"
Write-Host ""

Invoke-CheckedNative "docker" @(
    "compose",
    "-f",
    $composePath,
    "exec",
    $PostgresService,
    "pg_isready",
    "-U",
    $PostgresUser,
    "-d",
    $PostgresDatabase
)

Assert-HealthEndpoint -Name "Backend" -Url $BackendHealthUrl
Assert-HealthEndpoint -Name "BFF" -Url $BffHealthUrl
Assert-HttpOk -Name "Frontend" -Url $FrontendUrl

Write-Host ""
Write-Host "TrackFlow local debug smoke validation completed successfully."
