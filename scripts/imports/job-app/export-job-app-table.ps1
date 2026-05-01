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

# This script inspects one MySQL table with read-only metadata queries.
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

$describeFile = Join-Path $OutputDir "$Table-describe.tsv"
$createFile = Join-Path $OutputDir "$Table-create.sql"

$describeArgs = @("--host=$DbHost", "--port=$Port", "--user=$User")
if (-not [string]::IsNullOrWhiteSpace($password)) {
    $describeArgs += "--password=$password"
}
$describeArgs += @("--batch", "--skip-column-names", "-e", "DESCRIBE $Table;", $Database)

& mysql @describeArgs |
    Set-Content -Path $describeFile

$createArgs = @("--host=$DbHost", "--port=$Port", "--user=$User")
if (-not [string]::IsNullOrWhiteSpace($password)) {
    $createArgs += "--password=$password"
}
$createArgs += @("--batch", "--raw", "--skip-column-names", "-e", "SHOW CREATE TABLE $Table;", $Database)

& mysql @createArgs |
    Set-Content -Path $createFile

Write-Host "Table inspection completed."
Write-Host "Describe file: $describeFile"
Write-Host "Create-table file: $createFile"
