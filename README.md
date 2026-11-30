# AtriumMC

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

The original upstream and third-party license notices remain in `LICENSE.md` and `licenses/`.
