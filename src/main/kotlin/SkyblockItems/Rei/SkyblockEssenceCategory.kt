package SkyblockItems.Rei

import io.github.moulberry.repo.data.NEUIngredient
import me.shedaniel.math.Point
import me.shedaniel.math.Rectangle
import me.shedaniel.rei.api.client.gui.Renderer
import me.shedaniel.rei.api.client.gui.widgets.Tooltip
import me.shedaniel.rei.api.client.gui.widgets.Widget
import me.shedaniel.rei.api.client.gui.widgets.Widgets
import me.shedaniel.rei.api.client.registry.display.DisplayCategory
import me.shedaniel.rei.api.common.category.CategoryIdentifier
import me.shedaniel.rei.api.common.entry.EntryStack
import me.shedaniel.rei.api.common.entry.type.VanillaEntryTypes
import SkyblockItems.SkyblockItems
import SkyblockItems.Repo.Essence.EssenceUpgradeRecipe
import net.minecraft.network.chat.Component
import net.minecraft.resources.Identifier
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items

class SkyblockEssenceCategory : DisplayCategory<SkyblockEssenceDisplay> {
    override fun getCategoryIdentifier(): CategoryIdentifier<out SkyblockEssenceDisplay> = ID

    override fun getTitle(): Component = Component.literal("SkyBlock Essence Upgrades")

    override fun getIcon(): Renderer = EntryStack.of(VanillaEntryTypes.ITEM, ItemStack(Items.NETHER_STAR))

    override fun getDisplayWidth(display: SkyblockEssenceDisplay): Int = maxOf(150, 40 + display.inputEntries.size * 20)

    override fun getDisplayHeight(): Int = 60

    override fun setupDisplay(display: SkyblockEssenceDisplay, bounds: Rectangle): MutableList<Widget> {
        val widgets = mutableListOf<Widget>(Widgets.createRecipeBase(bounds))
        val recipe = display.recipe
        val inputs = display.inputEntries
        val outputs = display.outputEntries
        val left = bounds.x + 6
        val top = bounds.y + 6
        inputs.firstOrNull()?.let { widgets.add(Widgets.createSlot(Point(left, top)).markInput().entries(it)) }
        val arrow = Widgets.createArrow(Point(bounds.x + (bounds.width - 22) / 2, top))
        widgets.add(arrow)
        widgets.add(Widgets.createTooltip { mouse ->
            if (arrow.bounds.contains(mouse)) Tooltip.create(mouse, priceTooltip(recipe)) else null
        })
        for (i in 1 until inputs.size) {
            widgets.add(Widgets.createSlot(Point(left + (i - 1) * 18, top + 20)).markInput().entries(inputs[i]))
        }
        outputs.firstOrNull()?.let { widgets.add(Widgets.createSlot(Point(bounds.maxX - 24, top)).markOutput().entries(it)) }
        return widgets
    }

    companion object {
        val ID: CategoryIdentifier<SkyblockEssenceDisplay> = CategoryIdentifier.of(Identifier.fromNamespaceAndPath(SkyblockItems.MOD_ID, "essence"))

        private fun priceTooltip(recipe: EssenceUpgradeRecipe): MutableList<Component> {
            val essence = RecipeCostTooltip.Cost(listOf(recipe.essenceSkyblockId), recipe.essenceCost)
            val extras = recipe.extraItemIds.map {
                val ingredient = NEUIngredient.fromString(it)
                RecipeCostTooltip.Cost(listOf(ingredient.itemId), ingredient.amount)
            }
            val stars = recipe.starCountAfter
            return RecipeCostTooltip.lines("Star upgrade: ${stars - 1} -> $stars", listOf(essence) + extras)
        }
    }
}
