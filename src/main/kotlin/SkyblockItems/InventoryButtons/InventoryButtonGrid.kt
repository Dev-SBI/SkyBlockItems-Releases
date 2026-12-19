package SkyblockItems.InventoryButtons

import net.minecraft.client.gui.navigation.ScreenRectangle

internal data class InventoryButtonCell(
    val Column: Int,
    val Row: Int,
    val AnchorRight: Boolean,
    val AnchorBottom: Boolean
)

internal class InventoryButtonGrid(private val Container: ScreenRectangle, private val Area: ScreenRectangle) {
    fun Bounds(Cell: InventoryButtonCell) = ScreenRectangle(
        AxisPosition(Cell.Column, Cell.AnchorRight, Container.left(), Container.width()),
        AxisPosition(Cell.Row, Cell.AnchorBottom, Container.top(), Container.height()),
        InventoryButton.Size,
        InventoryButton.Size
    )

    fun Fits(Cell: InventoryButtonCell, Box: ScreenRectangle): Boolean =
        (Cell.Column < 0 || Cell.Row < 0) &&
            Cell.Column < AnchoredCount(Container.width(), Cell.AnchorRight) &&
            Cell.Row < AnchoredCount(Container.height(), Cell.AnchorBottom) &&
            Box.left() >= Area.left() && Box.top() >= Area.top() &&
            Box.right() <= Area.right() && Box.bottom() <= Area.bottom()

    fun Cells(): Sequence<InventoryButtonCell> {
        val Columns = AxisCells(Container.left(), Container.width(), Area.left(), Area.right() - InventoryButton.Size)
            .sortedBy { (Index, _) -> Index >= 0 }
        val Rows = AxisCells(Container.top(), Container.height(), Area.top(), Area.bottom() - InventoryButton.Size)
        return sequence {
            for ((Column, Right) in Columns) {
                for ((Row, Bottom) in Rows) {
                    if (Column < 0 || Row < 0) yield(InventoryButtonCell(Column, Row, Right, Bottom))
                }
            }
        }
    }

    fun NearestCell(
        Left: Double,
        Top: Double,
        Occupied: Set<InventoryButtonCell>,
        Candidates: Sequence<InventoryButtonCell> = Cells()
    ): InventoryButtonCell? =
        Candidates.filterNot(Occupied::contains).minByOrNull { Cell ->
            val Box = Bounds(Cell)
            val X = Box.left() - Left
            val Y = Box.top() - Top
            X * X + Y * Y
        }

    private fun AxisCells(Start: Int, Length: Int, Min: Int, Max: Int): List<Pair<Int, Boolean>> = buildList {
        val Count = InsideCount(Length)
        val First = Math.ceilDiv(Min - Start, Step)
        val Last = Math.floorDiv(Max - Start, Step)
        val NearCount = AnchoredCount(Length, false)
        for (Index in 0 until Count) {
            val AnchoredEnd = Index >= NearCount
            val AnchoredIndex = if (AnchoredEnd) Count - 1 - Index else Index
            if (AxisPosition(AnchoredIndex, AnchoredEnd, Start, Length) in Min..Max) {
                add(AnchoredIndex to AnchoredEnd)
            }
        }
        val Outside = Start + Length + Gap
        for (Index in maxOf(0, Math.ceilDiv(Min - Outside, Step))..Math.floorDiv(Max - Outside, Step)) {
            add((-Index - 1) to true)
        }
        for (Index in minOf(-1, Last) downTo First) {
            add(Index to false)
        }
    }

    private fun AxisPosition(Index: Int, AnchoredEnd: Boolean, Start: Int, Length: Int): Int = when {
        !AnchoredEnd -> Start + Index * Step
        Index < 0 -> Start + Length + Gap + (-Index - 1) * Step
        else -> Start + Length - InventoryButton.Size - Index * Step
    }

    private fun InsideCount(Length: Int) = (Length + Gap) / Step

    private fun AnchoredCount(Length: Int, AnchoredEnd: Boolean) = (InsideCount(Length) + if (AnchoredEnd) 0 else 1) / 2

    companion object {
        const val Gap = 2
        const val Step = InventoryButton.Size + Gap
    }
}
