# Atrium

Atrium is a hybrid Minecraft server project for Minecraft 1.21.1. It combines the Atrium API and server implementation with platform loaders so one build can produce server jars for Fabric and NeoForge.

## What is included

- `Atrium-API` — public API and compatibility surface
- `Atrium-Server` — server-side Atrium implementation
- `atrium-common` — shared implementation code
- `atrium-fabric` — Fabric loader integration
- `atrium-neoforge` — NeoForge loader integration
- `patches` — upstream patch sets
- `scripts` — build and packaging helpers
- `Atrium-Hybrid` — private hybrid bootstrap source, maintained separately until its public release

## Requirements

- Java 21 or newer
- Windows, Linux, or macOS
- Git submodules initialized when using the full source tree

The repository uses the Gradle wrapper. No system Gradle installation is required.

## Build

From the repository root:

```powershell
.\gradlew.bat build --no-daemon
```

On Linux or macOS:

```bash
./gradlew build --no-daemon
```

The regular `build` task only compiles and tests the project. Run the packaging task explicitly when you need directly executable server jars:

```powershell
.\gradlew.bat packageHybrid --no-daemon
```

Generated jars are written below:

```text
target/1.21.1/hybrid/Atrium-Fabric-1.21.1.jar
target/1.21.1/hybrid/Atrium-NeoForge-1.21.1.jar
```

패키징이 성공하면 각 JAR 옆에 SHA-256 체크섬 파일도 생성되며, 단일 JAR
런처 진입점이 포함되었는지 확인합니다.

Each jar is intended to be started directly and contains the Atrium bootstrap, embedded platform loader data, libraries metadata, and the Atrium platform module.

## Run

Fabric:

```bash
java -jar target/1.21.1/hybrid/Atrium-Fabric-1.21.1.jar nogui
```

NeoForge:

```bash
java -jar target/1.21.1/hybrid/Atrium-NeoForge-1.21.1.jar nogui
```

The first launch may download dependencies and create the normal Minecraft server files. Always review and accept the generated `eula.txt` before running a server in production.

패키징 산출물은 다음처럼 확인할 수 있습니다.

```powershell
jar tf target/1.21.1/hybrid/Atrium-Fabric-1.21.1.jar | Select-String SingleJarLauncher
Get-FileHash target/1.21.1/hybrid/Atrium-Fabric-1.21.1.jar -Algorithm SHA256
```

## Useful Gradle tasks

```text
build                                  Compile and test all modules
packageHybrid                          Build both executable hybrid server jars
:atrium-server:atriumJar              Build the Atrium server bootstrap jar
createReobfPaperclipJar                Build the Paper-compatible reobfuscated jar
```

List every available task with:

```powershell
.\gradlew.bat tasks --all
```

## Development

Initialize and update submodules before opening the project:

```bash
git submodule update --init --recursive
```

Keep platform-specific code in its loader module and shared behavior in `atrium-common` whenever possible. Run the relevant module tests before submitting a change:

```bash
./gradlew test
```

플러그인 `plugin.yml`에는 `name`과 `main`이 필요합니다. 플러그인 이름과
의존성 이름은 영숫자, `.`, `_`, `-`만 허용되며 플러그인 데이터 폴더는
plugins 디렉터리 밖으로 벗어날 수 없습니다.

## Repository layout

```text
Atrium/
├─ Atrium-API/
├─ Atrium-Server/
├─ atrium-common/
├─ atrium-fabric/
├─ atrium-neoforge/
├─ patches/
├─ scripts/
├─ target/
└─ Atrium-Hybrid/        # private submodule, public release planned
```

## License

See the repository license files and the notices shipped with each upstream dependency. Atrium-specific changes remain subject to the project license and applicable upstream licenses.
