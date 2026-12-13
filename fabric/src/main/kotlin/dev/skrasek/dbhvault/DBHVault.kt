package dev.skrasek.dbhvault

import dev.skrasek.dbhvault.observability.Telemetry
import dev.skrasek.dbhvault.platform.Platform
import net.fabricmc.api.DedicatedServerModInitializer
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents
import net.fabricmc.loader.api.FabricLoader
import org.slf4j.LoggerFactory

object DBHVault : DedicatedServerModInitializer {
    private val logger = LoggerFactory.getLogger(DBHVault::class.java)

    override fun onInitializeServer() {
        Telemetry.init(
            mapOf(
                "minecraft.version" to Platform.minecraftVersion(),
                "fabric.loader.version" to fabricLoaderVersion(),
            ),
        )
        logger.info("Opening the vault for {}", VaultBootstrap.MOD_ID)

        ServerLifecycleEvents.SERVER_STARTING.register { server -> VaultBootstrap.start(server) }
        ServerLifecycleEvents.SERVER_STOPPING.register { _ -> VaultBootstrap.stop() }
        // Fires each time Minecraft builds the command tree: once while the
        // server loads (before SERVER_STARTING) and again on every /reload.
        CommandRegistrationCallback.EVENT.register { dispatcher, _, _ -> VaultBootstrap.registerCommands(dispatcher) }
        ServerPlayConnectionEvents.JOIN.register { _, _, _ -> VaultBootstrap.recordActivity() }
        ServerPlayConnectionEvents.DISCONNECT.register { _, _ -> VaultBootstrap.recordActivity() }
    }

    private fun fabricLoaderVersion(): String = try {
        FabricLoader.getInstance().getModContainer("fabricloader")
            .map { it.metadata.version.friendlyString }
            .orElse("unknown")
    } catch (t: Throwable) {
        "unknown"
    }
}
