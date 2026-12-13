# Changelog

All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [1.5.0] — 2026-12-13

### Added

- **Minecraft 26.4 support on Fabric.** The Fabric jar now runs on Minecraft
  26.1 through 26.4. Version 1.4.0 and earlier do not start on 26.4.

### Changed

- The Fabric jar is built against Minecraft 26.4 (Fabric Loader 0.20.1, Fabric
  API 0.169.4+26.4). Its requirements on the server are unchanged.
- `/vault` is now added while the server builds its command list, on both
  loaders, instead of afterwards. Minecraft 26.4 no longer allows late
  additions. Commands, permissions (op level 4 to change settings or start a
  backup, op level 2 for `list` and `info`) and output are the same as before.
- The build now uses Gradle 9.9.4 and Fabric Loom 1.20.2, which Minecraft 26.4
  requires.

## [1.4.0] — 2026-11-29

### Added

- **NeoForge support** — a second jar, `dbhvault-neoforge-<version>.jar`, for
  NeoForge 21.1.265+ on Minecraft 1.21.1 (Java 21). It shares all backup,
  retention, scheduling, config and `/vault` command code with the Fabric
  jar, so archives and `config/dbhvault.toml` are interchangeable between the
  two. Requires Kotlin for Forge 5.x (5.11 or newer) on the server; players
  install nothing. On NeoForge, `/vault` stays registered after `/reload`.

### Fixed

- **The mod's own log lines were missing whenever a Sentry DSN was
  configured.** The logger set up for Sentry was created at WARN, which
  dropped every INFO line ("DBHVault initialized", "Backup complete", skipped
  scheduled backups) before it reached the console and `latest.log`. The
  logger now inherits the server's level; only WARN and above still go to
  Sentry.
- **`/vault` settings commands stripped every comment from
  `config/dbhvault.toml`.** The explanatory comments are now written back on
  each save, and the default file is produced by the same writer, so a command
  no longer changes the file's layout. Comments you add yourself are still
  not kept.
- **On Fabric, `/vault` disappeared after `/reload`** until the server was
  restarted. It is now re-registered whenever Minecraft rebuilds the command
  tree.

### Changed

- The Fabric jar is now named `dbhvault-fabric-<version>.jar` (was
  `dbhvault-<version>.jar`). Its behaviour is unchanged.
- The build is split into `common`, `fabric` and `neoforge` modules and now
  needs both JDK 21 and JDK 25 (see the README).

## [1.3.0] — 2026-10-04

### Added

- Minecraft 26.3 support — built against 26.3 (Loader 0.19.5, Fabric API
  0.161.0+26.3) with a `>=26.1 <26.4` compatibility range, so one jar loads
  on 26.1 through 26.3.

## [1.2.1] — 2026-07-02

### Fixed

- **Idle-skip could permanently skip backups while the world was still
  changing.** Player activity was only recorded on *join*, so a long or AFK
  session froze the activity timestamp at session start; a mid-session backup
  then "satisfied" the world-dirty check and every later scheduled backup was
  skipped — losing the tail of the session. Activity is now recorded on both
  join and disconnect, and the scheduler never skips while anyone is online.
- **Tar archives could be silently corrupted by files changing size
  mid-archive.** `noSave` does not block player-data/stats/advancements
  saves, so a file rewritten between the tar header and the content copy
  misaligned every subsequent entry. Entries now copy exactly the byte count
  promised in the header (truncating growth, zero-padding shrinkage).
- **A retention failure deleted the backup that had just succeeded.**
  Retention/prune ran inside the same `try` whose failure path deletes the
  partial archive. Retention now runs after the archive is safely on disk;
  its failures are logged and the backup is kept.
- **zstd-unavailable hosts wrote zip data into `.tar.zst` files.** The
  archive-format fallback changed the archiver but not the filename. The
  orchestrator now names files by the *effective* format.
- **`/vault schedule pause` let one more backup fire.** The scheduler acted
  on a config snapshot taken before its interval delay; the enabled flag is
  now re-read at tick time.
- **Out-of-range values in a hand-edited `dbhvault.toml` are clamped** to the
  same ranges the `/vault` commands enforce. Previously `intervalHours = 0`
  busy-spun the scheduler, a negative `keepLast` crashed retention after
  every successful archive, and a zstd level above 22 failed every backup.
- **`/vault config reload` on a malformed file silently replaced it with
  defaults** (and stripped comments). The reload now fails with a chat error
  and leaves the running config and the file untouched.
