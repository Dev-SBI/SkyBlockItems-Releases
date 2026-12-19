package SkyblockItems.Rei

import io.github.moulberry.repo.NEURepository
import SkyblockItems.Repo.ItemCategoryResolver
import SkyblockItems.Repo.ItemRarityResolver
import SkyblockItems.Repo.Reforge.ReforgeData
import SkyblockItems.Repo.Reforge.ReforgeStore

object ReforgeLookupSupport {
    private val EQUIPMENT_CATEGORIES = setOf("BELT", "GLOVES", "CLOAK", "NECKLACE", "BRACELET")

    private val ARMOR_CATEGORIES = setOf("HELMET", "CHESTPLATE", "LEGGINGS", "BOOTS")

    fun matchesFor(skyblockId: String): Set<ReforgeData> {
        val category = ItemCategoryResolver.getCategory(skyblockId)
        val group = when (category) {
            in EQUIPMENT_CATEGORIES -> "EQUIPMENT"
            in ARMOR_CATEGORIES -> "ARMOR"
            else -> null
        }
        return ReforgeStore.getMatches(skyblockId, listOfNotNull(category, group))
    }

    fun highlightRaritiesFor(repository: NEURepository, skyblockId: String): List<String> {
        if (ReforgeStore.getByReforgeStone(skyblockId) != null) return emptyList()
        val rarity = ItemRarityResolver.getRarity(repository.items.getItemBySkyblockId(skyblockId)) ?: return emptyList()
        return listOfNotNull(rarity, ItemRarityResolver.oneTierUp(rarity))
    }
}
