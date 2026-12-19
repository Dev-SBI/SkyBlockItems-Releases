package SkyblockItems.Rei

import io.github.moulberry.repo.NEURepository
import io.github.moulberry.repo.data.NEUItem
import java.util.Locale
import java.util.Optional
import me.shedaniel.rei.api.client.registry.display.DynamicDisplayGenerator
import me.shedaniel.rei.api.client.view.ViewSearchBuilder
import me.shedaniel.rei.api.common.entry.EntryStack
import SkyblockItems.Repo.LegacyTextParser
import SkyblockItems.Repo.NeuRepoManager
import SkyblockItems.Repo.SkyblockItemResolver

object SkyblockItemUpgradeDisplayGenerator : DynamicDisplayGenerator<SkyblockItemUpgradeDisplay> {
    override fun getRecipeFor(entry: EntryStack<*>): Optional<MutableList<SkyblockItemUpgradeDisplay>> {
        val itemId = SkyblockItemEntryDefinition.getSkyblockId(entry) ?: return Optional.empty()
        return nonEmpty(buildDisplays { sameId(itemId, it.outputItemId) })
    }

    override fun getUsageFor(entry: EntryStack<*>): Optional<MutableList<SkyblockItemUpgradeDisplay>> {
        val itemId = SkyblockItemEntryDefinition.getSkyblockId(entry) ?: return Optional.empty()
        return nonEmpty(buildDisplays { sameId(itemId, it.inputItemId) || sameId(itemId, it.upgradeItemId) })
    }

    override fun generate(builder: ViewSearchBuilder): Optional<MutableList<SkyblockItemUpgradeDisplay>> =
        if (builder.hasEntrySearch) Optional.empty() else Optional.of(buildDisplays { true })

    private const val COATING_ID = "DIVAN_POWDER_COATING"

    private const val CHAMBER_ID = "GEMSTONE_CHAMBER"

    private val DIVAN_ARMOR_IDS = listOf("DIVAN_HELMET", "DIVAN_CHESTPLATE", "DIVAN_LEGGINGS", "DIVAN_BOOTS")

    @Volatile
    private var cachedRecipes: Pair<NEURepository, List<SkyblockItemUpgradeRecipe>>? = null

    private fun sameId(first: String, second: String): Boolean = first.equals(second, ignoreCase = true)

    private fun buildDisplays(filter: (SkyblockItemUpgradeRecipe) -> Boolean): MutableList<SkyblockItemUpgradeDisplay> {
        val repository = NeuRepoManager.instance.repositoryData?.repository ?: return mutableListOf()
        SkyblockItemResolver.invalidateCacheIfRepoChanged(repository)
        return getRecipes(repository).mapNotNullTo(mutableListOf()) { recipe ->
            if (!filter(recipe)) return@mapNotNullTo null
            val input = resolveById(repository, recipe.inputItemId)
            val upgrade = resolveById(repository, recipe.upgradeItemId)
            val output = resolveById(repository, recipe.outputItemId)
            if (input.isEmpty || upgrade.isEmpty || output.isEmpty) return@mapNotNullTo null

            SkyblockItemUpgradeDisplay(
                recipe,
                listOf(skyblockIngredient(input), skyblockIngredient(upgrade)),
                listOf(skyblockIngredient(output)),
            )
        }
    }

    private fun resolveById(repository: NEURepository, itemId: String) =
        SkyblockItemResolver.resolveItemStack(repository.items.getItemBySkyblockId(itemId), itemId)

    fun getRecipes(repository: NEURepository): List<SkyblockItemUpgradeRecipe> {
        cachedRecipes?.takeIf { it.first === repository }?.let { return it.second }
        val recipes = linkedSetOf<SkyblockItemUpgradeRecipe>().apply {
            addCoatingUpgrades(repository, this)
            addGemstoneChamberUpgrades(repository, this)
            addPowderOfThePeopleUpgrade(repository, this)
        }.toList()
        cachedRecipes = repository to recipes
        return recipes
    }

    private fun addCoatingUpgrades(repository: NEURepository, recipes: MutableSet<SkyblockItemUpgradeRecipe>) {
        if (!hasItem(repository, COATING_ID)) return
        for (item in repository.items.items.values) {
            val itemId = item.skyblockItemId ?: continue
            val name = plainName(item)
            val armorOrPendant = DIVAN_ARMOR_IDS.any { sameId(it, itemId) } || sameId("DIVAN_PENDANT", itemId)
            val drill = name.contains("drill") && listOf("engine", "tank", "module", "part").none { name.contains(it) }
            if (!armorOrPendant && !drill) continue
            val benefit = if (armorOrPendant) "+10 Mining Fortune" else "+500 Mining Speed"
            addIfPresent(repository, recipes, itemId, COATING_ID, itemId, "Divan's Powder Coating: $benefit. Can only be applied once.")
        }
    }

    private fun addGemstoneChamberUpgrades(repository: NEURepository, recipes: MutableSet<SkyblockItemUpgradeRecipe>) {
        if (!hasItem(repository, CHAMBER_ID)) return
        for (armorId in DIVAN_ARMOR_IDS) {
            addIfPresent(repository, recipes, armorId, CHAMBER_ID, armorId, "Consumes 1 Gemstone Chamber to unlock a gemstone slot. Repeat up to 5 times per piece.")
        }
    }

    private fun addPowderOfThePeopleUpgrade(repository: NEURepository, recipes: MutableSet<SkyblockItemUpgradeRecipe>) {
        val powderOfManyId = findByName(repository, "powder of the many") ?: return
        val powderOfPeopleId = findByName(repository, "powder of the people") ?: return
        addIfPresent(repository, recipes, powderOfManyId, COATING_ID, powderOfPeopleId, "Combine Powder of the Many with Divan's Powder Coating in an anvil.")
    }

    private fun findByName(repository: NEURepository, search: String): String? =
        repository.items.items.values.firstOrNull { it.skyblockItemId != null && plainName(it).contains(search) }?.skyblockItemId

    private fun plainName(item: NEUItem): String = LegacyTextParser.parseLegacyText(item.displayName).string.lowercase(Locale.ROOT)

    private fun hasItem(repository: NEURepository, itemId: String): Boolean = repository.items.getItemBySkyblockId(itemId) != null

    private fun addIfPresent(
        repository: NEURepository,
        recipes: MutableSet<SkyblockItemUpgradeRecipe>,
        inputId: String,
        upgradeId: String,
        outputId: String,
        description: String,
    ) {
        if (!hasItem(repository, inputId) || !hasItem(repository, upgradeId) || !hasItem(repository, outputId)) {
            return
        }
        recipes.add(SkyblockItemUpgradeRecipe(inputId, upgradeId, outputId, description))
    }
}
