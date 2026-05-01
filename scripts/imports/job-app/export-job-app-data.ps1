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

    [Parameter(Mandatory = $true)]
    [string]$Table,

    [string]$OutputDir = ".local/imports/job-app",

    [switch]$PromptForPassword
)

$ErrorActionPreference = "Stop"

# This script exports one selected MySQL table to a CSV file using a read-only SELECT.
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

$outputFile = Join-Path $OutputDir "$Table.csv"

$dataArgs = @("--host=$DbHost", "--port=$Port", "--user=$User")
if (-not [string]::IsNullOrWhiteSpace($password)) {
    $dataArgs += "--password=$password"
}
$dataArgs += @("--batch", "--raw", "-e", "SELECT * FROM $Table;", $Database)

& mysql @dataArgs |
    ForEach-Object { $_ -replace "`t", "," } |
    Set-Content -Path $outputFile

Write-Host "CSV export completed."
Write-Host "CSV file: $outputFile"
