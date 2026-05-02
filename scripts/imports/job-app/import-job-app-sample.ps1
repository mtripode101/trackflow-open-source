param (
    [string] $BffBaseUrl = "http://localhost:8095",
    [string] $InputDir = "C:\internalProject\trackflow\.local\imports\job-app",
    [string] $OutputDir = "C:\internalProject\trackflow\.local\imports\job-app\results",
    [int] $Limit = 5,
    [bool] $DryRun = $true,
    [bool] $VerboseDuplicateCheck = $false
)

$ErrorActionPreference = "Stop"

Write-Host @"
Sprint 8 controlled JobApp import hardening - final validation script.
Input source must be TSV exported from Docker dev.
Do not use fake CSV.
Do not use Docker local.
DryRun defaults to true.
Real import requires explicit -DryRun:`$false.
This script does not write directly to PostgreSQL.
This script does not modify source TSV files.
Duplicate detection is performed through the BFF and application timeline.
Repeated real imports are skipped when an imported JobApp job_id is already found.
"@

if ($Limit -lt 1) {
    throw "Limit must be greater than or equal to 1."
}

if ($Limit -gt 10) {
    Write-Warning "Limit is greater than 10. Sprint 8 controlled import should normally validate small batches first."
}

if ([string]::IsNullOrWhiteSpace($BffBaseUrl)) {
    throw "BffBaseUrl is required because Sprint 8 duplicate detection reads existing applications through the BFF."
}

$BffBaseUrl = $BffBaseUrl.TrimEnd("/")

if (-not (Test-Path -LiteralPath $InputDir)) {
    throw "InputDir does not exist: $InputDir"
}

try {
    New-Item -ItemType Directory -Force -Path $OutputDir | Out-Null
} catch {
    throw "Could not create OutputDir: $OutputDir. $($_.Exception.Message)"
}

if (-not $DryRun) {
    Write-Warning "REAL IMPORT MODE ENABLED."
    Write-Warning "BFF write endpoints will be called."
    Write-Warning "Duplicate records will be skipped when an existing imported JobApp job_id is found."
    Write-Warning "If duplicate detection fails, this script will not import that row."
}

$statusMap = @{
    "APPLIED" = "applied"
    "INTERVIEW_SCHEDULED" = "interview"
    "INTERVIEWED" = "interview"
    "REJECTED" = "rejected"
    "HIRED" = "offer"
    "OFFERED" = "offer"
}

$requiredJobApplicationColumns = @(
    "id",
    "job_id",
    "company_id",
    "position_id",
    "website_source",
    "source_link",
    "description",
    "date_applied",
    "status"
)

$requiredCompanyColumns = @("id", "name")
$requiredPositionColumns = @("id", "title")

function Convert-MySqlEscapedText {
    param (
        [AllowNull()]
        [string] $Value
    )

    if ($null -eq $Value -or $Value -eq "NULL") {
        return ""
    }

    $placeholder = ([char]0xE000).ToString()

    return $Value.
        Replace("\\", $placeholder).
        Replace("\t", "`t").
        Replace("\r", "`r").
        Replace("\n", "`n").
        Replace($placeholder, "\")
}

function Read-TsvFile {
    param (
        [Parameter(Mandatory = $true)]
        [string] $Path,

        [Parameter(Mandatory = $true)]
        [string[]] $RequiredColumns
    )

    if (-not (Test-Path -LiteralPath $Path)) {
        throw "Required input file is missing: $Path"
    }

    $rawLines = Get-Content -LiteralPath $Path -Encoding UTF8
    if ($rawLines.Count -eq 0) {
        throw "Required input file is empty: $Path"
    }

    $headers = @($rawLines[0] -split "`t", -1)
    if ($headers.Count -gt 0) {
        $headers[0] = $headers[0].TrimStart([char]0xFEFF)
    }

    $missingColumns = $RequiredColumns | Where-Object { $_ -notin $headers }
    if ($missingColumns.Count -gt 0) {
        throw "Missing required columns in ${Path}: $($missingColumns -join ', ')"
    }

    $rows = New-Object System.Collections.Generic.List[object]
    $rowNumber = 1

    foreach ($line in $rawLines | Select-Object -Skip 1) {
        $rowNumber++
        $values = @($line -split "`t", -1)

        if ($values.Count -ne $headers.Count) {
            Write-Warning "Skipping malformed TSV row $rowNumber in $Path. Expected $($headers.Count) columns, got $($values.Count)."
            continue
        }

        $row = [ordered]@{}
        for ($index = 0; $index -lt $headers.Count; $index++) {
            $row[$headers[$index]] = Convert-MySqlEscapedText $values[$index]
        }
        $row["_rowNumber"] = $rowNumber

        $rows.Add([pscustomobject]$row)
    }

    return $rows
}

