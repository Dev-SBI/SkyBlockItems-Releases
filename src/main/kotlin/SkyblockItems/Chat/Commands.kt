package SkyblockItems.Chat

import com.mojang.brigadier.arguments.StringArgumentType
import SkyblockItems.SkyblockItems
import SkyblockItems.Hotkeys.HotkeyEditorScreen
import SkyblockItems.Hud.HudEditorScreen
import SkyblockItems.InventoryButtons.InventoryButtonEditorScreen
import SkyblockItems.Planning.MiningLoadoutScreen
import SkyblockItems.Planning.ShoppingListScreen
import SkyblockItems.Planning.UpgradeCategoryScreen
import SkyblockItems.Repo.SkyblockItemRealNbt
import SkyblockItems.Repo.SkyblockItemRenameManager
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback
import net.fabricmc.fabric.api.client.command.v2.ClientCommands.argument
import net.fabricmc.fabric.api.client.command.v2.ClientCommands.literal
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource
import net.minecraft.ChatFormatting
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.screens.Screen
import net.minecraft.network.chat.Component
import net.minecraft.util.StringUtil

object Commands {
    internal const val ActionFieldLength = 256

    fun register() {
        ClientCommandRegistrationCallback.EVENT.register { dispatcher, _ ->
            dispatcher.register(literal(SkyblockItems.MOD_ID).executes { 1 })
            dispatcher.register(
                literal("sbi")
                    .then(literal("gui").executes { openPlanningScreen(::HudEditorScreen) })
                    .then(literal("hotkeys").executes { openPlanningScreen(::HotkeyEditorScreen) })
                    .then(literal("inventorybuttons").executes { openPlanningScreen(::InventoryButtonEditorScreen) })
                    .then(literal("shopping").executes { openPlanningScreen { ShoppingListScreen() } })
                    .then(literal("upgrades").executes { openPlanningScreen(::UpgradeCategoryScreen) }
                        .then(literal("mining").executes { openPlanningScreen { MiningLoadoutScreen() } }))
                    .then(literal("version").executes { context ->
                        context.source.sendFeedback(message("Version: ${SkyblockItems.version}"))
                        1
                    })
                    .then(literal("rename")
                        .then(argument("name", StringArgumentType.greedyString()).executes { context ->
                            renameHeldItem(context.source, StringArgumentType.getString(context, "name"))
                            1
                        })
                        .then(literal("clear").executes { context ->
                            clearHeldItemName(context.source)
                            1
                        }))
            )
        }
    }

    internal fun normalizeAction(text: String?): String? =
        text.orEmpty().trim().removePrefix("/").trimStart().takeIf { command ->
            command.isNotEmpty() && command.length < ActionFieldLength && !command.startsWith("/") &&
                command.codePoints().allMatch(StringUtil::isAllowedChatCharacter)
        }

    private fun openPlanningScreen(factory: () -> Screen): Int {
        val client = Minecraft.getInstance()
        client.schedule { client.gui.setScreen(factory()) }
        return 1
    }

    private fun renameHeldItem(source: FabricClientCommandSource, name: String) {
        val uuid = SkyblockItemRealNbt.getUuid(source.player.mainHandItem)
        if (uuid == null) {
            source.sendFeedback(message("The item in your hand doesn't have a SkyBlock item UUID to attach a rename to.", ChatFormatting.RED))
        } else {
            SkyblockItemRenameManager.setName(uuid, name)
            source.sendFeedback(message("Renamed to: ").append(Component.literal(name)))
        }
    }

    private fun clearHeldItemName(source: FabricClientCommandSource) {
        val uuid = SkyblockItemRealNbt.getUuid(source.player.mainHandItem)
        if (uuid == null) {
            source.sendFeedback(message("The item in your hand doesn't have a SkyBlock item UUID.", ChatFormatting.RED))
        } else {
            SkyblockItemRenameManager.clearName(uuid)
            source.sendFeedback(message("Cleared custom name - restored to its original name."))
        }
    }

    private fun message(text: String, color: ChatFormatting = ChatFormatting.GRAY) =
        Component.literal("[SkyBlockItems] $text").withStyle(color)
}
