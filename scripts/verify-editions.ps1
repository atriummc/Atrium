[CmdletBinding()]
param([string] $Version = '1.21.1')

$ErrorActionPreference = 'Stop'
$root = (Resolve-Path (Join-Path $PSScriptRoot '..')).Path
$checks = @(
    @{ Loader = 'fabric'; Entry = 'fabric.mod.json'; Class = 'io/github/fassionfruit/atrium/fabric/AtriumFabricServer.class' },
    @{ Loader = 'neoforge'; Entry = 'META-INF/neoforge.mods.toml'; Class = 'io/github/fassionfruit/atrium/neoforge/AtriumNeoForge.class' }
)

foreach ($check in $checks) {
    $jar = Join-Path $root "target\$Version\$($check.Loader)\atrium-$Version-$($check.Loader)-0.1.0$($(if ($check.Loader -eq 'fabric') { '-dev' } else { '' })).jar"
    if (-not (Test-Path $jar)) { throw "Missing artifact: $jar" }
    $entries = & jar tf $jar
    if ($LASTEXITCODE -ne 0) { throw "Unreadable JAR: $jar" }
    foreach ($required in @($check.Entry, $check.Class, 'io/github/atriummc/atrium/common/Lifecycle.class')) {
        if ($entries -notcontains $required) { throw "Missing $required in $jar" }
    }
    Write-Host "Verified $($check.Loader): $jar"
}

Write-Host "All $Version edition artifacts passed static verification."
