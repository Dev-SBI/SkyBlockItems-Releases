package SkyblockItems.Planning

import java.util.Locale
import SkyblockItems.Hud.MovableHud
import SkyblockItems.Rei.RecipeFormatting
import SkyblockItems.Repo.LegacyTextParser
import SkyblockItems.Repo.NeuRepoManager
import SkyblockItems.Repo.SkyblockPriceManager
import net.minecraft.ChatFormatting
import net.minecraft.network.chat.Component

object ShoppingListHud : MovableHud("shopping_list", "Shopping list", 4, 4) {
    private const val MAX_ROWS = 15
    private var lines = emptyList<Component>()
    private var builtRevision = -1
    private var nextBuild = 0L

    override fun lines(): List<Component> {
        refresh()
        return lines
    }

    override fun previewLines() = listOf(
        Component.literal("Shopping list").withStyle(ChatFormatting.WHITE),
        Component.literal("Empty - add items with /sbi shopping").withStyle(ChatFormatting.GRAY)
    )

    private fun refresh() {
        val now = System.currentTimeMillis()
        if (builtRevision == ShoppingList.revision && now < nextBuild) return
        builtRevision = ShoppingList.revision
        nextBuild = now + 1000
        val entries = ShoppingList.snapshot()
        if (entries.isEmpty()) {
            lines = emptyList()
            return
        }
        val repository = NeuRepoManager.instance.loadedRepository
        val prices = entries.mapValues { (id, amount) -> price(id)?.let { it * amount } }
        val total = if (prices.values.all { it != null }) prices.values.sumOf { it!! } else null
        lines = buildList {
            add(Component.literal("Shopping list").withStyle(ChatFormatting.WHITE)
                .apply { if (total != null) append(Component.literal(" (${compact(total)})").withStyle(ChatFormatting.GOLD)) })
            entries.entries.take(MAX_ROWS).forEach { (id, amount) ->
                val displayName = repository?.items?.getItemBySkyblockId(id)?.displayName
                val name = if (displayName != null) LegacyTextParser.parseLegacyText(displayName)
                else Component.literal(PlanningCatalog.current()?.name(id) ?: id.replace('_', ' ')).withStyle(ChatFormatting.WHITE)
                add(Component.literal("${RecipeFormatting.coins(amount)}x ").withStyle(ChatFormatting.GRAY)
                    .append(name)
                    .append(Component.literal(prices[id]?.let { " " + compact(it) } ?: "").withStyle(ChatFormatting.GOLD)))
            }
            if (entries.size > MAX_ROWS) add(Component.literal("+${entries.size - MAX_ROWS} more").withStyle(ChatFormatting.DARK_GRAY))
        }
    }

    private fun price(id: String): Double? {
        if (id == "SKYBLOCK_COIN") return 1.0
        return SkyblockPriceManager.getBazaarPrice(id)?.instantBuyPrice?.takeIf { it.isFinite() }
            ?: SkyblockPriceManager.getAuctionLowestBin(id)?.takeIf { it.isFinite() }
    }

    private fun compact(value: Double): String {
        val units = listOf(1e12 to "T", 1e9 to "B", 1e6 to "M", 1e3 to "k")
        val (size, suffix) = units.firstOrNull { value >= it.first } ?: return RecipeFormatting.coins(value)
        val scaled = value / size
        val text = if (scaled >= 100) String.format(Locale.ROOT, "%.0f", scaled) else String.format(Locale.ROOT, "%.1f", scaled).removeSuffix(".0")
        return text + suffix
    }
}
