package SkyblockItems.Planning

import SkyblockItems.Repo.SkyblockItemRealNbt
import SkyblockItems.Repo.SkyblockItemResolver
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.screens.Screen
import net.minecraft.world.item.ItemStack

class MiningLoadoutScreen(parent: Screen? = null) : PlanningScreen("Mining upgrade planner", parent) {
    override val panelColor = 0xFF1C2028.toInt()
    private val sections = MiningGearSlot.entries.groupBy { it.section }
    private val plans = linkedMapOf<MiningGearSlot, MiningItemPlan>()
    private val owned = mutableMapOf<MiningGearSlot, ItemStack>()
    private val labels = mutableListOf<Pair<String, Int>>()
    private var catalog: PlanningCatalog.Snapshot? = null
    private var imported = false
    private var editingCurrent = false
    private var scroll = 0
    private var contentHeight = 0
    private val top = 78
    private val bottom get() = height - 82
    private val maxScroll get() = maxOf(0, contentHeight - (bottom - top))
    private val columns get() = maxOf(1, (panelWidth - 34) / 24)

    override fun init() {
        refreshCatalog()
        val data = catalog
        if (!imported && data != null) {
            imported = true
            importWorn(data)
        }

        button(0, 38, 64, "Clear") {
            plans.clear()
            scroll = 0
            rebuildWidgets()
        }
        button(68, 38, 108, if (editingCurrent) "Edit: current" else "Edit: target") {
            editingCurrent = !editingCurrent
            rebuildWidgets()
        }
        button(panelWidth - 120, 38, 120, "Read /stats", ::readStats).active = data != null && minecraft.player != null
        layoutGear(data)
        button(0, height - 28, 48, "Up") { scrollBy(-28) }.active = scroll > 0
        button(52, height - 28, 48, "Down") { scrollBy(28) }.active = scroll < maxScroll
        val total = materials()
        button(panelWidth - 182, height - 28, 98, "Materials") {
            minecraft.gui.setScreen(MaterialReviewScreen(total, this))
        }.active = total.isNotEmpty()
        button(panelWidth - 80, height - 28, 80, "Back") { onClose() }
    }

    private fun refreshCatalog() {
        val latest = PlanningCatalog.current() ?: return
        if (catalog === latest) return
        if (catalog != null) {
            for (entry in plans.entries) {
                val (slot, plan) = entry
                entry.setValue(MiningItemPlan(plan.itemId, latest, ownedStack(slot, plan.itemId)))
            }
            status = "Repository updated; review targets."
        }
        catalog = latest
    }

    private fun importWorn(data: PlanningCatalog.Snapshot) {
        val player = minecraft.player ?: return
        for ((slot, stack) in PlannerGearImport.snapshot(minecraft)) {
            if (slot.equipmentSlot != null) continue
            val id = SkyblockItemRealNbt.getId(stack) ?: continue
            addOwned(slot, id, stack, data)
        }
        for (slot in MiningGearSlot.entries) {
            val equipmentSlot = slot.equipmentSlot ?: continue
            val stack = player.getItemBySlot(equipmentSlot)
            val id = SkyblockItemRealNbt.getId(stack) ?: continue
            if (id in data.miningItems && data.item(id)?.category in slot.categories) addOwned(slot, id, stack, data)
        }
    }

    private fun readStats() {
        PlannerGearImport.begin(minecraft) { gear ->
            val data = PlanningCatalog.current() ?: catalog ?: return@begin
            for (slot in MiningGearSlot.entries) {
                if (slot == MiningGearSlot.TOOL) continue
                plans.remove(slot)
                owned.remove(slot)
                val stack = gear[slot] ?: continue
                val id = SkyblockItemRealNbt.getId(stack) ?: continue
                addOwned(slot, id, stack, data)
            }
            status = "Imported current armor and equipment."
            minecraft.gui.setScreen(this)
        }
    }

    private fun addOwned(slot: MiningGearSlot, id: String, stack: ItemStack, data: PlanningCatalog.Snapshot) {
        owned[slot] = stack.copy()
        plans[slot] = MiningItemPlan(id, data, stack)
    }

    private fun ownedStack(slot: MiningGearSlot, id: String) = owned[slot]?.takeIf { SkyblockItemRealNbt.getId(it) == id }

    private fun slotHeight(slot: MiningGearSlot): Int {
        val options = plans[slot]?.options?.size ?: 0
        return maxOf(1, (options + columns - 1) / columns) * 24 + 4
    }

