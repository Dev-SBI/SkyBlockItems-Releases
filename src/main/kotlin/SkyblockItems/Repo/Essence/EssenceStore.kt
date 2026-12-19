package SkyblockItems.Repo.Essence

import com.google.gson.JsonObject
import com.google.gson.JsonParser
import java.nio.file.Files
import java.nio.file.Path
import org.apache.logging.log4j.LogManager

object EssenceStore {
    private val LOGGER = LogManager.getLogger("SkyBlockItems/Essence")

    private class Snapshot(
        val recipes: List<EssenceUpgradeRecipe> = emptyList(),
        val byItem: Map<String, List<EssenceUpgradeRecipe>> = emptyMap(),
    )

    @Volatile
    private var snapshot = Snapshot()

    val recipes: List<EssenceUpgradeRecipe> get() = snapshot.recipes

    fun getForItem(skyblockId: String?): List<EssenceUpgradeRecipe> = snapshot.byItem[skyblockId].orEmpty()

    fun invalidate() {
        snapshot = Snapshot()
    }

    fun reload(repoDir: Path) {
        val file = repoDir.resolve("constants/essencecosts.json")
        if (!Files.isRegularFile(file)) return
        try {
            val recipes = readCostsFile(file)
            snapshot = Snapshot(recipes, recipes.groupBy { it.itemSkyblockId })
            LOGGER.info("Loaded {} essence upgrade steps from the item repo.", recipes.size)
        } catch (e: Exception) {
            LOGGER.warn("Failed to load essence upgrade data from the item repo - essence upgrade displays will be unavailable until this succeeds.", e)
        }
    }

    private fun readCostsFile(file: Path): List<EssenceUpgradeRecipe> {
        val root = Files.newBufferedReader(file).use { JsonParser.parseReader(it).asJsonObject }
        val byItem = root.objectOrNull("costs") ?: root
        val recipes = mutableListOf<EssenceUpgradeRecipe>()
        for ((itemId, entry) in byItem.entrySet()) {
            if (!entry.isJsonObject) continue
            val itemCosts = entry.asJsonObject
            val type = itemCosts.get("type")?.takeIf { it.isJsonPrimitive }?.asString ?: continue
            val extraItems = itemCosts.objectOrNull("items")
            for ((key, value) in itemCosts.entrySet()) {
                val stars = key.trim().toIntOrNull() ?: continue
                if (stars < 0 || !value.isJsonPrimitive) continue
                val cost = value.asInt
                val extras = extraItems?.get(key)?.takeIf { it.isJsonArray }?.asJsonArray
                    ?.map { it.asString }.orEmpty()
                recipes.add(EssenceUpgradeRecipe(itemId, stars, type, cost, extras))
            }
        }
        return recipes
    }

    private fun JsonObject.objectOrNull(key: String): JsonObject? =
        get(key)?.takeIf { it.isJsonObject }?.asJsonObject
}
