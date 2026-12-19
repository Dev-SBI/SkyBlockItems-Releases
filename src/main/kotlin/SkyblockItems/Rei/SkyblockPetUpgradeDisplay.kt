package SkyblockItems.Rei

import io.github.moulberry.repo.data.NEUKatUpgradeRecipe
import me.shedaniel.rei.api.common.category.CategoryIdentifier
import me.shedaniel.rei.api.common.display.DisplaySerializer
import me.shedaniel.rei.api.common.display.basic.BasicDisplay
import me.shedaniel.rei.api.common.entry.EntryIngredient

class SkyblockPetUpgradeDisplay(val recipe: NEUKatUpgradeRecipe, inputs: List<EntryIngredient>, outputs: List<EntryIngredient>) : BasicDisplay(inputs, outputs) {
    override fun getCategoryIdentifier(): CategoryIdentifier<*> = SkyblockPetUpgradeCategory.ID

    override fun getSerializer(): DisplaySerializer<SkyblockPetUpgradeDisplay> = SERIALIZER

    companion object {
        private val SERIALIZER: DisplaySerializer<SkyblockPetUpgradeDisplay> = RuntimeOnlyDisplaySerializer.create("SkyblockPetUpgradeDisplay")
    }
}
