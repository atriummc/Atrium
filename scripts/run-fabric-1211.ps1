[CmdletBinding()]
param(
    [string] $JavaHome = "D:\커스텀 버킷\AtriumMC\.tools\jdk21-extract\jdk-21.0.13.1+2",
    [string] $ServerDir = "$(Split-Path $PSScriptRoot -Parent)\target\1.21.1\fabric-server",
    [switch] $Install,
    [switch] $ForceInstall,
    [switch] $AcceptEula,
    [int] $MinMemoryGb = 2,
    [int] $MaxMemoryGb = 4
)
$ErrorActionPreference = 'Stop'
if ($Install -or -not (Test-Path (Join-Path $ServerDir 'fabric-server-launch.jar'))) {
    & (Join-Path $PSScriptRoot 'install-loader-1211.ps1') -Loader fabric -JavaHome $JavaHome -ServerDir $ServerDir -Force:$ForceInstall
    if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
}
$java = Join-Path $JavaHome 'bin\java.exe'
if (-not (Test-Path -LiteralPath $java)) { throw "Java 21 not found: $JavaHome" }
if ($MinMemoryGb -lt 1 -or $MaxMemoryGb -lt $MinMemoryGb) { throw 'Memory values are invalid.' }
New-Item -ItemType Directory -Force (Join-Path $ServerDir 'mods'), (Join-Path $ServerDir 'plugins') | Out-Null
$artifact = Get-ChildItem (Join-Path (Split-Path $PSScriptRoot -Parent) 'target\1.21.1\fabric') -Filter 'atrium-*.jar' -File | Sort-Object LastWriteTime -Descending | Select-Object -First 1
if (-not $artifact) { throw 'Fabric Atrium artifact not found. Build it before starting the server.' }
Copy-Item $artifact.FullName (Join-Path $ServerDir 'mods') -Force
if ($AcceptEula) { 'eula=true' | Set-Content -LiteralPath (Join-Path $ServerDir 'eula.txt') -Encoding ascii }
Push-Location $ServerDir; try { & $java "-Xms${MinMemoryGb}G" "-Xmx${MaxMemoryGb}G" -jar 'fabric-server-launch.jar' nogui; exit $LASTEXITCODE } finally { Pop-Location }
