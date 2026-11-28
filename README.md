# DBHVault

> **D**aily **B**ackup, **H**eaven's **V**ault — server-side world backups for
> Dashboarders Heaven.

A **server-only** world-backup mod written in Kotlin, built for two servers
from one codebase:

| Jar | Loader | Minecraft | Java |
| --- | --- | --- | --- |
| `dbhvault-fabric-<version>.jar` | Fabric | 26.1–26.3 | 25 |
| `dbhvault-neoforge-<version>.jar` | NeoForge 21.1.265+ | 1.21.1 | 21 |

Both jars share the same backup logic, archive format, `config/dbhvault.toml`
and `/vault` commands.

## Installing

Players never install DBHVault; it goes on the server only.

- **Fabric:** put `dbhvault-fabric-<version>.jar` in `mods/` alongside
  [Fabric API](https://modrinth.com/mod/fabric-api) and
  [Fabric Language Kotlin](https://github.com/FabricMC/fabric-language-kotlin).
- **NeoForge:** put `dbhvault-neoforge-<version>.jar` in `mods/` alongside
  [Kotlin for Forge](https://github.com/thedarkcolour/KotlinForForge) **5.x**
  (5.11 or newer; the 6.x line is for Minecraft 1.21.9+).

## Toolchain

| Component | Version |
| --- | --- |
| Gradle | 9.4.1 |
| Kotlin | 2.3.21 |
| Fabric: Minecraft / Loader / Fabric API / Loom | 26.3 / 0.19.5 / 0.161.0+26.3 / 1.16.1 |
| NeoForge: Minecraft / NeoForge / ModDevGradle / Kotlin for Forge | 1.21.1 / 21.1.265 / 2.0.149 / 5.11.0 |
| Java | 25 (Fabric), 21 (shared code and NeoForge) |

Exact versions live in `gradle.properties`.

## Getting started

1. Install both JDKs (`brew install openjdk@21 openjdk@25`) and tell Gradle
   where they are:
   ```sh
   export JDK21=/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home
   export JDK25=/opt/homebrew/opt/openjdk@25/libexec/openjdk.jdk/Contents/Home
   export JAVA_HOME=$JDK25
   ```
2. Run a dev server:
   ```sh
   ./gradlew :fabric:runServer     # Minecraft 26.3
   ./gradlew :neoforge:runServer   # Minecraft 1.21.1
   ```
3. Build both jars and run the tests:
   ```sh
   ./gradlew build
   ```
   The jars land in `fabric/build/libs/` and `neoforge/build/libs/`.

## Project layout

```
common/      Backup logic and all tests. Plain Kotlin, no Minecraft.
shared-mc/   Minecraft-facing code (commands, chat) compiled into both loaders.
fabric/      Fabric entrypoint, fabric.mod.json, 26.x-specific calls.
neoforge/    NeoForge entrypoint, neoforge.mods.toml, 1.21.1-specific calls.
```

The few Minecraft calls that differ between 1.21.1 and 26.x live in a
`Platform.kt` in each loader module. See `AGENTS.md` for the full architecture
notes.

## License

Apache License 2.0. See [LICENSE](./LICENSE).
