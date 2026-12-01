[CmdletBinding()]
param(
    [string] $JavaHome = '',
    [string] $ServerDir = "$(Split-Path $PSScriptRoot -Parent)\target\1.21.1\fabric-server",
    [switch] $Install,
    [switch] $ForceInstall,
    [switch] $AcceptEula,
    [string] $CommandFile = '',
    [int] $MinMemoryGb = 2,
    [int] $MaxMemoryGb = 4
)
$ErrorActionPreference = 'Stop'
$repoRoot = (Resolve-Path (Join-Path $PSScriptRoot '..')).Path
$workspaceRoot = Split-Path $repoRoot -Parent
function Resolve-JavaHome([string] $requested) {
    $candidates = @()
    if (-not [string]::IsNullOrWhiteSpace($requested)) { $candidates += $requested }
    $candidates += @(
        (Join-Path $workspaceRoot '.tools\jdk21'),
        (Join-Path $workspaceRoot '.tools\jdk21-extract\jdk-21.0.13.1+2'),
        (Join-Path $workspaceRoot '.tools\jdk21-extract'),
        (Join-Path $workspaceRoot '.tools\jdk25')
    )
    if (-not [string]::IsNullOrWhiteSpace($env:JAVA_HOME)) { $candidates += $env:JAVA_HOME }
    $tools = Join-Path $workspaceRoot '.tools'
    if (Test-Path -LiteralPath $tools) {
        $candidates += Get-ChildItem -LiteralPath $tools -Directory -Recurse -ErrorAction SilentlyContinue |
            Where-Object { Test-Path (Join-Path $_.FullName 'bin\java.exe') } |
            Select-Object -ExpandProperty FullName
    }
    foreach ($candidate in ($candidates | Where-Object { -not [string]::IsNullOrWhiteSpace($_) } | Select-Object -Unique)) {
        $resolved = $candidate
        if (Test-Path -LiteralPath $candidate) { $resolved = (Resolve-Path -LiteralPath $candidate).Path }
        if (Test-Path -LiteralPath (Join-Path $resolved 'bin\java.exe')) { return $resolved }
    }
    $pathJava = Get-Command java.exe -ErrorAction SilentlyContinue
    if ($pathJava) { return (Split-Path (Split-Path $pathJava.Source -Parent) -Parent) }
    throw 'Java runtime not found. Pass -JavaHome, set JAVA_HOME, or install a JDK under .tools.'
}
$JavaHome = Resolve-JavaHome $JavaHome
if ($Install -or -not (Test-Path (Join-Path $ServerDir 'fabric-server-launch.jar'))) {
    & (Join-Path $PSScriptRoot 'install-loader-1211.ps1') -Loader fabric -JavaHome $JavaHome -ServerDir $ServerDir -Force:$ForceInstall
    if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
}
$java = Join-Path $JavaHome 'bin\java.exe'
if ($MinMemoryGb -lt 1 -or $MaxMemoryGb -lt $MinMemoryGb) { throw 'Memory values are invalid.' }
New-Item -ItemType Directory -Force (Join-Path $ServerDir 'mods'), (Join-Path $ServerDir 'plugins') | Out-Null
$artifact = Get-ChildItem (Join-Path (Split-Path $PSScriptRoot -Parent) 'target\1.21.1\fabric') -Filter 'atrium-*.jar' -File | Sort-Object LastWriteTime -Descending | Select-Object -First 1
if (-not $artifact) { throw 'Fabric Atrium artifact not found. Build it before starting the server.' }
Get-ChildItem (Join-Path $ServerDir 'mods') -Filter 'atrium-*.jar' -File -ErrorAction SilentlyContinue | Remove-Item -Force
Copy-Item $artifact.FullName (Join-Path $ServerDir 'mods') -Force
if ($AcceptEula) { 'eula=true' | Set-Content -LiteralPath (Join-Path $ServerDir 'eula.txt') -Encoding ascii }
Push-Location $ServerDir; try {
    $javaArgs = @("-Xms${MinMemoryGb}G", "-Xmx${MaxMemoryGb}G", '-jar', 'fabric-server-launch.jar', 'nogui')
    if (-not [string]::IsNullOrWhiteSpace($CommandFile)) {
        if (-not (Test-Path -LiteralPath $CommandFile)) { throw "Command file not found: $CommandFile" }
        Get-Content -LiteralPath $CommandFile | & $java @javaArgs
    } else { & $java @javaArgs }
    exit $LASTEXITCODE
} finally { Pop-Location }
