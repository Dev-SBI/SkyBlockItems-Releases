package SkyblockItems.Rei

import io.github.moulberry.repo.NEURepository
import io.github.moulberry.repo.data.NEUKatUpgradeRecipe
import java.util.Optional
import me.shedaniel.rei.api.client.registry.display.DynamicDisplayGenerator
import me.shedaniel.rei.api.client.view.ViewSearchBuilder
import me.shedaniel.rei.api.common.entry.EntryStack
import SkyblockItems.Repo.NeuRepoManager

object SkyblockPetUpgradeDisplayGenerator : DynamicDisplayGenerator<SkyblockPetUpgradeDisplay> {
    override fun getRecipeFor(entry: EntryStack<*>): Optional<MutableList<SkyblockPetUpgradeDisplay>> {
        val skyblockId = SkyblockItemEntryDefinition.getSkyblockId(entry) ?: return Optional.empty()
        return nonEmpty(buildDisplays { it.output?.matchesBaseItemId(skyblockId) == true })
    }

    override fun getUsageFor(entry: EntryStack<*>): Optional<MutableList<SkyblockPetUpgradeDisplay>> {
        val skyblockId = SkyblockItemEntryDefinition.getSkyblockId(entry) ?: return Optional.empty()
        return nonEmpty(buildDisplays { recipe -> recipe.input?.matchesBaseItemId(skyblockId) == true || recipe.items?.any { it?.matchesBaseItemId(skyblockId) == true } == true })
    }

    override fun generate(builder: ViewSearchBuilder): Optional<MutableList<SkyblockPetUpgradeDisplay>> =
        if (builder.hasEntrySearch) Optional.empty() else Optional.of(buildDisplays { true })

    private fun buildDisplays(filter: (NEUKatUpgradeRecipe) -> Boolean): MutableList<SkyblockPetUpgradeDisplay> {
        val data = NeuRepoManager.instance.repositoryData ?: return mutableListOf()
        return data.petUpgradeRecipes.filter(filter).mapNotNullTo(mutableListOf()) { toDisplay(data.repository, it) }
    }

    private fun toDisplay(repository: NEURepository, recipe: NEUKatUpgradeRecipe): SkyblockPetUpgradeDisplay? {
        val input = recipe.input?.let(repository::resolveStack) ?: return null
        val output = recipe.output?.let(repository::resolveStack) ?: return null
        val inputs = listOf(skyblockIngredient(input)) + repository.resolveIngredients(recipe.items)
        return SkyblockPetUpgradeDisplay(recipe, inputs, listOf(skyblockIngredient(output)))
    }
}
