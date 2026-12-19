package SkyblockItems.Rei

import me.shedaniel.math.Point
import me.shedaniel.math.Rectangle
import me.shedaniel.rei.api.client.gui.Renderer
import me.shedaniel.rei.api.client.gui.widgets.Widget
import me.shedaniel.rei.api.client.gui.widgets.Widgets
import me.shedaniel.rei.api.client.registry.display.DisplayCategory
import me.shedaniel.rei.api.common.category.CategoryIdentifier
import me.shedaniel.rei.api.common.entry.EntryStack
import me.shedaniel.rei.api.common.entry.type.VanillaEntryTypes
import SkyblockItems.SkyblockItems
import SkyblockItems.Navigation.NpcNavigation
import net.minecraft.ChatFormatting
import net.minecraft.client.Minecraft
import net.minecraft.network.chat.Component
import net.minecraft.network.chat.FormattedText
import net.minecraft.network.chat.Style
import net.minecraft.resources.Identifier
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items

class SkyblockNpcShopCategory : DisplayCategory<SkyblockNpcShopDisplay> {
    override fun getCategoryIdentifier(): CategoryIdentifier<out SkyblockNpcShopDisplay> = ID

    override fun getTitle(): Component = Component.literal("SkyBlock NPC Shops")

    override fun getIcon(): Renderer = EntryStack.of(VanillaEntryTypes.ITEM, ItemStack(Items.EMERALD))

    override fun getDisplayWidth(display: SkyblockNpcShopDisplay): Int = 190

    override fun getDisplayHeight(): Int = 146

    override fun setupDisplay(display: SkyblockNpcShopDisplay, bounds: Rectangle): MutableList<Widget> {
        val widgets = mutableListOf<Widget>(Widgets.createRecipeBase(bounds))
        val seller = display.seller
        val font = Minecraft.getInstance().font
        val name = Component.literal(seller?.name ?: "NPC Shop")
        widgets.addLabels(font.splitter.splitLines(name, bounds.width - 12, Style.EMPTY), bounds.centerX, bounds.y + 7)
        val portraitBounds = Rectangle(bounds.x + 8, bounds.y + 26, 64, 64)
        widgets.add(Widgets.wrapRenderer(portraitBounds, NpcSkinRenderer(seller, display.sellerIcon)))
        val location = listOfNotNull(seller?.island ?: "Location not listed", seller?.coordinates)
        val locationLines = location.flatMap { font.splitter.splitLines(it, 76, Style.EMPTY) }
        widgets.addLabels(locationLines, portraitBounds.centerX, bounds.y + 96)
        val canNavigate = NpcNavigation.canNavigate(seller)
        val navigate = Widgets.createButton(Rectangle(bounds.maxX - 100, bounds.y + 116, 88, 18), Component.literal("Navigate"))
            .enabled(canNavigate)
            .onClick { seller?.let(NpcNavigation::navigate) }
        navigate.tooltipLine(Component.literal(if (canNavigate) "Show a waypoint on ${seller?.island}." else "No fixed NPC coordinates verified on the wiki."))
        widgets.add(navigate)
        val inputs = display.inputEntries
        val rows = (inputs.size + 1) / 2
        val inputY = bounds.y + 63 - rows * 9
        inputs.forEachIndexed { index, input ->
            widgets.add(Widgets.createSlot(Point(bounds.x + 84 + index % 2 * 18, inputY + index / 2 * 18)).markInput().entries(input))
        }
        val tooltip = mutableListOf<Component>()
        if (display.coinCost > 0) {
            tooltip.add(Component.literal("Cost: " + RecipeFormatting.coins(display.coinCost) + " coins"))
        } else if (inputs.isEmpty()) {
            tooltip.add(Component.literal("No listed cost"))
        }
        tooltip.add(Component.literal("Sold by: " + (seller?.name ?: "NPC shop")).withStyle(ChatFormatting.GRAY))
        for (text in location) tooltip.add(Component.literal(text).withStyle(ChatFormatting.GRAY))
        val arrow = Widgets.createArrow(Point(bounds.x + 126, bounds.y + 55))
        widgets.add(Widgets.withTooltip(arrow, tooltip))
        display.outputEntries.firstOrNull()?.let {
            widgets.add(Widgets.createSlot(Point(bounds.maxX - 24, bounds.y + 55)).markOutput().entries(it))
        }
        return widgets
    }

    private fun MutableList<Widget>.addLabels(lines: List<FormattedText>, x: Int, y: Int) {
        lines.forEachIndexed { index, line ->
            add(Widgets.createLabel(Point(x, y + index * 10), Component.literal("")).message(line))
        }
    }

    companion object {
        val ID: CategoryIdentifier<SkyblockNpcShopDisplay> = CategoryIdentifier.of(Identifier.fromNamespaceAndPath(SkyblockItems.MOD_ID, "npc_shop"))
    }
}
