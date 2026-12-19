package SkyblockItems.Repo.Reforge

import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import java.nio.file.Files
import java.nio.file.Path
import SkyblockItems.Repo.Reforge.ReforgeData.AllowsInternalName
import SkyblockItems.Repo.Reforge.ReforgeData.AllowsItemType
import SkyblockItems.Repo.Reforge.ReforgeData.AllowsVanillaId
import SkyblockItems.Repo.Reforge.ReforgeData.EligibilityFilter
import org.apache.logging.log4j.LogManager

object ReforgeStore {
    private val LOGGER = LogManager.getLogger("SkyBlockItems/Reforge")

    private class Snapshot(
        val reforges: List<ReforgeData> = emptyList(),
        val byStone: Map<String, ReforgeData> = emptyMap(),
        val byName: Map<String, List<ReforgeData>> = emptyMap(),
        val byType: Map<String, List<ReforgeData>> = emptyMap(),
    )

    @Volatile
    private var snapshot = Snapshot()

    val reforges: List<ReforgeData> get() = snapshot.reforges

    fun getByReforgeStone(skyblockId: String?): ReforgeData? = snapshot.byStone[skyblockId]

    fun getMatches(skyblockId: String, itemTypes: List<String>): Set<ReforgeData> {
        val current = snapshot
        return buildSet {
            current.byStone[skyblockId]?.let { add(it) }
            addAll(current.byName[skyblockId].orEmpty())
            for (type in itemTypes) addAll(current.byType[type].orEmpty())
        }
    }

    fun invalidate() {
        snapshot = Snapshot()
    }

    fun reload(repoDir: Path) {
        try {
            val basic = readReforgeFile(repoDir.resolve("constants/reforges.json"))
            val stones = readReforgeFile(repoDir.resolve("constants/reforgestones.json"))
            val reforges = basic + stones
            val byStone = mutableMapOf<String, ReforgeData>()
            val byName = mutableMapOf<String, MutableList<ReforgeData>>()
            val byType = mutableMapOf<String, MutableList<ReforgeData>>()
            for (reforge in reforges) {
                reforge.reforgeStoneId?.let { byStone[it] = reforge }
                for (filter in reforge.eligibleItems) {
                    when (filter) {
                        is AllowsInternalName -> byName.getOrPut(filter.internalName) { mutableListOf() }.add(reforge)
                        is AllowsItemType -> byType.getOrPut(filter.itemType.uppercase()) { mutableListOf() }.add(reforge)
                        is AllowsVanillaId -> continue
                    }
                }
            }
            snapshot = Snapshot(reforges, byStone, byName, byType)
            LOGGER.info("Loaded {} reforges ({} basic, {} reforge-stone; {} distinct item types indexed) from the item repo.", reforges.size, basic.size, stones.size, byType.size)
        } catch (e: Exception) {
            LOGGER.warn("Failed to load reforge data from the item repo - reforge displays will be unavailable until this succeeds.", e)
        }
    }

    private fun readReforgeFile(file: Path): List<ReforgeData> {
        if (!Files.isRegularFile(file)) return emptyList()
        val root = Files.newBufferedReader(file).use { JsonParser.parseReader(it).asJsonObject }
        return root.entrySet().mapNotNull { (_, value) ->
            if (value.isJsonObject) parseReforge(value.asJsonObject) else null
        }
    }

    private fun parseReforge(json: JsonObject): ReforgeData? {
        val reforgeName = json.string("reforgeName") ?: return null
        val reforgeId = json.string("nbtModifier") ?: reforgeName.lowercase()
        val eligible = parseEligibility(json.get("itemTypes")) + parseEligibility(json.get("allowOn"))
        val costs = parseRarityMapped(json.get("reforgeCosts"), JsonElement::getAsDouble)
        val abilities = parseRarityMapped(json.get("reforgeAbility"), JsonElement::getAsString)
        val stats = parseRarityMapped(json.get("reforgeStats"), ::parseStats)
        return ReforgeData(reforgeName, reforgeId, json.string("internalName"), eligible, costs, abilities, stats)
    }

    private fun parseStats(element: JsonElement): Map<String, Double> {
        val stats = mutableMapOf<String, Double>()
        for ((id, value) in element.asJsonObject.entrySet()) {
            if (!value.isJsonPrimitive) continue
            val stat = value.asString.toDoubleOrNull() ?: continue
            stats[id] = stat
        }
        return stats
    }

    private fun parseEligibility(value: JsonElement?): List<EligibilityFilter> {
        if (value == null) return emptyList()
        return when {
            value.isJsonPrimitive && value.asJsonPrimitive.isString ->
                value.asString.split('/').filter { it.isNotBlank() }.map(::AllowsItemType)
            value.isJsonArray -> value.asJsonArray.mapNotNull(::parseFilter)
            value.isJsonObject -> {
                val obj = value.asJsonObject
                strings(obj.get("internalName")).map(::AllowsInternalName) + strings(obj.get("itemId")).map(::AllowsVanillaId)
            }
            else -> emptyList()
        }
    }

    private fun parseFilter(value: JsonElement): EligibilityFilter? {
        if (value.isJsonPrimitive && value.asJsonPrimitive.isString) return AllowsItemType(value.asString)
        if (!value.isJsonObject) return null
        val obj = value.asJsonObject
        return obj.string("internalName")?.let(::AllowsInternalName)
            ?: obj.string("itemType")?.let(::AllowsItemType)
            ?: obj.string("minecraftId")?.let(::AllowsVanillaId)
    }

    private fun strings(value: JsonElement?): List<String> = when {
        value == null -> emptyList()
        value.isJsonPrimitive -> listOf(value.asString)
        value.isJsonArray -> value.asJsonArray.filter { it.isJsonPrimitive }.map { it.asString }
        else -> emptyList()
    }

    private fun <T : Any> parseRarityMapped(value: JsonElement?, parse: (JsonElement) -> T): Map<String, T> {
        if (value == null || value.isJsonNull) return emptyMap()
        return buildMap {
            if (value.isJsonObject) {
                for ((rarity, entry) in value.asJsonObject.entrySet()) {
                    parseOrNull(entry, parse)?.let { put(rarity.uppercase(), it) }
                }
            } else {
                parseOrNull(value, parse)?.let { put(ReforgeData.RARITY_ANY, it) }
            }
        }
    }

    private fun <T> parseOrNull(value: JsonElement, parse: (JsonElement) -> T): T? = try {
        parse(value)
    } catch (e: RuntimeException) {
        null
    }

    private fun JsonObject.string(key: String): String? = get(key)?.takeIf { it.isJsonPrimitive }?.asString
}
