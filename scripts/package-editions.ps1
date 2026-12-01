[CmdletBinding()]
param(
    [string] $Version = '1.21.1',
    [string] $OutputRoot = ''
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

    $package = Join-Path $OutputRoot "Atrium-$Version-$($edition.Loader)"
    New-Item -ItemType Directory -Force "$package\mods", "$package\config", "$package\plugins" | Out-Null
    Copy-Item -LiteralPath $source -Destination (Join-Path $package $edition.Artifact) -Force

    $manifest = [ordered]@{
        name = 'AtriumMC'
        minecraft = $Version
        loader = $edition.Loader
        version = '0.1.0'
        artifact = $edition.Artifact
        java = 21
        note = 'This package contains the Atrium loader module. Install the matching loader server separately.'
    }
    $manifest | ConvertTo-Json | Set-Content -LiteralPath (Join-Path $package 'atrium-manifest.json') -Encoding UTF8
    @('# EULA is intentionally not accepted by this package.', 'eula=false') | Set-Content -LiteralPath (Join-Path $package 'eula.txt') -Encoding UTF8

    $zip = Join-Path $OutputRoot "Atrium-$Version-$($edition.Loader).zip"
    if (Test-Path $zip) { Remove-Item -LiteralPath $zip -Force }
    Compress-Archive -Path "$package\*" -DestinationPath $zip
    Write-Host "Packaged $($edition.Loader): $zip"
}
