[CmdletBinding()]
param(
    [Parameter(Mandatory = $true)][string]$JavaHome,
    [string]$OutputRoot
)

$ErrorActionPreference = 'Stop'
if ([string]::IsNullOrWhiteSpace($OutputRoot)) {
    $OutputRoot = Join-Path $PSScriptRoot '..\target\1.21.1\hybrid'
}
$Java = Join-Path (Join-Path $JavaHome 'bin') 'java.exe'
if (-not (Test-Path $Java)) { throw "Java 21을 찾을 수 없습니다: $Java" }

$AtriumRoot = (Resolve-Path (Join-Path $PSScriptRoot '..')).Path
$FabricMod = Join-Path $AtriumRoot 'target\1.21.1\fabric\atrium-1.21.1-fabric-0.1.0.jar'
$NeoMod = Join-Path $AtriumRoot 'target\1.21.1\neoforge\atrium-1.21.1-neoforge-0.1.0.jar'
$HybridRoot = Join-Path $AtriumRoot 'Atrium-Hybrid'
$HybridLibDir = Join-Path $HybridRoot 'projects\atrium-server\build\libs'
if (-not (Test-Path $FabricMod) -or -not (Test-Path $NeoMod)) {
    & (Join-Path $AtriumRoot 'gradlew.bat') ':atrium-fabric:build' ':atrium-neoforge:build' '--no-daemon'
    if ($LASTEXITCODE -ne 0) { throw 'Atrium 로더 모듈 빌드 실패' }
}

function Get-File([string]$Uri, [string]$Path, [string]$Sha256 = $null) {
    New-Item -ItemType Directory -Force -Path (Split-Path $Path) | Out-Null
    if (-not (Test-Path $Path)) { Invoke-WebRequest -Uri $Uri -OutFile $Path }
    if (-not [string]::IsNullOrWhiteSpace($Sha256)) {
        $actual = (Get-FileHash -LiteralPath $Path -Algorithm SHA256).Hash.ToLowerInvariant()
        if ($actual -ne $Sha256.ToLowerInvariant()) {
            Remove-Item -LiteralPath $Path -Force
            throw "SHA-256 검증 실패: $Uri (expected $Sha256, actual $actual)"
        }
    }
}

function New-FabricHybrid {
    $dir = Join-Path $OutputRoot 'Atrium-Fabric-1.21.1'
    $work = Join-Path ([IO.Path]::GetTempPath()) ('atrium-fabric-' + [guid]::NewGuid())
    New-Item -ItemType Directory -Force -Path $work | Out-Null
    $launcher = Join-Path $work 'fabric-server-launch.jar'
    Get-File 'https://meta.fabricmc.net/v2/versions/loader/1.21.1/0.16.10/1.0.1/server/jar' $launcher
    $versions = Invoke-RestMethod 'https://api.modrinth.com/v2/project/cardboard/version'
    $cardboard = $versions | Where-Object { $_.game_versions -contains '1.21.1' } | Select-Object -First 1
    if ($null -eq $cardboard) { throw 'Cardboard 1.21.1을 찾지 못했습니다.' }
    $embedded = Join-Path $work 'META-INF\atrium'
    New-Item -ItemType Directory -Force -Path $embedded | Out-Null
    Get-File $cardboard.files[0].url (Join-Path $embedded 'Cardboard.jar') $cardboard.files[0].hashes.sha256
    foreach ($project in @('fabric-api', 'icommon')) {
        $versions = Invoke-RestMethod ("https://api.modrinth.com/v2/project/$project/version")
        $mod = $versions | Where-Object { $_.game_versions -contains '1.21.1' } | Select-Object -First 1
        if ($null -eq $mod) { throw "$project 1.21.1을 찾지 못했습니다." }
        $modName = if ($project -eq 'fabric-api') { 'fabric-api.jar' } else { 'iCommon.jar' }
        Get-File $mod.files[0].url (Join-Path $embedded $modName) $mod.files[0].hashes.sha256
    }
    Copy-Item $FabricMod (Join-Path $embedded 'atrium-fabric.jar') -Force
    Push-Location $work
    try { & (Join-Path (Join-Path $JavaHome 'bin') 'jar.exe') 'xf' $launcher } finally { Pop-Location }
    & (Join-Path (Join-Path $JavaHome 'bin') 'javac.exe') '-d' $work (Join-Path $PSScriptRoot 'fabric\Main.java')
    if ($LASTEXITCODE -ne 0) { throw 'Atrium Fabric 부트스트랩 컴파일 실패' }
    $manifest = Join-Path $work 'atrium-manifest.mf'
    Set-Content $manifest @('Manifest-Version: 1.0', 'Main-Class: io.atriummc.launcher.atrium.Main', '') -Encoding ASCII
    New-Item -ItemType Directory -Force -Path $dir | Out-Null
    $output = Join-Path $OutputRoot 'Atrium-Fabric-1.21.1.jar'
    & (Join-Path (Join-Path $JavaHome 'bin') 'jar.exe') 'cfm' $output $manifest '-C' $work '.'
    if ($LASTEXITCODE -ne 0) { throw 'Atrium Fabric JAR 생성 실패' }
    Remove-Item $work -Recurse -Force
}

