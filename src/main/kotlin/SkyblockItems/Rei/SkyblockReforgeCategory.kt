package SkyblockItems.Rei

import me.shedaniel.math.Point
import me.shedaniel.math.Rectangle
import me.shedaniel.rei.api.client.gui.Renderer
import me.shedaniel.rei.api.client.gui.widgets.Widget
import me.shedaniel.rei.api.client.gui.widgets.Widgets
import me.shedaniel.rei.api.client.registry.display.DisplayCategory
import me.shedaniel.rei.api.common.category.CategoryIdentifier
import me.shedaniel.rei.api.common.entry.EntryIngredient
import me.shedaniel.rei.api.common.entry.EntryStack
import me.shedaniel.rei.api.common.entry.type.VanillaEntryTypes
import SkyblockItems.SkyblockItems
import SkyblockItems.Repo.Reforge.ReforgeData
import net.minecraft.network.chat.Component
import net.minecraft.resources.Identifier
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items

class SkyblockReforgeCategory : DisplayCategory<SkyblockReforgeDisplay> {
    override fun getCategoryIdentifier(): CategoryIdentifier<out SkyblockReforgeDisplay> = ID

    override fun getTitle(): Component = Component.literal("SkyBlock Blacksmith Reforges")

    override fun getIcon(): Renderer = EntryStack.of(VanillaEntryTypes.ITEM, ItemStack(Items.ANVIL))

    override fun getDisplayWidth(display: SkyblockReforgeDisplay): Int = 190

    override fun getDisplayHeight(): Int = 20 + ReforgeStatFormatting.RARITY_ORDER.size * 11

    override fun setupDisplay(display: SkyblockReforgeDisplay, bounds: Rectangle): MutableList<Widget> {
        val widgets = mutableListOf<Widget>(Widgets.createRecipeBase(bounds))
        val reforge = display.reforge
        val left = bounds.x + 10
        val top = bounds.y + 8
        widgets.add(Widgets.createSlot(Point(left, top)).entries(EntryIngredient.of(EntryStack.of(VanillaEntryTypes.ITEM, ItemStack(Items.ANVIL)))))
        widgets.add(Widgets.createLabel(Point(left + 20, top + 2), Component.literal(reforge.reforgeName)).leftAligned())
        val subtitle = "Free reforge, available at the Blacksmith"
        val subtitleLabel = Widgets.createLabel(Point(left + 20, top + 12), Component.literal(subtitle).withStyle { it.withItalic(true) }).leftAligned()
        widgets.add(Widgets.withTooltip(subtitleLabel, Component.literal(subtitle)))
        val rowsTop = top + 26
        val highlightRarities = display.highlightRarities
        if (highlightRarities.isNotEmpty()) {
            highlightRarities.forEachIndexed { index, rarity ->
                val y = rowsTop + index * 23
                val heading = Component.literal(rarity).withStyle { it.withBold(true) }
                val stats = Component.literal(ReforgeStatFormatting.statsLine(reforge, rarity))
                widgets.add(Widgets.createLabel(Point(left, y), heading).leftAligned())
                widgets.add(Widgets.createLabel(Point(left + 8, y + 10), stats).leftAligned())
            }
        } else {
            val rarities = ReforgeStatFormatting.orderedRarities(reforge).ifEmpty { listOf(ReforgeData.RARITY_ANY) }
            rarities.forEachIndexed { index, rarity ->
                val stats = Component.literal(ReforgeStatFormatting.labelledLine(reforge, rarity))
                widgets.add(Widgets.createLabel(Point(left, rowsTop + index * 11), stats).leftAligned())
            }
        }
        return widgets
    }

    companion object {
        val ID: CategoryIdentifier<SkyblockReforgeDisplay> = CategoryIdentifier.of(Identifier.fromNamespaceAndPath(SkyblockItems.MOD_ID, "reforge"))
    }
}
