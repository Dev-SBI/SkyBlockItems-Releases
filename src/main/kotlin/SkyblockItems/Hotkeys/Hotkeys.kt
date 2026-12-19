package SkyblockItems.Hotkeys

import com.mojang.blaze3d.platform.InputConstants
import java.util.concurrent.TimeUnit
import SkyblockItems.Chat.Commands
import SkyblockItems.Config.JsonList
import SkyblockItems.GearKeybinds.GearKeybinds
import SkyblockItems.SkyblockItems
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry
import net.minecraft.client.KeyMapping
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.screens.inventory.ContainerScreen
import net.minecraft.client.input.KeyEvent
import net.minecraft.resources.Identifier
import org.lwjgl.glfw.GLFW

internal object Hotkeys {
    private val config = JsonList("hotkeys.json", Hotkey::class.java) { entry ->
        val Keys: List<HotkeyStep?> = entry.keys.orEmpty()
        Commands.normalizeAction(entry.command)?.takeIf { Keys.isNotEmpty() && Keys.all { it?.isValid() == true } }
            ?.let { entry.copy(command = it) }
    }
    private val consumed = mutableSetOf<InputConstants.Key>()
    private val comboTimeout = TimeUnit.SECONDS.toNanos(3)
    private lateinit var editorKey: KeyMapping
    private var candidates = emptyList<Hotkey>()
    private var stepIndex = 0
    private var lastStep = 0L

    val entries get() = config.entries

    fun register() {
        val category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath(SkyblockItems.MOD_ID, "controls"))
        editorKey = KeyMappingHelper.registerKeyMapping(
            KeyMapping("key.skyblockitems.hotkeys", InputConstants.UNKNOWN.value, category)
        )
        GearKeybinds.Register(category)
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(SkyblockItems.MOD_ID, "hotkey-combo")) { graphics, _ ->
            render(Minecraft.getInstance(), graphics)
        }
    }

    fun save(entries: List<Hotkey>): Boolean {
        if (!config.save(entries)) return false
        resetCombo()
        return true
    }

    fun tick(client: Minecraft) {
        if (!client.isWindowActive) consumed.clear()
        val inWorld = canRun(client)
        if (!inWorld) resetCombo()
        var openEditor = false
        while (editorKey.consumeClick()) openEditor = true
        if (openEditor && inWorld) client.gui.setScreen(HotkeyEditorScreen())
    }

    fun handleKey(client: Minecraft, action: Int, event: KeyEvent): Boolean {
        val key = InputConstants.getKey(event)
        if (action == GLFW.GLFW_RELEASE) {
            consumed.remove(key)
            return false
        }
        if (action == GLFW.GLFW_REPEAT && key in consumed) return true
        if (action != GLFW.GLFW_PRESS && action != GLFW.GLFW_REPEAT) return false

        val screen = client.gui.screen()
        val handled = when {
            screen is ContainerScreen -> GearKeybinds.HandleKey(client, screen, action, event)
            action == GLFW.GLFW_REPEAT -> false
            screen is HotkeyEditorScreen -> screen.capture(event)
            else -> canRun(client) && press(client, event)
        }
        if (handled) consumed.add(key)
        return handled
    }

    private fun canRun(client: Minecraft) = client.player != null && client.isWindowActive &&
        client.gui.screen() == null && client.gui.overlay() == null

    private fun press(client: Minecraft, event: KeyEvent): Boolean {
        val now = System.nanoTime()
        if (stepIndex > 0 && (event.isEscape || now - lastStep >= comboTimeout)) resetCombo()
        val step = HotkeyStep.fromEvent(event) ?: return false
        var next = (if (stepIndex == 0) entries else candidates).filter { it.keys[stepIndex] == step }
        if (next.isEmpty() && stepIndex > 0) {
            resetCombo()
            next = entries.filter { it.keys.first() == step }
        }
        if (next.isEmpty()) return false

        stepIndex++
        val complete = next.firstOrNull { it.keys.size == stepIndex }
        if (complete == null) {
            candidates = next
            lastStep = now
        } else {
            resetCombo()
            client.connection?.sendCommand(complete.command)
        }
        return true
    }

    private fun resetCombo() {
        candidates = emptyList()
        stepIndex = 0
    }

    private fun render(client: Minecraft, graphics: GuiGraphicsExtractor) {
        if (candidates.isEmpty() || !canRun(client)) return
        val font = client.font
        val width = client.window.guiScaledWidth
        val y = client.window.guiScaledHeight / 2 + 12
        val prefix = candidates.first().keys.take(stepIndex).joinToString(" > ", transform = HotkeyStep::label)
        graphics.centeredText(font, font.plainSubstrByWidth("Combo: $prefix", width - 8), width / 2, y, -1)
        candidates.asSequence().map { entry ->
            val label = entry.keys[stepIndex].label()
            if (entry.keys.lastIndex == stepIndex) "$label  /${entry.command}" else "$label  >"
        }.distinct().take(4).forEachIndexed { index, label ->
            graphics.centeredText(font, font.plainSubstrByWidth(label, width - 8), width / 2, y + 12 * (index + 1), -1)
        }
    }
}
