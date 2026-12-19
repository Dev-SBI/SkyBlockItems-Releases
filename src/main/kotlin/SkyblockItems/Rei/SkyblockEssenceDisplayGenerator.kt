package SkyblockItems.Rei

import io.github.moulberry.repo.NEURepository
import io.github.moulberry.repo.data.NEUIngredient
import java.util.Optional
import me.shedaniel.rei.api.client.registry.display.DynamicDisplayGenerator
import me.shedaniel.rei.api.client.view.ViewSearchBuilder
import me.shedaniel.rei.api.common.entry.EntryStack
import SkyblockItems.Repo.NeuRepoManager
import SkyblockItems.Repo.Essence.EssenceStore
import SkyblockItems.Repo.Essence.EssenceUpgradeRecipe

object SkyblockEssenceDisplayGenerator : DynamicDisplayGenerator<SkyblockEssenceDisplay> {
    override fun getRecipeFor(entry: EntryStack<*>): Optional<MutableList<SkyblockEssenceDisplay>> = lookup(entry)

    override fun getUsageFor(entry: EntryStack<*>): Optional<MutableList<SkyblockEssenceDisplay>> = lookup(entry)

    override fun generate(builder: ViewSearchBuilder): Optional<MutableList<SkyblockEssenceDisplay>> {
        if (builder.hasEntrySearch) return Optional.empty()
        return Optional.ofNullable(buildDisplays(EssenceStore.recipes))
    }

    private fun lookup(entry: EntryStack<*>): Optional<MutableList<SkyblockEssenceDisplay>> {
        val skyblockId = SkyblockItemEntryDefinition.getSkyblockId(entry) ?: return Optional.empty()
        val recipes = EssenceStore.getForItem(skyblockId)
        if (recipes.isEmpty()) return Optional.empty()
        return Optional.ofNullable(buildDisplays(recipes))
    }

    private fun buildDisplays(recipes: Iterable<EssenceUpgradeRecipe>): MutableList<SkyblockEssenceDisplay>? {
        val repository = NeuRepoManager.instance.loadedRepository ?: return null
        return recipes.mapNotNullTo(mutableListOf()) { toDisplay(repository, it) }
    }

    private fun toDisplay(repository: NEURepository, recipe: EssenceUpgradeRecipe): SkyblockEssenceDisplay? {
        val item = repository.resolveStack("${recipe.itemSkyblockId}:1")?.let(::skyblockIngredient) ?: return null
        val inputs = buildList {
            add(item)
            repository.resolveStack("${recipe.essenceSkyblockId}:${recipe.essenceCost}")?.let { add(skyblockIngredient(it)) }
            addAll(repository.resolveIngredients(recipe.extraItemIds.map(NEUIngredient::fromString)))
        }
        return SkyblockEssenceDisplay(recipe, inputs, listOf(item))
    }
}
