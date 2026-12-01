[CmdletBinding()]
param(
    [string] $Version = '1.21.1',
    [switch] $RunCommonTests,
    [switch] $ValidateScripts,
    [switch] $ScriptsOnly
)

$ErrorActionPreference = 'Stop'
$root = (Resolve-Path (Join-Path $PSScriptRoot '..')).Path

if ($ValidateScripts) {
    $scripts = @(
        'build-all.ps1', 'install-loader-1211.ps1', 'run-fabric-1211.ps1',
        'run-neoforge-1211.ps1', 'smoke-servers-1211.ps1', 'test-editions.ps1',
        'verify-editions.ps1', 'verify-1211-ci.ps1', 'package-editions.ps1'
    )
    foreach ($name in $scripts) {
        $path = Join-Path $PSScriptRoot $name
        $errors = $null
        $tokens = $null
        [void][System.Management.Automation.Language.Parser]::ParseFile($path, [ref]$tokens, [ref]$errors)
        if ($errors.Count -gt 0) { throw "PowerShell syntax errors in ${name}: $($errors -join '; ')" }
    }
    Write-Host "Verified PowerShell scripts: $($scripts.Count)"
    if ($ScriptsOnly) { return }
}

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

$testSources = Get-ChildItem -LiteralPath (Join-Path $root 'atrium-common\src\test') -Recurse -File -ErrorAction SilentlyContinue
if (-not $testSources) { throw 'No common test sources found.' }
foreach ($requiredTest in @('CommandDispatcherTest.java', 'PluginApiTest.java')) {
    if (-not ($testSources.Name -contains $requiredTest)) { throw "Missing integration test source: $requiredTest" }
}

$commonJar = Get-ChildItem -LiteralPath (Join-Path $root 'atrium-common\build\libs') -Filter 'atrium-common-*.jar' -File -ErrorAction SilentlyContinue |
    Sort-Object LastWriteTime -Descending | Select-Object -First 1
if (-not $commonJar) { throw 'Missing atrium-common JAR.' }
$commonEntries = & jar tf $commonJar.FullName
if ($LASTEXITCODE -ne 0) { throw "Cannot read common JAR: $($commonJar.FullName)" }
foreach ($entry in @(
    'io/github/atriummc/atrium/common/Lifecycle.class',
    'io/github/atriummc/atrium/common/bukkit/PluginLoader.class',
    'io/github/atriummc/atrium/common/command/CommandDispatcher.class',
    'io/github/atriummc/atrium/common/scheduler/Scheduler.class'
)) {
    if ($commonEntries -notcontains $entry) { throw "Missing $entry in $($commonJar.Name)" }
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
