[CmdletBinding()]
param(
    [string] $Version = '1.21.1',
    [string] $OutputRoot = '',
    [string] $JavaHome = '',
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
    if ($IncludeServerRuntime) {
        if (-not (Test-Path -LiteralPath $serverDir)) { throw "Missing server runtime: $serverDir. Use -InstallLoader or install it first." }
        Get-ChildItem -LiteralPath $serverDir -Force | Where-Object { $_.Name -notin @('config', 'plugins', 'world') } |
            Copy-Item -Destination $package -Recurse -Force
    }

    Copy-Item -LiteralPath $source -Destination (Join-Path $package "mods\$($edition.Artifact)") -Force
    if ($edition.Loader -eq 'fabric') {
        $fabricApi = Get-ChildItem -LiteralPath (Join-Path $package 'mods') -Filter 'fabric-api-*.jar' -File -ErrorAction SilentlyContinue | Select-Object -First 1
        if (-not $fabricApi) {
            $fabricApiVersion = '0.116.18+1.21.1'
            $fabricApi = Join-Path $package "mods\fabric-api-$fabricApiVersion.jar"
            Invoke-WebRequest "https://maven.fabricmc.net/net/fabricmc/fabric-api/fabric-api/$fabricApiVersion/fabric-api-$fabricApiVersion.jar" -OutFile $fabricApi
        }
    }

    $startPs1 = @"
`$ErrorActionPreference = 'Stop'
`$java = if (`$env:JAVA_HOME) { Join-Path `$env:JAVA_HOME 'bin\java.exe' } else { (Get-Command java.exe -ErrorAction Stop).Source }
if (-not (Test-Path -LiteralPath `$java)) { throw 'Java 21+ is required. Set JAVA_HOME or add java.exe to PATH.' }
if (-not (Test-Path -LiteralPath 'eula.txt')) { 'eula=false' | Set-Content -Encoding ascii eula.txt }
if ((Get-Content -Raw eula.txt) -notmatch '(?m)^eula=true\s*$') { Write-Error 'Accept the Minecraft EULA by changing eula=false to eula=true in eula.txt.'; exit 1 }
`$memory = if (`$env:ATRIUM_MEMORY) { `$env:ATRIUM_MEMORY } else { '2G' }
`$args = @('-Xms' + `$memory, '-Xmx' + `$memory)
if ('$($edition.Loader)' -eq 'fabric') { `$args += @('-jar', 'fabric-server-launch.jar', 'nogui') }
else { `$args += @('@user_jvm_args.txt', '@libraries/net/neoforged/neoforge/21.1.268/win_args.txt', 'nogui') }
& `$java @args
exit `$LASTEXITCODE
"@
    Set-Content -LiteralPath (Join-Path $package 'start.ps1') -Value $startPs1 -Encoding UTF8
    $startBat = "@echo off`r`nsetlocal`r`nwhere powershell >nul 2>nul || (echo PowerShell is required.& exit /b 1)`r`npowershell -NoProfile -ExecutionPolicy Bypass -File `"%~dp0start.ps1`"`r`nexit /b %ERRORLEVEL%`r`n"
    Set-Content -LiteralPath (Join-Path $package 'start.bat') -Value $startBat -Encoding ASCII

    $manifest = [ordered]@{
        name = 'AtriumMC'
        minecraft = $Version
        loader = $edition.Loader
        version = '0.1.0'
        artifact = $edition.Artifact
        java = 21
        runtime = [bool]$IncludeServerRuntime
        fabricApi = if ($edition.Loader -eq 'fabric') { '0.116.18+1.21.1' } else { $null }
        start = 'start.ps1 / start.bat'
        note = if ($IncludeServerRuntime) { 'Includes the installed loader server runtime and launch scripts.' } else { 'Contains the Atrium loader module, Fabric API when applicable, and launch scripts; install the matching loader server separately.' }
    }
    $manifest | ConvertTo-Json | Set-Content -LiteralPath (Join-Path $package 'atrium-manifest.json') -Encoding UTF8
    @('# EULA is intentionally not accepted by this package.', 'eula=false') | Set-Content -LiteralPath (Join-Path $package 'eula.txt') -Encoding UTF8

    $zip = Join-Path $OutputRoot "Atrium-$Version-$($edition.Loader).zip"
    if (Test-Path $zip) { Remove-Item -LiteralPath $zip -Force }
    Compress-Archive -Path "$package\*" -DestinationPath $zip
    Write-Host "Packaged $($edition.Loader): $zip"
}
