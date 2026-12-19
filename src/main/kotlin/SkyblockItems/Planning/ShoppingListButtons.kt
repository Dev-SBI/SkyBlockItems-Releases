package SkyblockItems.Planning

import me.shedaniel.math.Rectangle
import me.shedaniel.rei.api.client.gui.widgets.Widget
import me.shedaniel.rei.api.client.gui.widgets.Widgets
import net.minecraft.network.chat.Component

object ShoppingListButtons {
    fun create(bounds: Rectangle, materials: () -> Map<String, Double>): Widget =
        Widgets.createButton(Rectangle(bounds.maxX - 44, bounds.maxY - 17, 40, 14), Component.literal("+ List"))
            .tooltipLine(Component.literal("Add materials for one recipe batch to /sbi shopping."))
            .onClick { button ->
                val added = ShoppingList.add(materials())
                button.setText(Component.literal(if (added) "Added" else "Full"))
                if (added) button.setEnabled(false)
            }
}
