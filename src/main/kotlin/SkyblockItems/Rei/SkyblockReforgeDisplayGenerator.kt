package SkyblockItems.Rei

import java.util.Optional
import me.shedaniel.rei.api.client.registry.display.DynamicDisplayGenerator
import me.shedaniel.rei.api.client.view.ViewSearchBuilder
import me.shedaniel.rei.api.common.entry.EntryStack
import SkyblockItems.Repo.NeuRepoManager
import SkyblockItems.Repo.Reforge.ReforgeStore

object SkyblockReforgeDisplayGenerator : DynamicDisplayGenerator<SkyblockReforgeDisplay> {
    override fun getRecipeFor(entry: EntryStack<*>): Optional<MutableList<SkyblockReforgeDisplay>> = lookup(entry)

    override fun getUsageFor(entry: EntryStack<*>): Optional<MutableList<SkyblockReforgeDisplay>> = lookup(entry)

    override fun generate(builder: ViewSearchBuilder): Optional<MutableList<SkyblockReforgeDisplay>> {
        if (builder.hasEntrySearch) return Optional.empty()
        if (NeuRepoManager.instance.loadedRepository == null) return Optional.empty()
        return Optional.of(ReforgeStore.reforges
            .filter { it.reforgeStoneId == null }
            .map { SkyblockReforgeDisplay(it) }
            .toMutableList())
    }

    private fun lookup(entry: EntryStack<*>): Optional<MutableList<SkyblockReforgeDisplay>> {
        val skyblockId = SkyblockItemEntryDefinition.getSkyblockId(entry) ?: return Optional.empty()
        val repository = NeuRepoManager.instance.loadedRepository ?: return Optional.empty()
        val matches = ReforgeLookupSupport.matchesFor(skyblockId).filter { it.reforgeStoneId == null }
        if (matches.isEmpty()) {
            return Optional.empty()
        }
        val highlightRarities = ReforgeLookupSupport.highlightRaritiesFor(repository, skyblockId)
        return Optional.of(matches.map { SkyblockReforgeDisplay(it, highlightRarities) }.toMutableList())
    }
}
