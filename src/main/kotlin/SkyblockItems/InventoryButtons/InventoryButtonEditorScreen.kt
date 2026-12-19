package SkyblockItems.InventoryButtons

import kotlin.math.floor
import SkyblockItems.Chat.Commands
import SkyblockItems.Planning.PlanningScreen
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.components.Button
import net.minecraft.client.gui.navigation.ScreenRectangle
import net.minecraft.client.gui.screens.Screen
import net.minecraft.client.input.MouseButtonEvent
import net.minecraft.network.chat.Component
import org.lwjgl.glfw.GLFW

internal class InventoryButtonEditorScreen(private val Parent: Screen? = null) : Screen(Component.literal("Inventory buttons")) {
    private val ContainerSize = InventoryButtons.LastContainer
    private val Entries get() = InventoryButtons.Entries
    private lateinit var Container: ScreenRectangle
    private lateinit var Grid: InventoryButtonGrid
    private lateinit var Guides: List<ScreenRectangle>
    private lateinit var DisplayCells: List<InventoryButtonCell?>
    private var Drag: DragState? = null
    private var Status = ""

    private data class DragState(
        val Index: Int,
        val OffsetX: Int,
        val OffsetY: Int,
        var Cell: InventoryButtonCell,
        var Moved: Boolean = false
    )

    override fun init() {
        Drag = null
        Container = ScreenRectangle(
            (width - ContainerSize.width()) / 2,
            (height - ContainerSize.height()) / 2,
            ContainerSize.width(),
            ContainerSize.height()
        )
        Grid = InventoryButtonGrid(Container, ScreenRectangle(0, 0, width, height))
        Guides = Grid.Cells().map(Grid::Bounds).toList()
        DisplayCells = ResolveDisplayCells()
        addRenderableWidget(Button.builder(Component.literal("Done")) { onClose() }
            .bounds(width / 2 - 40, height / 2 + 18, 80, 20).build())
    }

    private fun ResolveDisplayCells(): List<InventoryButtonCell?> {
        val Occupied = hashSetOf<InventoryButtonCell>()
        val FittedCells = Entries.map { Entry ->
            Entry.Cell.takeIf { Grid.Fits(it, Grid.Bounds(it)) && Occupied.add(it) }
        }
        return FittedCells.mapIndexed { Index, Cell ->
            Cell ?: Grid.Bounds(Entries[Index].Cell).let { Box ->
                Grid.NearestCell(Box.left().toDouble(), Box.top().toDouble(), Occupied)?.also { Occupied.add(it) }
            }
        }
    }

    override fun extractRenderState(graphics: GuiGraphicsExtractor, mouseX: Int, mouseY: Int, partialTick: Float) {
        for (Guide in Guides) {
            graphics.outline(Guide.left(), Guide.top(), Guide.width(), Guide.height(), 0x408994A4)
        }
        graphics.fill(Container.left(), Container.top(), Container.right(), Container.bottom(), 0xFF181C24.toInt())
        graphics.outline(Container.left(), Container.top(), Container.width(), Container.height(), 0xFF8994A4.toInt())
        val CenterX = Container.left() + Container.width() / 2
        val CenterY = Container.top() + Container.height() / 2
        graphics.centeredText(font, title, CenterX, CenterY - 40, -1)
        graphics.centeredText(font, "Click outside to add a button.", CenterX, CenterY - 20, -1)
        graphics.centeredText(font, "Click to edit or drag to move.", CenterX, CenterY - 8, -1)
        if (Status.isNotEmpty()) graphics.centeredText(font, Status, CenterX, CenterY + 4, 0xFFFF7777.toInt())

        var Hovered: InventoryButton? = null
        Entries.forEachIndexed { Index, Entry ->
            val Active = Drag?.takeIf { it.Index == Index }
            val Cell = Active?.Cell ?: DisplayCells[Index] ?: return@forEachIndexed
            val Box = Grid.Bounds(Cell)
            val Inside = Box.containsPoint(mouseX, mouseY)
            Entry.Draw(graphics, Box, Inside || Active != null)
            if (Inside) Hovered = Entry
        }
        super.extractRenderState(graphics, mouseX, mouseY, partialTick)
        if (Drag == null) Hovered?.let {
            graphics.setTooltipForNextFrame(Component.literal("/${it.Command}"), mouseX, mouseY)
        }
    }

