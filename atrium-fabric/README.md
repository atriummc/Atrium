# AtriumMC Fabric 1.21.1

Minecraft 1.21.1 Fabric edition. Java 21 is required for the Minecraft bytecode target.

Build from the Atrium repository root:

```powershell
$env:JAVA_HOME = "D:\path\to\jdk-21"
& .\versions\1.21.1\fabric\gradlew.bat -p versions/1.21.1/fabric build --no-daemon
& .\versions\1.21.1\fabric\gradlew.bat -p versions/1.21.1/fabric runServer --no-daemon
```

The build copies the distributable jar to `target/1.21.1/fabric/`.

To install the official Fabric server and run the built Atrium mod from the
repository root:

```powershell
& .\scripts\run-fabric-1211.ps1 -Install
```

This downloads Fabric Installer and Minecraft server files into
`target/1.21.1/fabric-server`. The Atrium JAR is copied to that server's
`mods` directory automatically. The EULA must be accepted on first run.
