[CmdletBinding()]
param(
    [string] $Jdk21 = "D:\커스텀 버킷\AtriumMC\.tools\jdk21-extract\jdk-21.0.13.1+2",

    [string] $Jdk25 = "D:\커스텀 버킷\AtriumMC\.tools\jdk25",

    [switch] $Include26_3
)

$ErrorActionPreference = 'Stop'
$repoRoot = (Resolve-Path (Join-Path $PSScriptRoot '..')).Path

if (-not (Get-ChildItem (Join-Path $repoRoot 'atrium-common\build\libs') -Filter 'atrium-common-*.jar' -File -ErrorAction SilentlyContinue)) {
    $rootWrapper = Join-Path $repoRoot 'gradlew.bat'
    $env:JAVA_HOME = (Resolve-Path $Jdk25).Path
    Write-Host 'Building shared Atrium common module first...'
    & $rootWrapper :atrium-common:jar --no-daemon
    if ($LASTEXITCODE -ne 0) { throw 'Build failed: atrium-common' }
}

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
Invoke-EditionBuild '1.21.1' 'neoforge' $Jdk21

if ($Include26_3) {
    Invoke-EditionBuild '26.3' 'fabric' $Jdk25
    Invoke-EditionBuild '26.3' 'neoforge' $Jdk25
}

Write-Host 'All AtriumMC editions built successfully.'
