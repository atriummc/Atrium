[CmdletBinding()]
param(
    [string] $JavaHome = "D:\커스텀 버킷\AtriumMC\.tools\jdk25",
    [string] $ServerDir = "$(Split-Path $PSScriptRoot -Parent)\target\1.21.1\neoforge-server",
    [switch] $Install,
    [switch] $ForceInstall
)
$ErrorActionPreference = 'Stop'
if ($Install -or -not (Test-Path (Join-Path $ServerDir 'user_jvm_args.txt'))) {
    & (Join-Path $PSScriptRoot 'install-loader-1211.ps1') -Loader neoforge -JavaHome $JavaHome -ServerDir $ServerDir -Force:$ForceInstall
    if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
}
$java = Join-Path $JavaHome 'bin\java.exe'
if (-not (Test-Path $java)) { throw "Java 21 not found: $JavaHome" }
New-Item -ItemType Directory -Force (Join-Path $ServerDir 'mods'), (Join-Path $ServerDir 'plugins') | Out-Null
$artifact = Get-ChildItem (Join-Path (Split-Path $PSScriptRoot -Parent) 'target\1.21.1\neoforge') -Filter 'atrium-*.jar' -File | Select-Object -First 1
if ($artifact) { Copy-Item $artifact.FullName (Join-Path $ServerDir 'mods') -Force }
Push-Location $ServerDir; try { & $java '@user_jvm_args.txt' '@libraries/net/neoforged/neoforge/21.1.268/win_args.txt' nogui; exit $LASTEXITCODE } finally { Pop-Location }
