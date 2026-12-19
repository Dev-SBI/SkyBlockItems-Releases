package SkyblockItems.Rei

import io.github.moulberry.repo.data.NEUMobDropRecipe
import me.shedaniel.rei.api.common.category.CategoryIdentifier
import me.shedaniel.rei.api.common.display.DisplaySerializer
import me.shedaniel.rei.api.common.display.basic.BasicDisplay
import me.shedaniel.rei.api.common.entry.EntryIngredient

class SkyblockMobDropDisplay(
    val recipe: NEUMobDropRecipe,
    inputs: List<EntryIngredient>,
    val drops: List<Drop>,
) : BasicDisplay(inputs, drops.map { it.entry }) {
    data class Drop(val entry: EntryIngredient, val chance: String?, val extra: List<String>?)

    override fun getCategoryIdentifier(): CategoryIdentifier<*> = SkyblockMobDropCategory.ID

    override fun getSerializer(): DisplaySerializer<SkyblockMobDropDisplay> = SERIALIZER

    companion object {
        private val SERIALIZER: DisplaySerializer<SkyblockMobDropDisplay> = RuntimeOnlyDisplaySerializer.create("SkyblockMobDropDisplay")
    }
}