function New-NeoForgeHybrid {
    $dir = Join-Path $OutputRoot 'Atrium-NeoForge-1.21.1'
    $work = Join-Path ([IO.Path]::GetTempPath()) ('atrium-neoforge-' + [guid]::NewGuid())
    New-Item -ItemType Directory -Force -Path $work | Out-Null
    $HybridJar = Get-ChildItem -LiteralPath $HybridLibDir -Filter 'atrium-*-server.jar' -File -ErrorAction SilentlyContinue | Sort-Object LastWriteTime -Descending | Select-Object -First 1
    if ($null -eq $HybridJar) {
        Push-Location $HybridRoot
        try { & '.\gradlew.bat' ':atrium-server:atriumJar' '--no-daemon' } finally { Pop-Location }
        $HybridJar = Get-ChildItem -LiteralPath $HybridLibDir -Filter 'atrium-*-server.jar' -File -ErrorAction SilentlyContinue | Sort-Object LastWriteTime -Descending | Select-Object -First 1
        if ($LASTEXITCODE -ne 0 -or $null -eq $HybridJar) { throw 'Atrium-Hybrid 부트스트랩 빌드 실패' }
    }
    $hybrid = Join-Path $work 'atrium-hybrid.jar'
    Copy-Item $HybridJar.FullName $hybrid -Force
    Push-Location $work
    try { & (Join-Path (Join-Path $JavaHome 'bin') 'jar.exe') 'xf' $hybrid } finally { Pop-Location }
    $hybridLog = Join-Path $work 'log4j2_atrium.xml'
    if (-not (Test-Path $hybridLog)) {
        $legacyLog = Join-Path $work 'log4j2_youer.xml'
        if (Test-Path $legacyLog) {
            (Get-Content $legacyLog -Raw).Replace('Youer', 'Atrium').Replace('youer', 'atrium') | Set-Content $hybridLog -Encoding UTF8
            Remove-Item $legacyLog -Force
        }
    }
    & (Join-Path (Join-Path $JavaHome 'bin') 'javac.exe') '-d' $work (Join-Path $PSScriptRoot 'Main.java') (Join-Path $PSScriptRoot 'Agent.java')
    if ($LASTEXITCODE -ne 0) { throw 'Atrium NeoForge 부트스트랩 컴파일 실패' }
    New-Item -ItemType Directory -Force -Path (Join-Path $work 'META-INF\atrium') | Out-Null
    Copy-Item $NeoMod (Join-Path $work 'META-INF\atrium\atrium-neoforge.jar') -Force
    New-Item -ItemType Directory -Force -Path $dir | Out-Null
    $output = Join-Path $OutputRoot 'Atrium-NeoForge-1.21.1.jar'
    $manifest = Join-Path $work 'atrium-manifest.mf'
    $manifestLines = @(Get-Content (Join-Path $work 'META-INF\MANIFEST.MF') | ForEach-Object {
        if ($_ -match '^Main-Class:') { 'Main-Class: io.atriummc.launcher.atrium.Main' }
        elseif ($_ -match '^Premain-Class:') { 'Premain-Class: io.atriummc.launcher.atrium.Agent' }
        elseif ($_ -match '^Launcher-Agent-Class:') { 'Launcher-Agent-Class: io.atriummc.launcher.atrium.Agent' }
        else { $_ }
    })
    Set-Content -LiteralPath $manifest -Value ($manifestLines -join "`r`n") -Encoding ASCII
    & (Join-Path (Join-Path $JavaHome 'bin') 'jar.exe') 'cfm' $output $manifest '-C' $work '.'
    if ($LASTEXITCODE -ne 0) { throw 'Atrium NeoForge JAR 생성 실패' }
    Remove-Item $work -Recurse -Force
}

New-Item -ItemType Directory -Force -Path $OutputRoot | Out-Null

function New-SingleJar([string]$Package, [string]$Mode, [string]$OutputJar) {
    $build = Join-Path ([IO.Path]::GetTempPath()) ('atrium-hybrid-' + [guid]::NewGuid())
    $runtime = Join-Path $build 'runtime'
    New-Item -ItemType Directory -Force -Path $runtime | Out-Null
    if (Test-Path -LiteralPath $Package -PathType Leaf) {
        Push-Location $runtime
        try { & (Join-Path (Join-Path $JavaHome 'bin') 'jar.exe') 'xf' $Package } finally { Pop-Location }
    } else {
        Copy-Item (Join-Path $Package '*') $runtime -Recurse -Force
    }
    Set-Content (Join-Path $runtime 'atrium-launcher.mode') $Mode -Encoding ASCII
    $classes = Join-Path $build 'classes'
    New-Item -ItemType Directory -Force -Path $classes | Out-Null
    $javac = Join-Path (Join-Path $JavaHome 'bin') 'javac.exe'
    $jarTool = Join-Path (Join-Path $JavaHome 'bin') 'jar.exe'
    & $javac '-d' $classes (Join-Path $PSScriptRoot 'SingleJarLauncher.java')
    if ($LASTEXITCODE -ne 0) { throw 'Atrium bootstrap 컴파일 실패' }
    & $jarTool 'cfe' $OutputJar 'io.github.atrium.launcher.SingleJarLauncher' '-C' $classes '.' '-C' $build 'runtime'
    if ($LASTEXITCODE -ne 0) { throw 'Atrium bootstrap JAR 생성 실패' }
    Remove-Item $build -Recurse -Force
}

New-FabricHybrid
New-NeoForgeHybrid
New-SingleJar (Join-Path $OutputRoot 'Atrium-Fabric-1.21.1.jar') 'fabric' (Join-Path $OutputRoot 'Atrium-Fabric-1.21.1.jar')
New-SingleJar (Join-Path $OutputRoot 'Atrium-NeoForge-1.21.1.jar') 'neoforge' (Join-Path $OutputRoot 'Atrium-NeoForge-1.21.1.jar')
Write-Host "Atrium 하이브리드 패키지 생성 완료: $OutputRoot"
