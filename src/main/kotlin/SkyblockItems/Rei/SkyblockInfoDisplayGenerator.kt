package SkyblockItems.Rei

import java.util.Optional
import me.shedaniel.rei.api.client.registry.display.DynamicDisplayGenerator
import me.shedaniel.rei.api.common.entry.EntryIngredient
import me.shedaniel.rei.api.common.entry.EntryStack
import SkyblockItems.Repo.SkyblockWikiManager

object SkyblockInfoDisplayGenerator : DynamicDisplayGenerator<SkyblockInfoDisplay> {
    override fun getRecipeFor(entry: EntryStack<*>): Optional<MutableList<SkyblockInfoDisplay>> = create(entry)

    override fun getUsageFor(entry: EntryStack<*>): Optional<MutableList<SkyblockInfoDisplay>> = create(entry)

    private fun create(entry: EntryStack<*>): Optional<MutableList<SkyblockInfoDisplay>> {
        val id = SkyblockItemEntryDefinition.getSkyblockId(entry) ?: return Optional.empty()
        if (SkyblockWikiManager.getWikiUrl(id) == null) return Optional.empty()
        return Optional.of(mutableListOf(SkyblockInfoDisplay(EntryIngredient.of(entry))))
    }
}
