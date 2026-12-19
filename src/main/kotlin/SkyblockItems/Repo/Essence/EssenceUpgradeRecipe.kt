package SkyblockItems.Repo.Essence

data class EssenceUpgradeRecipe(
    val itemSkyblockId: String,
    val starCountAfter: Int,
    val essenceType: String,
    val essenceCost: Int,
    val extraItemIds: List<String>,
) {
    val essenceSkyblockId: String get() = "ESSENCE_" + essenceType.uppercase()
}