function Build-Lookup {
    param (
        [Parameter(Mandatory = $true)]
        [object[]] $Rows,

        [Parameter(Mandatory = $true)]
        [string] $KeyColumn
    )

    $lookup = @{}
    foreach ($row in $Rows) {
        $key = [string]$row.$KeyColumn
        if (-not [string]::IsNullOrWhiteSpace($key)) {
            $lookup[$key] = $row
        }
    }

    return $lookup
}

function New-ImportNoteText {
    param (
        [Parameter(Mandatory = $true)]
        [object] $ApplicationRow
    )

    return @"
Imported from old JobApp.

JobApp job_id: $($ApplicationRow.job_id)
Source environment: Docker dev
Source database: jobapp_db
Source/platform: $($ApplicationRow.source_link)
Original job link: $($ApplicationRow.website_source)
Date applied: $($ApplicationRow.date_applied)

Description:
$($ApplicationRow.description)
"@
}

function New-ReportRow {
    param (
        [Parameter(Mandatory = $true)]
        [string] $RunId,

        [Parameter(Mandatory = $true)]
        [string] $Timestamp,

        [Parameter(Mandatory = $true)]
        [object] $ApplicationRow,

        [string] $CompanyName = "",
        [string] $Role = "",
        [string] $MappedStatus = "",
        [string] $Action = "",
        [string] $Result = "",
        [string] $TrackflowApplicationId = "",
        [string] $TrackflowPublicId = "",
        [bool] $NoteCreated = $false,
        [bool] $StatusChanged = $false,
        [string] $DuplicateCheckResult = "",
        [string] $DuplicateApplicationId = "",
        [string] $DuplicatePublicId = "",
        [string] $ErrorMessage = ""
    )

    [pscustomobject]@{
        runId = $RunId
        timestamp = $Timestamp
        dryRun = $DryRun
        inputDir = $InputDir
        limit = $Limit
        rowNumber = $ApplicationRow._rowNumber
        jobApplicationId = $ApplicationRow.id
        jobId = $ApplicationRow.job_id
        companyId = $ApplicationRow.company_id
        companyName = $CompanyName
        positionId = $ApplicationRow.position_id
        role = $Role
        sourceLink = $ApplicationRow.source_link
        websiteSource = $ApplicationRow.website_source
        dateApplied = $ApplicationRow.date_applied
        oldStatus = $ApplicationRow.status
        mappedStatus = $MappedStatus
        action = $Action
        result = $Result
        duplicateCheckResult = $DuplicateCheckResult
        duplicateApplicationId = $DuplicateApplicationId
        duplicatePublicId = $DuplicatePublicId
        trackflowApplicationId = $TrackflowApplicationId
        trackflowPublicId = $TrackflowPublicId
        noteCreated = $NoteCreated
        statusChanged = $StatusChanged
        errorMessage = $ErrorMessage
    }
}

function Invoke-BffJson {
    param (
        [Parameter(Mandatory = $true)]
        [string] $Uri,

        [Parameter(Mandatory = $true)]
        [object] $Body
    )

    $json = $Body | ConvertTo-Json -Depth 8
    return Invoke-RestMethod -Method Post -Uri $Uri -ContentType "application/json" -Body $json
}

