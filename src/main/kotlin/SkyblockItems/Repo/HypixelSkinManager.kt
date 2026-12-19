package SkyblockItems.Repo

import java.util.concurrent.CompletableFuture
import java.util.concurrent.Executors
import com.google.gson.JsonObject
import SkyblockItems.Config.ModPaths
import org.apache.logging.log4j.LogManager

object HypixelSkinManager {
    private val LOGGER = LogManager.getLogger("SkyBlockItems/Skins")

    private val downloader = HypixelSkinDownloader(ModPaths.configDir, LOGGER)

    private class Snapshot(val skins: Map<String, String>, val categories: Map<String, String>)

    @Volatile
    private var snapshot = Snapshot(emptyMap(), emptyMap())

    private val executor = Executors.newSingleThreadExecutor { r ->
        Thread(r, "skyblock-skin-loader").apply { isDaemon = true }
    }

    private val diskLoad by lazy { CompletableFuture.runAsync(::loadFromDisk, executor) }

    fun ensureLoaded(): CompletableFuture<Void> = diskLoad

    private fun loadFromDisk() {
        populateFrom(downloader.loadFromDisk())
    }

    private fun populateFrom(root: JsonObject?) {
        try {
            val items = root?.getAsJsonArray("items") ?: return
            val skins = HashMap<String, String>()
            val categories = HashMap<String, String>()
            for (element in items) {
                val entry = element.asJsonObject
                val id = entry.get("id")?.asString ?: continue
                entry.get("category")?.takeIf { it.isJsonPrimitive }?.asString?.takeIf { it.isNotBlank() }?.let {
                    categories[id] = it.uppercase()
                }
                entry.get("skin")?.takeIf { it.isJsonPrimitive }?.asString?.takeIf { it.isNotBlank() }?.let {
                    skins[id] = it
                }
            }
            LOGGER.info("Parsed {} SkyBlock item categories and {} skull skins from Hypixel's item resource.", categories.size, skins.size)
            snapshot = Snapshot(skins, categories)
        } catch (e: Exception) {
            LOGGER.warn("Could not parse Hypixel SkyBlock item skins.", e)
        }
    }

    fun refreshFromNetwork(): CompletableFuture<Boolean> = CompletableFuture.supplyAsync({
        val fresh = downloader.fetchAndCache()
        fresh?.let(::populateFrom)
        fresh != null
    }, executor)

    fun getSkin(skyblockId: String?): String? = snapshot.skins[skyblockId]

    fun getCategory(skyblockId: String?): String? = snapshot.categories[skyblockId]
}