- USTAR entry-name limit is measured in bytes, not chars — multibyte UTF-8
  names near the 100-byte limit were silently truncated instead of rejected.
- A `backupDirectory` inside the world directory (which would recursively
  archive its own output) is detected at startup and falls back to
  `./backups` with an error log.
- Manual backup failures now reach Sentry (previously only scheduled ones).
- Prune deletions that fail are logged instead of silently ignored, and
  backup listing no longer breaks if a file vanishes mid-scan.

## [1.2.0] — 2026-06-22

### Added

- Minecraft 26.2 support — built against 26.2 with a `>=26.1 <26.3`
  compatibility range, so one jar loads on both 26.1 and 26.2.

### Fixed

- Runtime `/vault retention` edits now propagate to the pruner without a
  restart (retention config is resolved per-backup instead of snapshotted at
  startup).
- Backup sizes in chat are humanized and bolded; the mod name renders green.

## [1.1.2] — 2026-05-10

### Fixed

- Sentry's Log4j2 appender was attaching to the **root** logger instead of
  `dev.skrasek.dbhvault`. `Configuration.getLoggerConfig(name)` returns the
  *nearest enclosing* `LoggerConfig`, so on a vanilla server with no explicit
  mod logger registered it fell back to root — routing every WARN+ log line
  in the JVM through `SentryAppender`. The visible symptom was Sentry issues
  from `net.minecraft.network.PacketEncoder` (e.g. `EncoderException: Sending
  unknown packet 'clientbound/minecraft:disconnect'`) and other vanilla
  networking errors that have nothing to do with the mod.
- `Telemetry.attachLog4j2Appender` now creates a dedicated `LoggerConfig` at
  exactly `dev.skrasek.dbhvault` when one doesn't already exist, with
  `additive=true` so mod log lines still flow to the server console.
- `beforeSend` now drops events whose `logger` is set to a namespace outside
  `dev.skrasek.dbhvault.*` (defense in depth against future log-routing
  regressions). Explicit `Sentry.captureException` calls from mod code are
  unaffected — they don't set `event.logger`.

## [1.1.1] — 2026-05-10

### Fixed

- Bundle `tomlkt`, `zstd-jni`, and `sentry-log4j2` via Loom's
  Jar-in-Jar (`include(...)`). Previously these were `implementation`-only,
  so the published jar ran on a dedicated server with three missing
  classpath libraries:
  - `tomlkt` crashed `ConfigManager` at boot with
    `NoClassDefFoundError: net/peanuuutz/tomlkt/Toml`.
  - `zstd-jni` silently failed `detectZstdAvailable()`, downgrading
    `.tar.zst` backups to `.zip`.
  - `sentry-log4j2` silently failed `Telemetry.init()`, leaving Sentry
    as a no-op even when a DSN was baked in.
- The Sentry inclusion excludes the `org.apache.logging.log4j` group so
  Minecraft's bundled log4j remains the sole copy on the classpath.

## [1.1.0] — 2026-05-10

Adds Sentry SaaS observability so server-side errors and backup failures
surface to your Sentry project with mod, Minecraft, Fabric Loader, and
live backup-config context attached.

### Added

#### Telemetry

- New `Telemetry` facade in `dev.skrasek.dbhvault.observability` that
  delegates to a `TelemetrySink` interface. Default sink is a no-op, so
  the mod is fully functional with no Sentry configured. A Sentry-backed
  sink takes over iff a non-blank DSN is baked into
  `dbhvault.build.properties` at build time.
- Filtered Log4j2 `SentryAppender` attached to the `dev.skrasek.dbhvault`
  logger subtree — auto-captures in-mod ERROR-level logs as Sentry issues
  and INFO/WARN-level logs as breadcrumbs. Minecraft, Fabric, and other-mod
  loggers are not forwarded.
- Targeted captures at structured failure sites that don't flow through a
  logger: `BackupResult.Failed` in the entrypoint's `describe()`, and the
  IO scope's `CoroutineExceptionHandler`.
- Event context: `dbhvault@<mod_version>` release, `minecraft.version` and
  `fabric.loader.version` tags, and a `backup` context block reflecting the
  live archive format, retention, and schedule. Refreshed on `/vault config`
  edits so subsequent issues reflect the active config.
- PII posture: `isSendDefaultPii = false` and a `BeforeSendCallback` that
  strips `event.user`. Player names and UUIDs are never attached to events.

#### Build

