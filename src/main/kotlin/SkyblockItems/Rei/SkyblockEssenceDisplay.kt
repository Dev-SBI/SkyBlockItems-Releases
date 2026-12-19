package SkyblockItems.Rei

import me.shedaniel.rei.api.common.category.CategoryIdentifier
import me.shedaniel.rei.api.common.display.DisplaySerializer
import me.shedaniel.rei.api.common.display.basic.BasicDisplay
import me.shedaniel.rei.api.common.entry.EntryIngredient
import SkyblockItems.Repo.Essence.EssenceUpgradeRecipe

class SkyblockEssenceDisplay(val recipe: EssenceUpgradeRecipe, inputs: List<EntryIngredient>, outputs: List<EntryIngredient>) : BasicDisplay(inputs, outputs) {
    override fun getCategoryIdentifier(): CategoryIdentifier<*> = SkyblockEssenceCategory.ID

    override fun getSerializer(): DisplaySerializer<SkyblockEssenceDisplay> = SERIALIZER

    companion object {
        private val SERIALIZER: DisplaySerializer<SkyblockEssenceDisplay> = RuntimeOnlyDisplaySerializer.create("SkyblockEssenceDisplay")
    }
}
