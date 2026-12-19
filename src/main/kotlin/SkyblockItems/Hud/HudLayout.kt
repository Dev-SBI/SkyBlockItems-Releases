package SkyblockItems.Hud

import com.google.gson.JsonObject
import com.google.gson.JsonParser
import kotlin.io.path.bufferedReader
import kotlin.io.path.createDirectories
import kotlin.io.path.isRegularFile
import kotlin.io.path.writeText
import SkyblockItems.Config.ModPaths
import SkyblockItems.Planning.ShoppingListHud
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.screens.ChatScreen
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen
import net.minecraft.resources.Identifier
import org.apache.logging.log4j.LogManager

object HudLayout {
    private val logger = LogManager.getLogger("SkyBlockItems/HudLayout")
    private val file = ModPaths.configDir.resolve("hud.json")
    val elements: List<MovableHud> = listOf(ShoppingListHud)

    fun register() {
        load()
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("skyblockitems", "hud")) { graphics, _ ->
            if (Minecraft.getInstance().gui.screen() == null) elements.forEach { it.draw(graphics) }
        }
        ScreenEvents.AFTER_INIT.register { _, screen, _, _ ->
            if (screen is AbstractContainerScreen<*> || screen is ChatScreen) {
                ScreenEvents.afterExtract(screen).register { _, graphics, _, _, _ -> elements.forEach { it.draw(graphics) } }
            }
        }
    }

    private fun load() {
        try {
            if (!file.isRegularFile()) return
            val json = file.bufferedReader().use { JsonParser.parseReader(it).asJsonObject }
            for (element in elements) {
                val position = json.getAsJsonObject(element.id) ?: continue
                element.x = position.get("x")?.asInt ?: element.x
                element.y = position.get("y")?.asInt ?: element.y
            }
        } catch (error: Exception) {
            logger.warn("Could not load the HUD layout", error)
        }
    }

    fun save() {
        try {
            val json = JsonObject()
            for (element in elements) {
                json.add(element.id, JsonObject().apply {
                    addProperty("x", element.x)
                    addProperty("y", element.y)
                })
            }
            file.parent.createDirectories()
            file.writeText(json.toString())
        } catch (error: Exception) {
            logger.warn("Could not save the HUD layout", error)
        }
    }
}
