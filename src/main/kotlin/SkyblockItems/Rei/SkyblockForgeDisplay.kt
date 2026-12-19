package SkyblockItems.Rei

import io.github.moulberry.repo.data.NEUForgeRecipe
import me.shedaniel.rei.api.common.category.CategoryIdentifier
import me.shedaniel.rei.api.common.display.DisplaySerializer
import me.shedaniel.rei.api.common.display.basic.BasicDisplay
import me.shedaniel.rei.api.common.entry.EntryIngredient

class SkyblockForgeDisplay(val recipe: NEUForgeRecipe, inputs: List<EntryIngredient>, outputs: List<EntryIngredient>) : BasicDisplay(inputs, outputs) {
    override fun getCategoryIdentifier(): CategoryIdentifier<*> = SkyblockForgeCategory.ID

    override fun getSerializer(): DisplaySerializer<SkyblockForgeDisplay> = SERIALIZER

    companion object {
        private val SERIALIZER: DisplaySerializer<SkyblockForgeDisplay> = RuntimeOnlyDisplaySerializer.create("SkyblockForgeDisplay")
    }
}
