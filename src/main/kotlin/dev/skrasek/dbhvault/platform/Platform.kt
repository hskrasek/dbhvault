package dev.skrasek.dbhvault.platform

import net.minecraft.SharedConstants
import net.minecraft.commands.CommandSourceStack
import net.minecraft.server.MinecraftServer
import net.minecraft.server.level.ServerPlayer
import net.minecraft.server.permissions.Permissions as MojangPermissions

/**
 * The Minecraft calls that differ between the versions DBHVault targets.
 * Each loader module ships its own copy of this file with the same package,
 * object name and signatures; shared code calls it and never branches on
 * version itself. Anything version-specific goes here, in every copy.
 *
 * This is the Minecraft 26.x copy. 26.1 introduced a typed permissions
 * abstraction: `source.permissions()` returns a `PermissionSet`, and op-level
 * integers map onto named constants in
 * [net.minecraft.server.permissions.Permissions].
 */
object Platform {
    /** True if [source] has at least vanilla op [level] (1..4). */
    fun hasOpLevel(source: CommandSourceStack, level: Int): Boolean {
        val permission = when {
            level >= 4 -> MojangPermissions.COMMANDS_OWNER
            level >= 3 -> MojangPermissions.COMMANDS_ADMIN
            level >= 2 -> MojangPermissions.COMMANDS_GAMEMASTER
            else -> MojangPermissions.COMMANDS_MODERATOR
        }
        return source.permissions().hasPermission(permission)
    }

    fun isOp(server: MinecraftServer, player: ServerPlayer): Boolean =
        server.playerList.isOp(player.nameAndId())

    fun minecraftVersion(): String = try {
        SharedConstants.getCurrentVersion().name()
    } catch (t: Throwable) {
        "unknown"
    }
}