function Invoke-BffGet {
    param (
        [Parameter(Mandatory = $true)]
        [string] $Uri
    )

    return Invoke-RestMethod -Method Get -Uri $Uri
}

function Get-ResponseItems {
    param (
        [AllowNull()]
        [object] $Response
    )

    if ($null -eq $Response) {
        return @()
    }

    if ($Response -is [System.Array]) {
        return @($Response)
    }

    $properties = @($Response.PSObject.Properties.Name)

    if ($properties -contains "value" -and $null -ne $Response.value) {
        return @($Response.value)
    }

    if ($properties -contains "items" -and $null -ne $Response.items) {
        return @($Response.items)
    }

    if ($properties -contains "content" -and $null -ne $Response.content) {
        return @($Response.content)
    }

    return @($Response)
}

function Get-TextValue {
    param (
        [AllowNull()]
        [object] $Value
    )

    if ($null -eq $Value) {
        return ""
    }

    return [string]$Value
}

function Get-ImportedJobAppIdFromText {
    param (
        [AllowNull()]
        [string] $Text
    )

    if ([string]::IsNullOrWhiteSpace($Text)) {
        return ""
    }

    $match = [regex]::Match($Text, "JobApp\s+job_id\s*:\s*(?<jobId>[^\r\n]+)", [System.Text.RegularExpressions.RegexOptions]::IgnoreCase)

    if (-not $match.Success) {
        return ""
    }

    return $match.Groups["jobId"].Value.Trim()
}

# Finds a previous controlled import by reading applications through the BFF and scanning timeline descriptions for the JobApp job_id marker.
function Find-ExistingImportedJobAppApplication {
    param (
        [Parameter(Mandatory = $true)]
        [string] $JobId,

        [Parameter(Mandatory = $true)]
        [string] $BffBaseUrl,

        [bool] $VerboseDuplicateCheck = $false
    )

    $normalizedJobId = ([string]$JobId).Trim()
    if ([string]::IsNullOrWhiteSpace($normalizedJobId)) {
        return $null
    }

    $applicationsResponse = Invoke-BffGet -Uri "$BffBaseUrl/api/v1/job-search/applications"
    $applications = Get-ResponseItems -Response $applicationsResponse

    if ($VerboseDuplicateCheck) {
        Write-Host "DUPLICATE_CHECK applicationsRead=$($applications.Count) targetJobId=$normalizedJobId"
    }

    foreach ($application in $applications) {
        $applicationId = Get-TextValue $application.applicationId
        if ([string]::IsNullOrWhiteSpace($applicationId)) {
            continue
        }

        $timelineResponse = Invoke-BffGet -Uri "$BffBaseUrl/api/v1/job-search/applications/$applicationId/timeline"
        $timelineEntries = Get-ResponseItems -Response $timelineResponse

        if ($VerboseDuplicateCheck) {
            Write-Host "DUPLICATE_CHECK applicationId=$applicationId publicId=$($application.publicId) timelineEntries=$($timelineEntries.Count)"
        }

        foreach ($entry in $timelineEntries) {
            $description = Get-TextValue $entry.description
            $foundJobId = Get-ImportedJobAppIdFromText -Text $description

            if ($VerboseDuplicateCheck -and -not [string]::IsNullOrWhiteSpace($foundJobId)) {
                Write-Host "DUPLICATE_CHECK foundMarker applicationId=$applicationId publicId=$($application.publicId) foundJobId=$foundJobId"
            }

            if ($foundJobId -eq $normalizedJobId) {
                return [pscustomobject]@{
                    applicationId = $application.applicationId
                    publicId = $application.publicId
                    title = $application.title
                }
            }
        }
    }

    return $null
}

$jobApplicationFile = Join-Path $InputDir "job_application.tsv"
$companyFile = Join-Path $InputDir "company.tsv"
$positionFile = Join-Path $InputDir "position.tsv"

$companies = Read-TsvFile -Path $companyFile -RequiredColumns $requiredCompanyColumns
$positions = Read-TsvFile -Path $positionFile -RequiredColumns $requiredPositionColumns
$jobApplications = Read-TsvFile -Path $jobApplicationFile -RequiredColumns $requiredJobApplicationColumns

