package dev.skrasek.dbhvault.config

import kotlinx.serialization.Serializable
import net.peanuuutz.tomlkt.TomlComment

/**
 * The `@TomlComment` texts are written into `dbhvault.toml` every time the
 * file is saved, so the explanations survive `/vault` commands.
 */
@Serializable
data class Config(
    val schedule: ScheduleConfig = ScheduleConfig(),
    val retention: RetentionConfig = RetentionConfig(),
    val compression: CompressionConfig = CompressionConfig(),
    val notifications: NotificationsConfig = NotificationsConfig(),
    val backupDirectory: String = "./backups",
)

@Serializable
data class ScheduleConfig(
    val enabled: Boolean = true,
    val intervalHours: Int = 6,
    val idleSkip: IdleSkipConfig = IdleSkipConfig(),
)

@Serializable
data class IdleSkipConfig(
    @TomlComment(
        """
        When true, scheduled backups are skipped if zero players are online,
        the last player has been gone for at least afterIdleHours, AND a backup
        has already been taken since the last player activity.
        Manual /vault backup is unaffected.
        """,
    )
    val enabled: Boolean = true,
    val afterIdleHours: Int = 24,
)

@Serializable
data class RetentionConfig(
    @TomlComment(
        """
        Hybrid: keep the last N backups OR all backups within X days, whichever
        pool is larger. Pinned (named) backups are never pruned.
        """,
    )
    val keepLast: Int = 24,
    val keepWithinDays: Int = 30,
)

@Serializable
data class CompressionConfig(
    @TomlComment("tar.zst is the default. Falls back to zip if zstd-jni native init fails.")
    val format: ArchiveFormat = ArchiveFormat.TAR_ZST,
    val level: Int = 3,
)

@Serializable
enum class ArchiveFormat {
    TAR_ZST,
    ZIP,
}

@Serializable
data class NotificationsConfig(
    val backupEvents: BroadcastScope = BroadcastScope.ALL_PLAYERS,
    val configEvents: BroadcastScope = BroadcastScope.OPS_ONLY,
)

@Serializable
enum class BroadcastScope {
    ALL_PLAYERS,
    OPS_ONLY,
    LOG_ONLY,
}
