package SkyblockItems.Rei

import io.github.moulberry.repo.NEURepository
import io.github.moulberry.repo.data.NEUIngredient
import java.util.Optional
import me.shedaniel.rei.api.client.view.ViewSearchBuilder
import me.shedaniel.rei.api.common.entry.EntryIngredient
import me.shedaniel.rei.api.common.entry.EntryStack
import SkyblockItems.Repo.PetAcquisitionStore
import SkyblockItems.Repo.SkyblockItemResolver
import net.minecraft.world.item.ItemStack

internal val ViewSearchBuilder.hasEntrySearch: Boolean
    get() = recipesFor.isNotEmpty() || usagesFor.isNotEmpty()

internal fun <T> nonEmpty(list: MutableList<T>): Optional<MutableList<T>> =
    Optional.ofNullable(list.takeIf { it.isNotEmpty() })

internal fun EntryStack<*>.acquisitionId(method: PetAcquisitionStore.Method): String? {
    val id = SkyblockItemEntryDefinition.getSkyblockId(this) ?: return null
    return id.takeIf { !PetAcquisitionStore.isClassified(it) || PetAcquisitionStore.hasMethod(it, method) }
}

internal fun sameBaseItemId(first: String, second: String?): Boolean =
    second != null && PetAcquisitionStore.baseId(first).equals(PetAcquisitionStore.baseId(second), ignoreCase = true)

internal fun NEUIngredient.matchesBaseItemId(id: String): Boolean =
    !SkyblockItemResolver.isEmptySlot(this) && sameBaseItemId(id, itemId)

internal fun skyblockIngredient(stack: ItemStack): EntryIngredient =
    EntryIngredient.of(EntryStack.of(SkyblockItemEntryDefinition.TYPE, stack))

internal fun NEURepository.resolveStack(ingredient: NEUIngredient): ItemStack? =
    SkyblockItemResolver.resolve(this, ingredient).takeUnless { it.isEmpty }

internal fun NEURepository.resolveStack(ingredient: String): ItemStack? =
    resolveStack(NEUIngredient.fromString(ingredient))

internal fun NEURepository.resolveIngredients(ingredients: Iterable<NEUIngredient?>?): List<EntryIngredient> =
    (ingredients ?: emptyList()).mapNotNull { ingredient ->
        ingredient?.takeUnless(SkyblockItemResolver::isEmptySlot)?.let(::resolveStack)?.let(::skyblockIngredient)
    }
