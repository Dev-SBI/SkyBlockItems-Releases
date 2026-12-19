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
import SkyblockItems.Planning.PlanningCatalog
import SkyblockItems.Planning.ShoppingListButtons
import net.minecraft.network.chat.Component
import net.minecraft.resources.Identifier
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.block.Blocks
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

class SkyblockForgeCategory : DisplayCategory<SkyblockForgeDisplay> {
    override fun getCategoryIdentifier(): CategoryIdentifier<out SkyblockForgeDisplay> = ID

    override fun getTitle(): Component = Component.literal("SkyBlock Forge")

    override fun getIcon(): Renderer = EntryStack.of(VanillaEntryTypes.ITEM, ItemStack(Blocks.ANVIL.asItem()))

    override fun getDisplayWidth(display: SkyblockForgeDisplay): Int = 150

    override fun getDisplayHeight(): Int = 90

    override fun setupDisplay(display: SkyblockForgeDisplay, bounds: Rectangle): MutableList<Widget> {
        val widgets = mutableListOf<Widget>(Widgets.createRecipeBase(bounds))
        val centerX = bounds.x + 45
        val centerY = bounds.y + 45
        val inputs = display.inputEntries
        inputs.forEachIndexed { index, input ->
            val rad = Math.PI * 2 * index / inputs.size
            val x = (centerX + cos(rad) * 26).roundToInt() - 8
            val y = (centerY + sin(rad) * 26).roundToInt() - 8
            widgets.add(Widgets.createSlot(Point(x, y)).markInput().entries(input))
        }
        val recipe = display.recipe
        val tooltip = mutableListOf<Component>(Component.literal("Forge time: " + RecipeFormatting.duration(recipe.duration)))
        recipe.extraText?.takeUnless(String::isBlank)?.let { tooltip.add(Component.literal(it)) }
        widgets.add(Widgets.withTooltip(Widgets.createArrow(Point(bounds.x + 100, bounds.y + 37)), tooltip))
        val outputSlot = Widgets.createSlot(Point(bounds.x + 125, bounds.y + 37)).markOutput()
        display.outputEntries.firstOrNull()?.let { outputSlot.entries(it) }
        widgets.add(outputSlot)
        widgets.add(ShoppingListButtons.create(bounds) { PlanningCatalog.ingredients(recipe.inputs) })
        return widgets
    }

    companion object {
        val ID: CategoryIdentifier<SkyblockForgeDisplay> = CategoryIdentifier.of(Identifier.fromNamespaceAndPath(SkyblockItems.MOD_ID, "forge"))
    }
}
