[CmdletBinding()]
param(
    [string] $JavaHome = "D:\커스텀 버킷\AtriumMC\.tools\jdk21-extract\jdk-21.0.13.1+2",
    [string] $ServerDir = "$(Split-Path $PSScriptRoot -Parent)\target\1.21.1\server"
)

$ErrorActionPreference = 'Stop'
$jar = Join-Path (Split-Path $PSScriptRoot -Parent) 'target\1.21.1\atrium-1.21.1-server.jar'
$java = Join-Path $JavaHome 'bin\java.exe'

if (-not (Test-Path -LiteralPath $jar)) { throw "Server JAR not found: $jar" }
if (-not (Test-Path -LiteralPath $java)) { throw "Java 21 not found: $JavaHome" }

New-Item -ItemType Directory -Force $ServerDir | Out-Null
if (-not (Test-Path (Join-Path $ServerDir 'eula.txt'))) {
    Write-Host "First run: review and accept the EULA in $ServerDir\eula.txt, then run this script again."
}

Push-Location $ServerDir
try {
    & $java -Xms2G -Xmx4G -jar $jar --nogui
    exit $LASTEXITCODE
} finally {
    Pop-Location
}
