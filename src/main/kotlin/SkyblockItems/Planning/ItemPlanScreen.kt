package SkyblockItems.Planning

import java.math.BigDecimal
import kotlin.math.ceil
import kotlin.math.floor
import SkyblockItems.Rei.RecipeFormatting
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.components.Button
import net.minecraft.client.gui.screens.Screen

class ItemPlanScreen(
    private val itemId: String,
    parent: Screen,
    amount: Double = 1.0,
    private val replace: Boolean = false,
    private val apply: (Map<String, Double>) -> Boolean = ShoppingList::add
) : PlanningScreen(if (replace) "Choose acquisition" else "Plan item", parent) {
    private var quantity = BigDecimal.valueOf(amount).stripTrailingZeros().toPlainString()
    private var route = 0
    private var catalog: PlanningCatalog.Snapshot? = null
    private var addButton: Button? = null
    private var added = false
    private val options get() = catalog?.recipes?.get(itemId).orEmpty()
    private val recipe get() = options.getOrNull(route - 1)

    private fun amount(): Double? {
        val coins = itemId == "SKYBLOCK_COIN"
        val limit = if (coins) 9_000_000_000_000_000.0 else 1_000_000_000.0
        return quantity.toDoubleOrNull()?.takeIf { it > 0 && it <= limit && (coins || it == floor(it)) }
    }

    private fun materials(): Map<String, Double> {
        val count = amount() ?: return emptyMap()
        return recipe?.forQuantity(count) ?: mapOf(itemId to count)
    }

    override fun init() {
        catalog = PlanningCatalog.current()
        route = route.coerceIn(0, options.size)
        field(0, 58, minOf(100, panelWidth / 3), "Quantity", quantity) { value ->
            quantity = value
            added = false
            status = ""
            addButton?.active = amount() != null
        }
        val routeLabel = recipe?.let { "${it.kind} recipe $route/${options.size}" } ?: "Buy item"
        button(108, 58, panelWidth - 108, routeLabel) {
            route = (route + 1) % (options.size + 1)
            page = 0
            added = false
            rebuildWidgets()
        }
        addButton = button(panelWidth - 178, height - 28, 94, if (replace) "Apply" else "Add to list", ::applyMaterials)
            .apply { active = amount() != null && !added }
        pageButtons(materials().size)
    }

    private fun applyMaterials() {
        val materials = materials()
        if (materials.isEmpty()) return
        when {
            !apply(materials) -> status = "Shopping list quantity is too large."
            replace -> onClose()
            else -> {
                added = true
                addButton?.active = false
                status = "Added"
            }
        }
    }

    override fun tick() {
        super.tick()
        if (catalog !== PlanningCatalog.current()) rebuildWidgets()
    }

    override fun extractRenderState(graphics: GuiGraphicsExtractor, mouseX: Int, mouseY: Int, partialTick: Float) {
        super.extractRenderState(graphics, mouseX, mouseY, partialTick)
        text(graphics, catalog?.name(itemId) ?: itemId, 0, 38)
        text(graphics, acquisitionDetails(), 0, 88, 0xFFAAAAAA.toInt())
        val entries = materials()
        renderMaterials(graphics, entries)
        totals(graphics, entries)
    }

    private fun acquisitionDetails(): String {
        val count = amount() ?: return "Enter a positive quantity up to 1,000,000,000."
        val recipe = recipe ?: return "Add the selected item directly."
        val batches = ceil(count / recipe.outputCount)
        return "${batches.toLong()} batches produce ${RecipeFormatting.coins(batches * recipe.outputCount)} items"
    }
}
