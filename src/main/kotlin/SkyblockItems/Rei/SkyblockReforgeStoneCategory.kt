package SkyblockItems.Rei

import me.shedaniel.math.Point
import me.shedaniel.math.Rectangle
import me.shedaniel.rei.api.client.gui.Renderer
import me.shedaniel.rei.api.client.gui.compat.GuiGraphics
import me.shedaniel.rei.api.client.gui.widgets.DelegateWidget
import me.shedaniel.rei.api.client.gui.widgets.Slot
import me.shedaniel.rei.api.client.gui.widgets.Tooltip
import me.shedaniel.rei.api.client.gui.widgets.Widget
import me.shedaniel.rei.api.client.gui.widgets.Widgets
import me.shedaniel.rei.api.client.registry.display.DisplayCategory
import me.shedaniel.rei.api.common.category.CategoryIdentifier
import me.shedaniel.rei.api.common.entry.EntryIngredient
import me.shedaniel.rei.api.common.entry.EntryStack
import me.shedaniel.rei.api.common.entry.type.VanillaEntryTypes
import SkyblockItems.SkyblockItems
import SkyblockItems.Repo.Reforge.ReforgeData
import net.minecraft.ChatFormatting
import net.minecraft.client.input.KeyEvent
import net.minecraft.core.component.DataComponents
import net.minecraft.network.chat.Component
import net.minecraft.resources.Identifier
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items

class SkyblockReforgeStoneCategory : DisplayCategory<SkyblockReforgeStoneDisplay> {
    override fun getCategoryIdentifier(): CategoryIdentifier<out SkyblockReforgeStoneDisplay> = ID

    override fun getTitle(): Component = Component.literal("SkyBlock Reforge Stones")

    override fun getIcon(): Renderer = EntryStack.of(VanillaEntryTypes.ITEM, ItemStack(Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE))

    override fun getDisplayWidth(display: SkyblockReforgeStoneDisplay): Int = 70

    override fun getDisplayHeight(): Int = 36

    override fun setupDisplay(display: SkyblockReforgeStoneDisplay, bounds: Rectangle): MutableList<Widget> {
        val widgets = mutableListOf<Widget>(Widgets.createRecipeBase(bounds))
        val reforge = display.reforge
        val left = bounds.x + (bounds.width - 18) / 2
        val top = bounds.y + 4
        val inputs = display.inputEntries
        val stoneStack = inputs.firstOrNull()?.firstOrNull()?.value as? ItemStack ?: ItemStack(Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE)
        val rarities = display.highlightRarities.ifEmpty { ReforgeStatFormatting.orderedRarities(reforge) }
            .ifEmpty { listOf(ReforgeData.RARITY_ANY) }
        val innerSlot = Widgets.createSlot(Point(left, top)).entries(EntryIngredient.of(EntryStack.of(VanillaEntryTypes.ITEM, stoneStack))).disableTooltips()
        widgets.add(PaginatedStoneSlot(innerSlot, stoneStack, reforge, rarities))
        widgets.add(Widgets.createLabel(Point(bounds.centerX, top + 22), Component.literal(reforge.reforgeName)))
        return widgets
    }

    private class PaginatedStoneSlot(slot: Slot, private val stoneStack: ItemStack, private val reforge: ReforgeData, private val rarities: List<String>) : DelegateWidget(slot) {
        private var pageIndex = 0

        override fun render(graphics: GuiGraphics, mouseX: Int, mouseY: Int, delta: Float) {
            super.render(graphics, mouseX, mouseY, delta)
            if (containsMouse(mouseX, mouseY)) {
                Tooltip.create(buildTooltipLines()).queue()
            }
        }

        private fun buildTooltipLines(): MutableList<Component> {
            val lines = mutableListOf<Component>(stoneStack.hoverName.copy())
            stoneStack.get(DataComponents.LORE)?.let { lines.addAll(it.lines()) }
            lines.add(Component.empty())
            val rarity = rarities[pageIndex]
            lines.add(Component.literal(reforge.reforgeName + " Reforge Stats:").withStyle(ChatFormatting.GRAY))
            lines.add(Component.literal(rarity).withStyle { it.withColor(ReforgeStatFormatting.colorFor(rarity)).withBold(true) })
            for (statLine in ReforgeStatFormatting.statsLines(reforge, rarity)) {
                lines.add(Component.literal("  " + statLine).withStyle(ChatFormatting.GRAY))
            }
            if (rarities.size > 1) {
                lines.add(Component.literal("◄ ${pageIndex + 1}/${rarities.size} ► (arrow keys to cycle)").withStyle(ChatFormatting.DARK_GRAY))
            }
            return lines
        }

        override fun keyPressed(event: KeyEvent): Boolean {
            if (rarities.size <= 1 || !containsMouse(Widget.mouse())) return super.keyPressed(event)
            val direction = when (event.key()) {
                262 -> 1
                263 -> -1
                else -> return super.keyPressed(event)
            }
            pageIndex = (pageIndex + direction + rarities.size) % rarities.size
            return true
        }
    }

    companion object {
        val ID: CategoryIdentifier<SkyblockReforgeStoneDisplay> = CategoryIdentifier.of(Identifier.fromNamespaceAndPath(SkyblockItems.MOD_ID, "reforge_stone"))
    }
}
