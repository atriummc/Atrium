[CmdletBinding()]
param(
    [ValidateSet('fabric', 'neoforge')][string] $Loader,
    [string] $JavaHome = '',
    [string] $ServerDir = '',
    [switch] $Force
)

$ErrorActionPreference = 'Stop'
$repoRoot = (Resolve-Path (Join-Path $PSScriptRoot '..')).Path
$workspaceRoot = Split-Path $repoRoot -Parent
$jdkCandidates = @(
    (Join-Path $workspaceRoot '.tools\jdk21-extract\jdk-21.0.13.1+2'),
    (Join-Path $workspaceRoot '.tools\jdk21'),
    (Join-Path $workspaceRoot '.tools\jdk25')
)
if ([string]::IsNullOrWhiteSpace($JavaHome)) { $JavaHome = $jdkCandidates | Where-Object { Test-Path (Join-Path $_ 'bin\java.exe') } | Select-Object -First 1 }
$version = '1.21.1'
if ([string]::IsNullOrWhiteSpace($ServerDir)) { $ServerDir = Join-Path $repoRoot "target\$version\$Loader-server" }
$java = Join-Path $JavaHome 'bin\java.exe'
if (-not (Test-Path -LiteralPath $java)) { throw "Java runtime not found. Pass -JavaHome explicitly or install a JDK under .tools." }

New-Item -ItemType Directory -Force $ServerDir | Out-Null
$installerDir = Join-Path $repoRoot 'target\installers'
New-Item -ItemType Directory -Force $installerDir | Out-Null

if ($Loader -eq 'fabric') {
    $loaderVersion = '0.16.10'
    $installer = Join-Path $installerDir 'fabric-installer-1.0.3.jar'
    if ($Force -or -not (Test-Path -LiteralPath $installer)) {
        Invoke-WebRequest 'https://maven.fabricmc.net/net/fabricmc/fabric-installer/1.0.3/fabric-installer-1.0.3.jar' -OutFile $installer
    }
    & $java -jar $installer server -mcversion $version -loader $loaderVersion -downloadMinecraft -dir $ServerDir
    if ($LASTEXITCODE -ne 0) { throw 'Fabric server installation failed' }
    $fabricApiVersion = '0.116.18+1.21.1'
    $fabricApi = Join-Path $ServerDir "mods\fabric-api-$fabricApiVersion.jar"
    New-Item -ItemType Directory -Force (Split-Path $fabricApi -Parent) | Out-Null
    if ($Force -or -not (Test-Path -LiteralPath $fabricApi)) {
        Invoke-WebRequest "https://maven.fabricmc.net/net/fabricmc/fabric-api/fabric-api/$fabricApiVersion/fabric-api-$fabricApiVersion.jar" -OutFile $fabricApi
    }
} else {
    $neoVersion = '21.1.268'
    $installer = Join-Path $installerDir "neoforge-$neoVersion-installer.jar"
    if ($Force -or -not (Test-Path -LiteralPath $installer)) {
        Invoke-WebRequest "https://maven.neoforged.net/releases/net/neoforged/neoforge/$neoVersion/neoforge-$neoVersion-installer.jar" -OutFile $installer
    }
    & $java -jar $installer --installServer $ServerDir
}
if ($LASTEXITCODE -ne 0) { throw "$Loader server installation failed" }
Write-Host "Installed $Loader $version server in $ServerDir"
