package SkyblockItems.Planning

import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.components.Button
import net.minecraft.client.gui.screens.Screen

class ItemSelectionScreen(parent: Screen) : PlanningScreen("Add to shopping list", parent) {
    private var search = ""
    private var catalog: PlanningCatalog.Snapshot? = null
    private var resultCount = 0
    private val resultButtons = mutableListOf<Button>()

    override fun init() {
        catalog = PlanningCatalog.current()
        field(0, 38, panelWidth, "Search item name or ID", search) { value ->
            search = value
            page = 0
            updateResults()
        }
        updateResults()
    }

    private fun updateResults() {
        resultButtons.forEach(::removeWidget)
        resultButtons.clear()
        val query = search.trim().lowercase()
        val items = catalog?.items.orEmpty().filter { query in it.searchText }
        resultCount = items.size
        pageEntries(items).forEachIndexed { index, item ->
            resultButtons += button(0, 76 + index * 24, panelWidth, item.name) {
                minecraft.gui.setScreen(ItemPlanScreen(item.id, this))
            }
        }
        resultButtons += pageButtons(resultCount, refresh = ::updateResults)
    }

    override fun tick() {
        super.tick()
        val latest = PlanningCatalog.current()
        if (catalog !== latest) {
            catalog = latest
            updateResults()
        }
    }

    override fun extractRenderState(graphics: GuiGraphicsExtractor, mouseX: Int, mouseY: Int, partialTick: Float) {
        super.extractRenderState(graphics, mouseX, mouseY, partialTick)
        text(graphics, if (catalog == null) "Loading repository data..." else "$resultCount items - page ${page + 1}", 0, 64, 0xFFAAAAAA.toInt())
    }
}

class UpgradeCategoryScreen : PlanningScreen("Upgrade planner") {
    override fun init() {
        button(0, 48, panelWidth, "Mining gear") { minecraft.gui.setScreen(MiningLoadoutScreen(this)) }
        button(0, 76, panelWidth, "Shopping list") { minecraft.gui.setScreen(ShoppingListScreen(this)) }
        button(panelWidth - 80, height - 28, 80, "Back") { onClose() }
    }
}
