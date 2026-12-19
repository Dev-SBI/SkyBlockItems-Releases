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
import net.minecraft.network.chat.Component
import net.minecraft.resources.Identifier
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items

class SkyblockPetUpgradeCategory : DisplayCategory<SkyblockPetUpgradeDisplay> {
    override fun getCategoryIdentifier(): CategoryIdentifier<out SkyblockPetUpgradeDisplay> = ID

    override fun getTitle(): Component = Component.literal("SkyBlock Pet Upgrades (Kat)")

    override fun getIcon(): Renderer = EntryStack.of(VanillaEntryTypes.ITEM, ItemStack(Items.CAT_SPAWN_EGG))

    override fun getDisplayWidth(display: SkyblockPetUpgradeDisplay): Int = 150

    override fun getDisplayHeight(): Int = 60

    override fun setupDisplay(display: SkyblockPetUpgradeDisplay, bounds: Rectangle): MutableList<Widget> {
        val widgets = mutableListOf<Widget>(Widgets.createRecipeBase(bounds))
        val inputs = display.inputEntries
        val outputs = display.outputEntries
        val left = bounds.x + 6
        val top = bounds.y + 6
        inputs.firstOrNull()?.let { widgets.add(Widgets.createSlot(Point(left, top)).markInput().entries(it)) }
        val recipe = display.recipe
        val tooltip = listOf<Component>(
            Component.literal("Kat upgrade time: " + RecipeFormatting.duration(recipe.seconds)),
            Component.literal("Cost: " + RecipeFormatting.coins(recipe.coins) + " coins"),
        )
        widgets.add(Widgets.withTooltip(Widgets.createArrow(Point(bounds.x + 60, top)), tooltip))
        outputs.firstOrNull()?.let { widgets.add(Widgets.createSlot(Point(bounds.x + 90, top)).markOutput().entries(it)) }
        for (i in 1 until inputs.size) {
            widgets.add(Widgets.createSlot(Point(left + (i - 1) * 18, top + 20)).markInput().entries(inputs[i]))
        }
        return widgets
    }

    companion object {
        val ID: CategoryIdentifier<SkyblockPetUpgradeDisplay> = CategoryIdentifier.of(Identifier.fromNamespaceAndPath(SkyblockItems.MOD_ID, "pet_upgrade"))
    }
}
