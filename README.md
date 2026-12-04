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