    private fun layoutGear(data: PlanningCatalog.Snapshot?) {
        contentHeight = sections.size * 18 + MiningGearSlot.entries.sumOf(::slotHeight)
        scroll = scroll.coerceIn(0, maxScroll)
        labels.clear()
        var y = top - scroll
        for ((section, slots) in sections) {
            if (visible(y, 14)) labels += section to y
            y += 18
            for (slot in slots) {
                val plan = plans[slot]
                if (visible(y, 22)) addGearButton(slot, plan, data, y)
                plan?.options?.forEachIndexed { index, option ->
                    val optionY = y + (index / columns) * 24
                    if (visible(optionY, 22)) addOptionButton(plan.data, option, left + 34 + (index % columns) * 24, optionY)
                }
                y += slotHeight(slot)
            }
        }
    }

    private fun visible(y: Int, size: Int) = y >= top && y + size <= bottom

    private fun addGearButton(slot: MiningGearSlot, plan: MiningItemPlan?, data: PlanningCatalog.Snapshot?, y: Int) {
        val description = buildString {
            append("${slot.label}: ${plan?.name ?: "Choose item"}")
            if (plan != null) {
                append('\n')
                append(if (plan.includeBase) "Base item included" else "Already owned")
                append("\nShift-click to toggle base item cost.")
            }
        }
        val widget = PlannerSlotButton(left, y, plan?.stack ?: ItemStack.EMPTY, description, plan?.includeBase == true,
            click = { data?.let { selectGear(slot, it) } },
            shiftClick = {
                if (plan != null) {
                    plan.includeBase = !plan.includeBase
                    rebuildWidgets()
                }
            })
        addRenderableWidget(widget).active = data != null
    }

    private fun addOptionButton(data: PlanningCatalog.Snapshot, option: MiningItemPlan.Option, x: Int, y: Int) {
        val current = option.choices[option.current]
        val target = option.choices[option.target]
        val selected = if (editingCurrent) current else target
        val icon = selected.iconId?.let { SkyblockItemResolver.resolveItemStack(data.repository.items.getItemBySkyblockId(it), it) }
            ?: ItemStack.EMPTY
        val description = "${option.label}\nCurrent: ${current.label}\nTarget: ${target.label}" +
            if (option.label == "Reforge") "\nStone reforge fees use target rarity." else ""
        addRenderableWidget(PlannerSlotButton(x, y, icon, description, option.current != option.target, click = {
            val title = option.label + if (editingCurrent) " - current" else " - target"
            val choices = if (editingCurrent) option.choices else option.targets()
            minecraft.gui.setScreen(PlannerItemPickerScreen(title, this, data, choices) { choice ->
                val index = option.choices.indexOf(choice)
                if (editingCurrent) option.updateCurrent(index) else option.target = index
            })
        }))
    }

    private fun selectGear(slot: MiningGearSlot, data: PlanningCatalog.Snapshot) {
        val choices = listOf(MiningItemPlan.Choice("", "Clear ${slot.label}")) +
            data.items.filter { it.category in slot.categories }.map { MiningItemPlan.Choice(it.id, it.name, it.id) }
        minecraft.gui.setScreen(PlannerItemPickerScreen(slot.label, this, data, choices) { choice ->
            val id = choice.value
            when {
                id.isEmpty() -> plans.remove(slot)
                plans[slot]?.itemId != id -> plans[slot] = MiningItemPlan(id, data, ownedStack(slot, id))
            }
        })
    }

    private fun materials(): Map<String, Double> = buildMap {
        plans.values.forEach { addMaterials(it.materials()) }
    }

    private fun scrollBy(amount: Int) {
        scroll = (scroll + amount).coerceIn(0, maxScroll)
        rebuildWidgets()
    }

    override fun mouseScrolled(mouseX: Double, mouseY: Double, horizontalAmount: Double, verticalAmount: Double): Boolean {
        if (mouseY in top.toDouble()..bottom.toDouble() && verticalAmount != 0.0) {
            scrollBy(-(verticalAmount * 28).toInt())
            return true
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount)
    }

    override fun tick() {
        super.tick()
        val latest = PlanningCatalog.current()
        if (latest != null && latest !== catalog) rebuildWidgets()
    }

    override fun extractRenderState(graphics: GuiGraphicsExtractor, mouseX: Int, mouseY: Int, partialTick: Float) {
        super.extractRenderState(graphics, mouseX, mouseY, partialTick)
        text(graphics, if (catalog == null) "Loading items..." else "Choose gear or upgrades. Scroll for more.", 0, 64)
        for ((label, y) in labels) {
            text(graphics, label, 0, y)
            graphics.fill(left + font.width(label) + 6, y + 5, left + panelWidth, y + 6, 0xFF414B5B.toInt())
        }
        totals(graphics, materials())
    }
}
