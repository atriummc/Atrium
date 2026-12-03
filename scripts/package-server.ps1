[CmdletBinding()]
param(
    [string]$JavaHome = $env:JAVA_HOME,
    [string]$OutputRoot = "$(Join-Path $PSScriptRoot '..\target\1.21.1\packages')",
    [switch]$SkipBuild
)

$ErrorActionPreference = 'Stop'

$MinecraftVersion = '1.21.1'
$FabricLoaderVersion = '0.16.10'
$FabricInstallerVersion = '1.0.1'
$NeoForgeVersion = '21.1.268'
$RepoRoot = (Resolve-Path (Join-Path $PSScriptRoot '..')).Path
$Gradle = Join-Path $RepoRoot 'gradlew.bat'
$ModRoot = Join-Path $RepoRoot 'target\1.21.1'

if ([string]::IsNullOrWhiteSpace($JavaHome)) {
    throw 'Java 21 이상이 필요합니다. -JavaHome 또는 JAVA_HOME을 지정하세요.'
}
$Java = Join-Path $JavaHome 'bin\java.exe'
if (-not (Test-Path -LiteralPath $Java)) { throw "Java 실행 파일을 찾을 수 없습니다: $Java" }

if (-not $SkipBuild) {
    & $Gradle ':atrium-fabric:build' ':atrium-neoforge:build' '--no-daemon'
    if ($LASTEXITCODE -ne 0) { throw 'Atrium Fabric/NeoForge 빌드에 실패했습니다.' }
}

New-Item -ItemType Directory -Force -Path $OutputRoot | Out-Null

function Get-RemoteFile([string]$Uri, [string]$Destination) {
    if (-not (Test-Path -LiteralPath $Destination)) {
        Invoke-WebRequest -Uri $Uri -OutFile $Destination
    }
}

function New-SingleJar([string]$Package, [string]$Mode, [string]$OutputJar) {
    $BuildRoot = Join-Path ([IO.Path]::GetTempPath()) ("atrium-single-" + [guid]::NewGuid())
    $Runtime = Join-Path $BuildRoot 'runtime'
    New-Item -ItemType Directory -Force -Path $Runtime | Out-Null
    Copy-Item (Join-Path $Package '*') $Runtime -Recurse -Force
    Set-Content -LiteralPath (Join-Path $Runtime 'atrium-launcher.mode') -Value $Mode -Encoding ASCII
    $Classes = Join-Path $BuildRoot 'classes'
    New-Item -ItemType Directory -Force -Path $Classes | Out-Null
    $JavaBin = Join-Path $JavaHome 'bin'
    & (Join-Path $JavaBin 'javac.exe') '-d' $Classes (Join-Path $PSScriptRoot 'SingleJarLauncher.java')
    if ($LASTEXITCODE -ne 0) { throw "단일 JAR 런처 컴파일 실패: $Mode" }
    New-Item -ItemType Directory -Force -Path (Split-Path $OutputJar) | Out-Null
    & (Join-Path $JavaBin 'jar.exe') 'cfe' $OutputJar 'io.github.atrium.launcher.SingleJarLauncher' '-C' $Classes '.' '-C' $BuildRoot 'runtime'
    if ($LASTEXITCODE -ne 0) { throw "단일 JAR 생성 실패: $Mode" }
    Remove-Item -LiteralPath $BuildRoot -Recurse -Force
}

function New-FabricPackage {
    $Package = Join-Path $OutputRoot 'atrium-fabric-1.21.1-server'
    New-Item -ItemType Directory -Force -Path $Package | Out-Null
    $Mods = Join-Path $Package 'mods'
    New-Item -ItemType Directory -Force -Path $Mods | Out-Null

    $Launcher = Join-Path $Package 'fabric-server-launch.jar'
    $Uri = "https://meta.fabricmc.net/v2/versions/loader/$MinecraftVersion/$FabricLoaderVersion/$FabricInstallerVersion/server/jar"
    Get-RemoteFile $Uri $Launcher
    Copy-Item (Join-Path $ModRoot 'fabric\atrium-1.21.1-fabric-0.1.0.jar') $Mods -Force
    Set-Content -LiteralPath (Join-Path $Package 'eula.txt') -Value 'eula=false' -Encoding ASCII
    Set-Content -LiteralPath (Join-Path $Package 'start.bat') -Value "@echo off`r`njava -Xms2G -Xmx4G -jar fabric-server-launch.jar nogui`r`npause`r`n" -Encoding ASCII
    New-SingleJar $Package 'fabric' (Join-Path $OutputRoot 'atrium-fabric-1.21.1-server.jar')
    Compress-Archive -Path (Join-Path $Package '*') -DestinationPath (Join-Path $OutputRoot 'atrium-fabric-1.21.1-server.zip') -Force
}

function New-NeoForgePackage {
    $Package = Join-Path $OutputRoot 'atrium-neoforge-1.21.1-server'
    New-Item -ItemType Directory -Force -Path $Package | Out-Null
    $Installer = Join-Path $Package "neoforge-$NeoForgeVersion-installer.jar"
    $Uri = "https://maven.neoforged.net/releases/net/neoforged/neoforge/$NeoForgeVersion/neoforge-$NeoForgeVersion-installer.jar"
    Get-RemoteFile $Uri $Installer
    & $Java -jar $Installer --installServer $Package
    if ($LASTEXITCODE -ne 0) { throw 'NeoForge 서버 런타임 설치에 실패했습니다.' }
    Remove-Item -LiteralPath $Installer -Force
    $Mods = Join-Path $Package 'mods'
    New-Item -ItemType Directory -Force -Path $Mods | Out-Null
    Copy-Item (Join-Path $ModRoot 'neoforge\atrium-1.21.1-neoforge-0.1.0.jar') $Mods -Force
    Set-Content -LiteralPath (Join-Path $Package 'eula.txt') -Value 'eula=false' -Encoding ASCII
    if (-not (Test-Path -LiteralPath (Join-Path $Package 'start.bat'))) {
        Set-Content -LiteralPath (Join-Path $Package 'start.bat') -Value "@echo off`r`ncall run.bat nogui`r`npause`r`n" -Encoding ASCII
    }
    New-SingleJar $Package 'neoforge' (Join-Path $OutputRoot 'atrium-neoforge-1.21.1-server.jar')
    Compress-Archive -Path (Join-Path $Package '*') -DestinationPath (Join-Path $OutputRoot 'atrium-neoforge-1.21.1-server.zip') -Force
}

New-FabricPackage
New-NeoForgePackage
Write-Host "독립 실행 서버 패키지 생성 완료: $OutputRoot"
