package SkyblockItems.Rei

import io.github.moulberry.repo.NEURepository
import io.github.moulberry.repo.data.NEUIngredient
import io.github.moulberry.repo.data.NEUMobDropRecipe
import java.util.Optional
import me.shedaniel.rei.api.client.registry.display.DynamicDisplayGenerator
import me.shedaniel.rei.api.client.view.ViewSearchBuilder
import me.shedaniel.rei.api.common.entry.EntryStack
import SkyblockItems.Repo.DungeonRewards
import SkyblockItems.Repo.NeuRepoManager
import SkyblockItems.Repo.PetAcquisitionStore
import SkyblockItems.Repo.PetStatResolver
import SkyblockItems.Repo.SkyblockItemResolver
import net.minecraft.ChatFormatting
import net.minecraft.core.component.DataComponents
import net.minecraft.network.chat.Component
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.component.ItemLore

object SkyblockMobDropDisplayGenerator : DynamicDisplayGenerator<SkyblockMobDropDisplay> {
    override fun getRecipeFor(entry: EntryStack<*>): Optional<MutableList<SkyblockMobDropDisplay>> = findSources(entry, false)

    override fun getUsageFor(entry: EntryStack<*>): Optional<MutableList<SkyblockMobDropDisplay>> = findSources(entry, true)

    private fun findSources(entry: EntryStack<*>, usage: Boolean): Optional<MutableList<SkyblockMobDropDisplay>> {
        val skyblockId = entry.acquisitionId(PetAcquisitionStore.Method.DROP) ?: return Optional.empty()
        val data = NeuRepoManager.instance.repositoryData ?: return Optional.empty()
        val item = data.repository.items.items[skyblockId]
        val book = item?.minecraftItemId == "minecraft:enchanted_book"
        val pet = !book && item?.let { PetStatResolver.identifyPet(it.nbttag) } != null
        val displays = mutableListOf<SkyblockMobDropDisplay>()
        for (recipe in data.mobDropRecipes) {
            val drops = recipe.drops ?: continue
            val dungeon = DungeonRewards.floor(recipe) != null
            if (usage && !dungeon) {
                continue
            }
            val bossMatches = dungeon && skyblockId == recipe.dropsFrom?.skyblockItemId
            val dropMatches = (!usage || book) && drops.any { drop ->
                val dropItem = drop.dropItem
                dropItem != null && !SkyblockItemResolver.isEmptySlot(dropItem) && sameSkyblockItemId(skyblockId, dropItem.itemId, pet)
            }
            if (bossMatches || dropMatches) {
                toDisplay(data.repository, recipe)?.let { displays.add(it) }
            }
        }
        return nonEmpty(displays)
    }

    override fun generate(builder: ViewSearchBuilder): Optional<MutableList<SkyblockMobDropDisplay>> {
        if (builder.hasEntrySearch) return Optional.empty()
        val data = NeuRepoManager.instance.repositoryData ?: return Optional.empty()
        return Optional.of(data.mobDropRecipes.mapNotNullTo(mutableListOf()) { toDisplay(data.repository, it) })
    }

    fun sameSkyblockItemId(first: String, second: String?, pet: Boolean): Boolean {
        if (second == null) return false
        return first == second || (pet && first.substringBefore(';') == second.substringBefore(';'))
    }

    private fun toDisplay(repository: NEURepository, recipe: NEUMobDropRecipe): SkyblockMobDropDisplay? {
        val drops = recipe.drops ?: return null
        val floor = DungeonRewards.floor(recipe)
        val visibleDrops = drops.mapNotNull { drop ->
            val item = drop.dropItem ?: return@mapNotNull null
            if (SkyblockItemResolver.isEmptySlot(item)) return@mapNotNull null
            if (floor != null && !DungeonRewards.isVisibleDrop(repository.items.items[item.itemId], drop, drops)) {
                return@mapNotNull null
            }
            val stack = repository.resolveStack(item) ?: return@mapNotNull null
            val chance = drop.chance
            val extra = drop.extra
            if (floor != null && floor.number < 5 && DungeonRewards.chest(extra) == "Bedrock Chest") {
                return@mapNotNull null
            }
            addDropLore(stack, floor, chance, extra)
            SkyblockMobDropDisplay.Drop(skyblockIngredient(stack), chance, extra)
        }
        if (visibleDrops.isEmpty()) return null
        val input = floor?.let { repository.resolveStack(NEUIngredient.fromItem(recipe.dropsFrom, 1)) }
        return SkyblockMobDropDisplay(recipe, listOfNotNull(input?.let(::skyblockIngredient)), visibleDrops)
    }

    private fun addDropLore(stack: ItemStack, floor: DungeonRewards.Floor?, chance: String?, extra: List<String>?) {
        val chanceLine = "Drop Chance: ${chance ?: "Unknown"}"
        when {
            floor != null -> addLore(stack, "Dungeon Reward", listOf(floor.title) + extra.orEmpty() + chanceLine)
            chance != null -> addLore(stack, null, listOf(chanceLine))
            !extra.isNullOrEmpty() -> addLore(stack, "Hunting Drop", extra)
        }
    }

    private fun addLore(stack: ItemStack, heading: String?, lines: List<String>) {
        val combined = buildList<Component> {
            stack.get(DataComponents.LORE)?.let { addAll(it.lines()) }
            add(Component.empty())
            heading?.let { add(Component.literal(it).withStyle { style -> style.withColor(ChatFormatting.GOLD).withBold(true) }) }
            lines.forEach { add(Component.literal(it).withStyle(ChatFormatting.GRAY)) }
        }
        stack.set(DataComponents.LORE, ItemLore(combined))
    }
}
