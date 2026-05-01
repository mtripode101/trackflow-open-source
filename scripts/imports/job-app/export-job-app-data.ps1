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

# This script exports one selected MySQL table to TSV using a read-only SELECT.
# It intentionally preserves tab delimiters instead of doing unsafe tab-to-comma CSV conversion.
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

$outputFile = Join-Path $OutputDir "$Table.tsv"

$dataArgs = @("--host=$DbHost", "--port=$Port", "--user=$User")
if (-not [string]::IsNullOrWhiteSpace($password)) {
    $dataArgs += "--password=$password"
}
$dataArgs += @("--batch", "--quick", "-e", "SELECT * FROM $Table;", $Database)

& mysql @dataArgs | Set-Content -Path $outputFile

Write-Host "TSV export completed."
Write-Host "TSV file: $outputFile"
