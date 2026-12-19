package SkyblockItems

import java.util.concurrent.CompletableFuture
import java.util.concurrent.TimeUnit
import SkyblockItems.Chat.Commands
import SkyblockItems.Hotkeys.Hotkeys
import SkyblockItems.InventoryButtons.InventoryButtons
import SkyblockItems.Navigation.NpcNavigation
import SkyblockItems.Planning.PlannerGearImport
import SkyblockItems.Hud.HudLayout
import SkyblockItems.Rei.SkyblockItemRenameTooltipHandler
import SkyblockItems.Rei.SkyblockPriceTooltipHandler
import SkyblockItems.Rei.SkyblockReiPlugin
import SkyblockItems.Repo.HypixelSkinManager
import SkyblockItems.Repo.NeuRepoManager
import net.fabricmc.api.ClientModInitializer
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents
import net.fabricmc.loader.api.FabricLoader
import net.minecraft.ChatFormatting
import net.minecraft.client.Minecraft
import net.minecraft.network.chat.Component
import org.apache.logging.log4j.LogManager
import kotlin.jvm.optionals.getOrNull

internal val Minecraft.isOnHypixel: Boolean
    get() {
        val host = currentServer?.ip?.substringBefore(':')?.lowercase() ?: return false
        return host == "hypixel.net" || host.endsWith(".hypixel.net")
    }

class SkyblockItems : ClientModInitializer {
    private val repoCheckIntervalNanos = TimeUnit.SECONDS.toNanos(10)
    private var nextRepoCheckNanos = 0L
    private var pendingRepoStatus: String? = null

    override fun onInitializeClient() {
        SkyblockPriceTooltipHandler.register()
        SkyblockItemRenameTooltipHandler.register()
        Commands.register()
        HudLayout.register()
        Hotkeys.register()
        InventoryButtons.Register()
        NeuRepoManager.instance.statusListener = ::showRepoStatus
        SkyblockReiPlugin.startBootstrap()

        ClientTickEvents.END_CLIENT_TICK.register(::tick)
        ClientPlayConnectionEvents.JOIN.register { handler, _, client ->
            SkyblockReiPlugin.onConnectionJoined(handler)
            if (client.currentServer?.ip?.lowercase()?.contains("hypixel.net") == true) {
                refreshOnJoin(client)
            }
        }
        ClientPlayConnectionEvents.DISCONNECT.register { handler, _ ->
            NpcNavigation.clear()
            PlannerGearImport.clear()
            SkyblockReiPlugin.onConnectionClosed(handler)
        }
        logger.info("SkyBlockItems {} loaded.", version)
    }

    private fun tick(client: Minecraft) {
        Hotkeys.tick(client)
        NpcNavigation.tick(client)
        PlannerGearImport.tick(client)
        if (client.player != null) {
            pendingRepoStatus?.let {
                pendingRepoStatus = null
                showRepoStatus(it)
            }
        }
        SkyblockReiPlugin.processPendingItemCache()
        SkyblockReiPlugin.processPendingReiRefresh()

        val now = System.nanoTime()
        if (now < nextRepoCheckNanos) return
        nextRepoCheckNanos = now + repoCheckIntervalNanos
        NeuRepoManager.instance.checkForDiskChanges().thenAccept { changed ->
            if (changed) SkyblockReiPlugin.onRepositoryReloaded()
        }
    }

    private fun refreshOnJoin(client: Minecraft) {
        val repoUpdate = NeuRepoManager.instance.checkForUpdatesOnJoin()
        repoUpdate.thenAccept { updated ->
            if (updated) {
                logger.info("SkyBlock item repo updated from GitHub and reloaded.")
                SkyblockReiPlugin.onRepositoryReloaded()
            }
        }
        val skinRefresh = HypixelSkinManager.refreshFromNetwork()
        CompletableFuture.allOf(repoUpdate, skinRefresh).thenRun {
            client.execute(SkyblockReiPlugin::tryLivePush)
        }
    }

    private fun showRepoStatus(message: String) {
        val client = Minecraft.getInstance()
        client.execute {
            val player = client.player
            pendingRepoStatus = if (player == null) message else null
            player?.sendSystemMessage(Component.literal("[SBI] $message").withStyle(ChatFormatting.GRAY))
        }
    }

    companion object {
        const val MOD_ID = "skyblockitems"
        val version = FabricLoader.getInstance().getModContainer(MOD_ID).getOrNull()
            ?.let { it.metadata.version.friendlyString } ?: "development"
        val logger = LogManager.getLogger("SkyBlockItems")
    }
}
