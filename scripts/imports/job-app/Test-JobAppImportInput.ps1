param(
    [string]$InputDir = ".local/imports/job-app/import-input",

    [string]$SourceEnvironment = "Docker dev",

    [string]$SourceContainer = "jobapp-mysql-dev",

    [string]$SourceDatabase = "jobapp_db"
)

$ErrorActionPreference = "Stop"

if ($SourceContainer -ne "jobapp-mysql-dev" -or $SourceDatabase -ne "jobapp_db") {
    throw "Sprint 7 input validation only accepts Docker dev source jobapp-mysql-dev / jobapp_db."
}

$expectedColumns = @{
    "job_application.tsv" = @(
        "id",
        "created_at",
        "updated_at",
        "date_applied",
        "date_rejected",
        "description",
        "job_id",
        "source_link",
        "status",
        "website_source",
        "candidate_id",
        "company_id",
        "position_id"
    )
}

$expectedCounts = @{
    "job_application.tsv" = 148
    "company.tsv" = 128
    "position.tsv" = 154
}

$results = foreach ($fileName in $expectedCounts.Keys) {
    $path = Join-Path $InputDir $fileName
    if (-not (Test-Path $path)) {
        [pscustomobject]@{
            file = $fileName
            sourceEnvironment = $SourceEnvironment
            sourceContainer = $SourceContainer
            sourceDatabase = $SourceDatabase
            expectedColumnsPresent = $false
            logicalRowsParsed = 0
            expectedRows = $expectedCounts[$fileName]
            invalidRows = 1
            status = "missing_file"
        }
        continue
    }

    $lines = Get-Content -Path $path
    if ($lines.Count -eq 0) {
        [pscustomobject]@{
            file = $fileName
            sourceEnvironment = $SourceEnvironment
            sourceContainer = $SourceContainer
            sourceDatabase = $SourceDatabase
            expectedColumnsPresent = $false
            logicalRowsParsed = 0
            expectedRows = $expectedCounts[$fileName]
            invalidRows = 1
            status = "empty_file"
        }
        continue
    }

    $headers = $lines[0] -split "`t", -1
    $missingColumns = @()
    if ($expectedColumns.ContainsKey($fileName)) {
        $missingColumns = $expectedColumns[$fileName] | Where-Object { $_ -notin $headers }
    }

    $invalidRows = 0
    foreach ($line in $lines | Select-Object -Skip 1) {
        $columnCount = ($line -split "`t", -1).Count
        if ($columnCount -ne $headers.Count) {
            $invalidRows++
        }
    }

    $logicalRows = [Math]::Max($lines.Count - 1, 0)
    $rowCountMatches = $logicalRows -eq $expectedCounts[$fileName]
    $columnsPresent = $missingColumns.Count -eq 0

    [pscustomobject]@{
        file = $fileName
        sourceEnvironment = $SourceEnvironment
        sourceContainer = $SourceContainer
        sourceDatabase = $SourceDatabase
        expectedColumnsPresent = $columnsPresent
        logicalRowsParsed = $logicalRows
        expectedRows = $expectedCounts[$fileName]
        invalidRows = $invalidRows
        status = if ($columnsPresent -and $rowCountMatches -and $invalidRows -eq 0) { "ok" } else { "review" }
    }
}

$results |
    Format-Table file, sourceEnvironment, sourceContainer, sourceDatabase, expectedColumnsPresent, logicalRowsParsed, expectedRows, invalidRows, status -AutoSize |
    Out-String -Width 220 |
    Write-Host

$hasInvalidInput = $results | Where-Object {
    $_.status -ne "ok"
}

if ($hasInvalidInput) {
    throw "Sprint 7 import input validation failed. Review the table above."
}

Write-Host "Sprint 7 import input validation passed."
