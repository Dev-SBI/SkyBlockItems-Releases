package SkyblockItems.Repo

import com.google.gson.JsonParser
import org.apache.logging.log4j.LogManager
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.util.Optional
import java.util.concurrent.ConcurrentHashMap
import kotlin.jvm.optionals.getOrNull

object SkyblockWikiManager {
    private val LOGGER = LogManager.getLogger("SkyBlockItems/Wiki")

    private val cache = ConcurrentHashMap<String, Optional<String>>()

    fun getWikiUrl(skyblockId: String?): String? {
        if (skyblockId.isNullOrBlank()) return null
        return cache.computeIfAbsent(skyblockId) { Optional.ofNullable(loadWikiUrl(it)) }.getOrNull()
    }

    fun invalidateCache() {
        cache.clear()
    }

    private fun loadWikiUrl(skyblockId: String): String? {
        return try {
            val file = NeuRepoManager.instance.repoDir.resolve("items").resolve("$skyblockId.json")
            if (!Files.isRegularFile(file)) return null
            val item = JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8)).asJsonObject
            if (item.get("infoType")?.asString != "WIKI_URL") return null
            item.get("info")?.takeIf { it.isJsonArray }?.asJsonArray
                ?.firstOrNull { it.isJsonPrimitive && it.asString.isNotBlank() }?.asString
        } catch (e: Exception) {
            LOGGER.debug("Could not read wiki URL for {}: {}", skyblockId, e.toString())
            null
        }
    }
}
