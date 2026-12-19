package SkyblockItems.Rei

import SkyblockItems.Repo.Reforge.ReforgeData
import net.minecraft.ChatFormatting

object ReforgeStatFormatting {
    val RARITY_ORDER = listOf("COMMON", "UNCOMMON", "RARE", "EPIC", "LEGENDARY", "MYTHIC", "DIVINE", "SPECIAL", "VERY_SPECIAL", "ADMIN", "ULTIMATE")

    fun orderedRarities(reforge: ReforgeData): List<String> =
        reforge.rarities.sortedBy { RARITY_ORDER.indexOf(it).takeIf { index -> index >= 0 } ?: Int.MAX_VALUE }

    private fun statPieces(reforge: ReforgeData, rarity: String): List<String> =
        reforge.statsFor(rarity).entries.map { RecipeFormatting.prettifyStatId(it.key) + " " + RecipeFormatting.signedNumber(it.value) }
            .ifEmpty { listOf("(no stat data)") }

    private fun costSuffix(reforge: ReforgeData, rarity: String): String =
        reforge.costFor(rarity)?.let { "  [" + RecipeFormatting.coins(it) + " coins]" } ?: ""

    fun statsLine(reforge: ReforgeData, rarity: String): String =
        statPieces(reforge, rarity).joinToString(", ") + costSuffix(reforge, rarity)

    fun labelledLine(reforge: ReforgeData, rarity: String): String {
        val label = if (rarity == ReforgeData.RARITY_ANY) "All rarities" else rarity
        return label + ": " + statsLine(reforge, rarity)
    }

    fun statsLines(reforge: ReforgeData, rarity: String): List<String> {
        val lines = statPieces(reforge, rarity).chunked(3) { it.joinToString(", ") }.toMutableList()
        lines[lines.lastIndex] = lines.last() + costSuffix(reforge, rarity)
        return lines
    }

    fun colorFor(rarity: String?): ChatFormatting = when (rarity) {
        "UNCOMMON" -> ChatFormatting.GREEN
        "RARE" -> ChatFormatting.BLUE
        "EPIC" -> ChatFormatting.DARK_PURPLE
        "LEGENDARY" -> ChatFormatting.GOLD
        "MYTHIC" -> ChatFormatting.LIGHT_PURPLE
        "DIVINE" -> ChatFormatting.AQUA
        "SPECIAL", "VERY_SPECIAL" -> ChatFormatting.RED
        else -> ChatFormatting.WHITE
    }
}
