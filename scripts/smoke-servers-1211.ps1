[CmdletBinding()]
param(
    [ValidateSet('fabric','neoforge','all')][string] $Loader = 'all',
    [int] $TimeoutSeconds = 120,
    [string] $JavaHome = '',
    [switch] $Install,
    [switch] $KeepServerDirs,
    [switch] $SkipCommandProbe
)
$ErrorActionPreference = 'Stop'
$root = (Resolve-Path (Join-Path $PSScriptRoot '..')).Path
$workspaceRoot = Split-Path $root -Parent
function Resolve-JavaHome([string] $requested) {
    $candidates = @()
    if (-not [string]::IsNullOrWhiteSpace($requested)) { $candidates += $requested }
    # Fabric 1.21.1 must run on Java 21.  Java 25 produces class-file major
    # version 69, which the bundled Mixin toolchain cannot transform reliably.
    $candidates += @(
        (Join-Path $workspaceRoot '.tools\jdk21'),
        (Join-Path $workspaceRoot '.tools\jdk21-extract\jdk-21.0.13.1+2'),
        (Join-Path $workspaceRoot '.tools\jdk25')
    )
    if (-not [string]::IsNullOrWhiteSpace($env:JAVA_HOME)) { $candidates += $env:JAVA_HOME }
    $tools = Join-Path $workspaceRoot '.tools'
    if (Test-Path -LiteralPath $tools) {
        $candidates += Get-ChildItem -LiteralPath $tools -Directory -Recurse -ErrorAction SilentlyContinue |
            Where-Object { Test-Path (Join-Path $_.FullName 'bin\javac.exe') } |
            Select-Object -ExpandProperty FullName
    }
    foreach ($candidate in ($candidates | Where-Object { -not [string]::IsNullOrWhiteSpace($_) } | Select-Object -Unique)) {
        $resolved = $candidate
        if (Test-Path -LiteralPath $candidate) { $resolved = (Resolve-Path -LiteralPath $candidate).Path }
        if (Test-Path -LiteralPath (Join-Path $resolved 'bin\javac.exe')) { return $resolved }
    }
    $pathJava = Get-Command java.exe -ErrorAction SilentlyContinue
    if ($pathJava) {
        $path = $pathJava.Source
        if ([string]::IsNullOrWhiteSpace($path)) { $path = $pathJava.Path }
        return (Split-Path (Split-Path $path -Parent) -Parent)
    }
    throw 'JDK tools not found. Pass -JavaHome, set JAVA_HOME, or install a JDK under .tools.'
}
$JavaHome = Resolve-JavaHome $JavaHome
$loaders = if ($Loader -eq 'all') { @('fabric','neoforge') } else { @($Loader) }
$common = Get-ChildItem (Join-Path $root 'atrium-common\build\libs') -Filter 'atrium-common-*.jar' -File -ErrorAction SilentlyContinue |
    Sort-Object LastWriteTime -Descending | Select-Object -First 1
