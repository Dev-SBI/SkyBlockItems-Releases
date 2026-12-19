package SkyblockItems.Rei

import io.github.moulberry.repo.NEURepository
import java.util.Optional
import me.shedaniel.rei.api.client.registry.display.DynamicDisplayGenerator
import me.shedaniel.rei.api.common.entry.EntryIngredient
import me.shedaniel.rei.api.common.entry.EntryStack
import SkyblockItems.Repo.NeuRepoManager
import SkyblockItems.Repo.NpcShopIndex
import SkyblockItems.Repo.SkyblockItemResolver
import net.minecraft.world.item.ItemStack

object SkyblockNpcShopDisplayGenerator : DynamicDisplayGenerator<SkyblockNpcShopDisplay> {
    override fun getRecipeFor(entry: EntryStack<*>): Optional<MutableList<SkyblockNpcShopDisplay>> =
        lookup(entry) { id, shop -> sameBaseItemId(id, shop.resultItemId) }

    override fun getUsageFor(entry: EntryStack<*>): Optional<MutableList<SkyblockNpcShopDisplay>> =
        lookup(entry) { id, shop -> shop.cost.any { sameBaseItemId(id, it.itemId) } }

    private fun lookup(entry: EntryStack<*>, matches: (String, NpcShopIndex.Entry) -> Boolean): Optional<MutableList<SkyblockNpcShopDisplay>> {
        val skyblockId = SkyblockItemEntryDefinition.getSkyblockId(entry) ?: return Optional.empty()
        return nonEmpty(buildDisplays { matches(skyblockId, it) })
    }

    private const val COIN_ID = "SKYBLOCK_COIN"

    private fun buildDisplays(filter: (NpcShopIndex.Entry) -> Boolean): MutableList<SkyblockNpcShopDisplay> {
        val manager = NeuRepoManager.instance
        val repository = manager.loadedRepository ?: return mutableListOf()
        return NpcShopIndex.getEntries(manager).mapNotNullTo(mutableListOf()) { shopEntry ->
            try {
                if (filter(shopEntry)) toDisplay(repository, shopEntry) else null
            } catch (_: Throwable) {
                null
            }
        }
    }

    private fun toDisplay(repository: NEURepository, shopEntry: NpcShopIndex.Entry): SkyblockNpcShopDisplay? {
        var coinCost = 0L
        val inputs = mutableListOf<EntryIngredient>()
        for (slot in shopEntry.cost) {
            if (COIN_ID.equals(slot.itemId, ignoreCase = true)) {
                coinCost += slot.count
                continue
            }
            repository.resolveStack("${slot.itemId}:${slot.count}")?.let { inputs.add(skyblockIngredient(it)) }
        }
        val outputStack = repository.resolveStack("${shopEntry.resultItemId}:${shopEntry.resultCount}") ?: return null
        val sellerIcon = shopEntry.seller?.let { seller ->
            SkyblockItemResolver.resolveItemStack(repository.items.getItemBySkyblockId(seller.itemId), seller.itemId)
        } ?: ItemStack.EMPTY
        return SkyblockNpcShopDisplay(inputs, listOf(skyblockIngredient(outputStack)), coinCost, shopEntry.seller, sellerIcon)
    }
}
