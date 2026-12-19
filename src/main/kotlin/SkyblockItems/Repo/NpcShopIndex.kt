package SkyblockItems.Repo

import java.math.BigDecimal
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.util.concurrent.CompletableFuture
import java.util.concurrent.Executors
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import io.github.moulberry.repo.NEURepository
import net.minecraft.world.phys.Vec3
import org.apache.logging.log4j.LogManager

object NpcShopIndex {
    data class CostSlot(val itemId: String, val count: Int)

    data class Seller(
        val itemId: String,
        val name: String,
        val island: String?,
        val coordinates: String?,
        val texture: SkullTextureCache.Entry?,
        val islandId: String?,
        val position: Vec3?,
        val positions: List<Vec3>,
        val aliases: List<String>,
    )

    data class Entry(val resultItemId: String, val resultCount: Int, val cost: List<CostSlot>, val seller: Seller? = null)

    private val LOGGER = LogManager.getLogger("SkyBlockItems/NpcShops")

    private val executor = Executors.newSingleThreadExecutor { r ->
        Thread(r, "skyblock-npc-shop-index").apply { isDaemon = true }
    }

    private var builtForRepo: NEURepository? = null

    @Volatile
    private var cached: List<Entry> = emptyList()

    private var buildingForRepo: NEURepository? = null

    private var buildInFlight: CompletableFuture<List<Entry>>? = null

    fun getEntries(manager: NeuRepoManager): List<Entry> {
        val repo = manager.loadedRepository ?: return emptyList()
        ensureBuilt(manager, repo)
        return cached
    }

    @Synchronized
    fun ensureBuilt(manager: NeuRepoManager, repo: NEURepository): CompletableFuture<List<Entry>> {
        if (repo === builtForRepo) {
            return CompletableFuture.completedFuture(cached)
        }
        if (repo === buildingForRepo) {
            buildInFlight?.let { return it }
        }
        val created = CompletableFuture.supplyAsync({ buildFromDisk(manager, repo) }, executor)
        buildingForRepo = repo
        buildInFlight = created
        created.whenComplete { entries, error ->
            synchronized(this) {
                if (buildInFlight === created) {
                    if (error == null) {
                        cached = entries
                        builtForRepo = repo
                    }
                    buildingForRepo = null
                    buildInFlight = null
                }
            }
        }
        return created
    }

    @Synchronized
    fun invalidate() {
        cached = emptyList()
        builtForRepo = null
        buildingForRepo = null
        buildInFlight = null
    }

    private fun buildFromDisk(manager: NeuRepoManager, repo: NEURepository): List<Entry> {
        val itemsDir = manager.repoDir.resolve("items")
        val result = ArrayList<Entry>()
        for (item in repo.items.items.values) {
            val id = item.skyblockItemId
            if (id.isNullOrBlank()) {
                continue
            }
            val itemFile = itemsDir.resolve("$id.json")
            if (!Files.exists(itemFile)) {
                continue
            }
            result.addAll(parseNpcShopRecipes(JsonParser.parseString(Files.readString(itemFile, StandardCharsets.UTF_8)).asJsonObject))
        }
        result.addAll(loadLocalPetShopOverrides())
        return java.util.List.copyOf(result)
    }

    private fun readSeller(itemJson: JsonObject): Seller? {
        val id = itemJson.get("internalname")?.asString ?: return null
        val location = NpcLocations.get(id)
        val displayName = itemJson.get("displayname")?.asString ?: id
        val name = location?.name ?: LegacyTextParser.parseLegacyText(displayName).string
            .removeSuffix(" (NPC)").removeSuffix(" (Rift NPC)")
        val point = location?.positions?.firstOrNull()
        val coordinates = point?.let { listOf(it.x, it.y, it.z).joinToString(", ") { number ->
            BigDecimal.valueOf(number).stripTrailingZeros().toPlainString()
        } }
        val texture = SkullProfileResolver.resolveFromRawNbt(id, itemJson.get("nbttag")?.asString)
        return Seller(id, name, location?.island, coordinates, texture, location?.islandId,
            point, location?.positions.orEmpty(), location?.aliases.orEmpty())
    }

    private fun parseNpcShopRecipes(itemJson: JsonObject): List<Entry> {
        val recipes = itemJson.get("recipes")?.takeIf { it.isJsonArray }?.asJsonArray ?: return emptyList()
        val seller by lazy { readSeller(itemJson) }
        return recipes.mapNotNull { element ->
            if (!element.isJsonObject) return@mapNotNull null
            val recipe = element.asJsonObject
            if (!"npc_shop".equals(recipe.get("type")?.asString, ignoreCase = true)) {
                return@mapNotNull null
            }
            val cost = parseCost(recipe)
            val result = recipe.get("result")?.takeUnless { it.isJsonNull }?.asString?.let(::parseSlot)
                ?: return@mapNotNull null
            if (result.itemId.isBlank()) return@mapNotNull null
            Entry(result.itemId, result.count.coerceAtLeast(1), cost, seller)
        }
    }

    private fun loadLocalPetShopOverrides(): List<Entry> {
        val entries = ArrayList<Entry>()
        try {
            val stream = NpcShopIndex::class.java.getResourceAsStream("/data/skyblockitems/pet_npc_shop.json") ?: return entries
            stream.bufferedReader(StandardCharsets.UTF_8).use { reader ->
                for ((id, element) in JsonParser.parseReader(reader).asJsonObject.entrySet()) {
                    if (!element.isJsonObject) {
                        continue
                    }
                    val value = element.asJsonObject
                    val count = value.get("count")?.asInt?.coerceAtLeast(1) ?: 1
                    entries.add(Entry(id, count, java.util.List.copyOf(parseCost(value))))
                }
            }
        } catch (e: Exception) {
            LOGGER.warn("Could not read bundled pet NPC shop data ({}).", e.toString())
        }
        return entries
    }

    private fun parseCost(json: JsonObject): List<CostSlot> =
        json.get("cost")?.takeIf { it.isJsonArray }?.asJsonArray
            ?.mapNotNull { if (it.isJsonNull) null else parseSlot(it.asString) }.orEmpty()

    private fun parseSlot(raw: String): CostSlot? {
        if (raw.isBlank()) return null
        val trimmed = raw.trim()
        val lastColon = trimmed.lastIndexOf(':')
        if (lastColon in 1 until trimmed.lastIndex) {
            val idPart = trimmed.substring(0, lastColon).trim()
            val countPart = trimmed.substring(lastColon + 1).trim()
            countPart.toDoubleOrNull()?.let { return CostSlot(idPart, Math.round(it).toInt()) }
        }
        return CostSlot(trimmed, 1)
    }
}