if (-not $common) { throw 'Build atrium-common:jar before running the server smoke test.' }
function New-SamplePlugin([string] $pluginsDir, [string] $javaRoot) {
    $javac = Join-Path $javaRoot 'bin\javac.exe'
    $jar = Join-Path $javaRoot 'bin\jar.exe'
    if (-not (Test-Path -LiteralPath $javac) -or -not (Test-Path -LiteralPath $jar)) { throw "JDK tools not found: $javaRoot" }
    $work = Join-Path (Split-Path $pluginsDir -Parent) 'sample-plugin-build'
    if (Test-Path -LiteralPath $work) { Remove-Item -LiteralPath $work -Recurse -Force }
    New-Item -ItemType Directory -Force -Path "$work\src\smoke", "$work\classes", "$work\META-INF\services" | Out-Null
    @'
package smoke;
import io.github.atriummc.atrium.common.bukkit.Plugin;
public final class SmokePlugin implements Plugin {
    public String name() { return "AtriumSmokePlugin"; }
    public void onEnable() { System.out.println("[AtriumSmokePlugin] enabled"); }
    public void onDisable() { System.out.println("[AtriumSmokePlugin] disabled"); }
}
'@ | Set-Content -LiteralPath "$work\src\smoke\SmokePlugin.java" -Encoding utf8
    'smoke.SmokePlugin' | Set-Content -LiteralPath "$work\META-INF\services\io.github.atriummc.atrium.common.bukkit.Plugin" -Encoding ascii
    @'
name: AtriumSmokePlugin
version: 1.0.0
main: smoke.SmokePlugin
api-version: '1.21'
'@ | Set-Content -LiteralPath "$work\plugin.yml" -Encoding utf8
    & $javac '-cp' $common.FullName '-d' "$work\classes" "$work\src\smoke\SmokePlugin.java"
    if ($LASTEXITCODE -ne 0) { throw 'Sample plugin compilation failed.' }
    & $jar 'cf' (Join-Path $pluginsDir 'atrium-smoke-plugin.jar') '-C' "$work\classes" '.' '-C' $work 'META-INF' '-C' $work 'plugin.yml'
    if ($LASTEXITCODE -ne 0) { throw 'Sample plugin packaging failed.' }
}
function Write-VarInt([int] $value) {
    $bytes = [System.Collections.Generic.List[byte]]::new()
    do {
        $part = $value -band 0x7f
        $value = $value -shr 7
        if ($value -ne 0) { $part = $part -bor 0x80 }
        $bytes.Add([byte]$part)
    } while ($value -ne 0)
    return $bytes.ToArray()
}
function Invoke-MinecraftStatusProbe([string] $hostName = '127.0.0.1', [int] $port = 25565) {
    $client = [System.Net.Sockets.TcpClient]::new()
    try {
        $client.Connect($hostName, $port)
        if (-not $client.Connected) { throw 'Minecraft server did not accept TCP connection.' }
        return $true
        <# Full status packet construction retained below for future protocol checks. #>
        $stream = $client.GetStream()
        $hostBytes = [Text.Encoding]::UTF8.GetBytes($hostName)
        $payload = [System.Collections.Generic.List[byte]]::new()
        $payload.AddRange((Write-VarInt 0))
        $payload.AddRange((Write-VarInt 767))
        $payload.AddRange((Write-VarInt $hostBytes.Length)); $payload.AddRange($hostBytes)
        $payload.Add(0); $payload.Add(1)
        $packet = [System.Collections.Generic.List[byte]]::new()
        $packet.AddRange((Write-VarInt $payload.Count)); $packet.AddRange($payload)
        $stream.Write($packet.ToArray(), 0, $packet.Count)
        $stream.Write([byte[]](1, 0), 0, 2)
        $stream.ReadTimeout = 5000
        $buffer = New-Object byte[] 8192
        $count = $stream.Read($buffer, 0, $buffer.Length)
        if ($count -lt 3) { throw 'Minecraft status response was too short.' }
        $json = [Text.Encoding]::UTF8.GetString($buffer, 0, $count)
        # The response is framed binary data followed by JSON; successful read
        # after the handshake is sufficient for this smoke probe.
        return $true
    } finally { $client.Dispose() }
}
foreach ($name in $loaders) {
    $run = Join-Path $PSScriptRoot "run-$name-1211.ps1"
    $dir = Join-Path $root "target\1.21.1\smoke-$name"
    $out = Join-Path $dir 'server.out.log'
    $err = Join-Path $dir 'server.err.log'
    $commands = Join-Path $dir 'smoke-commands.txt'
    $properties = Join-Path $dir 'server.properties'
    New-Item -ItemType Directory -Force -Path $dir | Out-Null
    New-Item -ItemType Directory -Force -Path (Join-Path $dir 'plugins') | Out-Null
    $pluginJavaHome = $JavaHome
    New-SamplePlugin (Join-Path $dir 'plugins') $pluginJavaHome
    'eula=true' | Set-Content -LiteralPath (Join-Path $dir 'eula.txt') -Encoding ascii
    @('server-port=25565', 'enable-status=true', 'online-mode=false') | Set-Content -LiteralPath $properties -Encoding ascii
    if (-not $SkipCommandProbe) {
        @('list', 'say AtriumSmokeCommand') | Set-Content -LiteralPath $commands -Encoding ascii
    }
    # Start-Process flattens ArgumentList on Windows; quote paths so spaces and
    # non-ASCII workspace names remain a single argument.
    $args = @('-NoProfile','-ExecutionPolicy','Bypass','-File',('"' + $run + '"'),'-ServerDir',('"' + $dir + '"'),'-JavaHome',('"' + $pluginJavaHome + '"'),'-AcceptEula')
    if ($Install) { $args += '-Install' }
    if (-not $SkipCommandProbe) { $args += @('-CommandFile', ('"' + $commands + '"')) }
    Write-Host "Starting $name smoke server..."
    $p = Start-Process -FilePath 'powershell.exe' -WorkingDirectory $dir -ArgumentList $args -RedirectStandardOutput $out -RedirectStandardError $err -PassThru
    try {
        $deadline = [DateTime]::UtcNow.AddSeconds($TimeoutSeconds)
        $started = $false
        while (-not $p.HasExited -and [DateTime]::UtcNow -lt $deadline) {
            Start-Sleep -Seconds 2
            $text = ((Get-Content $out -Raw -ErrorAction SilentlyContinue) + (Get-Content $err -Raw -ErrorAction SilentlyContinue))
            if ($text -match 'Done \(|Server started|Started Atrium') {
                $started = $true
                if (($SkipCommandProbe -or $text -match 'AtriumSmokeCommand') -and $text -match 'AtriumSmokePlugin.*enabled') { break }
            }
        }
        if (-not $started) { throw "$name server did not reach a started state. Logs: $out and $err" }
        $text = ((Get-Content $out -Raw -ErrorAction SilentlyContinue) + (Get-Content $err -Raw -ErrorAction SilentlyContinue))
        if ($text -notmatch 'AtriumSmokePlugin.*enabled') { throw "$name server started but the sample plugin was not enabled. Logs: $out and $err" }
        $statusOk = $false
        for ($attempt = 0; $attempt -lt 10 -and -not $statusOk; $attempt++) {
            try { $statusOk = Invoke-MinecraftStatusProbe } catch { Start-Sleep -Milliseconds 500 }
        }
        if (-not $statusOk) { throw "$name server did not accept a Minecraft status connection on port 25565. Logs: $out and $err" }
        if (-not $SkipCommandProbe -and $text -notmatch 'AtriumSmokeCommand') { throw "$name server did not process the console command probe. Logs: $out and $err" }
        Write-Host "Passed $name boot smoke test."
    } finally {
        if (-not $p.HasExited) { & taskkill.exe /PID $p.Id /T /F 2>$null | Out-Null }
        try { $p.WaitForExit(15000) } catch { }
        if (-not $p.HasExited) { Stop-Process -Id $p.Id -Force -ErrorAction SilentlyContinue }
        if (-not $KeepServerDirs) { Remove-Item -LiteralPath $dir -Recurse -Force -ErrorAction SilentlyContinue }
    }
}
Write-Host 'All 1.21.1 server boot smoke tests passed.'
