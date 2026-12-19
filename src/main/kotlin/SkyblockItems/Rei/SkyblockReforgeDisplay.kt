package SkyblockItems.Rei

import me.shedaniel.rei.api.common.category.CategoryIdentifier
import me.shedaniel.rei.api.common.display.DisplaySerializer
import me.shedaniel.rei.api.common.display.basic.BasicDisplay
import SkyblockItems.Repo.Reforge.ReforgeData

class SkyblockReforgeDisplay(val reforge: ReforgeData, val highlightRarities: List<String> = emptyList()) : BasicDisplay(emptyList(), emptyList()) {
    override fun getCategoryIdentifier(): CategoryIdentifier<*> = SkyblockReforgeCategory.ID

    override fun getSerializer(): DisplaySerializer<SkyblockReforgeDisplay> = SERIALIZER

    companion object {
        private val SERIALIZER: DisplaySerializer<SkyblockReforgeDisplay> = RuntimeOnlyDisplaySerializer.create("SkyblockReforgeDisplay")
    }
}