- New `io.sentry.jvm.gradle` 6.6.0 plugin uploads a JVM source bundle on
  release builds, so Sentry stack traces show actual Kotlin source lines.
  Source upload only runs when `SENTRY_AUTH_TOKEN` is set in the environment.
- DSN is templated at build time from an untracked `local.properties` file
  (added to `.gitignore`); a committed `local.properties.example` documents
  the format. Dev `runServer` builds without the file produce a blank DSN
  and a no-op telemetry sink.

### Configuration

No `dbhvault.toml` schema changes. To enable Sentry on a release build:

1. Copy `local.properties.example` to `local.properties`.
2. Set `sentry.dsn=` to your Sentry project's public DSN (Settings →
   Client Keys (DSN)).
3. (Optional) Set `SENTRY_AUTH_TOKEN` in the environment for source-context
   upload.
4. Build: `./gradlew clean build`.

### Migration from 1.0.0

Drop-in upgrade. Existing `config/dbhvault.toml` files load unchanged.

## [1.0.0] — 2026-05-10

First production release. Server-side world backups for Minecraft 26.1+ Fabric servers.

### Added

#### Backup engine

- Asynchronous, corruption-safe world backups via a coroutine-based pipeline:
  flush worlds → freeze autosave → archive on `Dispatchers.IO` → thaw → apply
  retention. Never blocks the server thread.
- Two archive formats: `.tar.zst` (default, via `zstd-jni`) with graceful
  fallback to `.zip` when zstd-jni's native lib can't load on hardened or
  sandboxed hosts.
- Configurable compression level (zstd 1..22, or Deflate 0..9 for `.zip`).

#### Scheduling

- Hourly-precision interval scheduler running on a `SupervisorJob` coroutine
  scoped to server lifetime. Cancellation on `SERVER_STOPPING` is automatic.
- Idle-skip: scheduled backups are skipped when the world has been idle for
  N hours **AND** a backup has already captured the post-activity state.
  The "world dirty" rule guarantees the last player session is always
  preserved before going quiet.

#### Retention

- Hybrid policy: keep the larger of `keepLast` (count) or `keepWithinDays`
  (age, inclusive cutoff). Pinned (named) backups are never pruned and
  don't consume the count quota — operator-tagged snapshots survive
  forever regardless of how aggressive the retention is.

#### `/vault` slash commands

- `/vault info` — current schedule, retention, idle-skip, last backup
- `/vault list` — enumerate backups newest-first with size and timestamp
- `/vault backup [name]` — manual backup; named backups are pinned
- `/vault schedule pause | resume | interval <hours>` — runtime schedule control
- `/vault retention keep-last <n> | keep-within-days <n>` — retention tuning
- `/vault idle enable | disable | after-hours <n>` — idle-skip configuration
- `/vault config reload | show` — config inspection and hot reload

Mutating commands gate at op level 4; read-only commands (`info`, `list`)
gate at op level 2. Permission checks use 26.1's typed
`source.permissions().hasPermission(Permission)` API.

#### Configuration

- TOML config at `config/dbhvault.toml`, generated with conservative defaults
  on first run. Atomic writes (temp file + `ATOMIC_MOVE`) prevent truncation
  on crash. Operator-driven changes via `/vault` commands persist back to disk.

#### Notifications

- Per-event broadcast scope: backup events default to all players;
  config-change events default to ops only. Both can be set to log-only
  for headless deployments.

### Toolchain

- Minecraft 26.1+
- Fabric Loader 0.19.2+
- Fabric API 0.145.1+26.1+
- [Fabric Language Kotlin](https://github.com/FabricMC/fabric-language-kotlin) 1.13.11+kotlin.2.3.21+
- Java 25+

### Install

1. Drop `dbhvault-1.0.0.jar` into the server's `mods/` directory.
2. Also install Fabric API and Fabric Language Kotlin.
3. Start the server. On first boot, DBHVault writes `config/dbhvault.toml`
   with conservative defaults (6h schedule, 24+30d hybrid retention,
   tar.zst, all-players notifications).
4. As an op: `/vault info` to confirm registration, `/vault backup smoke`
   for a manual test backup.

[1.1.2]: https://github.com/hskrasek/dbhvault/releases/tag/v1.1.2
[1.1.1]: https://github.com/hskrasek/dbhvault/releases/tag/v1.1.1
[1.1.0]: https://github.com/hskrasek/dbhvault/releases/tag/v1.1.0
[1.0.0]: https://github.com/hskrasek/dbhvault/releases/tag/v1.0.0
