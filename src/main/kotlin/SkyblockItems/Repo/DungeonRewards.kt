package SkyblockItems.Repo

import java.nio.charset.StandardCharsets
import java.nio.file.Files
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import io.github.moulberry.repo.NEURepository
import io.github.moulberry.repo.data.NEUIngredient
import io.github.moulberry.repo.data.NEUItem
import io.github.moulberry.repo.data.NEUMobDropRecipe
import org.apache.logging.log4j.LogManager

object DungeonRewards {
    data class Floor(val number: Int, val master: Boolean) {
        val key: String get() = (if (master) "M" else "F") + number

        val title: String get() = "Catacombs Floor $number (" + (if (master) "Master" else "Normal") + " Mode)"
    }

    private val LOGGER = LogManager.getLogger("SkyBlockItems/Repo")

    private val FORMATTING_CODE = Regex("\u00a7.")

    private val BOSSES = listOf("BONZO_BOSS", "SCARF_BOSS", "PROFESSOR_BOSS", "THORN_BOSS", "LIVID_BOSS", "SADAN_BOSS", "NECRON_BOSS")

    val CHESTS = listOf("Wood Chest", "Gold Chest", "Diamond Chest", "Emerald Chest", "Obsidian Chest", "Bedrock Chest")

    private val VERIFIED_CHESTS = listOf("Obsidian Chest", "Bedrock Chest")

    private const val CHEST_PREFIX = "Found in:"

    const val UNSPECIFIED_CHEST = "Rewards (chest unspecified)"

    fun floor(recipe: NEUMobDropRecipe): Floor? {
        if (recipe.panorama != "dungeon") return null
        val dropsFrom = recipe.dropsFrom ?: return null
        val index = BOSSES.indexOf(dropsFrom.skyblockItemId)
        return if (index < 0) null else Floor(index + 1, recipe.name?.contains("(Master Mode)") == true)
    }

    fun chest(extra: List<String?>?): String {
        for (line in extra.orEmpty()) {
            val plain = line?.replace(FORMATTING_CODE, "") ?: continue
            if (!plain.startsWith(CHEST_PREFIX)) continue
            val source = plain.removePrefix(CHEST_PREFIX).trim()
            if (source in CHESTS) return source
        }
        return UNSPECIFIED_CHEST
    }

    fun addMissingRewards(repository: NEURepository, recipes: List<NEUMobDropRecipe>) {
        val verifiedKeys = try {
            DungeonRewards::class.java.getResourceAsStream("/data/skyblockitems/dungeon_books.json")
                ?.bufferedReader(StandardCharsets.UTF_8)?.use { reader ->
                    val floors = JsonParser.parseReader(reader).asJsonObject.getAsJsonObject("floors")
                    addVerifiedRewards(recipes, repository.items.items, floors)
                    floors.keySet()
                }.orEmpty()
        } catch (e: Exception) {
            LOGGER.warn("Could not read verified dungeon reward sources; falling back to NEU data.", e)
            emptySet()
        }
        val file = repository.baseFolder.resolve("constants/rngscore.json")
        if (!Files.isRegularFile(file)) return
        try {
            Files.newBufferedReader(file).use { reader ->
                val root = JsonParser.parseReader(reader).asJsonObject
                val fallback = root.get("catacombs")?.takeIf { it.isJsonObject }?.asJsonObject ?: return
                verifiedKeys.forEach { fallback.remove(it) }
                addMissingBooks(recipes, repository.items.items, fallback)
            }
        } catch (e: Exception) {
            LOGGER.warn("Could not read dungeon book sources from rngscore.json; keeping existing drops.", e)
        }
    }

    fun addVerifiedRewards(recipes: List<NEUMobDropRecipe>, items: Map<String, NEUItem>, floors: JsonObject) {
        var added = 0
        for (recipe in recipes) {
            val floor = floor(recipe) ?: continue
            val drops = recipe.drops ?: continue
            val verifiedFloor = floors.getAsJsonObject(floor.key) ?: continue
            val defaultIds = drops.mapNotNull { it.dropItem?.itemId }.toSet()
            for (table in listOf("item_chests", "chests")) {
                val chests = verifiedFloor.getAsJsonObject(table) ?: continue
                for (chest in VERIFIED_CHESTS) {
                    if (floor.number < 5 && chest == "Bedrock Chest") continue
                    val rewards = chests.getAsJsonObject(chest) ?: continue
                    for ((id, chance) in rewards.entrySet()) {
                        val item = items[id] ?: continue
                        val eligible = if (table == "item_chests") id in defaultIds else item.minecraftItemId == "minecraft:enchanted_book"
                        if (!eligible || drops.any { it.dropItem?.itemId == id && chest(it.extra) == chest }) {
                            continue
                        }
                        val lore = java.util.List.of("$CHEST_PREFIX $chest", "Chance basis: S+ with max bonuses", "Source: Hypixel SkyBlock Wiki")
                        drops.add(NEUMobDropRecipe.Drop(NEUIngredient.fromString(id), chance.asString, lore))
                        added++
                    }
                }
            }
        }
        if (added > 0) {
            LOGGER.info("Added {} dungeon chest sources using wiki S+ with max bonuses average chances; existing NEU loot retained.", added)
        }
    }

    fun isVisibleDrop(item: NEUItem?, drop: NEUMobDropRecipe.Drop, drops: List<NEUMobDropRecipe.Drop>): Boolean {
        val id = drop.dropItem?.itemId ?: return false
        if (item?.minecraftItemId == "minecraft:enchanted_book" && !id.endsWith(";1")) {
            return false
        }
        if (chest(drop.extra) != UNSPECIFIED_CHEST) {
            return true
        }
        return drops.none { it.dropItem?.itemId == id && chest(it.extra) != UNSPECIFIED_CHEST }
    }

    fun addMissingBooks(recipes: List<NEUMobDropRecipe>, items: Map<String, NEUItem>, floors: JsonObject) {
        var added = 0
        for (recipe in recipes) {
            val floor = floor(recipe) ?: continue
            val drops = recipe.drops ?: continue
            val rewards = floors.get(floor.key)?.takeIf { it.isJsonObject }?.asJsonObject ?: continue
            for (id in rewards.keySet()) {
                if (items[id]?.minecraftItemId != "minecraft:enchanted_book") {
                    continue
                }
                val sources = if (floor.number == 5 && id == "ULTIMATE_LEGION;1") VERIFIED_CHESTS else listOf(UNSPECIFIED_CHEST)
                for (source in sources) {
                    if (drops.any { it.dropItem?.itemId == id && (source == UNSPECIFIED_CHEST || source == chest(it.extra)) }) {
                        continue
                    }
                    val extra = mutableListOf<String>().apply {
                        if (source != UNSPECIFIED_CHEST) add("$CHEST_PREFIX $source")
                        add("Drop chance unavailable in NEU repository.")
                    }
                    drops.add(NEUMobDropRecipe.Drop(NEUIngredient.fromString(id), null, extra))
                    added++
                }
            }
        }
        if (added > 0) {
            LOGGER.info("Linked {} missing dungeon book sources. RNG meter data has no per-chest probabilities; missing chances and chest types remain unspecified.", added)
        }
    }
}