    override fun mouseClicked(event: MouseButtonEvent, doubleClick: Boolean): Boolean {
        if (super.mouseClicked(event, doubleClick)) return true
        if (event.button() != GLFW.GLFW_MOUSE_BUTTON_LEFT) return false
        val X = floor(event.x()).toInt()
        val Y = floor(event.y()).toInt()
        val Index = DisplayCells.indexOfFirst {
            it != null && Grid.Bounds(it).containsPoint(X, Y)
        }
        DisplayCells.getOrNull(Index)?.let { Cell ->
            val Box = Grid.Bounds(Cell)
            Drag = DragState(Index, X - Box.left(), Y - Box.top(), Cell)
            return true
        }
        if (Container.containsPoint(X, Y)) return false
        val Occupied = DisplayCells.filterNotNull().toSet()
        val Half = InventoryButton.Size / 2
        val Cell = Grid.NearestCell((X - Half).toDouble(), (Y - Half).toDouble(), Occupied) ?: return false
        Edit(Entries.size, InventoryButton(Cell.Column, Cell.Row, Cell.AnchorRight, Cell.AnchorBottom))
        return true
    }

    override fun mouseDragged(event: MouseButtonEvent, dragX: Double, dragY: Double): Boolean {
        val Active = Drag ?: return super.mouseDragged(event, dragX, dragY)
        if (event.button() != GLFW.GLFW_MOUSE_BUTTON_LEFT) return false
        val Left = floor(event.x()) - Active.OffsetX
        val Top = floor(event.y()) - Active.OffsetY
        if (!Active.Moved) {
            val Box = Grid.Bounds(Active.Cell)
            val X = Left - Box.left()
            val Y = Top - Box.top()
            if (X * X + Y * Y < 16) return true
            Active.Moved = true
        }
        val Occupied = DisplayCells.mapIndexedNotNull { Index, Cell -> Cell.takeUnless { Index == Active.Index } }.toSet()
        Grid.NearestCell(Left, Top, Occupied)?.let { Active.Cell = it }
        return true
    }

    override fun mouseReleased(event: MouseButtonEvent): Boolean {
        val Active = Drag ?: return super.mouseReleased(event)
        if (event.button() != GLFW.GLFW_MOUSE_BUTTON_LEFT) return false
        Drag = null
        val Original = Entries[Active.Index]
        if (!Active.Moved) {
            Edit(Active.Index, Original)
        } else if (Active.Cell != DisplayCells[Active.Index]) {
            val Updated = Entries.toMutableList().apply { set(Active.Index, Original.WithCell(Active.Cell)) }
            if (InventoryButtons.Save(Updated)) {
                DisplayCells = ResolveDisplayCells()
                Status = ""
            } else {
                Status = "Could not save buttons."
            }
        }
        return true
    }

    private fun Edit(Index: Int, Button: InventoryButton) {
        Status = ""
        minecraft.gui.setScreen(InventoryButtonSettingsScreen(this, Index, Button))
    }

    override fun onClose() = minecraft.gui.setScreen(Parent)

    override fun isPauseScreen() = false
}

private class InventoryButtonSettingsScreen(
    Parent: Screen,
    private val Index: Int,
    Button: InventoryButton
) : PlanningScreen("Inventory button", Parent) {
    private var Draft = Button
    private var Command = Button.Command.takeIf(String::isNotEmpty)?.let { "/$it" }.orEmpty()

    override fun init() {
        field(0, 42, panelWidth, "Server command", Command, Commands.ActionFieldLength, "/warp hub") {
            Command = it
        }
        field(0, 80, panelWidth, "Item icon", Draft.Icon, 256, "minecraft:compass") {
            Draft = Draft.copy(Icon = it.trim())
        }

        val Width = (panelWidth - 8) / 3
        button(0, height - 28, Width, "Save", ::Save)
        button(Width + 4, height - 28, Width, "Delete") {
            val Updated = InventoryButtons.Entries.toMutableList().apply { removeAt(Index) }
            if (InventoryButtons.Save(Updated)) onClose() else status = "Could not save buttons."
        }.active = Index < InventoryButtons.Entries.size
        button(2 * (Width + 4), height - 28, Width, "Cancel", ::onClose)
    }

    override fun extractRenderState(graphics: GuiGraphicsExtractor, mouseX: Int, mouseY: Int, partialTick: Float) {
        super.extractRenderState(graphics, mouseX, mouseY, partialTick)
        text(graphics, "Server command", 0, 30)
        text(graphics, "Vanilla or SkyBlock item ID", 0, 68)
        Draft.Draw(graphics, ScreenRectangle(left + panelWidth - InventoryButton.Size, 106, InventoryButton.Size, InventoryButton.Size), false)
    }

    private fun Save() {
        val Normalized = Commands.normalizeAction(Command)
        status = when {
            Normalized == null -> "Enter a valid server command."
            Draft.IconStack().isEmpty -> "Enter a valid vanilla or SkyBlock item ID."
            else -> {
                val Entry = Draft.copy(Command = Normalized)
                val Updated = InventoryButtons.Entries.toMutableList().apply {
                    if (Index == size) add(Entry) else set(Index, Entry)
                }
                if (InventoryButtons.Save(Updated)) {
                    onClose()
                    return
                }
                "Could not save buttons."
            }
        }
    }
}
