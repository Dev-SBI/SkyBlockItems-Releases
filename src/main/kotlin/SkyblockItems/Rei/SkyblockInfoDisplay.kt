package SkyblockItems.Rei

import me.shedaniel.rei.api.common.category.CategoryIdentifier
import me.shedaniel.rei.api.common.display.DisplaySerializer
import me.shedaniel.rei.api.common.display.basic.BasicDisplay
import me.shedaniel.rei.api.common.entry.EntryIngredient

class SkyblockInfoDisplay(item: EntryIngredient) : BasicDisplay(listOf(item), emptyList()) {
    override fun getCategoryIdentifier(): CategoryIdentifier<*> = SkyblockInfoCategory.ID

    override fun getSerializer(): DisplaySerializer<SkyblockInfoDisplay> = SERIALIZER

    companion object {
        private val SERIALIZER: DisplaySerializer<SkyblockInfoDisplay> = RuntimeOnlyDisplaySerializer.create("SkyblockInfoDisplay")
    }
}
