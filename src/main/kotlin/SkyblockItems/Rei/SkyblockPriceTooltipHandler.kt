package SkyblockItems.Rei

import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback
import net.minecraft.ChatFormatting
import net.minecraft.network.chat.Component
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import SkyblockItems.Repo.SkyblockPriceManager

object SkyblockPriceTooltipHandler {
    fun register() {
        ItemTooltipCallback.EVENT.register { stack, _, _, lines -> addPrices(stack, lines) }
    }

    private fun addPrices(stack: ItemStack, lines: MutableList<Component>) {
        val skyblockId = SkyblockItemEntryDefinition.getSkyblockId(stack) ?: return
        val candidateIds = priceLookupIds(skyblockId, stack)
        val price = candidateIds.firstNotNullOfOrNull(SkyblockPriceManager::getBazaarPrice)
        if (price != null && (!price.instantBuyPrice.isNaN() || !price.instantSellPrice.isNaN())) {
            lines.add(Component.empty())
            lines.add(heading("Bazaar"))
            if (!price.instantBuyPrice.isNaN()) lines.add(priceLine("Buy", price.instantBuyPrice))
            if (!price.instantSellPrice.isNaN()) lines.add(priceLine("Sell", price.instantSellPrice))
        }
        candidateIds.firstNotNullOfOrNull(SkyblockPriceManager::getAuctionLowestBin)?.let { lowestBin ->
            lines.add(heading("Auction House"))
            lines.add(priceLine("Lowest BIN", lowestBin))
        }
    }

    private fun heading(text: String): Component =
        Component.literal(text).withStyle { it.withColor(ChatFormatting.GOLD).withBold(true) }

    private fun priceLine(label: String, price: Double): Component =
        Component.literal("  $label: ${RecipeFormatting.coins(price)} coins").withStyle(ChatFormatting.GRAY)

    fun priceLookupIds(skyblockId: String, stack: ItemStack): List<String> {
        val alias = if (skyblockId.startsWith("ATTRIBUTE_SHARD_")) shardBazaarAlias(stack) else enchantedBookBazaarAlias(skyblockId, stack)
        return listOfNotNull(skyblockId, alias)
    }

    private fun enchantedBookBazaarAlias(skyblockId: String, stack: ItemStack): String? {
        if (stack.item !== Items.ENCHANTED_BOOK) return null
        val semicolon = skyblockId.indexOf(';')
        if (semicolon <= 0 || semicolon == skyblockId.lastIndex) return null
        val enchantName = skyblockId.substring(0, semicolon)
        val level = skyblockId.substring(semicolon + 1)
        return "ENCHANTMENT_${enchantName}_$level"
    }

    private fun shardBazaarAlias(stack: ItemStack): String? {
        val name = stack.hoverName.string.trim()
        if (!name.endsWith(" Shard")) return null
        val mobName = name.removeSuffix(" Shard").trim()
        if (mobName.isEmpty()) return null
        return "SHARD_" + mobName.uppercase().replace(' ', '_')
    }
}