$companyById = Build-Lookup -Rows $companies -KeyColumn "id"
$positionById = Build-Lookup -Rows $positions -KeyColumn "id"

$runId = [guid]::NewGuid().ToString()
$timestamp = Get-Date -Format "yyyyMMdd-HHmmss"
$reportFile = Join-Path $OutputDir "job-app-import-sample-results-$timestamp.csv"
$results = New-Object System.Collections.Generic.List[object]
$processedValidRows = 0

Write-Host "DryRun: $DryRun"
Write-Host "Limit: $Limit"
Write-Host "InputDir: $InputDir"
Write-Host "OutputDir: $OutputDir"
Write-Host "Duplicate detection: BFF timeline marker lookup"
Write-Host "Duplicate check behavior: dry-run reports WOULD_SKIP_DUPLICATE; real run reports SKIPPED_DUPLICATE"
Write-Host "VerboseDuplicateCheck: $VerboseDuplicateCheck"

foreach ($application in $jobApplications) {
    if ($processedValidRows -ge $Limit) {
        break
    }

    try {
        $company = $companyById[[string]$application.company_id]
        if ($null -eq $company -or [string]::IsNullOrWhiteSpace($company.name)) {
            $results.Add((New-ReportRow -RunId $runId -Timestamp $timestamp -ApplicationRow $application -Action "SKIPPED_MISSING_COMPANY" -Result "SKIPPED_MISSING_COMPANY" -ErrorMessage "Company join missing or company name is blank."))
            Write-Host "SKIPPED_MISSING_COMPANY row=$($application._rowNumber) job_application_id=$($application.id)"
            continue
        }

        $position = $positionById[[string]$application.position_id]
        if ($null -eq $position -or [string]::IsNullOrWhiteSpace($position.title)) {
            $results.Add((New-ReportRow -RunId $runId -Timestamp $timestamp -ApplicationRow $application -CompanyName $company.name -Action "SKIPPED_MISSING_POSITION" -Result "SKIPPED_MISSING_POSITION" -ErrorMessage "Position join missing or role/title is blank."))
            Write-Host "SKIPPED_MISSING_POSITION row=$($application._rowNumber) job_application_id=$($application.id)"
            continue
        }

        $oldStatus = ([string]$application.status).Trim().ToUpperInvariant()
        if (-not $statusMap.ContainsKey($oldStatus)) {
            $results.Add((New-ReportRow -RunId $runId -Timestamp $timestamp -ApplicationRow $application -CompanyName $company.name -Role $position.title -Action "SKIPPED_UNKNOWN_STATUS" -Result "SKIPPED_UNKNOWN_STATUS" -ErrorMessage "Unknown JobApp status: $($application.status)"))
            Write-Host "SKIPPED_UNKNOWN_STATUS row=$($application._rowNumber) job_application_id=$($application.id) status=$($application.status)"
            continue
        }

        $processedValidRows++
        $mappedStatus = $statusMap[$oldStatus]
        $createPayload = @{
            company = $company.name
            role = $position.title
            jobLink = $application.website_source
        }
        $notePayload = @{
            text = New-ImportNoteText -ApplicationRow $application
        }
        $statusPayload = @{
            targetStatus = $mappedStatus
        }

        $existingImport = $null

        try {
            $existingImport = Find-ExistingImportedJobAppApplication -JobId $application.job_id -BffBaseUrl $BffBaseUrl -VerboseDuplicateCheck $VerboseDuplicateCheck
        } catch {
            $results.Add((New-ReportRow `
                -RunId $runId `
                -Timestamp $timestamp `
                -ApplicationRow $application `
                -CompanyName $company.name `
                -Role $position.title `
                -MappedStatus $mappedStatus `
                -Action "FAILED_DUPLICATE_CHECK" `
                -Result "FAILED_DUPLICATE_CHECK" `
                -DuplicateCheckResult "DUPLICATE_CHECK_FAILED" `
                -ErrorMessage $_.Exception.Message))

            Write-Host "FAILED_DUPLICATE_CHECK row=$($application._rowNumber) job_id=$($application.job_id) error=$($_.Exception.Message)"
            continue
        }

        if ($null -ne $existingImport) {
            if ($DryRun) {
                $results.Add((New-ReportRow `
                    -RunId $runId `
                    -Timestamp $timestamp `
                    -ApplicationRow $application `
                    -CompanyName $company.name `
                    -Role $position.title `
                    -MappedStatus $mappedStatus `
                    -Action "WOULD_SKIP_DUPLICATE" `
                    -Result "WOULD_SKIP_DUPLICATE" `
                    -DuplicateCheckResult "DUPLICATE_FOUND" `
                    -DuplicateApplicationId $existingImport.applicationId `
                    -DuplicatePublicId $existingImport.publicId))

                Write-Host "WOULD_SKIP_DUPLICATE row=$($application._rowNumber) job_id=$($application.job_id) existingApplicationId=$($existingImport.applicationId) existingPublicId=$($existingImport.publicId)"
            } else {
                $results.Add((New-ReportRow `
                    -RunId $runId `
                    -Timestamp $timestamp `
                    -ApplicationRow $application `
                    -CompanyName $company.name `
                    -Role $position.title `
                    -MappedStatus $mappedStatus `
                    -Action "SKIPPED_DUPLICATE" `
                    -Result "SKIPPED_DUPLICATE" `
                    -DuplicateCheckResult "DUPLICATE_FOUND" `
                    -DuplicateApplicationId $existingImport.applicationId `
                    -DuplicatePublicId $existingImport.publicId))

                Write-Host "SKIPPED_DUPLICATE row=$($application._rowNumber) job_id=$($application.job_id) existingApplicationId=$($existingImport.applicationId) existingPublicId=$($existingImport.publicId)"
            }

            continue
        }

        if ($DryRun) {
            $results.Add((New-ReportRow `
                -RunId $runId `
                -Timestamp $timestamp `
                -ApplicationRow $application `
                -CompanyName $company.name `
                -Role $position.title `
                -MappedStatus $mappedStatus `
                -Action "WOULD_IMPORT" `
                -Result "WOULD_IMPORT" `
                -DuplicateCheckResult "NOT_DUPLICATE"))

            Write-Host "WOULD_IMPORT row=$($application._rowNumber) job_application_id=$($application.id) job_id=$($application.job_id) company='$($company.name)' role='$($position.title)' mappedStatus=$mappedStatus duplicateCheck=NOT_DUPLICATE"
            continue
        }

        $trackflowApplicationId = ""
        $trackflowPublicId = ""
        $noteCreated = $false
        $statusChanged = $false

        try {
            $createdApplication = Invoke-BffJson -Uri "$BffBaseUrl/api/v1/job-search/applications" -Body $createPayload
            $trackflowApplicationId = $createdApplication.applicationId
            $trackflowPublicId = $createdApplication.publicId

            if ([string]::IsNullOrWhiteSpace($trackflowApplicationId)) {
                $results.Add((New-ReportRow `
                    -RunId $runId `
                    -Timestamp $timestamp `
                    -ApplicationRow $application `
                    -CompanyName $company.name `
                    -Role $position.title `
                    -MappedStatus $mappedStatus `
                    -Action "FAILED_CREATE_APPLICATION" `
                    -Result "FAILED_CREATE_APPLICATION" `
                    -TrackflowPublicId $trackflowPublicId `
                    -DuplicateCheckResult "NOT_DUPLICATE" `
                    -ErrorMessage "BFF response did not include applicationId."))

                Write-Host "FAILED_CREATE_APPLICATION row=$($application._rowNumber) missing applicationId"
                continue
            }
        } catch {
            $results.Add((New-ReportRow `
                -RunId $runId `
                -Timestamp $timestamp `
                -ApplicationRow $application `
                -CompanyName $company.name `
                -Role $position.title `
                -MappedStatus $mappedStatus `
                -Action "FAILED_CREATE_APPLICATION" `
                -Result "FAILED_CREATE_APPLICATION" `
                -DuplicateCheckResult "NOT_DUPLICATE" `
                -ErrorMessage $_.Exception.Message))

            Write-Host "FAILED_CREATE_APPLICATION row=$($application._rowNumber) error=$($_.Exception.Message)"
            continue
        }

        try {
            Invoke-BffJson -Uri "$BffBaseUrl/api/v1/job-search/applications/$trackflowApplicationId/notes" -Body $notePayload | Out-Null
            $noteCreated = $true
        } catch {
            $results.Add((New-ReportRow `
                -RunId $runId `
                -Timestamp $timestamp `
                -ApplicationRow $application `
                -CompanyName $company.name `
                -Role $position.title `
                -MappedStatus $mappedStatus `
                -Action "FAILED_CREATE_NOTE" `
                -Result "FAILED_CREATE_NOTE" `
                -TrackflowApplicationId $trackflowApplicationId `
                -TrackflowPublicId $trackflowPublicId `
                -NoteCreated $noteCreated `
                -DuplicateCheckResult "NOT_DUPLICATE" `
                -ErrorMessage $_.Exception.Message))

            Write-Host "FAILED_CREATE_NOTE row=$($application._rowNumber) trackflowApplicationId=$trackflowApplicationId error=$($_.Exception.Message)"
            continue
        }

        if ($mappedStatus -ne "saved") {
            try {
                Invoke-BffJson -Uri "$BffBaseUrl/api/v1/job-search/applications/$trackflowApplicationId/status-changes" -Body $statusPayload | Out-Null
                $statusChanged = $true
            } catch {
                $results.Add((New-ReportRow `
                    -RunId $runId `
                    -Timestamp $timestamp `
                    -ApplicationRow $application `
                    -CompanyName $company.name `
                    -Role $position.title `
                    -MappedStatus $mappedStatus `
                    -Action "FAILED_CHANGE_STATUS" `
                    -Result "FAILED_CHANGE_STATUS" `
                    -TrackflowApplicationId $trackflowApplicationId `
                    -TrackflowPublicId $trackflowPublicId `
                    -NoteCreated $noteCreated `
                    -StatusChanged $statusChanged `
                    -DuplicateCheckResult "NOT_DUPLICATE" `
                    -ErrorMessage $_.Exception.Message))

                Write-Host "FAILED_CHANGE_STATUS row=$($application._rowNumber) trackflowApplicationId=$trackflowApplicationId error=$($_.Exception.Message)"
                continue
            }
        }

        $results.Add((New-ReportRow `
            -RunId $runId `
            -Timestamp $timestamp `
            -ApplicationRow $application `
            -CompanyName $company.name `
            -Role $position.title `
            -MappedStatus $mappedStatus `
            -Action "IMPORTED" `
            -Result "IMPORTED" `
            -TrackflowApplicationId $trackflowApplicationId `
            -TrackflowPublicId $trackflowPublicId `
            -NoteCreated $noteCreated `
            -StatusChanged $statusChanged `
            -DuplicateCheckResult "NOT_DUPLICATE"))

        Write-Host "IMPORTED row=$($application._rowNumber) trackflowApplicationId=$trackflowApplicationId publicId=$trackflowPublicId"
    } catch {
        $results.Add((New-ReportRow -RunId $runId -Timestamp $timestamp -ApplicationRow $application -Action "FAILED_UNEXPECTED" -Result "FAILED_UNEXPECTED" -ErrorMessage $_.Exception.Message))
        Write-Host "FAILED_UNEXPECTED row=$($application._rowNumber) job_application_id=$($application.id) error=$($_.Exception.Message)"
        continue
    }
}

$results | Export-Csv -Path $reportFile -NoTypeInformation -Encoding UTF8

Write-Host "Result report created: $reportFile"
Write-Host "Rows reported: $($results.Count)"
Write-Host "Valid rows processed: $processedValidRows"
