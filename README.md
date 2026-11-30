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

The original upstream and third-party license notices remain in `LICENSE.md` and `licenses/`.
