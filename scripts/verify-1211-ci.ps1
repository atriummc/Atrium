[CmdletBinding()]
param(
    [string] $Version = '1.21.1',
    [switch] $RunCommonTests
)

$ErrorActionPreference = 'Stop'
$root = (Resolve-Path (Join-Path $PSScriptRoot '..')).Path

if ($RunCommonTests) {
    Push-Location $root
    try {
        & .\gradlew :atrium-common:test --no-daemon --stacktrace
        if ($LASTEXITCODE -ne 0) { throw 'atrium-common tests failed.' }
    } finally { Pop-Location }
}

$commonClasses = Join-Path $root 'atrium-common\build\classes\java\main'
foreach ($class in @(
    'io\github\atriummc\atrium\common\Lifecycle.class',
    'io\github\atriummc\atrium\common\bukkit\Plugin.class',
    'io\github\atriummc\atrium\common\bukkit\PluginLoader.class',
    'io\github\atriummc\atrium\common\command\CommandDispatcher.class',
    'io\github\atriummc\atrium\common\scheduler\Scheduler.class'
)) {
    $path = Join-Path $commonClasses $class
    if (-not (Test-Path -LiteralPath $path)) { throw "Missing common API class: $class" }
}

$expected = @{
    fabric = @{ Entry = 'fabric.mod.json'; Main = 'io/github/fassionfruit/atrium/fabric/AtriumFabricServer.class' }
    neoforge = @{ Entry = 'META-INF/neoforge.mods.toml'; Main = 'io/github/fassionfruit/atrium/neoforge/AtriumNeoForge.class' }
}
foreach ($loader in $expected.Keys) {
    $dir = Join-Path $root "target\$Version\$loader"
    $jar = Get-ChildItem -LiteralPath $dir -Filter '*.jar' -File -ErrorAction SilentlyContinue |
        Where-Object { $_.Name -notmatch 'sources|shadow' } |
        Sort-Object LastWriteTime -Descending | Select-Object -First 1
    if (-not $jar) { throw "Missing $loader $Version artifact in $dir" }
    $entries = & jar tf $jar.FullName
    if ($LASTEXITCODE -ne 0) { throw "Cannot read artifact: $($jar.FullName)" }
    foreach ($entry in @($expected[$loader].Entry, $expected[$loader].Main,
        'io/github/atriummc/atrium/common/Lifecycle.class',
        'io/github/atriummc/atrium/common/bukkit/PluginLoader.class',
        'io/github/atriummc/atrium/common/command/CommandDispatcher.class')) {
        if ($entries -notcontains $entry) { throw "Missing $entry in $($jar.Name)" }
    }
    Write-Host "Verified $loader artifact: $($jar.FullName)"
}
Write-Host "1.21.1 CI verification passed."
