package SkyblockItems.Rei

import me.shedaniel.math.Point
import me.shedaniel.math.Rectangle
import me.shedaniel.rei.api.client.gui.Renderer
import me.shedaniel.rei.api.client.gui.widgets.Widget
import me.shedaniel.rei.api.client.gui.widgets.Widgets
import me.shedaniel.rei.api.client.registry.display.DisplayCategory
import me.shedaniel.rei.api.common.category.CategoryIdentifier
import me.shedaniel.rei.api.common.util.EntryStacks
import SkyblockItems.SkyblockItems
import SkyblockItems.Repo.SkyblockWikiManager
import net.minecraft.client.gui.components.Button
import net.minecraft.client.gui.layouts.LinearLayout
import net.minecraft.network.chat.Component
import net.minecraft.resources.Identifier
import net.minecraft.util.Util
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items

class SkyblockInfoCategory : DisplayCategory<SkyblockInfoDisplay> {
    override fun getCategoryIdentifier(): CategoryIdentifier<SkyblockInfoDisplay> = ID

    override fun getTitle(): Component = Component.literal("SkyBlock Info")

    override fun getIcon(): Renderer = ICON

    override fun getDisplayHeight(): Int = REI_SLOT_HEIGHT + 2 * OFFSET + Button.DEFAULT_HEIGHT

    override fun getDisplayWidth(display: SkyblockInfoDisplay): Int = 170

    override fun setupDisplay(display: SkyblockInfoDisplay, bounds: Rectangle): MutableList<Widget> {
        val entry = display.inputEntries.first().first()
        val widgets = mutableListOf<Widget>(
            Widgets.createRecipeBase(bounds),
            Widgets.createSlot(Point(bounds.centerX - 8, bounds.y + 1 + OFFSET / 2)).entry(entry),
        )
        val id = SkyblockItemEntryDefinition.getSkyblockId(entry) ?: return widgets
        val wikiUrl = SkyblockWikiManager.getWikiUrl(id) ?: return widgets
        LinearLayout.vertical().apply {
            setPosition(bounds.x + OFFSET, bounds.y + OFFSET + REI_SLOT_HEIGHT)
            addChild(Button.builder(Component.literal("Open Wiki")) { Util.getPlatform().openUri(wikiUrl) }.build())
            visitWidgets { widgets.add(Widgets.wrapVanillaWidget(it)) }
            arrangeElements()
        }
        return widgets
    }

    companion object {
        private const val OFFSET = 10
        private const val REI_SLOT_HEIGHT = 18
        private val ICON = EntryStacks.of(ItemStack(Items.KNOWLEDGE_BOOK))

        val ID: CategoryIdentifier<SkyblockInfoDisplay> = CategoryIdentifier.of(Identifier.fromNamespaceAndPath(SkyblockItems.MOD_ID, "skyblock_info"))
    }
}
