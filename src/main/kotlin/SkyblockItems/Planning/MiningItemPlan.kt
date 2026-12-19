package SkyblockItems.Planning

import io.github.moulberry.repo.data.NEUIngredient
import io.github.moulberry.repo.data.NEUItem
import SkyblockItems.Rei.ReforgeLookupSupport
import SkyblockItems.Repo.ItemRarityResolver
import SkyblockItems.Repo.SkyblockItemResolver
import SkyblockItems.Repo.Essence.EssenceStore
import net.minecraft.core.component.DataComponents
import net.minecraft.nbt.CompoundTag
import net.minecraft.world.item.ItemStack
import kotlin.jvm.optionals.getOrNull

class MiningItemPlan(val itemId: String, val data: PlanningCatalog.Snapshot, owned: ItemStack?) {
    data class Choice(val value: String, val label: String, val iconId: String? = null)

    class Option(
        val label: String,
        val choices: List<Choice>,
        initial: String,
        private val monotonic: Boolean = false,
        private val canRemove: Boolean = true,
        private val cost: (String, String) -> Map<String, Double>
    ) {
        var current = choices.indexOfFirst { it.value == initial }.coerceAtLeast(0)
            private set
        var target = current

        fun updateCurrent(index: Int) {
            val followedCurrent = current == target
            current = index
            if (followedCurrent || !canTarget(target)) target = current
        }

        fun targets() = choices.filterIndexed { index, _ -> canTarget(index) }

        fun materials() = cost(choices[current].value, choices[target].value)

        private fun canTarget(index: Int) =
            (!monotonic || index >= current) && (canRemove || current == 0 || index > 0)
    }

    private val repoItem: NEUItem? = data.repository.items.getItemBySkyblockId(itemId)
    val name = data.name(itemId)
    val stack = owned?.copy() ?: SkyblockItemResolver.resolveItemStack(repoItem, itemId)
    var includeBase = owned == null
    private val attributes = attributes(owned ?: ItemStack.EMPTY)
    private val rarity = ItemRarityResolver.getRarity(repoItem)
    private val upgradedRarity = rarity?.let(ItemRarityResolver::oneTierUp)
    private val recombobulator = upgradedRarity?.let {
        toggleOption("Recombobulator", "Not recombobulated", "Recombobulated", "RECOMBOBULATOR_3000",
            attributes.getIntOr("rarity_upgrades", 0) > 0)
    }

    val options = buildList {
        recombobulator?.let(::add)
        reforgeOption()?.let(::add)
        starOption()?.let(::add)
        if (itemId in data.coatings) {
            add(toggleOption("Powder coating", "No coating", "Divan's Powder Coating", "DIVAN_POWDER_COATING",
                attributes.getIntOr("divan_powder_coating", 0) > 0))
        }
        addAll(gemstoneOptions())
        if (data.item(itemId)?.category == "DRILL") {
            add(drillPart("Fuel tank", "drill_part_fuel_tank") { it.endsWith("_FUEL_TANK") })
            add(drillPart("Drill engine", "drill_part_engine") { it.endsWith("_DRILL_ENGINE") })
            add(drillPart("Upgrade module", "drill_part_upgrade_module") { it.startsWith("GOBLIN_OMELETTE") })
        }
    }

    private fun toggleOption(label: String, off: String, on: String, material: String, installed: Boolean): Option =
        Option(label, listOf(Choice("none", off), Choice("yes", on, material)), if (installed) "yes" else "none", monotonic = true) { from, to ->
            if (from != to && to == "yes") mapOf(material to 1.0) else emptyMap()
        }

    private fun reforgeOption(): Option? {
        val reforges = ReforgeLookupSupport.matchesFor(itemId)
            .filter { it.reforgeStoneId != null && rarity != null && it.costFor(rarity) != null }
            .distinctBy { it.reforgeId }
        val modifier = attributes.getStringOr("modifier", "none").lowercase()
        if (reforges.isEmpty() && modifier == "none") return null
        val choices = buildList {
            add(Choice("none", "No reforge"))
            reforges.mapTo(this) { Choice(it.reforgeId.lowercase(), it.reforgeName, it.reforgeStoneId) }
            if (modifier != "none" && none { it.value == modifier }) add(Choice(modifier, modifier.replace('_', ' ')))
        }
        return Option("Reforge", choices, modifier, canRemove = false) { from, to ->
            if (from == to) return@Option emptyMap()
            val reforge = reforges.firstOrNull { it.reforgeId.equals(to, ignoreCase = true) }
            val stone = reforge?.reforgeStoneId ?: return@Option emptyMap()
            val targetRarity = if (recombobulator?.target == 1) upgradedRarity else rarity
            buildMap {
                put(stone, 1.0)
                if (targetRarity != null) reforge.costFor(targetRarity)?.let { put("SKYBLOCK_COIN", it) }
            }
        }
    }

