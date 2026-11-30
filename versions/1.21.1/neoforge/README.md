# AtriumMC NeoForge 1.21.1

Minecraft 1.21.1 NeoForge edition. Java 25 is required by the configured toolchain; Minecraft compilation remains on the supported Java 21 target where applicable.

From the Atrium repository root:

```powershell
$env:JAVA_HOME = "D:\path\to\jdk-25"
& .\versions\1.21.1\neoforge\gradlew.bat -p versions/1.21.1/neoforge build --no-daemon
& .\versions\1.21.1\neoforge\gradlew.bat -p versions/1.21.1/neoforge runServer --no-daemon
```

The build copies the distributable jar to `target/1.21.1/neoforge/`.
