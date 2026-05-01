param(
    [Parameter(Mandatory = $true)]
    [Alias("Host")]
    [string]$DbHost,

    [Parameter(Mandatory = $true)]
    [int]$Port,

    [Parameter(Mandatory = $true)]
    [string]$Database,

    [Parameter(Mandatory = $true)]
    [string]$User,

    [string[]]$Tables = @("candidate", "company", "position", "job_application", "interview", "job_offer"),

    [int]$Limit = 20,

    [string]$OutputDir = ".local/imports/job-app",

    [switch]$PromptForPassword
)

$ErrorActionPreference = "Stop"

# This script exports small read-only samples from selected tables to TSV files.
function Get-PasswordValue {
    if ($PromptForPassword) {
        $securePassword = Read-Host "Enter MySQL password" -AsSecureString
        $credential = New-Object System.Management.Automation.PSCredential("unused", $securePassword)
        return $credential.GetNetworkCredential().Password
    }

    return $env:JOBAPP_MYSQL_PASSWORD
}

$password = Get-PasswordValue

New-Item -ItemType Directory -Force -Path $OutputDir | Out-Null

foreach ($table in $Tables) {
    $sampleFile = Join-Path $OutputDir "$table-sample.tsv"

    $sampleArgs = @("--host=$DbHost", "--port=$Port", "--user=$User")
    if (-not [string]::IsNullOrWhiteSpace($password)) {
        $sampleArgs += "--password=$password"
    }
    $sampleArgs += @("--batch", "--raw", "-e", "SELECT * FROM $table LIMIT $Limit;", $Database)

    & mysql @sampleArgs |
        Set-Content -Path $sampleFile

    Write-Host "Sample exported: $sampleFile"
}

Write-Host "Sample export completed."
