package SkyblockItems.Hud

import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.screens.Screen
import net.minecraft.client.input.MouseButtonEvent
import net.minecraft.network.chat.Component

class HudEditorScreen : Screen(Component.literal("HUD editor")) {
    private var dragging: MovableHud? = null
    private var offsetX = 0
    private var offsetY = 0

    override fun extractBackground(graphics: GuiGraphicsExtractor, mouseX: Int, mouseY: Int, partialTick: Float) {
        graphics.fill(0, 0, width, height, 0x40000000)
    }

    override fun extractRenderState(graphics: GuiGraphicsExtractor, mouseX: Int, mouseY: Int, partialTick: Float) {
        super.extractRenderState(graphics, mouseX, mouseY, partialTick)
        val hint = "Drag elements to move them - Esc to save"
        graphics.text(font, hint, (width - font.width(hint)) / 2, height / 2 - 4, 0xFFAAAAAA.toInt(), true)
        for (element in HudLayout.elements) {
            val left = element.left(width, true)
            val top = element.top(height, true)
            val right = left + element.width(true)
            val bottom = top + element.height(true)
            val hovered = element === dragging || (dragging == null && mouseX in left - 2 until right + 2 && mouseY in top - 2 until bottom)
            graphics.fill(left - 2, top - 2, right + 2, bottom, if (hovered) 0x80FFFFFF.toInt() else 0x60000000)
            graphics.fill(left - 1, top - 1, right + 1, bottom - 1, 0xA0000000.toInt())
            element.draw(graphics, editing = true)
        }
    }

    override fun mouseClicked(event: MouseButtonEvent, doubleClick: Boolean): Boolean {
        if (event.button() != 0) return super.mouseClicked(event, doubleClick)
        val element = HudLayout.elements.lastOrNull { element ->
            val left = element.left(width, true)
            val top = element.top(height, true)
            event.x() >= left - 2 && event.x() < left + element.width(true) + 2 && event.y() >= top - 2 && event.y() < top + element.height(true)
        } ?: return super.mouseClicked(event, doubleClick)
        dragging = element
        offsetX = event.x().toInt() - element.left(width, true)
        offsetY = event.y().toInt() - element.top(height, true)
        return true
    }

    override fun mouseDragged(event: MouseButtonEvent, dragX: Double, dragY: Double): Boolean {
        val element = dragging ?: return super.mouseDragged(event, dragX, dragY)
        element.x = (event.x().toInt() - offsetX).coerceIn(0, maxOf(0, width - element.width(true)))
        element.y = (event.y().toInt() - offsetY).coerceIn(0, maxOf(0, height - element.height(true)))
        return true
    }

    override fun mouseReleased(event: MouseButtonEvent): Boolean {
        if (dragging == null) return super.mouseReleased(event)
        dragging = null
        return true
    }

    override fun removed() {
        HudLayout.save()
    }

    override fun isPauseScreen() = false
}
