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

    [string]$OutputDir = ".local/imports/job-app",

    [switch]$PromptForPassword
)

$ErrorActionPreference = "Stop"

# This script exports schema metadata only. It does not modify source data.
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

$schemaFile = Join-Path $OutputDir "job-app-schema.sql"
$tablesFile = Join-Path $OutputDir "job-app-tables.txt"
$columnsFile = Join-Path $OutputDir "job-app-columns.tsv"

$mysqldumpArgs = @("--no-data", "--host=$DbHost", "--port=$Port", "--user=$User")
if (-not [string]::IsNullOrWhiteSpace($password)) {
    $mysqldumpArgs += "--password=$password"
}
$mysqldumpArgs += $Database

& mysqldump @mysqldumpArgs | Set-Content -Path $schemaFile

$mysqlArgs = @("--host=$DbHost", "--port=$Port", "--user=$User")
if (-not [string]::IsNullOrWhiteSpace($password)) {
    $mysqlArgs += "--password=$password"
}
$mysqlArgs += @("--batch", "--skip-column-names", "-e", "SHOW TABLES;", $Database)

$tableNames = & mysql @mysqlArgs
$tableNames | Set-Content -Path $tablesFile

$columnRows = foreach ($table in $tableNames) {
    $describeArgs = @("--host=$DbHost", "--port=$Port", "--user=$User")
    if (-not [string]::IsNullOrWhiteSpace($password)) {
        $describeArgs += "--password=$password"
    }
    $describeArgs += @("--batch", "--skip-column-names", "-e", "DESCRIBE $table;", $Database)

    & mysql @describeArgs |
        ForEach-Object { "$table`t$_" }
}

$columnRows | Set-Content -Path $columnsFile

Write-Host "Schema export completed."
Write-Host "Schema file: $schemaFile"
Write-Host "Tables file: $tablesFile"
Write-Host "Columns file: $columnsFile"
