package dev.skrasek.dbhvault.permissions

import dev.skrasek.dbhvault.platform.Platform
import net.minecraft.commands.CommandSourceStack
import java.util.function.Predicate

/**
 * Permission gating for `/vault` subcommands.
 *
 * The op-level check itself is version-specific and lives in [Platform].
 *
 * **LuckPerms note:** the original spec called for fabric-permissions-api
 * with LuckPerms fallback. As of 2026-05 that library has no 26.1-compatible
 * release (latest 0.4.x stops at 1.21.6 — see
 * https://github.com/lucko/fabric-permissions-api/releases). The [Node]
 * constants and the `node` parameter on [require] are retained as
 * forward-compatibility hooks: when a 26.1-ready permissions library lands,
 * the swap is a single-file change here.
 *
 * Op-level convention used by callers:
 *   - 4 (full op) for mutating commands: backup, schedule, retention, idle, config
 *   - 2 (gamemaster) for read-only commands: list, info
 */
object Permissions {
    private const val ROOT = "dbhvault"

    /** Permission nodes for each `/vault` subcommand (reserved for future LuckPerms wiring). */
    object Node {
        const val BACKUP = "$ROOT.command.backup"
        const val LIST = "$ROOT.command.list"
        const val INFO = "$ROOT.command.info"
        const val SCHEDULE = "$ROOT.command.schedule"
        const val RETENTION = "$ROOT.command.retention"
        const val IDLE = "$ROOT.command.idle"
        const val CONFIG = "$ROOT.command.config"
    }

    /**
     * The `requires` predicate for a subcommand. It has to come from [Platform]:
     * Minecraft 26.4 rejects any requirement that is not its own permission
     * check type, so a plain lambda no longer works there.
     */
    @Suppress("UNUSED_PARAMETER")
    fun require(node: String, fallbackOp: Int = 4): Predicate<CommandSourceStack> =
        Platform.requiresOpLevel(fallbackOp)
}
