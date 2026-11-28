# AGENTS.md

This file provides guidance to Codex (Codex.ai/code) when working with code in this repository.

## Project

**DBHVault** — a server-only world-backup mod for the Dashboarders Heaven servers, written in Kotlin. One repo and one version number produce two jars:

| Jar | Loader | Minecraft | Java |
| --- | --- | --- | --- |
| `dbhvault-fabric-<version>.jar` | Fabric | 26.1–26.3 (built against 26.3, declares `>=26.1 <26.4`) | 25 |
| `dbhvault-neoforge-<version>.jar` | NeoForge 21.1.265+ | 1.21.1 | 21 |

Both must behave identically: same archive format, config file, and `/vault` commands. Backup logic exists once; the loader modules are wiring.

## Repository

This repo uses git for version control.

## Commands

| Task | Command |
| --- | --- |
| Build both jars and run all tests | `./gradlew build` |
| Run the tests only | `./gradlew :common:test` |
| Run the Fabric dev server (26.3) | `./gradlew :fabric:runServer` |
| Run the NeoForge dev server (1.21.1) | `./gradlew :neoforge:runServer` |
| Decompile Minecraft for IDE navigation | `./gradlew :fabric:genSources` |
| Clean build outputs | `./gradlew clean` |

Always qualify `runServer` with the module. A bare `./gradlew runServer` starts both dev servers at once, on the same port.

There is intentionally no client run task — see "Server-only enforcement" below.

The build needs **both JDK 21 and JDK 25**. `gradle.properties` tells Gradle to find them through the `JDK21` and `JDK25` environment variables, so set both to the JDK home directories (and `JAVA_HOME` to JDK 25) before running Gradle. The wrapper auto-downloads Gradle 9.4.

## Architecture

### Module layout

```
common/      Gradle project. Plain Kotlin, Java 21, no Minecraft on the classpath.
             Backup, archive, retention, schedule, config, telemetry, and ALL tests.
shared-mc/   NOT a Gradle project — a source directory compiled into both loaders.
             Commands, notifier, permissions, world flush, VaultBootstrap.
fabric/      Gradle project. Loom, Java 25, Minecraft 26.3. Entrypoint + metadata.
neoforge/    Gradle project. ModDevGradle, Java 21, NeoForge 21.1.265. Entrypoint + metadata.
```

- `shared-mc` is compiled twice because its source is identical on both Minecraft versions but must link against each one separately. Code there must compile against **both** 1.21.1 and 26.3.
- `common` classes are packed into each loader jar as plain classes (`tasks.jar { from(commonMain.output) }`), not as a nested jar. The loader modules depend on `common`'s compiled output, not on `project(":common")`: Loom rejects project dependencies that are not Loom projects.
- Loom and ModDevGradle must never be applied to the same project.

### Version seams: `Platform.kt`

Each loader module has its own `dev/skrasek/dbhvault/platform/Platform.kt` — same package, same object name, same function signatures, different bodies. It holds the Minecraft calls that differ between 1.21.1 and 26.x (op-level check, is-player-op, game version name). `shared-mc` calls `Platform` and never branches on version itself.

If a line in `shared-mc` stops compiling on one version, add a function to **both** `Platform.kt` files. Do not introduce an interface, and do not put backup logic in a loader module.

### Entrypoints

Both entrypoints only map loader events onto `VaultBootstrap` (`start`, `stop`, `recordActivity`, `registerCommands`) and pass version tags to `Telemetry.init`.

- **Fabric:** `dev.skrasek.dbhvault.DBHVault`, a Kotlin `object` implementing `DedicatedServerModInitializer`. `fabric.mod.json` therefore uses `"adapter": "kotlin"` — without it, Loader would call a no-arg Java constructor and fail. Any new Fabric entrypoint declared as a Kotlin `object` must also set `"adapter": "kotlin"`.
- **NeoForge:** `dev.skrasek.dbhvault.DBHVaultNeoForge`, a Kotlin `object` annotated `@Mod("dbhvault", dist = [Dist.DEDICATED_SERVER])`. This works because `neoforge.mods.toml` sets `modLoader = "kotlinforforge"`. It also listens for `RegisterCommandsEvent` so `/vault` survives `/reload`, and for `ServerStoppedEvent` as well as `ServerStoppingEvent`, because only the former fires after a crash.

### Server-only enforcement

The mod must never run on a client. Keep these aligned when changing entrypoints:

- **Fabric (three layers):** `fabric.mod.json` declares `"environment": "server"`; the entrypoint implements `DedicatedServerModInitializer` (not `ModInitializer`); and `fabric/build.gradle.kts` does not call `splitEnvironmentSourceSets()` and has no client source set.
- **NeoForge:** `dist = [Dist.DEDICATED_SERVER]` on the `@Mod` annotation. The mod registers no network payloads, registries, or custom argument types, so clients do not need it installed. Adding any of those would change that.

Do not import `net.minecraft.client.*` anywhere. Those classes resolve in the IDE but crash a dedicated server with `NoClassDefFoundError`.

### Kotlin runtime

Neither jar bundles Kotlin. The server must have the loader's Kotlin mod installed:

