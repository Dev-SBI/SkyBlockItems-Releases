package SkyblockItems.Rei

import dev.architectury.event.EventResult
import me.shedaniel.math.Point
import me.shedaniel.math.Rectangle
import me.shedaniel.rei.api.client.gui.Renderer
import me.shedaniel.rei.api.client.gui.widgets.Tooltip
import me.shedaniel.rei.api.client.gui.widgets.Widget
import me.shedaniel.rei.api.client.gui.widgets.Widgets
import me.shedaniel.rei.api.client.registry.category.visibility.CategoryVisibilityPredicate
import me.shedaniel.rei.api.client.registry.display.DisplayCategory
import me.shedaniel.rei.api.common.category.CategoryIdentifier
import me.shedaniel.rei.api.common.entry.EntryStack
import me.shedaniel.rei.api.common.entry.type.VanillaEntryTypes
import me.shedaniel.rei.plugin.common.BuiltinPlugin
import SkyblockItems.SkyblockItems
import SkyblockItems.Planning.ShoppingListButtons
import net.minecraft.network.chat.Component
import net.minecraft.resources.Identifier
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items

class SkyblockCraftingCategory : DisplayCategory<SkyblockCraftingDisplay> {
    override fun getCategoryIdentifier(): CategoryIdentifier<out SkyblockCraftingDisplay> = ID

    override fun getTitle(): Component = Component.literal("SkyBlock Crafting")

    override fun getIcon(): Renderer = EntryStack.of(VanillaEntryTypes.ITEM, ItemStack(Items.CRAFTING_TABLE))

    override fun getDisplayWidth(display: SkyblockCraftingDisplay): Int = 140

    override fun getDisplayHeight(): Int = 66

    override fun setupDisplay(display: SkyblockCraftingDisplay, bounds: Rectangle): MutableList<Widget> {
        val originX = bounds.centerX - 58
        val originY = bounds.centerY - 27
        val widgets = mutableListOf<Widget>(Widgets.createRecipeBase(bounds))
        val inputs = display.inputEntries
        for (index in 0 until 9) {
            val slot = Widgets.createSlot(Point(originX + 1 + (index % 3) * 18, originY + 1 + (index / 3) * 18))
            inputs.getOrNull(index)?.let { slot.entries(it) }
            widgets.add(slot)
        }
        val arrow = Widgets.createArrow(Point(originX + 60, originY + 18))
        widgets.add(arrow)
        widgets.add(Widgets.createTooltip { mouse ->
            if (arrow.bounds.contains(mouse)) Tooltip.create(mouse, RecipeCostTooltip.lines("Craft cost", display.costs)) else null
        })
        val outputSlot = Widgets.createSlot(Point(originX + 96, originY + 19))
        display.outputEntries.firstOrNull()?.let { outputSlot.entries(it) }
        outputSlot.disableBackground()
        widgets.add(outputSlot)
        widgets.add(ShoppingListButtons.create(bounds) {
            val materials = linkedMapOf<String, Double>()
            for (cost in display.costs) {
                val id = cost.priceIds.firstOrNull() ?: continue
                materials[id] = (materials[id] ?: 0.0) + cost.amount
            }
            materials
        })
        return widgets
    }

    companion object {
        val ID: CategoryIdentifier<SkyblockCraftingDisplay> = CategoryIdentifier.of(Identifier.fromNamespaceAndPath(SkyblockItems.MOD_ID, "crafting"))

        fun hideVanillaCrafting(): CategoryVisibilityPredicate = CategoryVisibilityPredicate { category ->
            if (category.categoryIdentifier == BuiltinPlugin.CRAFTING) EventResult.interruptFalse() else EventResult.pass()
        }
    }
}
