# AtriumMC NeoForge 1.21.1

Minecraft 1.21.1 NeoForge edition. Java 25 is required by the configured toolchain; Minecraft compilation remains on the supported Java 21 target where applicable.

From the Atrium repository root:

```powershell
$env:JAVA_HOME = "D:\path\to\jdk-25"
& .\versions\1.21.1\neoforge\gradlew.bat -p versions/1.21.1/neoforge build --no-daemon
& .\versions\1.21.1\neoforge\gradlew.bat -p versions/1.21.1/neoforge runServer --no-daemon
```

The build copies the distributable jar to `target/1.21.1/neoforge/`.

To install the official NeoForge server and run the built Atrium mod from the
repository root:

```powershell
& .\scripts\run-neoforge-1211.ps1 -Install
```

This downloads NeoForge 21.1.268 and Minecraft server files into
`target/1.21.1/neoforge-server`. The Atrium JAR is copied to that server's
`mods` directory automatically. The EULA must be accepted on first run.
