package dev.skrasek.dbhvault.platform

import com.mojang.brigadier.arguments.ArgumentType
import com.mojang.brigadier.arguments.IntegerArgumentType
import com.mojang.brigadier.arguments.StringArgumentType
import net.minecraft.SharedConstants
import net.minecraft.commands.CommandSourceStack
import net.minecraft.server.MinecraftServer
import net.minecraft.server.level.ServerPlayer
import java.util.function.Predicate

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
    /** A command requirement that passes for sources with at least vanilla op [level] (1..4). */
    fun requiresOpLevel(level: Int): Predicate<CommandSourceStack> = Predicate { it.hasPermission(level) }

    /** An integer argument limited to [min]..[max]. */
    fun intArg(min: Int, max: Int): ArgumentType<Int> = IntegerArgumentType.integer(min, max)

    /** A single-word string argument. */
    fun wordArg(): ArgumentType<String> = StringArgumentType.word()

    fun isOp(server: MinecraftServer, player: ServerPlayer): Boolean =
        server.playerList.isOp(player.gameProfile)

    fun minecraftVersion(): String = try {
        SharedConstants.getCurrentVersion().name
    } catch (t: Throwable) {
        "unknown"
    }
}
