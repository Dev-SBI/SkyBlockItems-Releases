package SkyblockItems.Planning

import com.google.gson.JsonObject
import com.google.gson.JsonParser
import io.github.moulberry.repo.NEURepository
import io.github.moulberry.repo.data.NEUIngredient
import java.nio.file.Path
import java.util.concurrent.CompletableFuture
import kotlin.io.path.bufferedReader
import kotlin.io.path.isRegularFile
import kotlin.math.ceil
import SkyblockItems.Config.ModPaths
import SkyblockItems.Rei.SkyblockItemUpgradeDisplayGenerator
import SkyblockItems.Repo.HypixelSkinManager
import SkyblockItems.Repo.LegacyTextParser
import SkyblockItems.Repo.NeuRepoManager
import SkyblockItems.Repo.SkyblockItemResolver
import SkyblockItems.Repo.Essence.EssenceStore
import org.apache.logging.log4j.LogManager

object PlanningCatalog {
    class Item(val id: String, val name: String, val category: String) {
        val searchText = "$name $id".lowercase()
    }

    data class Recipe(val kind: String, val outputCount: Double, val materials: Map<String, Double>) {
        fun forQuantity(quantity: Double): Map<String, Double> {
            val batches = ceil(quantity / outputCount)
            return materials.mapValues { it.value * batches }
        }
    }

    class Slot(val id: String, val types: List<String>, val unlock: Map<String, Double>)

    class Snapshot(
        val repository: NEURepository,
        val items: List<Item>,
        val recipes: Map<String, List<Recipe>>,
        val miningItems: Set<String>,
        val slots: Map<String, List<Slot>>,
        val coatings: Set<String>,
        val removalCosts: Map<String, Double>
    ) {
        private val byId = items.associateBy { it.id }

        fun item(id: String): Item? = byId[id]
        fun name(id: String): String = if (id == "SKYBLOCK_COIN") "Coins" else item(id)?.name ?: id.replace('_', ' ')
    }

    private val logger = LogManager.getLogger("SkyBlockItems/Planner")
    private val categoryPattern = Regex("\\b(HELMET|CHESTPLATE|LEGGINGS|BOOTS|NECKLACE|CLOAK|BELT|GLOVES|BRACELET|DRILL|PICKAXE)\\b")
    private val miningNames = listOf("pickaxe", "sorrow", "glacite")
    private var source: NeuRepoManager.RepositoryData? = null
    private var loading: CompletableFuture<Snapshot?>? = null

    fun current(): Snapshot? {
        val manager = NeuRepoManager.instance
        val data = manager.repositoryData ?: return null
        if (source !== data) {
            source = data
            loading = CompletableFuture.supplyAsync<Snapshot?> { load(data, manager.repoDir) }.exceptionally { error ->
                logger.warn("Could not prepare shopping and upgrade data", error)
                null
            }
        }
        return loading?.getNow(null)
    }

    private fun load(data: NeuRepoManager.RepositoryData, repoDir: Path): Snapshot {
        val repository = data.repository
        HypixelSkinManager.ensureLoaded().join()
        val items = repository.items.items.values.map { item ->
            val name = LegacyTextParser.parseLegacyText(item.displayName).string
            val category = HypixelSkinManager.getCategory(item.skyblockItemId) ?: run {
                val lore = item.lore.orEmpty().asReversed().joinToString(" ") { LegacyTextParser.parseLegacyText(it).string }
                categoryPattern.find(lore)?.value.orEmpty()
            }
            Item(item.skyblockItemId, name, category)
        }.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.name })
        val recipes = recipes(data)
        val coatings = SkyblockItemUpgradeDisplayGenerator.getRecipes(repository)
            .filter { it.upgradeItemId == "DIVAN_POWDER_COATING" }.map { it.inputItemId }.toSet()
        val miningStats = ModPaths.configDir.resolve("hypixel-items.json").readJson()?.getAsJsonArray("items")
            ?.mapNotNull { element ->
                val item = element.asJsonObject
                val stats = item.getAsJsonObject("stats")
                if (stats?.keySet()?.any { it.startsWith("mining_", ignoreCase = true) } == true) item.get("id").asString else null
            }.orEmpty().toSet()
        val mining = items.filter { item ->
            val id = item.id
            id in miningStats || id in coatings || EssenceStore.getForItem(id).any { it.essenceType.equals("MITHRIL", ignoreCase = true) } ||
                id.startsWith("ARMOR_OF_YOG_") || id.startsWith("MINERAL_") || id.startsWith("REFINED_MINERAL_") ||
                id == "GEMSTONE_GAUNTLET" || item.name.lowercase().let { name -> miningNames.any { it in name } }
        }.map { it.id }.toSet()
        val slots = repoDir.resolve("constants/gemstonecosts.json").readJson()?.entrySet()?.associate { (id, entry) ->
            id to entry.asJsonObject.entrySet().map { (slot, costs) ->
                val type = slot.substringBeforeLast('_')
                val types = when (type) {
                    "MINING" -> listOf("AMBER", "JADE", "TOPAZ")
                    "UNIVERSAL" -> listOf("AMBER", "JADE", "TOPAZ", "RUBY", "SAPPHIRE", "AMETHYST", "JASPER", "OPAL", "ONYX", "AQUAMARINE", "CITRINE", "PERIDOT")
                    "COMBAT", "OFFENSIVE", "DEFENSIVE" -> emptyList()
                    else -> listOf(type)
                }
                Slot(slot, types, ingredients(costs.asJsonArray.map { NEUIngredient.fromString(it.asString) }))
            }
        }.orEmpty()
        val removal = repoDir.resolve("constants/gemstones.json").readJson()?.getAsJsonObject("removalCosts")
            ?.entrySet()?.associate { (grade, coins) -> grade to coins.asDouble }.orEmpty()
        return Snapshot(repository, items, recipes, mining, slots, coatings, removal)
    }

    private fun recipes(data: NeuRepoManager.RepositoryData): Map<String, List<Recipe>> {
        val recipes = linkedMapOf<String, MutableList<Recipe>>()

        fun add(kind: String, output: NEUIngredient, inputs: Collection<NEUIngredient>) {
            if (SkyblockItemResolver.isEmptySlot(output)) return
            recipes.getOrPut(output.itemId, ::mutableListOf)
                .add(Recipe(kind, output.amount.coerceAtLeast(1.0), ingredients(inputs)))
        }

        data.craftingRecipes.forEach { add("Craft", it.output, it.inputs.asList()) }
        data.forgeRecipes.forEach { add("Forge", it.outputStack, it.inputs) }
        return recipes.mapValues { it.value.distinct() }
    }

    private fun Path.readJson(): JsonObject? =
        if (isRegularFile()) bufferedReader().use { JsonParser.parseReader(it).asJsonObject } else null

    fun ingredients(inputs: Collection<NEUIngredient>): Map<String, Double> = buildMap {
        for (input in inputs) {
            if (SkyblockItemResolver.isEmptySlot(input)) continue
            val amount = input.amount
            if (amount.isFinite() && amount > 0) merge(input.itemId, amount, Double::plus)
        }
    }
}
