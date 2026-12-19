package SkyblockItems.Rei

import io.github.moulberry.repo.NEURepository
import io.github.moulberry.repo.data.NEUCraftingRecipe
import io.github.moulberry.repo.data.NEUIngredient
import java.util.Optional
import me.shedaniel.rei.api.client.registry.display.DynamicDisplayGenerator
import me.shedaniel.rei.api.client.view.ViewSearchBuilder
import me.shedaniel.rei.api.common.entry.EntryIngredient
import me.shedaniel.rei.api.common.entry.EntryStack
import SkyblockItems.Repo.NeuRepoManager
import SkyblockItems.Repo.PetAcquisitionStore
import SkyblockItems.Repo.SkyblockItemResolver

object SkyblockCraftingDisplayGenerator : DynamicDisplayGenerator<SkyblockCraftingDisplay> {
    override fun getRecipeFor(entry: EntryStack<*>): Optional<MutableList<SkyblockCraftingDisplay>> {
        val skyblockId = entry.acquisitionId(PetAcquisitionStore.Method.CRAFT) ?: return Optional.empty()
        return nonEmpty(buildDisplays { matches(it.output, skyblockId) })
    }

    override fun getUsageFor(entry: EntryStack<*>): Optional<MutableList<SkyblockCraftingDisplay>> {
        val skyblockId = entry.acquisitionId(PetAcquisitionStore.Method.CRAFT) ?: return Optional.empty()
        return nonEmpty(buildDisplays { recipe -> recipe.inputs?.any { matches(it, skyblockId) } == true })
    }

    override fun generate(builder: ViewSearchBuilder): Optional<MutableList<SkyblockCraftingDisplay>> =
        if (builder.hasEntrySearch) Optional.empty() else Optional.of(buildDisplays { true })

    private fun matches(ingredient: NEUIngredient?, skyblockId: String): Boolean =
        ingredient != null && !SkyblockItemResolver.isEmptySlot(ingredient) && skyblockId == ingredient.itemId

    private fun buildDisplays(filter: (NEUCraftingRecipe) -> Boolean): MutableList<SkyblockCraftingDisplay> {
        val data = NeuRepoManager.instance.repositoryData ?: return mutableListOf()
        return data.craftingRecipes.filter(filter).mapNotNullTo(mutableListOf()) { toDisplay(data.repository, it) }
    }

    private fun toDisplay(repository: NEURepository, recipe: NEUCraftingRecipe): SkyblockCraftingDisplay? {
        val inputs = recipe.inputs ?: return null
        val costs = mutableListOf<RecipeCostTooltip.Cost>()
        val entries = List(9) { index ->
            val ingredient = inputs.getOrNull(index)
            if (ingredient == null || SkyblockItemResolver.isEmptySlot(ingredient)) {
                return@List EntryIngredient.empty()
            }
            val itemId = ingredient.itemId
            val stack = repository.resolveStack(ingredient)
            val priceStack = SkyblockItemResolver.resolveItemStack(repository.items.getItemBySkyblockId(itemId), itemId)
            costs.add(RecipeCostTooltip.Cost(SkyblockPriceTooltipHandler.priceLookupIds(itemId, priceStack), ingredient.amount))
            stack?.let(::skyblockIngredient) ?: EntryIngredient.empty()
        }
        val output = recipe.output?.let(repository::resolveStack) ?: return null
        return SkyblockCraftingDisplay(entries, listOf(skyblockIngredient(output)), costs)
    }
}
