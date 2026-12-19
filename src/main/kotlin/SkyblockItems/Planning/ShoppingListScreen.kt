package SkyblockItems.Planning

import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.components.Tooltip
import net.minecraft.client.gui.screens.Screen
import net.minecraft.network.chat.Component

class ShoppingListScreen(parent: Screen? = null) : PlanningScreen("Shopping list", parent) {
    private var revision = -1
    private var catalog: PlanningCatalog.Snapshot? = null
    private var entries = emptyMap<String, Double>()
    private var clearArmed = false

    override fun init() {
        entries = ShoppingList.snapshot()
        revision = ShoppingList.revision
        catalog = PlanningCatalog.current()
        val buttonWidth = (panelWidth - 8) / 3
        button(0, 38, buttonWidth, "Add item") {
            clearArmed = false
            minecraft.gui.setScreen(ItemSelectionScreen(this))
        }
        button(buttonWidth + 4, 38, buttonWidth, "Upgrades") {
            clearArmed = false
            minecraft.gui.setScreen(MiningLoadoutScreen(this))
        }
        button(2 * (buttonWidth + 4), 38, buttonWidth, if (clearArmed) "Confirm clear" else "Clear list") {
            if (clearArmed) ShoppingList.clear()
            clearArmed = !clearArmed
            rebuildWidgets()
        }.active = entries.isNotEmpty()

        pageEntries(entries.entries).forEachIndexed { index, (id, amount) ->
            val y = 76 + index * 24
            button(0, y, panelWidth - 60, materialLabel(catalog, id, amount)) {
                minecraft.gui.setScreen(ItemPlanScreen(id, this, amount, replace = true) { ShoppingList.replace(id, it) })
            }.setTooltip(Tooltip.create(Component.literal("Change quantity, or replace with crafting / forge materials.")))
            button(panelWidth - 56, y, 56, "Bought") {
                ShoppingList.remove(id)
                rebuildWidgets()
            }
        }
        pageButtons(entries.size)
    }

    override fun tick() {
        super.tick()
        val latest = PlanningCatalog.current()
        if (revision != ShoppingList.revision || catalog !== latest) rebuildWidgets()
    }

    override fun extractRenderState(graphics: GuiGraphicsExtractor, mouseX: Int, mouseY: Int, partialTick: Float) {
        super.extractRenderState(graphics, mouseX, mouseY, partialTick)
        text(graphics, if (entries.isEmpty()) "Your shopping list is empty." else "${entries.size} materials - click a row to edit", 0, 64, 0xFFAAAAAA.toInt())
        totals(graphics, entries)
    }
}

class MaterialReviewScreen(materials: Map<String, Double>, parent: Screen) : PlanningScreen("Upgrade materials", parent) {
    private val entries = materials.toMutableMap()
    private var added = false

    override fun init() {
        val catalog = PlanningCatalog.current()
        pageEntries(entries.entries).forEachIndexed { index, (id, amount) ->
            button(0, 76 + index * 24, panelWidth, materialLabel(catalog, id, amount)) {
                minecraft.gui.setScreen(ItemPlanScreen(id, this, amount, replace = true) { replacement ->
                    entries.remove(id)
                    entries.addMaterials(replacement)
                    added = false
                    true
                })
            }
        }
        button(panelWidth - 182, height - 28, 98, "Add to list") {
            if (!ShoppingList.add(entries)) {
                status = "Shopping list quantity is too large."
                return@button
            }
            added = true
            status = "Added"
            rebuildWidgets()
        }.active = entries.isNotEmpty() && !added
        pageButtons(entries.size)
    }

    override fun extractRenderState(graphics: GuiGraphicsExtractor, mouseX: Int, mouseY: Int, partialTick: Float) {
        super.extractRenderState(graphics, mouseX, mouseY, partialTick)
        text(graphics, "Click a material to choose buy, craft or forge.", 0, 46, 0xFFAAAAAA.toInt())
        totals(graphics, entries)
    }
}
