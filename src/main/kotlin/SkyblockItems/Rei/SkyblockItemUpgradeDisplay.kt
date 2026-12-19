package SkyblockItems.Rei

import me.shedaniel.rei.api.common.category.CategoryIdentifier
import me.shedaniel.rei.api.common.display.DisplaySerializer
import me.shedaniel.rei.api.common.display.basic.BasicDisplay
import me.shedaniel.rei.api.common.entry.EntryIngredient

class SkyblockItemUpgradeDisplay(val recipe: SkyblockItemUpgradeRecipe, inputs: List<EntryIngredient>, outputs: List<EntryIngredient>) : BasicDisplay(inputs, outputs) {
    override fun getCategoryIdentifier(): CategoryIdentifier<*> = SkyblockItemUpgradeCategory.ID

    override fun getSerializer(): DisplaySerializer<SkyblockItemUpgradeDisplay> = SERIALIZER

    companion object {
        private val SERIALIZER: DisplaySerializer<SkyblockItemUpgradeDisplay> = RuntimeOnlyDisplaySerializer.create("SkyblockItemUpgradeDisplay")
    }
}
