[CmdletBinding()]
param(
    [string] $JavaHome = '',
    [string] $ServerDir = "$(Split-Path $PSScriptRoot -Parent)\target\1.21.1\fabric-server",
    [switch] $Install,
    [switch] $ForceInstall,
    [switch] $AcceptEula,
    [int] $MinMemoryGb = 2,
    [int] $MaxMemoryGb = 4
)
$ErrorActionPreference = 'Stop'
$repoRoot = (Resolve-Path (Join-Path $PSScriptRoot '..')).Path
$workspaceRoot = Split-Path $repoRoot -Parent
if ([string]::IsNullOrWhiteSpace($JavaHome)) { $JavaHome = @((Join-Path $workspaceRoot '.tools\jdk21-extract\jdk-21.0.13.1+2'), (Join-Path $workspaceRoot '.tools\jdk21'), (Join-Path $workspaceRoot '.tools\jdk25')) | Where-Object { Test-Path (Join-Path $_ 'bin\java.exe') } | Select-Object -First 1 }
if ($Install -or -not (Test-Path (Join-Path $ServerDir 'fabric-server-launch.jar'))) {
    & (Join-Path $PSScriptRoot 'install-loader-1211.ps1') -Loader fabric -JavaHome $JavaHome -ServerDir $ServerDir -Force:$ForceInstall
    if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
}
$java = Join-Path $JavaHome 'bin\java.exe'
if (-not (Test-Path -LiteralPath $java)) { throw 'Java runtime not found. Pass -JavaHome explicitly or install a JDK under .tools.' }
if ($MinMemoryGb -lt 1 -or $MaxMemoryGb -lt $MinMemoryGb) { throw 'Memory values are invalid.' }
New-Item -ItemType Directory -Force (Join-Path $ServerDir 'mods'), (Join-Path $ServerDir 'plugins') | Out-Null
$artifact = Get-ChildItem (Join-Path (Split-Path $PSScriptRoot -Parent) 'target\1.21.1\fabric') -Filter 'atrium-*.jar' -File | Sort-Object LastWriteTime -Descending | Select-Object -First 1
if (-not $artifact) { throw 'Fabric Atrium artifact not found. Build it before starting the server.' }
Copy-Item $artifact.FullName (Join-Path $ServerDir 'mods') -Force
if ($AcceptEula) { 'eula=true' | Set-Content -LiteralPath (Join-Path $ServerDir 'eula.txt') -Encoding ascii }
Push-Location $ServerDir; try { & $java "-Xms${MinMemoryGb}G" "-Xmx${MaxMemoryGb}G" -jar 'fabric-server-launch.jar' nogui; exit $LASTEXITCODE } finally { Pop-Location }
