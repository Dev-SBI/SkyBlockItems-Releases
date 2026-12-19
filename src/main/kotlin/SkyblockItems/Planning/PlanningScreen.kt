package SkyblockItems.Planning

import SkyblockItems.Rei.RecipeCostTooltip
import SkyblockItems.Rei.RecipeFormatting
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.components.Button
import net.minecraft.client.gui.components.EditBox
import net.minecraft.client.gui.screens.Screen
import net.minecraft.network.chat.Component

abstract class PlanningScreen(name: String, private val parent: Screen? = null) : Screen(Component.literal(name)) {
    protected open val panelColor: Int = 0xEE181C24.toInt()
    protected val panelWidth get() = minOf(560, width - 16)
    protected val left get() = (width - panelWidth) / 2
    protected var page = 0
    private val rowCount get() = maxOf(1, (height - 174) / 24)
    private var priceMaterials = emptyMap<String, Double>()
    private var prices = emptyList<Component>()
    private var priceTicks = 0
    protected var status = ""

    protected fun button(x: Int, y: Int, w: Int, label: String, action: () -> Unit): Button =
        addRenderableWidget(Button.builder(Component.literal(label)) { action() }.bounds(left + x, y, w, 20).build())

    protected fun field(
        x: Int,
        y: Int,
        w: Int,
        label: String,
        value: String,
        maxLength: Int = 64,
        hint: String = label,
        action: (String) -> Unit
    ) {
        val box = EditBox(font, left + x, y, w, 20, Component.literal(label))
        box.setMaxLength(maxLength)
        box.value = value
        box.setHint(Component.literal(hint))
        box.setResponder(action)
        addRenderableWidget(box)
    }

    protected fun <T> pageEntries(entries: Collection<T>, pageSize: Int = rowCount): List<T> {
        page = page.coerceIn(0, lastPage(entries.size, pageSize))
        return entries.drop(page * pageSize).take(pageSize)
    }

    protected fun pageButtons(count: Int, pageSize: Int = rowCount, refresh: () -> Unit = ::rebuildWidgets): List<Button> {
        val last = lastPage(count, pageSize)
        page = page.coerceIn(0, last)
        val y = height - 28
        return listOf(
            button(0, y, 48, "<") {
                page--
                refresh()
            }.apply { active = page > 0 },
            button(52, y, 48, ">") {
                page++
                refresh()
            }.apply { active = page < last },
            button(panelWidth - 80, y, 80, "Back") { onClose() }
        )
    }

    private fun lastPage(count: Int, pageSize: Int) = (count - 1).coerceAtLeast(0) / pageSize

    protected fun text(graphics: GuiGraphicsExtractor, value: String, x: Int, y: Int, color: Int = -1) {
        graphics.text(font, font.plainSubstrByWidth(value, panelWidth - x), left + x, y, color, false)
    }

    protected fun totals(graphics: GuiGraphicsExtractor, materials: Map<String, Double>) {
        if (priceMaterials != materials || priceTicks <= 0) {
            priceMaterials = materials.toMap()
            val costs = materials.map { (id, count) -> RecipeCostTooltip.Cost(listOf(id), count) }
            prices = RecipeCostTooltip.lines("", costs).drop(1)
            priceTicks = 20
        }
        prices.forEachIndexed { index, line -> text(graphics, line.string, 0, height - 58 + index * 12, 0xFF55FFFF.toInt()) }
    }

    protected fun materialLabel(catalog: PlanningCatalog.Snapshot?, id: String, amount: Double) =
        "${RecipeFormatting.coins(amount)} x ${catalog?.name(id) ?: id}"

    protected fun renderMaterials(graphics: GuiGraphicsExtractor, entries: Map<String, Double>) {
        val catalog = PlanningCatalog.current()
        entries.entries.drop(page * rowCount).take(rowCount).forEachIndexed { index, (id, amount) ->
            text(graphics, materialLabel(catalog, id, amount), 0, 112 + index * 24)
        }
    }

    override fun tick() {
        super.tick()
        priceTicks--
    }

    override fun extractRenderState(graphics: GuiGraphicsExtractor, mouseX: Int, mouseY: Int, partialTick: Float) {
        graphics.fill(left - 6, 8, left + panelWidth + 6, height - 8, panelColor)
        graphics.text(font, title, (width - font.width(title)) / 2, 16, -1, false)
        super.extractRenderState(graphics, mouseX, mouseY, partialTick)
        if (status.isNotEmpty()) text(graphics, status, 0, height - 72)
    }

    override fun isPauseScreen() = false

    override fun onClose() {
        minecraft.gui.setScreen(parent)
    }
}
