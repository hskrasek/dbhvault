package dev.skrasek.dbhvault.platform

import com.mojang.brigadier.arguments.ArgumentType
import com.mojang.brigadier.arguments.IntegerArgumentType
import com.mojang.brigadier.arguments.StringArgumentType
import net.minecraft.SharedConstants
import net.minecraft.commands.CommandSourceStack
import net.minecraft.commands.Commands
import net.minecraft.commands.arguments.IntegerArgument
import net.minecraft.commands.arguments.StringArgument
import net.minecraft.server.MinecraftServer
import net.minecraft.server.level.ServerPlayer
import net.minecraft.server.permissions.PermissionCheck
import net.minecraft.server.permissions.Permissions as MojangPermissions
import java.util.function.Predicate

/**
 * The Minecraft calls that differ between the versions DBHVault targets.
 * Each loader module ships its own copy of this file with the same package,
 * object name and signatures; shared code calls it and never branches on
 * version itself. Anything version-specific goes here, in every copy.
 *
 * This is the Minecraft 26.x copy. 26.1 introduced a typed permissions
 * abstraction: op-level integers map onto named constants in
 * [net.minecraft.server.permissions.Permissions].
 */
object Platform {
    /**
     * A command requirement that passes for sources with at least vanilla op
     * [level] (1..4). It must be Minecraft's own check type: 26.4 throws on
     * any other predicate when it builds the command tree. Built from
     * `PermissionCheck.Require` because the `Commands.LEVEL_*` shortcuts were
     * removed in 26.4.
     */
    fun requiresOpLevel(level: Int): Predicate<CommandSourceStack> {
        val permission = when {
            level >= 4 -> MojangPermissions.COMMANDS_OWNER
            level >= 3 -> MojangPermissions.COMMANDS_ADMIN
            level >= 2 -> MojangPermissions.COMMANDS_GAMEMASTER
            else -> MojangPermissions.COMMANDS_MODERATOR
        }
        return Commands.hasPermission(PermissionCheck.Require(permission))
    }

    /**
     * Minecraft 26.4 only accepts its own argument types on a command and
     * throws on Brigadier's; 26.1–26.3 do not have those types at all. The
     * jar runs on both, so pick at runtime. Read values back with Brigadier's
     * `getInteger`/`getString` — that works on every version.
     */
    private val hasMinecraftArguments: Boolean =
        runCatching { Class.forName("net.minecraft.commands.arguments.IntegerArgument") }.isSuccess

    /** An integer argument limited to [min]..[max]. */
    fun intArg(min: Int, max: Int): ArgumentType<Int> =
        if (hasMinecraftArguments) MinecraftArguments.int(min, max) else IntegerArgumentType.integer(min, max)

    /** A single-word string argument. */
    fun wordArg(): ArgumentType<String> =
        if (hasMinecraftArguments) MinecraftArguments.word() else StringArgumentType.word()

    /** Kept in its own class so 26.1–26.3 never load the 26.4-only types. */
    private object MinecraftArguments {
        fun int(min: Int, max: Int): ArgumentType<Int> = IntegerArgument.integer(min, max)
        fun word(): ArgumentType<String> = StringArgument.word()
    }

    fun isOp(server: MinecraftServer, player: ServerPlayer): Boolean =
        server.playerList.isOp(player.nameAndId())

    fun minecraftVersion(): String = try {
        SharedConstants.getCurrentVersion().name()
    } catch (t: Throwable) {
        "unknown"
    }
}
