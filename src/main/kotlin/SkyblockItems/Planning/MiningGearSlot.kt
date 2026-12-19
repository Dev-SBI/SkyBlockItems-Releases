package SkyblockItems.Planning

import net.minecraft.world.entity.EquipmentSlot

enum class MiningGearSlot(
    val label: String,
    val section: String,
    val categories: Set<String>,
    val equipmentSlot: EquipmentSlot? = null
) {
    HELMET("Helmet", "Armor", setOf("HELMET"), EquipmentSlot.HEAD),
    CHESTPLATE("Chestplate", "Armor", setOf("CHESTPLATE"), EquipmentSlot.CHEST),
    LEGGINGS("Leggings", "Armor", setOf("LEGGINGS"), EquipmentSlot.LEGS),
    BOOTS("Boots", "Armor", setOf("BOOTS"), EquipmentSlot.FEET),
    NECKLACE("Necklace", "Equipment", setOf("NECKLACE")),
    CLOAK("Cloak", "Equipment", setOf("CLOAK")),
    BELT("Belt", "Equipment", setOf("BELT")),
    GLOVES("Gloves / bracelet", "Equipment", setOf("GLOVES", "BRACELET")),
    TOOL("Mining tool", "Tool", setOf("PICKAXE", "DRILL"), EquipmentSlot.MAINHAND)
}
