[CmdletBinding()]
param(
    [Parameter(Mandatory = $true)]
    [string] $Jdk21,

    [Parameter(Mandatory = $true)]
    [string] $Jdk25
)

$ErrorActionPreference = 'Stop'
$repoRoot = (Resolve-Path (Join-Path $PSScriptRoot '..')).Path

function Invoke-EditionBuild([string] $Version, [string] $Loader, [string] $JavaHome) {
    $project = Join-Path $repoRoot "versions\$Version\$Loader"
    $wrapper = Join-Path $project 'gradlew.bat'
    if (-not (Test-Path -LiteralPath $wrapper)) {
        throw "Gradle wrapper not found: $wrapper"
    }

    $env:JAVA_HOME = (Resolve-Path $JavaHome).Path
    Write-Host "Building Minecraft $Version $Loader with $env:JAVA_HOME"
    & $wrapper -p $project build --no-daemon
    if ($LASTEXITCODE -ne 0) {
        throw "Build failed: Minecraft $Version $Loader"
    }
}

Invoke-EditionBuild '1.21.1' 'fabric' $Jdk21
Invoke-EditionBuild '1.21.1' 'neoforge' $Jdk25
Invoke-EditionBuild '26.3' 'fabric' $Jdk25
Invoke-EditionBuild '26.3' 'neoforge' $Jdk25

Write-Host 'All AtriumMC editions built successfully.'
