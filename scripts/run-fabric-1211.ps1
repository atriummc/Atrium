[CmdletBinding()]
param(
    [string] $JavaHome = "D:\커스텀 버킷\AtriumMC\.tools\jdk21-extract\jdk-21.0.13.1+2",
    [string] $ServerDir = "$(Split-Path $PSScriptRoot -Parent)\target\1.21.1\fabric-server",
    [switch] $Install,
    [switch] $ForceInstall
)
$ErrorActionPreference = 'Stop'
if ($Install -or -not (Test-Path (Join-Path $ServerDir 'fabric-server-launch.jar'))) {
    & (Join-Path $PSScriptRoot 'install-loader-1211.ps1') -Loader fabric -JavaHome $JavaHome -ServerDir $ServerDir -Force:$ForceInstall
    if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
}
$java = Join-Path $JavaHome 'bin\java.exe'
if (-not (Test-Path $java)) { throw "Java 21 not found: $JavaHome" }
New-Item -ItemType Directory -Force (Join-Path $ServerDir 'mods'), (Join-Path $ServerDir 'plugins') | Out-Null
$artifact = Get-ChildItem (Join-Path (Split-Path $PSScriptRoot -Parent) 'target\1.21.1\fabric') -Filter 'atrium-*.jar' -File | Select-Object -First 1
if ($artifact) { Copy-Item $artifact.FullName (Join-Path $ServerDir 'mods') -Force }
Push-Location $ServerDir; try { & $java -Xms2G -Xmx4G -jar 'fabric-server-launch.jar' nogui; exit $LASTEXITCODE } finally { Pop-Location }
