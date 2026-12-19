package SkyblockItems.Rei

import me.shedaniel.rei.api.common.category.CategoryIdentifier
import me.shedaniel.rei.api.common.display.DisplaySerializer
import me.shedaniel.rei.api.common.display.basic.BasicDisplay
import me.shedaniel.rei.api.common.entry.EntryIngredient
import SkyblockItems.Repo.Reforge.ReforgeData

class SkyblockReforgeStoneDisplay(val reforge: ReforgeData, inputs: List<EntryIngredient>, val highlightRarities: List<String>) : BasicDisplay(inputs, emptyList()) {
    override fun getCategoryIdentifier(): CategoryIdentifier<*> = SkyblockReforgeStoneCategory.ID

    override fun getSerializer(): DisplaySerializer<SkyblockReforgeStoneDisplay> = SERIALIZER

    companion object {
        private val SERIALIZER: DisplaySerializer<SkyblockReforgeStoneDisplay> = RuntimeOnlyDisplaySerializer.create("SkyblockReforgeStoneDisplay")
    }
}
