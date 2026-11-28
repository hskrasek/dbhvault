package dev.skrasek.dbhvault.platform

import net.minecraft.SharedConstants
import net.minecraft.commands.CommandSourceStack
import net.minecraft.server.MinecraftServer
import net.minecraft.server.level.ServerPlayer

/**
 * The Minecraft calls that differ between the versions DBHVault targets.
 * Each loader module ships its own copy of this file with the same package,
 * object name and signatures; shared code calls it and never branches on
 * version itself. Anything version-specific goes here, in every copy.
 *
 * This is the Minecraft 1.21.1 copy, which predates the typed permissions
 * API: op levels are plain integers.
 */
object Platform {
    /** True if [source] has at least vanilla op [level] (1..4). */
    fun hasOpLevel(source: CommandSourceStack, level: Int): Boolean = source.hasPermission(level)

    fun isOp(server: MinecraftServer, player: ServerPlayer): Boolean =
        server.playerList.isOp(player.gameProfile)

    fun minecraftVersion(): String = try {
        SharedConstants.getCurrentVersion().name
    } catch (t: Throwable) {
        "unknown"
    }
}
