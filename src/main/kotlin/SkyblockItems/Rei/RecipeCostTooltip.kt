package SkyblockItems.Rei

import SkyblockItems.Repo.SkyblockPriceManager
import net.minecraft.network.chat.Component

object RecipeCostTooltip {
    data class Cost(val priceIds: List<String>, val amount: Double) {
        constructor(priceIds: List<String>, amount: Number) : this(priceIds, amount.toDouble())
    }

    fun lines(title: String, costs: List<Cost>): MutableList<Component> =
        mutableListOf(
            Component.literal(title),
            Component.literal("Insta-buy: " + totalCost(costs, instantBuy = true)),
            Component.literal("Buy order: " + totalCost(costs, instantBuy = false)),
        )

    private fun totalCost(costs: List<Cost>, instantBuy: Boolean): String {
        var total = 0.0
        for (cost in costs) {
            if ("SKYBLOCK_COIN" in cost.priceIds) {
                total += cost.amount
                continue
            }
            val bazaarPrice = cost.priceIds.firstNotNullOfOrNull { id ->
                SkyblockPriceManager.getBazaarPrice(id)
                    ?.let { if (instantBuy) it.instantBuyPrice else it.instantSellPrice }
                    ?.takeIf { it.isFinite() }
            }
            val unitPrice = bazaarPrice ?: cost.priceIds.firstNotNullOfOrNull { id ->
                SkyblockPriceManager.getAuctionLowestBin(id)?.takeIf { it.isFinite() }
            } ?: return "Unavailable"
            total += cost.amount * unitPrice
        }
        return RecipeFormatting.coins(total) + " coins"
    }
}
