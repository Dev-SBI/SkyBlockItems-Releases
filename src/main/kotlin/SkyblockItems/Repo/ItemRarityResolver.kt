package SkyblockItems.Repo

import io.github.moulberry.repo.data.NEUItem

object ItemRarityResolver {
    private val KEYWORDS = listOf("VERY SPECIAL", "SPECIAL", "DIVINE", "MYTHIC", "LEGENDARY", "EPIC", "RARE", "UNCOMMON", "COMMON")

    private val RECOMBOBULATOR_TIERS = listOf("COMMON", "UNCOMMON", "RARE", "EPIC", "LEGENDARY", "MYTHIC", "DIVINE")

    private val FORMATTING_CODE = Regex("§.")

    fun getRarity(item: NEUItem?): String? {
        val lore = item?.lore ?: return null
        for (line in lore.asReversed()) {
            val plain = line.replace(FORMATTING_CODE, "").uppercase()
            KEYWORDS.firstOrNull { it in plain }?.let { return it.replace(' ', '_') }
        }
        return null
    }

    fun oneTierUp(rarity: String?): String? {
        val index = RECOMBOBULATOR_TIERS.indexOf(rarity ?: return null)
        return if (index < 0) null else RECOMBOBULATOR_TIERS.getOrNull(index + 1)
    }
}
