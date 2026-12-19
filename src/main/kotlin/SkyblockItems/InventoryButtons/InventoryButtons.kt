package SkyblockItems.InventoryButtons

import SkyblockItems.Chat.Commands
import SkyblockItems.Config.JsonList
import SkyblockItems.Mixins.Accessors.AbstractContainerScreenAccessor
import SkyblockItems.isOnHypixel
import me.shedaniel.math.Rectangle
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.navigation.ScreenRectangle
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen
import net.minecraft.client.gui.screens.inventory.AbstractRecipeBookScreen
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen
import net.minecraft.client.gui.screens.inventory.InventoryScreen
import net.minecraft.client.gui.screens.recipebook.RecipeBookComponent
import net.minecraft.network.chat.Component
import org.lwjgl.glfw.GLFW

internal object InventoryButtons {
    private val DefaultContainer = ScreenRectangle(0, 0, 176, 166)
    private val Config = JsonList("inventory-buttons.json", InventoryButton::class.java) { Entry ->
        Commands.normalizeAction(Entry.Command)?.let {
            Entry.copy(Command = it, Icon = Entry.Icon.orEmpty().ifBlank { InventoryButton.DefaultIcon })
        }
    }

    var Entries = LoadButtons()
        private set
    var LastContainer = DefaultContainer
        private set

    fun Register() {
        ScreenEvents.AFTER_INIT.register { Client, Screen, _, _ ->
            if (Screen !is AbstractContainerScreen<*>) return@register
            var Pressed: Pair<InventoryButton?, ScreenRectangle>? = null

            ScreenEvents.afterForeground(Screen).register { _, Graphics, MouseX, MouseY, _ ->
                val Container = ContainerBounds(Screen)
                LastContainer = Container
                VisibleButtons(Screen, Container).forEach { (Button, Box) ->
                    val Hovered = Box.containsPoint(MouseX, MouseY)
                    val Tooltip = if (Button == null) {
                        InventoryButton.DrawFrame(Graphics, Box, Hovered)
                        Graphics.centeredText(Client.font, "+", Box.left() + InventoryButton.Size / 2, Box.top() + 6, -1)
                        "Edit inventory buttons"
                    } else {
                        Button.Draw(Graphics, Box, Hovered)
                        "/${Button.Command}"
                    }
                    if (Hovered) Graphics.setTooltipForNextFrame(Component.literal(Tooltip), MouseX, MouseY)
                }
            }

            ScreenMouseEvents.allowMouseClick(Screen).register Click@{ _, Event ->
                if (Event.button() != GLFW.GLFW_MOUSE_BUTTON_LEFT) return@Click true
                Pressed = ButtonAt(Screen, Event.x().toInt(), Event.y().toInt())
                Pressed == null
            }
            ScreenMouseEvents.allowMouseDrag(Screen).register { _, Event, _, _ ->
                Event.button() != GLFW.GLFW_MOUSE_BUTTON_LEFT || Pressed == null
            }
            ScreenMouseEvents.allowMouseRelease(Screen).register Release@{ _, Event ->
                if (Event.button() != GLFW.GLFW_MOUSE_BUTTON_LEFT) return@Release true
                val Target = Pressed ?: return@Release true
                Pressed = null
                if (Target == ButtonAt(Screen, Event.x().toInt(), Event.y().toInt())) {
                    val Button = Target.first
                    if (Button == null) {
                        LastContainer = ContainerBounds(Screen)
                        Client.schedule { Client.gui.setScreen(InventoryButtonEditorScreen(Screen)) }
                    } else {
                        Client.connection?.sendCommand(Button.Command)
                    }
                }
                false
            }
        }
    }

    fun Save(Updated: List<InventoryButton>): Boolean {
        if (!Config.save(Updated)) return false
        Entries = Config.entries
        return true
    }

    private fun LoadButtons(): List<InventoryButton> {
        val Saved = Config.entries
        if (Saved.all { it.Grid }) return Saved

        val Width = 640
        val Height = 480
        val Area = ScreenRectangle((DefaultContainer.width() - Width) / 2, (DefaultContainer.height() - Height) / 2, Width, Height)
        val Grid = InventoryButtonGrid(DefaultContainer, Area)
        val Occupied = Saved.filter { it.Grid }.mapTo(hashSetOf()) { it.Cell }
        val Migrated = Saved.map { Button ->
            if (Button.Grid) return@map Button
            val Left = Button.Column.toDouble() + if (Button.AnchorRight) DefaultContainer.right() else DefaultContainer.left()
            val Top = Button.Row.toDouble() + if (Button.AnchorBottom) DefaultContainer.bottom() else DefaultContainer.top()
            val Candidates = Grid.Cells().filter { it.AnchorRight == Button.AnchorRight && it.AnchorBottom == Button.AnchorBottom }
            val Cell = Grid.NearestCell(Left, Top, Occupied, Candidates)
                ?: Grid.NearestCell(Left, Top, emptySet(), Candidates)
                ?: return@map Button
            Occupied.add(Cell)
            Button.WithCell(Cell)
        }
        Config.save(Migrated)
        return Migrated
    }

    fun ExclusionZones(Screen: AbstractContainerScreen<*>): List<Rectangle> =
        VisibleButtons(Screen, ContainerBounds(Screen)).map { (_, Box) ->
            Rectangle(Box.left(), Box.top(), Box.width(), Box.height())
        }

    private fun ButtonAt(Screen: AbstractContainerScreen<*>, X: Int, Y: Int): Pair<InventoryButton?, ScreenRectangle>? =
        VisibleButtons(Screen, ContainerBounds(Screen)).firstOrNull { (_, Box) -> Box.containsPoint(X, Y) }

    private fun ContainerBounds(Screen: AbstractContainerScreen<*>): ScreenRectangle {
        val Bounds = Screen as AbstractContainerScreenAccessor
        return ScreenRectangle(Bounds.buttonLeftPos, Bounds.buttonTopPos, Bounds.buttonImageWidth, Bounds.buttonImageHeight)
    }

    private fun VisibleButtons(Screen: AbstractContainerScreen<*>, Container: ScreenRectangle): List<Pair<InventoryButton?, ScreenRectangle>> {
        if (Screen is CreativeModeInventoryScreen) return emptyList()
        if (Screen is AbstractRecipeBookScreen<*> && Screen.children().any { it is RecipeBookComponent<*> && it.isVisible }) {
            return emptyList()
        }
        val Grid = InventoryButtonGrid(Container, ScreenRectangle(0, 0, Screen.width, Screen.height))
        return buildList {
            val Occupied = hashSetOf<InventoryButtonCell>()
            for (Button in Entries) {
                val Cell = Button.Cell
                val Box = Grid.Bounds(Cell)
                if (Grid.Fits(Cell, Box) && Occupied.add(Cell)) add(Button to Box)
            }
            if (Screen is InventoryScreen && Minecraft.getInstance().isOnHypixel) {
                val Cell = Grid.Cells().firstOrNull { it !in Occupied }
                if (Cell != null) add(null to Grid.Bounds(Cell))
            }
        }
    }
}
