# AtriumMC NeoForge 26.3

Minecraft 26.3 NeoForge edition. Java 25 is required.

From the Atrium repository root:

```powershell
$env:JAVA_HOME = "D:\path\to\jdk-25"
& .\versions\26.3\neoforge\gradlew.bat -p versions/26.3/neoforge build --no-daemon
& .\versions\26.3\neoforge\gradlew.bat -p versions/26.3/neoforge runServer --no-daemon
```

The build copies the distributable jar to `target/26.3/neoforge/`.
