# DBHVault

> **D**aily **B**ackup, **H**eaven's **V**ault — server-side world backups for
> Dashboarders Heaven.

A **server-only** world-backup mod written in Kotlin, built for two servers
from one codebase:

| Jar | Loader | Minecraft | Java |
| --- | --- | --- | --- |
| `dbhvault-fabric-<version>.jar` | Fabric | 26.1–26.4 | 25 |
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

## Commands

All commands are subcommands of `/vault`. Op level 4 is full op; level 2 is gamemaster. Console always passes.

| Syntax | Description | Arguments | Op level |
| --- | --- | --- | --- |
| `/vault backup [name]` | Starts a backup now. With a name, the backup is pinned and never pruned by retention. | `name`: a single word (optional) | 4 |
| `/vault list` | Lists backups on disk with timestamp, size, file name, and pin name. | none | 2 |
| `/vault info` | Shows the schedule, retention, and idle-skip settings and the most recent backup. | none | 2 |
| `/vault schedule pause` | Pauses scheduled backups. | none | 4 |
| `/vault schedule resume` | Resumes scheduled backups. | none | 4 |
| `/vault schedule interval <hours>` | Sets the hours between scheduled backups. | `hours`: 1–168 | 4 |
| `/vault retention keep-last <count>` | Keeps the most recent `count` backups. | `count`: 1–10000 | 4 |
| `/vault retention keep-within-days <days>` | Keeps backups made within the last `days` days. | `days`: 1–3650 | 4 |
| `/vault idle enable` | Enables skipping scheduled backups while the server is idle. | none | 4 |
| `/vault idle disable` | Disables idle-skip. | none | 4 |
| `/vault idle after-hours <hours>` | Sets how many hours without players count as idle. | `hours`: 1–720 | 4 |
| `/vault config show` | Prints the live config values. | none | 4 |
| `/vault config reload` | Reloads `config/dbhvault.toml`. A file that fails to parse is rejected and the running config is kept. | none | 4 |

Changes made by `schedule`, `retention`, `idle`, and `config reload` apply immediately and are saved to the config file.

## Toolchain

| Component | Version |
| --- | --- |
| Gradle | 9.9.4 |
| Kotlin | 2.3.21 |
| Fabric: Minecraft / Loader / Fabric API / Loom | 26.4 / 0.20.1 / 0.169.4+26.4 / 1.20.2 |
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
   ./gradlew :fabric:runServer     # Minecraft 26.4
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
