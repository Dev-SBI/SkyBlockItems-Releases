package SkyblockItems.Planning

import SkyblockItems.Repo.SkyblockItemResolver
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.components.AbstractWidget
import net.minecraft.client.gui.screens.Screen
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items

class PlannerItemPickerScreen(
    name: String,
    parent: Screen,
    private val data: PlanningCatalog.Snapshot,
    private val choices: List<MiningItemPlan.Choice>,
    private val choose: (MiningItemPlan.Choice) -> Unit
) : PlanningScreen(name, parent) {
    override val panelColor = 0xFF1C2028.toInt()
    private var search = ""
    private var resultCount = 0
    private val cells = mutableListOf<AbstractWidget>()
    private val columns get() = maxOf(1, panelWidth / 28)
    private val gridSize get() = columns * maxOf(1, (height - 118) / 28)

    override fun init() {
        field(0, 38, panelWidth, "Search items", search) {
            search = it
            page = 0
            updateResults()
        }
        updateResults()
    }

    private fun updateResults() {
        cells.forEach(::removeWidget)
        cells.clear()
        val query = search.trim().lowercase()
        val results = choices.filter { query in "${it.label} ${it.value}".lowercase() }
        resultCount = results.size
        pageEntries(results, gridSize).forEachIndexed { index, choice ->
            val button = PlannerSlotButton(left + (index % columns) * 28, 78 + (index / columns) * 28, icon(choice), choice.label, click = {
                choose(choice)
                onClose()
            })
            cells += addRenderableWidget(button)
        }
        cells += pageButtons(resultCount, gridSize, ::updateResults)
    }

    private fun icon(choice: MiningItemPlan.Choice): ItemStack = when {
        choice.iconId != null -> SkyblockItemResolver.resolveItemStack(data.repository.items.getItemBySkyblockId(choice.iconId), choice.iconId)
        choice.value.isEmpty() || choice.value == "none" || choice.value == "locked" -> ItemStack(Items.BARRIER)
        else -> ItemStack(Items.PAPER)
    }

    override fun extractRenderState(graphics: GuiGraphicsExtractor, mouseX: Int, mouseY: Int, partialTick: Float) {
        super.extractRenderState(graphics, mouseX, mouseY, partialTick)
        text(graphics, "$resultCount choices - page ${page + 1}", 0, 64)
    }
}
