package SkyblockItems.Repo

import com.google.gson.JsonObject
import com.google.gson.JsonParser
import SkyblockItems.Config.ModPaths
import net.minecraft.nbt.TagParser
import net.minecraft.world.item.ItemStack
import org.apache.logging.log4j.LogManager
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import kotlin.jvm.optionals.getOrNull

object SkyblockItemCache {
    data class CachedStack(val skyblockId: String, val snbt: String)

    private val CACHE_FILE = ModPaths.configDir.resolve("resolved-items-cache.json")

    private val LOGGER = LogManager.getLogger("SkyBlockItems/Cache")

    private const val CACHE_VERSION = 1

    fun matchesRevision(root: JsonObject, repoSha: String?): Boolean =
        repoSha != null && repoSha == root.get("repoSha")?.asString

    fun readCachedStacks(repoSha: String?): List<CachedStack> {
        val result = ArrayList<CachedStack>()
        try {
            if (!Files.exists(CACHE_FILE)) {
                return result
            }
            val root = JsonParser.parseString(Files.readString(CACHE_FILE, StandardCharsets.UTF_8)).asJsonObject
            if (!matchesRevision(root, repoSha) || root.get("cacheVersion")?.asInt != CACHE_VERSION || !root.has("items")) {
                return result
            }
            for ((skyblockId, snbt) in root.getAsJsonObject("items").entrySet()) {
                result.add(CachedStack(skyblockId, snbt.asString))
            }
        } catch (e: Exception) {
            LOGGER.warn("Could not read local resolved-item cache ({}).", e.toString())
        }
        return result
    }

    fun decodeCachedStack(cached: CachedStack): ItemStack {
        return try {
            val tag = TagParser.parseCompoundFully(cached.snbt)
            val stack = ItemStack.CODEC.parse(SkyblockNbtApplier.registryOps, tag).resultOrPartial { error ->
                LOGGER.warn("Skipping cached stack for {} - failed to parse: {}", cached.skyblockId, error)
            }.orElse(ItemStack.EMPTY)
            if (!stack.isEmpty()) {
                SkyblockItemResolver.primeCache(cached.skyblockId, stack)
            }
            stack
        } catch (e: Exception) {
            LOGGER.warn("Skipping corrupt cached stack for {} ({}).", cached.skyblockId, e.toString())
            ItemStack.EMPTY
        }
    }

    fun serialize(repoSha: String?, resolvedStacks: Map<String, ItemStack>): String? {
        if (repoSha == null) {
            LOGGER.warn("Not writing the SkyBlock item cache - the current repo commit sha is unknown, so a future launch could never tell this cache apart from a stale one.")
            return null
        }
        return try {
            val root = JsonObject()
            root.addProperty("cacheVersion", CACHE_VERSION)
            root.addProperty("repoSha", repoSha)
            val items = JsonObject()
            for ((id, stack) in resolvedStacks) {
                if (stack.isEmpty) continue
                val encoded = ItemStack.CODEC.encodeStart(SkyblockNbtApplier.registryOps, stack).resultOrPartial { error ->
                    LOGGER.warn("Not caching {} - failed to encode: {}", id, error)
                }.getOrNull() ?: continue
                items.addProperty(id, encoded.toString())
            }
            root.add("items", items)
            LOGGER.info("Prepared {} resolved SkyBlock item(s) for the local cache (repo {}).", items.size(), repoSha)
            root.toString()
        } catch (e: Exception) {
            LOGGER.error("Failed to prepare the local resolved-item cache.", e)
            null
        }
    }

    fun writeSerialized(serialized: String) {
        try {
            Files.createDirectories(CACHE_FILE.parent)
            Files.writeString(CACHE_FILE, serialized, StandardCharsets.UTF_8)
        } catch (e: Exception) {
            LOGGER.error("Failed to write the local resolved-item cache.", e)
        }
    }
}
