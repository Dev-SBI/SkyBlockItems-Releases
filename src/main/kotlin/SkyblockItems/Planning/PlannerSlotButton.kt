package SkyblockItems.Planning

import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.components.AbstractButton
import net.minecraft.client.gui.components.Tooltip
import net.minecraft.client.gui.narration.NarrationElementOutput
import net.minecraft.client.input.InputWithModifiers
import net.minecraft.network.chat.Component
import net.minecraft.world.item.ItemStack

class PlannerSlotButton(
    x: Int,
    y: Int,
    private val stack: ItemStack,
    description: String,
    private val changed: Boolean = false,
    private val click: () -> Unit,
    private val shiftClick: (() -> Unit)? = null
) : AbstractButton(x, y, 22, 22, Component.literal(description)) {
    init {
        setTooltip(Tooltip.create(message))
    }

    override fun onPress(input: InputWithModifiers) {
        val action = if (input.hasShiftDown()) shiftClick ?: click else click
        action()
    }

    override fun extractContents(graphics: GuiGraphicsExtractor, mouseX: Int, mouseY: Int, partialTick: Float) {
        val border = when {
            changed -> 0xFF55C78B.toInt()
            isHoveredOrFocused -> 0xFFA5B6C9.toInt()
            else -> 0xFF11151B.toInt()
        }
        graphics.fill(x, y, x + width, y + height, border)
        graphics.fill(x + 1, y + 1, x + width - 1, y + height - 1, 0xFF161B22.toInt())
        graphics.fill(x + 2, y + 2, x + width - 2, y + height - 2, if (isHoveredOrFocused) 0xFF404B5B.toInt() else 0xFF303640.toInt())
        if (!stack.isEmpty) graphics.item(stack, x + 3, y + 3)
    }

    override fun updateWidgetNarration(output: NarrationElementOutput) = defaultButtonNarrationText(output)
}
