package SkyblockItems.Rei

import io.github.moulberry.repo.data.NEUMobDropRecipe
import java.util.Locale
import me.shedaniel.math.Point
import me.shedaniel.math.Rectangle
import me.shedaniel.rei.api.client.REIRuntime
import me.shedaniel.rei.api.client.gui.Renderer
import me.shedaniel.rei.api.client.gui.compat.GuiGraphics
import me.shedaniel.rei.api.client.gui.widgets.DelegateWidget
import me.shedaniel.rei.api.client.gui.widgets.Slot
import me.shedaniel.rei.api.client.gui.widgets.Widget
import me.shedaniel.rei.api.client.gui.widgets.Widgets
import me.shedaniel.rei.api.client.registry.display.DisplayCategory
import me.shedaniel.rei.api.common.category.CategoryIdentifier
import me.shedaniel.rei.api.common.entry.EntryIngredient
import me.shedaniel.rei.api.common.entry.EntryStack
import me.shedaniel.rei.api.common.entry.type.VanillaEntryTypes
import me.shedaniel.rei.impl.client.gui.widget.ScrollableViewWidget
import SkyblockItems.SkyblockItems
import SkyblockItems.Repo.DungeonRewards
import net.minecraft.ChatFormatting
import net.minecraft.client.Minecraft
import net.minecraft.network.chat.Component
import net.minecraft.resources.Identifier
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items

class SkyblockMobDropCategory : DisplayCategory<SkyblockMobDropDisplay> {
    override fun getCategoryIdentifier(): CategoryIdentifier<SkyblockMobDropDisplay> = ID

    override fun getTitle(): Component = Component.literal("SkyBlock Mob Drops")

    override fun getIcon(): Renderer = mobIcon()

    override fun getDisplayWidth(display: SkyblockMobDropDisplay): Int =
        if (DungeonRewards.floor(display.recipe) != null) 163
        else maxOf(90, 55 + display.drops.size.coerceIn(1, 6) * 18)

    override fun getDisplayHeight(): Int = 220

    override fun getMaximumDisplaysPerPage(): Int = 1

    override fun setupDisplay(display: SkyblockMobDropDisplay, bounds: Rectangle): MutableList<Widget> {
        val floor = DungeonRewards.floor(display.recipe)
        if (floor != null) return setupDungeonDisplay(display, bounds, floor)

        val card = Rectangle(bounds.x, bounds.y, bounds.width, 90)
        val widgets = mutableListOf<Widget>()
        widgets.addCardHeader(card, display.recipe, mobTitle(display.recipe))
        var x = card.x + 28
        var y = card.y + 22
        for (drop in display.drops) {
            widgets.add(dropSlot(drop, x, y))
            x += 18
            if (x > card.maxX - 20) {
                x = card.x + 28
                y += 18
            }
        }
        return widgets
    }

    private fun setupDungeonDisplay(
        display: SkyblockMobDropDisplay,
        bounds: Rectangle,
        floor: DungeonRewards.Floor,
    ): MutableList<Widget> {
        val mode = if (floor.master) "Master" else "Normal"
        val heading = Component.literal("Floor ${floor.number} - $mode").withStyle(ChatFormatting.DARK_GRAY)
        val widgets = mutableListOf<Widget>(Widgets.createLabel(Point(bounds.x + 4, bounds.y + 2), heading).leftAligned())
        val columns = maxOf(1, (bounds.width - 36) / 18)
        val groups = (listOf("Obsidian Chest", "Bedrock Chest") + DungeonRewards.CHESTS + DungeonRewards.UNSPECIFIED_CHEST).distinct()
        var y = bounds.y + 14
        for (chest in groups) {
            val drops = display.drops.filter { DungeonRewards.chest(it.extra) == chest }
            if (drops.isEmpty()) continue

            val rows = (drops.size + columns - 1) / columns
            val height = maxOf(90, 30 + rows * 18)
            val card = Rectangle(bounds.x, y, bounds.width, height)
            val title = if (chest == DungeonRewards.UNSPECIFIED_CHEST) "Other Floor Drops" else chest
            widgets.addCardHeader(card, display.recipe, Component.literal(title).withStyle(ChatFormatting.RED))
            drops.forEachIndexed { index, drop ->
                widgets.add(dropSlot(drop, card.x + 28 + index % columns * 18, card.y + 22 + index / columns * 18))
            }
            y += height + 8
        }
        val contentHeight = y - bounds.y - 8
        if (contentHeight <= bounds.height) return widgets

        val content = Rectangle(bounds.x, bounds.y, bounds.width, contentHeight)
        val viewport = Rectangle(bounds.x - 2, bounds.y, bounds.width + 8, bounds.height)
        return mutableListOf(ScrollableViewWidget.create(viewport, Widgets.concatWithBounds(content, widgets), false))
    }

