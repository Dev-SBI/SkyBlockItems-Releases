package SkyblockItems.GearKeybinds

import net.minecraft.world.item.BlockItem
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.block.StainedGlassPaneBlock
import org.lwjgl.glfw.GLFW

internal object LoadoutKeybinds : SlotKeybinds(
    "loadout",
    Regex("""\(\d+/\d+\) Loadouts"""),
    listOf(
        14, 15, 16,
        23, 24, 25,
        32, 33, 34,
        41, 42, 43
    ),
    NumberKeys + listOf(GLFW.GLFW_KEY_0, GLFW.GLFW_KEY_MINUS, GLFW.GLFW_KEY_EQUAL)
) {
    override fun CanEquip(Stack: ItemStack) =
        !Stack.isEmpty && (Stack.item as? BlockItem)?.block !is StainedGlassPaneBlock
}
