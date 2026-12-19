package SkyblockItems.GearKeybinds

import net.minecraft.world.item.ItemStack

internal object WardrobeKeybinds : SlotKeybinds(
    "wardrobe",
    Regex("""Wardrobe \(\d+/\d+\)|\(\d+/\d+\) Armor Sets"""),
    (36..44).toList(),
    NumberKeys
) {
    override fun CanEquip(Stack: ItemStack) = IsDyeButton(Stack)
}
