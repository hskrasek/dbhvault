package dev.skrasek.dbhvault

import dev.skrasek.dbhvault.observability.Telemetry
import dev.skrasek.dbhvault.platform.Platform
import net.neoforged.api.distmarker.Dist
import net.neoforged.fml.common.Mod
import net.neoforged.fml.loading.FMLLoader
import net.neoforged.neoforge.common.NeoForge
import net.neoforged.neoforge.event.RegisterCommandsEvent
import net.neoforged.neoforge.event.entity.player.PlayerEvent
import net.neoforged.neoforge.event.server.ServerStartingEvent
import net.neoforged.neoforge.event.server.ServerStoppedEvent
import net.neoforged.neoforge.event.server.ServerStoppingEvent
import org.slf4j.LoggerFactory

/**
 * NeoForge entrypoint. `dist = DEDICATED_SERVER` keeps the mod from being
 * constructed on a client; it is the NeoForge counterpart of Fabric's
 * `"environment": "server"`.
 *
 * Declared as a Kotlin `object`, which works because `neoforge.mods.toml`
 * names Kotlin for Forge as the mod loader.
 */
@Mod(VaultBootstrap.MOD_ID, dist = [Dist.DEDICATED_SERVER])
object DBHVaultNeoForge {
    private val logger = LoggerFactory.getLogger(DBHVaultNeoForge::class.java)

    init {
        Telemetry.init(
            mapOf(
                "minecraft.version" to Platform.minecraftVersion(),
                "neoforge.version" to neoForgeVersion(),
            ),
        )
        logger.info("Opening the vault for {}", VaultBootstrap.MOD_ID)

        // The event class is passed explicitly: the bus cannot always infer it
        // from a Kotlin lambda.
        val bus = NeoForge.EVENT_BUS
        bus.addListener(ServerStartingEvent::class.java) { event -> VaultBootstrap.start(event.server) }
        bus.addListener(ServerStoppingEvent::class.java) { _ -> VaultBootstrap.stop() }
        // ServerStoppingEvent is skipped when the server crashes; ServerStoppedEvent
        // always fires, so teardown and the telemetry flush still happen then.
        // stop() is safe to call twice.
        bus.addListener(ServerStoppedEvent::class.java) { _ -> VaultBootstrap.stop() }
        bus.addListener(PlayerEvent.PlayerLoggedInEvent::class.java) { _ -> VaultBootstrap.recordActivity() }
        bus.addListener(PlayerEvent.PlayerLoggedOutEvent::class.java) { _ -> VaultBootstrap.recordActivity() }
        // Minecraft rebuilds the command tree on /reload. This puts /vault back;
        // it is a no-op on the first build, which happens before the server starts.
        bus.addListener(RegisterCommandsEvent::class.java) { event -> VaultBootstrap.registerCommands(event.dispatcher) }
    }

    private fun neoForgeVersion(): String = try {
        FMLLoader.versionInfo().neoForgeVersion()
    } catch (t: Throwable) {
        "unknown"
    }
}
