package SkyblockItems.Rei

import me.shedaniel.math.Point
import me.shedaniel.math.Rectangle
import me.shedaniel.rei.api.client.gui.Renderer
import me.shedaniel.rei.api.client.gui.widgets.Widget
import me.shedaniel.rei.api.client.gui.widgets.Widgets
import me.shedaniel.rei.api.client.registry.display.DisplayCategory
import me.shedaniel.rei.api.common.category.CategoryIdentifier
import me.shedaniel.rei.api.common.entry.EntryStack
import me.shedaniel.rei.api.common.entry.type.VanillaEntryTypes
import SkyblockItems.SkyblockItems
import net.minecraft.network.chat.Component
import net.minecraft.resources.Identifier
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items

class SkyblockItemUpgradeCategory : DisplayCategory<SkyblockItemUpgradeDisplay> {
    override fun getCategoryIdentifier(): CategoryIdentifier<out SkyblockItemUpgradeDisplay> = ID

    override fun getTitle(): Component = Component.literal("SkyBlock Item Upgrades")

    override fun getIcon(): Renderer = EntryStack.of(VanillaEntryTypes.ITEM, ItemStack(Items.SMITHING_TABLE))

    override fun getDisplayWidth(display: SkyblockItemUpgradeDisplay): Int = 150

    override fun getDisplayHeight(): Int = 60

    override fun setupDisplay(display: SkyblockItemUpgradeDisplay, bounds: Rectangle): MutableList<Widget> {
        val widgets = mutableListOf<Widget>(Widgets.createRecipeBase(bounds))
        val inputs = display.inputEntries
        val outputs = display.outputEntries
        val left = bounds.x + 6
        val top = bounds.y + 6
        inputs.firstOrNull()?.let { widgets.add(Widgets.createSlot(Point(left, top)).markInput().entries(it)) }
        inputs.getOrNull(1)?.let { widgets.add(Widgets.createSlot(Point(left + 18, top + 18)).markInput().entries(it)) }
        val arrow = Widgets.createArrow(Point(bounds.x + 62, top))
        widgets.add(Widgets.withTooltip(arrow, listOf<Component>(Component.literal(display.recipe.description))))
        outputs.firstOrNull()?.let { widgets.add(Widgets.createSlot(Point(bounds.maxX - 24, top)).markOutput().entries(it)) }
        return widgets
    }

    companion object {
        val ID: CategoryIdentifier<SkyblockItemUpgradeDisplay> = CategoryIdentifier.of(Identifier.fromNamespaceAndPath(SkyblockItems.MOD_ID, "item_upgrades"))
    }
}
