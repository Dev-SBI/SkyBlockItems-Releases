package SkyblockItems.Repo

import java.nio.charset.StandardCharsets
import java.nio.file.Files
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import SkyblockItems.Config.ModPaths
import org.apache.logging.log4j.LogManager

object SkullTextureCache {
    data class Entry(val uuid: String?, val value: String, val signature: String?)

    private val LOGGER = LogManager.getLogger("SkyBlockItems/Skulls")

    private val CACHE_FILE = ModPaths.configDir.resolve("skull-textures-cache.json")

    private class Cache(val repoSha: String?, val entries: MutableMap<String, Entry>)

    private var memoryCache: Cache? = null

    @Synchronized
    fun get(repoSha: String?, skyblockId: String?): Entry? {
        val cache = ensureLoaded(repoSha)
        return cache[skyblockId]
    }

    @Synchronized
    fun put(repoSha: String?, skyblockId: String?, entry: Entry?) {
        if (skyblockId == null || entry == null) {
            return
        }
        ensureLoaded(repoSha)[skyblockId] = entry
    }

    @Synchronized
    fun flush() {
        val cache = memoryCache ?: return
        val repoSha = cache.repoSha ?: return
        if (cache.entries.isEmpty()) return
        try {
            val root = JsonObject()
            root.addProperty("repoSha", repoSha)
            val entries = JsonObject()
            for ((id, entry) in cache.entries) {
                val obj = JsonObject()
                obj.addProperty("uuid", entry.uuid)
                obj.addProperty("value", entry.value)
                if (entry.signature != null) {
                    obj.addProperty("signature", entry.signature)
                }
                entries.add(id, obj)
            }
            root.add("entries", entries)
            Files.createDirectories(CACHE_FILE.parent)
            Files.writeString(CACHE_FILE, root.toString(), StandardCharsets.UTF_8)
            LOGGER.info("Wrote {} SkyBlock skull texture(s) to the local cache (repo {}).", entries.size(), repoSha)
        } catch (e: Exception) {
            LOGGER.warn("Failed to write the local skull texture cache ({}).", e.toString())
        }
    }

    private fun ensureLoaded(repoSha: String?): MutableMap<String, Entry> {
        memoryCache?.let { if (it.repoSha == repoSha) return it.entries }
        val loaded = LinkedHashMap<String, Entry>()
        try {
            if (Files.exists(CACHE_FILE)) {
                val root = JsonParser.parseString(Files.readString(CACHE_FILE, StandardCharsets.UTF_8)).asJsonObject
                val cachedSha = root.get("repoSha")?.asString
                if (cachedSha == repoSha && root.has("entries")) {
                    val entries = root.getAsJsonObject("entries")
                    for (key in entries.keySet()) {
                        val obj = entries.getAsJsonObject(key)
                        if (!obj.has("value")) {
                            continue
                        }
                        loaded[key] = Entry(obj.get("uuid")?.asString, obj.get("value").asString, obj.get("signature")?.asString)
                    }
                }
            }
        } catch (e: Exception) {
            LOGGER.warn("Could not read local skull texture cache ({}) - skulls will just be re-extracted from the repo this session instead.", e.toString())
        }
        memoryCache = Cache(repoSha, loaded)
        return loaded
    }
}