- **Fabric:** `fabric-language-kotlin` (in `depends`).
- **NeoForge:** Kotlin for Forge, **5.x line only** (6.x targets 1.21.9+). The build compiles against 5.11.0 (Kotlin 2.3.0) so the whole repo stays on one Kotlin compiler version; servers may run any newer 5.x.

Both provide the Kotlin stdlib, kotlinx-coroutines and kotlinx-serialization — never bundle those.

### Bundled libraries

zstd-jni, tomlkt, `io.sentry:sentry` and `io.sentry:sentry-log4j2` are nested in each jar: Loom `include(...)` on Fabric, `jarJar(...)` on NeoForge. Both are non-transitive, so every jar is listed explicitly.

NeoForge specifics (see the `bundled` helper in `neoforge/build.gradle.kts`):

- zstd-jni must be nested, never shaded flat, and its accepted range excludes 1.5.7-18..21 (broken module descriptor; see `zstd_jni_jarjar_max`).
- Dev runs on 1.21.1 need each plain library on `additionalRuntimeClasspath` too. That loads it into the lowest class-loading layer, **below** Kotlin for Forge. tomlkt needs kotlinx-serialization from KFF, so for dev runs it is instead re-stamped as a `GAMELIBRARY` jar (`tomlktGameLibrary` task). A new library that depends on Kotlin libraries needs the same treatment.
- If zstd-jni fails to load, the mod silently falls back to zip. After touching bundling, check that `/vault backup` still writes a `.tar.zst`.

### Mixins must be Java (Fabric only)

There are currently no mixins. If one is added: mixin classes live under `fabric/src/main/java/dev/skrasek/dbhvault/mixin/` and are registered in `fabric/src/main/resources/dbhvault.mixins.json`. Mixin's annotation processor does not understand Kotlin's synthetic constructs, so mixins cannot be Kotlin. To call into Kotlin from a mixin, annotate Kotlin members with `@JvmStatic` on an `object` or `companion object`.

The mixin config's `compatibilityLevel` is `JAVA_25` and must match the Java toolchain in `fabric/build.gradle.kts`. The NeoForge module has no mixin config.

### Minecraft 26.1+ specifics (Fabric module)

26.1 is the first **unobfuscated** Minecraft release:

- Mod dependencies use plain `implementation(...)` — *not* `modImplementation(...)`.
- There is no `mappings(...)` line; Mojang ships parameter names directly.
- The publishable artifact comes from `tasks.jar` — there is no `remapJar` step.

### Version pinning

`gradle.properties` is the single source of truth for every external version (both Minecraft versions, Loader, Loom, Fabric API, NeoForge, ModDevGradle, Kotlin for Forge, Kotlin, libraries, mod identity). Plugin versions are threaded through `settings.gradle.kts`'s `pluginManagement` block and declared `apply false` in the root `build.gradle.kts`, so module build files carry no version literals. Bumping anything starts in `gradle.properties`.

The NeoForge jar declares a version *range* for each nested library; the exclusive upper bounds are the `*_jarjar_max` properties. When bumping zstd-jni, tomlkt or Sentry up to its bound, raise the bound too, or the range becomes empty.

`log4j_version`, `slf4j_version` and `commons_compress_version` are pinned to what Minecraft **1.21.1** ships, so `common` cannot use an API the older server lacks.

### Resource templating

- `common` expands `${version}` and `${sentry_dsn}` in `dbhvault.build.properties`.
- `fabric` expands `${version}` in `fabric.mod.json`.
- `neoforge` expands `${version}` in `META-INF/neoforge.mods.toml`.

Extend the `expand(...)` map in the owning module's build file if you need more tokens.

### Where to add code

- Backup logic with no Minecraft types → `common/src/main/kotlin/dev/skrasek/dbhvault/`, with tests in `common/src/test/`.
- Minecraft-facing code that is the same on both versions (commands, chat) → `shared-mc/src/main/kotlin/dev/skrasek/dbhvault/`.
- A Minecraft call that differs by version → both `Platform.kt` files.
- Loader event wiring → that loader's entrypoint.
- Translation strings → `shared-mc/src/main/resources/assets/dbhvault/lang/en_us.json`.

### Renaming the mod ID

The string `dbhvault` is hardcoded in these places. Renaming requires touching all of them:

1. `fabric/src/main/resources/fabric.mod.json` — `id`, `mixins[]`, `entrypoints.server[].value` package, `icon` path
2. `fabric/src/main/resources/dbhvault.mixins.json` — filename and `package` field
3. `neoforge/src/main/resources/META-INF/neoforge.mods.toml` — `modId` and every `[[dependencies.dbhvault]]` header
4. `VaultBootstrap.MOD_ID` in `shared-mc` (used by the NeoForge `@Mod` annotation)
5. `shared-mc/src/main/resources/assets/dbhvault/` — directory name
6. `loom { mods { register("dbhvault") } }` and `neoForge { mods { register("dbhvault") } }` in the two module build files
7. `gradle.properties` — `archives_base_name`

Plus `settings.gradle.kts`'s `rootProject.name` and the Kotlin package directories.
