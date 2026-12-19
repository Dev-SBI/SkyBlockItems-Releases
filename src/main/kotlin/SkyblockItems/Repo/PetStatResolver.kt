package SkyblockItems.Repo

import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.Path
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import org.apache.logging.log4j.LogManager

object PetStatResolver {
    data class PetIdentity(val type: String, val tier: String)

    private val LOGGER = LogManager.getLogger("SkyBlockItems/Pets")

    private const val DISPLAY_LEVEL = "100"

    private val TIER_BY_DIGIT = arrayOf("COMMON", "UNCOMMON", "RARE", "EPIC", "LEGENDARY", "MYTHIC", "DIVINE", "SPECIAL", "VERY_SPECIAL")

    private val PET_ID_PATTERN = Regex("id:\"([A-Z0-9_]+);([0-8])\"")

    private val PLACEHOLDER_PATTERN = Regex("\\{([A-Za-z0-9_]+)\\}")

    private var petnumsCache: Pair<Path, JsonObject>? = null

    @Synchronized
    fun invalidateCache() {
        petnumsCache = null
    }

    fun identifyPet(rawNbtTag: String?): PetIdentity? {
        if (rawNbtTag == null || "ExtraAttributes" !in rawNbtTag) return null
        val (type, tier) = PET_ID_PATTERN.find(rawNbtTag)?.destructured ?: return null
        return PetIdentity(type, TIER_BY_DIGIT[tier.toInt()])
    }

    fun resolveReplacements(repoDir: Path, pet: PetIdentity): Map<String, String> {
        val replacements = linkedMapOf("LVL" to DISPLAY_LEVEL)
        val petnums = loadPetnums(repoDir) ?: return replacements
        try {
            val checkpoint = petnums.getAsJsonObject(pet.type)?.getAsJsonObject(pet.tier)?.getAsJsonObject(DISPLAY_LEVEL) ?: return replacements
            checkpoint.getAsJsonObject("statNums")?.entrySet()?.forEach { (key, value) ->
                replacements[key] = formatNumber(value.asFloat)
            }
            checkpoint.getAsJsonArray("otherNums")?.forEachIndexed { i, value ->
                replacements[i.toString()] = formatNumber(value.asFloat)
            }
            if (pet.type == "PHOENIX" && pet.tier == "VERY_SPECIAL" &&
                listOf("0", "1", "2", "3").map { replacements[it] } == listOf("20", "4", "13", "4")) {
                replacements["0"] = "30"
                replacements["2"] = "15"
                replacements["3"] = "5"
            }
        } catch (e: Exception) {
            LOGGER.debug("Could not read petnums.json stats for {} {} ({}).", pet.type, pet.tier, e.toString())
        }
        return replacements
    }

    fun substitute(text: String?, replacements: Map<String, String>): String? {
        if (text == null || '{' !in text || replacements.isEmpty()) {
            return text
        }
        return PLACEHOLDER_PATTERN.replace(text) { replacements[it.groupValues[1]] ?: it.value }
    }

    private fun formatNumber(value: Float): String {
        if (value.isFinite() && value.toDouble() == Math.floor(value.toDouble())) {
            return value.toLong().toString()
        }
        return value.toString()
    }

    @Synchronized
    private fun loadPetnums(repoDir: Path): JsonObject? {
        petnumsCache?.let { (path, data) -> if (repoDir == path) return data }
        val file = repoDir.resolve("constants/petnums.json")
        return try {
            if (!Files.exists(file)) {
                LOGGER.debug("No constants/petnums.json on disk yet - pet lore will show raw {{TOKEN}} placeholders until the repo has been downloaded.")
                return null
            }
            JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8)).asJsonObject
                .also { petnumsCache = repoDir to it }
        } catch (e: Exception) {
            LOGGER.warn("Failed to read constants/petnums.json ({}).", e.toString())
            null
        }
    }
}
