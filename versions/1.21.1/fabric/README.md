# AtriumMC Fabric 1.21.1

Minecraft 1.21.1 Fabric edition. Java 21 is required for the Minecraft bytecode target.

Build from the Atrium repository root:

```powershell
$env:JAVA_HOME = "D:\path\to\jdk-21"
& .\versions\1.21.1\fabric\gradlew.bat -p versions/1.21.1/fabric build --no-daemon
& .\versions\1.21.1\fabric\gradlew.bat -p versions/1.21.1/fabric runServer --no-daemon
```

The build copies the distributable jar to `target/1.21.1/fabric/`.
