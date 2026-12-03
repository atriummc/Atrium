# AtriumMC

<p align="center"><img src="assets/atrium.png" alt="logo" width="280"></p>

AtriumMC is an Atrium-based Minecraft server distribution. The current build lane preserves the Paperweight upstream/patch workflow while exposing the renamed `atrium-api`, `atrium-server`, and `atrium-native` modules.

## Build

Use JDK 25:

```powershell
$env:JAVA_HOME = "<path-to-jdk-25>"
./gradlew.bat :atrium-api:compileJava :atrium-server:compileJava
./gradlew.bat :atrium-server:test
```

`atrium-checkstyle` is the renamed internal checkstyle module. Legacy native `petal_*` ABI symbols and the legacy brand identifier are retained so existing integrations continue to work.

## Versioned editions

Builds are kept independent under `versions/<minecraft-version>/<loader>`.

```powershell
# 1.21.1 Fabric (JDK 21)
$env:JAVA_HOME = "D:\\path\\to\\jdk-21"
& .\\versions\\1.21.1\\fabric\\gradlew.bat -p versions/1.21.1/fabric build --no-daemon

# 1.21.1 NeoForge (JDK 25 toolchain)
$env:JAVA_HOME = "D:\\path\\to\\jdk-25"
& .\\versions\\1.21.1\\neoforge\\gradlew.bat -p versions/1.21.1/neoforge build --no-daemon

# 26.3 Fabric (JDK 25)
& .\\versions\\26.3\\fabric\\gradlew.bat -p versions/26.3/fabric build --no-daemon

# 26.3 NeoForge (JDK 25)
& .\\versions\\26.3\\neoforge\\gradlew.bat -p versions/26.3/neoforge build --no-daemon
```

Each successful build copies its distributable jar to:

```text
target/<minecraft-version>/<loader>/atrium-<minecraft-version>-<loader>-<project-version>.jar
```

Build all supported editions in one command from the Atrium repository root:

```powershell
& .\scripts\build-all.ps1 `
  -Jdk21 "D:\path\to\jdk-21" `
  -Jdk25 "D:\path\to\jdk-25"
```

## Running 1.21.1 servers

Fabric and NeoForge are separate Minecraft server loaders. Atrium's JAR is a
loader mod and is not, by itself, a complete server runtime. The package ZIPs
therefore do not contain Mojang/loader server files. This is required by the
loader distributions and keeps their licenses and installation metadata intact.

The scripts below download the official loader installer, install it under
`target/1.21.1`, copy the built Atrium mod into `mods`, and start the server.
The first run still requires accepting the Minecraft EULA.

```powershell
& .\scripts\run-fabric-1211.ps1 -Install
& .\scripts\run-neoforge-1211.ps1 -Install
```

Use `-ForceInstall` to download and reinstall the loader. The default server
directories are `target/1.21.1/fabric-server` and
`target/1.21.1/neoforge-server`. Use `-ServerDir` and `-JavaHome` to override
them. Internet access is required only for the initial loader installation.

The loader installers and generated server runtimes are intentionally ignored
from source control; only the Atrium mod artifacts and automation scripts are
part of this repository.

## Deployment packages

Create lightweight packages containing the Atrium mod and the standard server
directories:

```powershell
& .\scripts\package-editions.ps1
```

To install the official loader and include its generated server runtime in each
package, use Java 21 and the following command. This downloads Fabric and
NeoForge installers from their official Maven repositories:

```powershell
& .\scripts\package-editions.ps1 `
  -InstallLoader `
  -IncludeServerRuntime `
  -JavaHome "D:\path\to\jdk-21"
```

The ZIP files are written to `target/1.21.1/packages`. Every package contains
`mods`, `config`, `plugins`, and `world`; the Atrium JAR is placed in `mods`.
Fabric packages also include Fabric API. Every package includes `start.ps1` and
`start.bat`; set `eula=true` in `eula.txt` before starting. `ATRIUM_MEMORY`
can be set to a value such as `4G` to control the heap size.

Without `-IncludeServerRuntime`, the ZIP contains the Atrium module, Fabric API
where applicable, configuration folders, and launch scripts; install the
matching loader server separately. With `-IncludeServerRuntime`, the generated
loader runtime, libraries, loader metadata, mods, and launch scripts are
included so the extracted directory can be started directly.

The original upstream and third-party license notices remain in `LICENSE.md` and `licenses/`.

## Standalone server packages

Create ZIP packages that include the official Fabric/NeoForge server runtime and
the built Atrium mod. Java 21+ is required; set `eula=true` in the extracted
package before first launch.

```powershell
& .\scripts\package-server.ps1 -JavaHome "C:\path\to\jdk-21"
```

The packages are written to `target/1.21.1/packages`:

```text
atrium-fabric-1.21.1-server.zip
atrium-neoforge-1.21.1-server.zip
atrium-fabric-1.21.1-server.jar
atrium-neoforge-1.21.1-server.jar
```

The single JAR packages can be started like Paper. They extract their embedded
runtime into a `.atrium-runtime-*` directory on first launch, then start the
Fabric or NeoForge server from that directory:

```powershell
java -jar atrium-fabric-1.21.1-server.jar nogui
java -jar atrium-neoforge-1.21.1-server.jar nogui
```
