package SkyblockItems.Rei

import io.github.moulberry.repo.NEURepository
import java.util.Optional
import me.shedaniel.rei.api.client.registry.display.DynamicDisplayGenerator
import me.shedaniel.rei.api.client.view.ViewSearchBuilder
import me.shedaniel.rei.api.common.entry.EntryStack
import SkyblockItems.Repo.NeuRepoManager
import SkyblockItems.Repo.Reforge.ReforgeData
import SkyblockItems.Repo.Reforge.ReforgeStore

object SkyblockReforgeStoneDisplayGenerator : DynamicDisplayGenerator<SkyblockReforgeStoneDisplay> {
    override fun getRecipeFor(entry: EntryStack<*>): Optional<MutableList<SkyblockReforgeStoneDisplay>> = lookup(entry)

    override fun getUsageFor(entry: EntryStack<*>): Optional<MutableList<SkyblockReforgeStoneDisplay>> = lookup(entry)

    override fun generate(builder: ViewSearchBuilder): Optional<MutableList<SkyblockReforgeStoneDisplay>> {
        if (builder.hasEntrySearch) return Optional.empty()
        val repository = NeuRepoManager.instance.loadedRepository ?: return Optional.empty()
        return Optional.of(ReforgeStore.reforges
            .mapNotNull { toDisplay(repository, it) }
            .toMutableList())
    }

    private fun lookup(entry: EntryStack<*>): Optional<MutableList<SkyblockReforgeStoneDisplay>> {
        val skyblockId = SkyblockItemEntryDefinition.getSkyblockId(entry) ?: return Optional.empty()
        val repository = NeuRepoManager.instance.loadedRepository ?: return Optional.empty()
        val matches = ReforgeLookupSupport.matchesFor(skyblockId).filter { it.reforgeStoneId != null }
        if (matches.isEmpty()) {
            return Optional.empty()
        }
        val highlightRarities = ReforgeLookupSupport.highlightRaritiesFor(repository, skyblockId)
        return Optional.of(matches.mapNotNull { toDisplay(repository, it, highlightRarities) }.toMutableList())
    }

    private fun toDisplay(repository: NEURepository, reforge: ReforgeData, highlightRarities: List<String> = emptyList()): SkyblockReforgeStoneDisplay? {
        val stoneId = reforge.reforgeStoneId ?: return null
        val stone = repository.resolveStack("$stoneId:1") ?: return null
        return SkyblockReforgeStoneDisplay(reforge, listOf(skyblockIngredient(stone)), highlightRarities)
    }
}