    private fun starOption(): Option? {
        val stars = EssenceStore.getForItem(itemId).filter { it.starCountAfter > 0 }.sortedBy { it.starCountAfter }
        val currentStars = attributes.getIntOr("upgrade_level", attributes.getIntOr("dungeon_item_level", 0))
        if (stars.isEmpty() && currentStars <= 0) return null
        val levels = (listOf(0, currentStars) + stars.map { it.starCountAfter }).distinct().sorted()
        val choices = levels.map { Choice(it.toString(), "$it stars", if (it == 0) null else "NETHER_STAR") }
        return Option("Stars", choices, currentStars.toString(), monotonic = true) { from, to ->
            val fromLevel = from.toInt()
            val toLevel = to.toInt()
            buildMap {
                for (step in stars) {
                    if (step.starCountAfter <= fromLevel || step.starCountAfter > toLevel) continue
                    merge(step.essenceSkyblockId, step.essenceCost.toDouble(), Double::plus)
                    addMaterials(PlanningCatalog.ingredients(step.extraItemIds.map(NEUIngredient::fromString)))
                }
            }
        }
    }

    private fun gemstoneOptions(): List<Option> {
        val gems = attributes.getCompoundOrEmpty("gems")
        val unlocked = gems.getListOrEmpty("unlocked_slots").mapNotNull { it.asString().getOrNull() }.toSet()
        val grades = listOf("ROUGH", "FLAWED", "FINE", "FLAWLESS", "PERFECT")
        return data.slots[itemId].orEmpty().map { slot ->
            val ids = slot.types.flatMap { type -> grades.map { "${it}_${type}_GEM" } }
                .filter { data.repository.items.getItemBySkyblockId(it) != null }
            val choices = listOf(Choice("locked", "Locked"), Choice("empty", "Unlocked, no gemstone", "GEMSTONE_CHAMBER")) +
                ids.map { Choice(it, data.name(it), it) }
            val quality = (gems.getString(slot.id).getOrNull() ?: gems.getCompoundOrEmpty(slot.id).getStringOr("quality", "")).uppercase()
            val type = gems.getStringOr("${slot.id}_gem", slot.id.substringBeforeLast('_')).uppercase()
            val installed = "${quality}_${type}_GEM"
            val initial = when {
                installed in ids -> installed
                slot.id in unlocked || slot.unlock.isEmpty() || quality.isNotEmpty() -> "empty"
                else -> "locked"
            }
            Option(slot.id.lowercase().replace('_', ' '), choices, initial, canRemove = false) { from, to ->
                if (from == to) return@Option emptyMap()
                buildMap {
                    if (from == "locked") putAll(slot.unlock)
                    if (from in ids) {
                        data.removalCosts[from.substringBefore('_')]?.let { merge("SKYBLOCK_COIN", it, Double::plus) }
                    }
                    if (to in ids) merge(to, 1.0, Double::plus)
                }
            }
        }
    }

    private fun drillPart(label: String, key: String, accepts: (String) -> Boolean): Option {
        val installed = attributes.getStringOr(key, "none").uppercase().let { if (it == "NONE") "none" else it }
        val ids = data.items.map { it.id }.filter(accepts).toMutableList()
        if (installed != "none" && installed !in ids) ids.add(installed)
        val choices = listOf(Choice("none", "Not installed")) + ids.map { Choice(it, data.name(it), it) }
        return Option(label, choices, installed) { from, to ->
            if (from == to) return@Option emptyMap()
            buildMap {
                if (from != "none") put("SKYBLOCK_COIN", 9999.0)
                if (to != "none") put(to, 1.0)
            }
        }
    }

    fun materials(): Map<String, Double> = buildMap {
        if (includeBase) put(itemId, 1.0)
        options.forEach { addMaterials(it.materials()) }
    }.filterValues { it > 0 }

    companion object {
        fun attributes(stack: ItemStack): CompoundTag {
            val tag = stack.get(DataComponents.CUSTOM_DATA)?.copyTag() ?: return CompoundTag()
            return tag.getCompound("ExtraAttributes").orElse(tag)
        }
    }
}

internal fun MutableMap<String, Double>.addMaterials(materials: Map<String, Double>) {
    for ((id, amount) in materials) merge(id, amount, Double::plus)
}
