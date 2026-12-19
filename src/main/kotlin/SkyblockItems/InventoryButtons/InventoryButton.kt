package SkyblockItems.InventoryButtons

import com.google.gson.annotations.SerializedName
import io.github.moulberry.repo.NEURepository
import SkyblockItems.Repo.NeuRepoManager
import SkyblockItems.Repo.SkyblockItemResolver
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.navigation.ScreenRectangle
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.resources.Identifier
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items

internal data class InventoryButton(
    @SerializedName(value = "column", alternate = ["x"])
    val Column: Int,
    @SerializedName(value = "row", alternate = ["y"])
    val Row: Int,
    @SerializedName("anchorRight")
    val AnchorRight: Boolean,
    @SerializedName("anchorBottom")
    val AnchorBottom: Boolean,
    @SerializedName("command")
    val Command: String = "",
    @SerializedName("icon")
    val Icon: String = DefaultIcon,
    @SerializedName("grid")
    val Grid: Boolean = true
) {
    @Transient
    private var CachedIcon: Pair<NEURepository?, ItemStack>? = null

    val Cell get() = InventoryButtonCell(Column, Row, AnchorRight, AnchorBottom)

    fun WithCell(Cell: InventoryButtonCell) = copy(
        Column = Cell.Column,
        Row = Cell.Row,
        AnchorRight = Cell.AnchorRight,
        AnchorBottom = Cell.AnchorBottom,
        Grid = true
    )

    fun IconStack(): ItemStack {
        val Repository = NeuRepoManager.instance.loadedRepository
        CachedIcon?.let { (Source, Stack) -> if (Source === Repository) return Stack }
        val Stack = ResolveIconStack(Repository)
        CachedIcon = Repository to Stack
        return Stack
    }

    private fun ResolveIconStack(Repository: NEURepository?): ItemStack {
        val Item = Identifier.tryParse(Icon)?.let { BuiltInRegistries.ITEM.getOptional(it).orElse(null) }
        if (Item != null && Item != Items.AIR) return Item.defaultInstance
        val Id = Icon.uppercase()
        val RepoItem = Repository?.items?.getItemBySkyblockId(Id) ?: return ItemStack.EMPTY
        return SkyblockItemResolver.resolveItemStack(RepoItem, Id)
    }

    fun Draw(Graphics: GuiGraphicsExtractor, Box: ScreenRectangle, Highlighted: Boolean) {
        DrawFrame(Graphics, Box, Highlighted)
        val Stack = IconStack()
        Graphics.item(if (Stack.isEmpty) MissingIcon else Stack, Box.left() + 2, Box.top() + 2)
    }

    companion object {
        const val Size = 20
        const val DefaultIcon = "minecraft:compass"
        private val MissingIcon by lazy { Items.BARRIER.defaultInstance }

        fun DrawFrame(Graphics: GuiGraphicsExtractor, Box: ScreenRectangle, Highlighted: Boolean) {
            Graphics.fill(Box.left(), Box.top(), Box.right(), Box.bottom(), if (Highlighted) 0xFF4A5669.toInt() else 0xFF292F39.toInt())
            Graphics.outline(Box.left(), Box.top(), Size, Size, 0xFF8994A4.toInt())
        }
    }
}
