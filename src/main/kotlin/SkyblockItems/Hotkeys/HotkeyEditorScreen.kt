package SkyblockItems.Hotkeys

import SkyblockItems.Chat.Commands
import SkyblockItems.Planning.PlanningScreen
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.components.Tooltip
import net.minecraft.client.input.KeyEvent
import net.minecraft.client.input.MouseButtonEvent
import net.minecraft.network.chat.Component

internal class HotkeyEditorScreen : PlanningScreen("Hotkeys") {
    private var editingIndex: Int? = null
    private var draft = Hotkey(emptyList(), "")
    private var capturing = false
    private val entries get() = Hotkeys.entries

    override fun init() {
        val index = editingIndex
        if (index == null) {
            button(0, 32, 96, "Add hotkey") { edit(entries.size) }
            val rows = maxOf(1, (height - 88) / 24)
            pageEntries(entries.withIndex().toList(), rows).forEachIndexed { row, entry ->
                val label = "${entry.value.keyLabel()}   /${entry.value.command}"
                button(0, 56 + row * 24, panelWidth, font.plainSubstrByWidth(label, panelWidth - 10)) {
                    edit(entry.index)
                }.setTooltip(Tooltip.create(Component.literal(label)))
            }
            pageButtons(entries.size, rows)
            return
        }

        field(0, 42, panelWidth, "Server command", draft.command, Commands.ActionFieldLength, "/warp hub") {
            draft = draft.copy(command = it)
        }

        val stepWidth = (panelWidth - 4) / 2
        button(0, 84, stepWidth, "Add key") {
            capturing = true
            status = ""
        }
        button(stepWidth + 4, 84, stepWidth, "Undo key") {
            draft = draft.copy(keys = draft.keys.dropLast(1))
            capturing = false
            status = ""
            rebuildWidgets()
        }.active = draft.keys.isNotEmpty()

        val width = (panelWidth - 8) / 3
        button(0, height - 28, width, "Save") { save(index) }
        button(width + 4, height - 28, width, "Delete") {
            if (Hotkeys.save(entries.toMutableList().apply { removeAt(index) })) onClose()
            else status = "Could not save hotkeys."
        }.active = index < entries.size
        button(2 * (width + 4), height - 28, width, "Cancel", ::onClose)
    }

    override fun extractRenderState(graphics: GuiGraphicsExtractor, mouseX: Int, mouseY: Int, partialTick: Float) {
        super.extractRenderState(graphics, mouseX, mouseY, partialTick)
        if (editingIndex == null) return
        text(graphics, "Server command", 0, 30)
        val keys = draft.keyLabel()
        val label = when {
            capturing -> "Press a key with optional modifiers. Esc cancels."
            keys.isEmpty() -> "Add a key for each step of the combo."
            else -> keys
        }
        text(graphics, label, 0, 70)
    }

    override fun mouseClicked(event: MouseButtonEvent, doubleClick: Boolean): Boolean {
        capturing = false
        return super.mouseClicked(event, doubleClick)
    }

    fun capture(event: KeyEvent): Boolean {
        if (!capturing) return false
        if (!event.isEscape) {
            val step = HotkeyStep.fromEvent(event) ?: return true
            draft = draft.copy(keys = draft.keys + step)
        }
        capturing = false
        rebuildWidgets()
        return true
    }

    private fun edit(index: Int) {
        editingIndex = index
        draft = entries.getOrNull(index)?.let { it.copy(command = "/${it.command}") } ?: Hotkey(emptyList(), "")
        rebuildWidgets()
    }

    private fun save(index: Int) {
        val command = Commands.normalizeAction(draft.command)
        status = when {
            command == null -> "Enter a valid server command."
            draft.keys.isEmpty() -> "Add at least one key."
            entries.withIndex().any { (otherIndex, other) ->
                val sharedLength = minOf(other.keys.size, draft.keys.size)
                otherIndex != index && other.keys.take(sharedLength) == draft.keys.take(sharedLength)
            } -> "This combo overlaps an existing hotkey."
            else -> {
                val entry = draft.copy(command = command)
                val updated = entries.toMutableList().apply {
                    if (index == size) add(entry) else set(index, entry)
                }
                if (Hotkeys.save(updated)) {
                    onClose()
                    return
                }
                "Could not save hotkeys."
            }
        }
    }

    override fun onClose() {
        if (editingIndex == null) {
            super.onClose()
        } else {
            editingIndex = null
            capturing = false
            status = ""
            rebuildWidgets()
        }
    }
}
