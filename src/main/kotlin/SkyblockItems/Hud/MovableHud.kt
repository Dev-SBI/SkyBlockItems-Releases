package SkyblockItems.Hud

import net.minecraft.client.Minecraft
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.network.chat.Component

abstract class MovableHud(val id: String, val label: String, var x: Int, var y: Int) {
    protected open val lineHeight = 12

    abstract fun lines(): List<Component>

    abstract fun previewLines(): List<Component>

    fun shown(editing: Boolean) = if (editing && lines().isEmpty()) previewLines() else lines()

    fun width(editing: Boolean) = shown(editing).maxOfOrNull { Minecraft.getInstance().font.width(it) } ?: 0

    fun height(editing: Boolean) = shown(editing).size * lineHeight

    fun left(screenWidth: Int, editing: Boolean) = x.coerceIn(0, maxOf(0, screenWidth - width(editing)))

    fun top(screenHeight: Int, editing: Boolean) = y.coerceIn(0, maxOf(0, screenHeight - height(editing)))

    fun draw(graphics: GuiGraphicsExtractor, editing: Boolean = false) {
        val font = Minecraft.getInstance().font
        val left = left(graphics.guiWidth(), editing)
        val top = top(graphics.guiHeight(), editing)
        shown(editing).forEachIndexed { index, line -> graphics.text(font, line, left, top + index * lineHeight, -1, true) }
    }
}
