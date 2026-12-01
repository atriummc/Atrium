[CmdletBinding()]
param(
    [string] $Version = '1.21.1',
    [switch] $Boot
)

$ErrorActionPreference = 'Stop'
$root = (Resolve-Path (Join-Path $PSScriptRoot '..')).Path

& (Join-Path $PSScriptRoot 'verify-editions.ps1') -Version $Version

$commonJar = Get-ChildItem (Join-Path $root 'atrium-common\build\libs') -Filter 'atrium-common-*.jar' -File |
    Sort-Object LastWriteTime -Descending | Select-Object -First 1
if (-not $commonJar) { throw 'No atrium-common JAR found; build :atrium-common:jar first.' }

foreach ($loader in @('fabric', 'neoforge')) {
    $project = Join-Path $root "versions\$Version\$loader"
    $wrapper = Join-Path $project 'gradlew.bat'
    if (-not (Test-Path $wrapper)) { throw "Missing wrapper: $wrapper" }

    $tasks = & $wrapper -p $project tasks --all --no-daemon 2>&1 | Out-String
    if ($LASTEXITCODE -ne 0 -or $tasks -notmatch '(?m)^runServer\s') {
        throw "$loader does not expose a runServer task."
    }

    $jar = Get-ChildItem (Join-Path $root "target\$Version\$loader") -Filter '*.jar' -File |
        Where-Object { $_.Name -notmatch 'sources' } | Select-Object -First 1
    if (-not $jar) { throw "No distributable $loader artifact found." }
    $entries = & jar tf $jar.FullName
    foreach ($required in @(
        'io/github/atriummc/atrium/common/bukkit/PluginLoader.class',
        'io/github/atriummc/atrium/common/bukkit/PluginManager.class'
    )) {
        if ($entries -notcontains $required) { throw "Missing plugin runtime class $required in $($jar.FullName)" }
    }

    if ($Boot) {
        $runDir = Join-Path $root "target\$Version\smoke-$loader"
        New-Item -ItemType Directory -Force -Path (Join-Path $runDir 'plugins') | Out-Null
        if (-not (Test-Path (Join-Path $runDir 'eula.txt'))) { 'eula=true' | Set-Content (Join-Path $runDir 'eula.txt') }
        $log = Join-Path $runDir 'smoke.log'
        $process = Start-Process -FilePath $wrapper -WorkingDirectory $runDir -ArgumentList "-p `"$project`" runServer --no-daemon" -RedirectStandardOutput $log -RedirectStandardError "$log.err" -PassThru
        try {
            if (-not $process.WaitForExit(120000)) { Stop-Process $process.Id -Force; throw "$loader server did not start within 120 seconds." }
            $output = (Get-Content $log -Raw -ErrorAction SilentlyContinue) + (Get-Content "$log.err" -Raw -ErrorAction SilentlyContinue)
            if ($output -notmatch 'AtriumMC .* server started|Done \(') { throw "$loader server smoke test failed. See $log" }
        } finally { if (-not $process.HasExited) { Stop-Process $process.Id -Force } }
    }
    Write-Host "Passed $loader edition test."
}

Write-Host "All $Version edition tests passed."
