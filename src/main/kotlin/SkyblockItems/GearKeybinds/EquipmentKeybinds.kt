package SkyblockItems.GearKeybinds

import net.minecraft.world.item.ItemStack

internal object EquipmentKeybinds : SlotKeybinds(
    "equipment",
    Regex("""\(\d+/\d+\) Equipment Sets"""),
    (36..44).toList(),
    NumberKeys
) {
    override fun CanEquip(Stack: ItemStack) = IsDyeButton(Stack)
}
