[CmdletBinding()]
param(
    [string] $Version = '1.21.1',
    [string] $OutputRoot = '',
    [string] $JavaHome = "D:\커스텀 버킷\AtriumMC\.tools\jdk21-extract\jdk-21.0.13.1+2",
    [switch] $InstallLoader,
    [switch] $IncludeServerRuntime
)

$ErrorActionPreference = 'Stop'
$repoRoot = (Resolve-Path (Join-Path $PSScriptRoot '..')).Path
if ([string]::IsNullOrWhiteSpace($OutputRoot)) { $OutputRoot = Join-Path $repoRoot "target\$Version\packages" }

$editionDefinitions = @(
    @{ Loader = 'fabric'; Artifact = "atrium-$Version-fabric-0.1.0-dev.jar" },
    @{ Loader = 'neoforge'; Artifact = "atrium-$Version-neoforge-0.1.0.jar" }
)

foreach ($edition in $editionDefinitions) {
    $source = Join-Path $repoRoot "target\$Version\$($edition.Loader)\$($edition.Artifact)"
    if (-not (Test-Path -LiteralPath $source)) { throw "Missing artifact: $source" }

    $serverDir = Join-Path $repoRoot "target\$Version\$($edition.Loader)-server"
    if ($InstallLoader) {
        & (Join-Path $PSScriptRoot 'install-loader-1211.ps1') -Loader $edition.Loader -JavaHome $JavaHome -ServerDir $serverDir
        if ($LASTEXITCODE -ne 0) { throw "Loader installation failed: $($edition.Loader)" }
    }

    $package = Join-Path $OutputRoot "Atrium-$Version-$($edition.Loader)"
    if (Test-Path -LiteralPath $package) { Remove-Item -LiteralPath $package -Recurse -Force }
    New-Item -ItemType Directory -Force "$package\mods", "$package\config", "$package\plugins", "$package\world" | Out-Null
    foreach ($directory in @('config', 'plugins', 'world')) {
        New-Item -ItemType File -Force -Path (Join-Path $package "$directory\.gitkeep") | Out-Null
    }
    Copy-Item -LiteralPath $source -Destination (Join-Path $package "mods\$($edition.Artifact)") -Force

    if ($IncludeServerRuntime) {
        if (-not (Test-Path -LiteralPath $serverDir)) { throw "Missing server runtime: $serverDir. Use -InstallLoader or install it first." }
        Get-ChildItem -LiteralPath $serverDir -Force | Where-Object { $_.Name -notin @('mods', 'config', 'plugins', 'world') } |
            Copy-Item -Destination $package -Recurse -Force
    }

    $manifest = [ordered]@{
        name = 'AtriumMC'
        minecraft = $Version
        loader = $edition.Loader
        version = '0.1.0'
        artifact = $edition.Artifact
        java = 21
        runtime = [bool]$IncludeServerRuntime
        note = if ($IncludeServerRuntime) { 'Includes the installed loader server runtime.' } else { 'Contains the Atrium loader module; install the matching loader server separately.' }
    }
    $manifest | ConvertTo-Json | Set-Content -LiteralPath (Join-Path $package 'atrium-manifest.json') -Encoding UTF8
    @('# EULA is intentionally not accepted by this package.', 'eula=false') | Set-Content -LiteralPath (Join-Path $package 'eula.txt') -Encoding UTF8

    $zip = Join-Path $OutputRoot "Atrium-$Version-$($edition.Loader).zip"
    if (Test-Path $zip) { Remove-Item -LiteralPath $zip -Force }
    Compress-Archive -Path "$package\*" -DestinationPath $zip
    Write-Host "Packaged $($edition.Loader): $zip"
}
