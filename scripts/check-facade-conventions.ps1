param (
    [string] $BackendRuntimeFacadePath = "backend/trackflow-backend/src/main/java/com/trackflow/backend/module/runtime/application/facade",
    [string] $BffRuntimeFacadePath = "backend/trackflow-bff/src/main/java/com/trackflow/bff/runtime/application"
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

function Assert-FileContains {
    param (
        [string] $Path,
        [string] $Pattern,
        [string] $Message
    )

    $text = Get-Content -LiteralPath $Path -Raw
    if ($text -notmatch $Pattern) {
        throw $Message
    }
}

$backendFacadeDir = Resolve-RepoPath $BackendRuntimeFacadePath
$bffFacadeDir = Resolve-RepoPath $BffRuntimeFacadePath

$backendInterface = Join-Path $backendFacadeDir "RuntimeApplicationFacade.java"
$backendImplementation = Join-Path $backendFacadeDir "DefaultRuntimeApplicationFacade.java"
$bffInterface = Join-Path $bffFacadeDir "RuntimeTemplateBffFacade.java"
$bffImplementation = Join-Path $bffFacadeDir "DefaultRuntimeTemplateBffFacade.java"

foreach ($file in @($backendInterface, $backendImplementation, $bffInterface, $bffImplementation)) {
    if (-not (Test-Path -LiteralPath $file)) {
        throw "Missing facade convention file: $file"
    }
}

Assert-FileContains $backendInterface "interface\s+RuntimeApplicationFacade" "Backend runtime facade must declare RuntimeApplicationFacade interface."
Assert-FileContains $backendImplementation "@Service" "Backend runtime facade implementation must be a Spring @Service."
Assert-FileContains $backendImplementation "class\s+DefaultRuntimeApplicationFacade\s+implements\s+RuntimeApplicationFacade" "Backend runtime facade implementation must implement RuntimeApplicationFacade."

Assert-FileContains $bffInterface "interface\s+RuntimeTemplateBffFacade" "BFF runtime facade must declare RuntimeTemplateBffFacade interface."
Assert-FileContains $bffImplementation "@Service" "BFF runtime facade implementation must be a Spring @Service."
Assert-FileContains $bffImplementation "class\s+DefaultRuntimeTemplateBffFacade\s+implements\s+RuntimeTemplateBffFacade" "BFF runtime facade implementation must implement RuntimeTemplateBffFacade."

$backendImplementationText = Get-Content -LiteralPath $backendImplementation -Raw
$bffImplementationText = Get-Content -LiteralPath $bffImplementation -Raw

if ($backendImplementationText -match "@RestController|@Controller") {
    throw "Backend facade implementation must not be a controller."
}

if ($bffImplementationText -match "@RestController|@Controller") {
    throw "BFF facade implementation must not be a controller."
}

Write-Host "Facade convention check passed."
Write-Host "- Backend runtime facade interface + implementation service exists"
Write-Host "- BFF runtime facade interface + implementation service exists"
Write-Host "- Facade implementations are not controllers"
