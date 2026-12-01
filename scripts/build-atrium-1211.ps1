[CmdletBinding()]
param(
    [string] $JavaHome = "D:\커스텀 버킷\AtriumMC\.tools\jdk21-extract\jdk-21.0.13.1+2"
)

$ErrorActionPreference = 'Stop'
$repoRoot = (Resolve-Path (Join-Path $PSScriptRoot '..')).Path
$paperRoot = Join-Path (Split-Path $repoRoot -Parent) '.tools\paper-archive-1211'
$wrapper = Join-Path $paperRoot 'gradlew.bat'

if (-not (Test-Path -LiteralPath $wrapper)) {
    throw "1.21.1 Paper archive not found: $paperRoot"
}

$env:JAVA_HOME = (Resolve-Path $JavaHome).Path
Push-Location $paperRoot
try {
    & $wrapper createReobfPaperclipJar --no-daemon
    if ($LASTEXITCODE -ne 0) { throw "1.21.1 server build failed" }
} finally {
    Pop-Location
}

$source = Join-Path $paperRoot 'build\libs\paper-paperclip-1.21.1-R0.1-SNAPSHOT-reobf.jar'
$targetDir = Join-Path $repoRoot 'target\1.21.1'
$target = Join-Path $targetDir 'atrium-1.21.1-server.jar'
New-Item -ItemType Directory -Force $targetDir | Out-Null
Copy-Item -LiteralPath $source -Destination $target -Force
Write-Host "Atrium 1.21.1 server jar: $target"
