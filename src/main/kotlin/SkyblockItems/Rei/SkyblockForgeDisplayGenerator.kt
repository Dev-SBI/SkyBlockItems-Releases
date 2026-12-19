package SkyblockItems.Rei

import io.github.moulberry.repo.NEURepository
import io.github.moulberry.repo.data.NEUForgeRecipe
import java.util.Optional
import me.shedaniel.rei.api.client.registry.display.DynamicDisplayGenerator
import me.shedaniel.rei.api.client.view.ViewSearchBuilder
import me.shedaniel.rei.api.common.entry.EntryStack
import SkyblockItems.Repo.NeuRepoManager
import SkyblockItems.Repo.PetAcquisitionStore

object SkyblockForgeDisplayGenerator : DynamicDisplayGenerator<SkyblockForgeDisplay> {
    override fun getRecipeFor(entry: EntryStack<*>): Optional<MutableList<SkyblockForgeDisplay>> {
        val skyblockId = entry.acquisitionId(PetAcquisitionStore.Method.FORGE) ?: return Optional.empty()
        return nonEmpty(buildDisplays { it.outputStack?.matchesBaseItemId(skyblockId) == true })
    }

    override fun getUsageFor(entry: EntryStack<*>): Optional<MutableList<SkyblockForgeDisplay>> {
        val skyblockId = entry.acquisitionId(PetAcquisitionStore.Method.FORGE) ?: return Optional.empty()
        return nonEmpty(buildDisplays { recipe -> recipe.inputs?.any { it?.matchesBaseItemId(skyblockId) == true } == true })
    }

    override fun generate(builder: ViewSearchBuilder): Optional<MutableList<SkyblockForgeDisplay>> =
        if (builder.hasEntrySearch) Optional.empty() else Optional.of(buildDisplays { true })

    private fun buildDisplays(filter: (NEUForgeRecipe) -> Boolean): MutableList<SkyblockForgeDisplay> {
        val data = NeuRepoManager.instance.repositoryData ?: return mutableListOf()
        return data.forgeRecipes.filter(filter).mapNotNullTo(mutableListOf()) { toDisplay(data.repository, it) }
    }

    private fun toDisplay(repository: NEURepository, recipe: NEUForgeRecipe): SkyblockForgeDisplay? {
        val inputs = repository.resolveIngredients(recipe.inputs)
        if (inputs.isEmpty()) return null
        val output = recipe.outputStack?.let(repository::resolveStack) ?: return null
        return SkyblockForgeDisplay(recipe, inputs, listOf(skyblockIngredient(output)))
    }
}
