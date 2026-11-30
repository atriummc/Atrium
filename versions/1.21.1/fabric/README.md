# AtriumMC Fabric

Independent Fabric edition for Minecraft 1.21.1. This build does not apply NeoForge or Paperweight plugins.

The official Fabric development guidance for Minecraft 1.21.1 uses JDK 21. The
source targets Java 21 and can be built/run with JDK 25 as well. `runServer`
launches the actual Fabric dedicated-server development runtime.

Build from the repository root:

```powershell
$env:JAVA_HOME = "<path-to-jdk-25>"
./gradlew.bat -p editions/fabric build
./gradlew.bat -p editions/fabric runServer
```

The common Atrium module must be built first:

```powershell
& .\gradlew.bat :atrium-common:jar --no-daemon
```
