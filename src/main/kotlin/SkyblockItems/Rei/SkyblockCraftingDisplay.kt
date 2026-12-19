package SkyblockItems.Rei

import me.shedaniel.rei.api.common.category.CategoryIdentifier
import me.shedaniel.rei.api.common.display.DisplaySerializer
import me.shedaniel.rei.api.common.display.basic.BasicDisplay
import me.shedaniel.rei.api.common.entry.EntryIngredient

class SkyblockCraftingDisplay(inputs: List<EntryIngredient>, outputs: List<EntryIngredient>, val costs: List<RecipeCostTooltip.Cost>) : BasicDisplay(inputs, outputs) {
    override fun getCategoryIdentifier(): CategoryIdentifier<*> = SkyblockCraftingCategory.ID

    override fun getSerializer(): DisplaySerializer<SkyblockCraftingDisplay> = SERIALIZER

    companion object {
        private val SERIALIZER: DisplaySerializer<SkyblockCraftingDisplay> = RuntimeOnlyDisplaySerializer.create("SkyblockCraftingDisplay")
    }
}
