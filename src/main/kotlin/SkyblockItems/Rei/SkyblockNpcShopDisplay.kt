package SkyblockItems.Rei

import me.shedaniel.rei.api.common.category.CategoryIdentifier
import me.shedaniel.rei.api.common.display.DisplaySerializer
import me.shedaniel.rei.api.common.display.basic.BasicDisplay
import me.shedaniel.rei.api.common.entry.EntryIngredient
import SkyblockItems.Repo.NpcShopIndex
import net.minecraft.world.item.ItemStack

class SkyblockNpcShopDisplay(
    inputs: List<EntryIngredient>,
    outputs: List<EntryIngredient>,
    val coinCost: Long,
    val seller: NpcShopIndex.Seller?,
    val sellerIcon: ItemStack,
) : BasicDisplay(inputs, outputs) {
    override fun getCategoryIdentifier(): CategoryIdentifier<*> = SkyblockNpcShopCategory.ID

    override fun getSerializer(): DisplaySerializer<SkyblockNpcShopDisplay> = SERIALIZER

    companion object {
        private val SERIALIZER: DisplaySerializer<SkyblockNpcShopDisplay> = RuntimeOnlyDisplaySerializer.create("SkyblockNpcShopDisplay")
    }
}
