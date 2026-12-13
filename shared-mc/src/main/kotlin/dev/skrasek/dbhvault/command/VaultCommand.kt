package dev.skrasek.dbhvault.command

import com.mojang.brigadier.CommandDispatcher
import com.mojang.brigadier.builder.LiteralArgumentBuilder
import dev.skrasek.dbhvault.DBHVaultRuntime
import net.minecraft.commands.CommandSourceStack
import net.minecraft.commands.Commands

object VaultCommand {
    /**
     * Adds the `/vault` tree to [dispatcher]. Call it from the loader's
     * command-registration hook, while Minecraft is building the tree: since
     * 26.4 the tree is copied once it is built, so a later registration is
     * never seen. [runtime] is therefore resolved when a command runs, not
     * here — the runtime does not exist yet on the first build.
     */
    fun register(dispatcher: CommandDispatcher<CommandSourceStack>, runtime: () -> DBHVaultRuntime) {
        val root: LiteralArgumentBuilder<CommandSourceStack> = Commands.literal("vault")
        BackupSubcommand.register(root, runtime)
        ListSubcommand.register(root, runtime)
        InfoSubcommand.register(root, runtime)
        ScheduleSubcommand.register(root, runtime)
        RetentionSubcommand.register(root, runtime)
        IdleSubcommand.register(root, runtime)
        ConfigSubcommand.register(root, runtime)
        dispatcher.register(root)
    }
}