    private fun MutableList<Widget>.addCardHeader(card: Rectangle, recipe: NEUMobDropRecipe, title: Component) {
        add(Widgets.createRecipeBase(card))
        val icon = Widgets.createSlot(Point(card.x + 6, card.y + 6)).entries(EntryIngredient.of(mobIcon())).disableBackground()
        add(Widgets.withTooltip(icon, mobTooltip(recipe)))
        add(Widgets.createLabel(Point(card.x + 28, card.y + 8), title).leftAligned())
    }

    private fun dropSlot(drop: SkyblockMobDropDisplay.Drop, x: Int, y: Int): Widget {
        val slot = Widgets.createSlot(Point(x, y)).markOutput().entries(drop.entry)
        val chance = drop.chance ?: return slot
        val stack = drop.entry.firstOrNull()?.value as? ItemStack ?: ItemStack.EMPTY
        return DropChanceSlot(slot, stack, chance)
    }

    private class DropChanceSlot(slot: Slot, private val stack: ItemStack, private val chance: String) : DelegateWidget(slot) {
        override fun render(graphics: GuiGraphics, mouseX: Int, mouseY: Int, delta: Float) {
            super.render(graphics, mouseX, mouseY, delta)
            if (stack.isEmpty || chance.isEmpty()) return

            val font = Minecraft.getInstance().font
            val bounds = getBounds()
            val label = compactChanceLabel(chance)
            val width = font.width(label)
            if (width <= 0) return

            val scale = minOf(0.5f, bounds.width / width.toFloat())
            val text = Component.literal(label)
            if (!REIRuntime.getInstance().isDarkThemeEnabled) text.withStyle(ChatFormatting.BOLD)
            val pose = graphics.pose()
            pose.pushMatrix()
            pose.translate(bounds.x + bounds.width / 2f, (bounds.maxY - 1).toFloat())
            pose.scale(scale, scale)
            graphics.drawCenteredString(font, text, 0, -font.lineHeight, 0xFFFFFFFF.toInt())
            pose.popMatrix()
        }
    }

    companion object {
        val ID: CategoryIdentifier<SkyblockMobDropDisplay> = CategoryIdentifier.of(Identifier.fromNamespaceAndPath(SkyblockItems.MOD_ID, "mob_drop"))

        private fun mobIcon(): EntryStack<ItemStack> = EntryStack.of(VanillaEntryTypes.ITEM, ItemStack(Items.DIAMOND_SWORD))

        private fun compactChanceLabel(label: String): String {
            val percentText = label.substringBefore('%')
            if (!percentText.startsWith("0.00")) return label
            val percent = percentText.trim().toDoubleOrNull() ?: return label
            return if (percent <= 0) label else "1/${formatOdds(100.0 / percent)}"
        }

        private fun formatOdds(odds: Double): String {
            val units = listOf("", "k", "m", "b", "t")
            var unit = 0
            var value = odds
            while (value >= 1000 && unit < units.lastIndex) {
                value /= 1000.0
                unit++
            }
            val number = if (unit == 0 || value >= 10) Math.round(value).toString()
            else String.format(Locale.ROOT, "%.1f", value).removeSuffix(".0")
            return number + units[unit]
        }

        private fun mobTitle(recipe: NEUMobDropRecipe): Component =
            Component.literal(if (recipe.level > 0) "[Lv${recipe.level}] ${recipe.name}" else recipe.name)

        private fun mobTooltip(recipe: NEUMobDropRecipe): MutableList<Component> = mutableListOf(mobTitle(recipe)).apply {
            fun addAmount(label: String, amount: Number) {
                if (amount.toDouble() > 0) add(Component.literal("$label: ${RecipeFormatting.coins(amount)}"))
            }

            with(recipe) {
                addAmount("Coins", coins)
                addAmount("Combat XP", combatExperience)
                addAmount("Alchemy XP", alchemyExperience)
                addAmount("Farming XP", farmingExperience)
                addAmount("Taming XP", tamingExperience)
                addAmount("Foraging XP", foragingExperience)
                addAmount("Carpentry XP", carpentryExperience)
                addAmount("Fishing XP", fishingExperience)
                addAmount("Runecrafting XP", runecraftingExperience)
                addAmount("Mining XP", miningExperience)
                addAmount("Enchanting XP", enchantingExperience)
                addAmount("XP Orbs", experienceOrbs)
                extra?.forEach { add(Component.literal(it)) }
            }
        }
    }
}
