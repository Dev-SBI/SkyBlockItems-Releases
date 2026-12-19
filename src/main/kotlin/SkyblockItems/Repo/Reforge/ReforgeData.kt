package SkyblockItems.Repo.Reforge

data class ReforgeData(
    val reforgeName: String,
    val reforgeId: String,
    val reforgeStoneId: String?,
    val eligibleItems: List<EligibilityFilter>,
    val costsByRarity: Map<String, Double>,
    val abilityByRarity: Map<String, String>,
    val statsByRarity: Map<String, Map<String, Double>>,
) {
    fun costFor(rarityName: String): Double? = costsByRarity[rarityName] ?: costsByRarity[RARITY_ANY]

    fun abilityFor(rarityName: String): String? = abilityByRarity[rarityName] ?: abilityByRarity[RARITY_ANY]

    fun statsFor(rarityName: String): Map<String, Double> = (statsByRarity[rarityName] ?: statsByRarity[RARITY_ANY]).orEmpty()

    val rarities: Set<String> get() = (costsByRarity.keys + abilityByRarity.keys + statsByRarity.keys) - RARITY_ANY

    sealed interface EligibilityFilter

    data class AllowsInternalName(val internalName: String) : EligibilityFilter
    data class AllowsItemType(val itemType: String) : EligibilityFilter
    data class AllowsVanillaId(val minecraftId: String) : EligibilityFilter

    companion object {
        const val RARITY_ANY = "*"
    }
}
