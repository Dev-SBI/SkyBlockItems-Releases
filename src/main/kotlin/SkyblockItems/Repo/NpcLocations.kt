package SkyblockItems.Repo

import com.google.gson.JsonObject
import com.google.gson.JsonParser
import net.minecraft.world.phys.Vec3
import org.apache.logging.log4j.LogManager

object NpcLocations {
    data class Location(val name: String, val island: String, val islandId: String, val positions: List<Vec3>, val aliases: List<String>)

    private val logger = LogManager.getLogger("SkyBlockItems/NpcLocations")
    private val locations = load()

    fun get(itemId: String): Location? = locations[itemId]

    private fun load(): Map<String, Location> =
        try {
            val stream = NpcLocations::class.java.getResourceAsStream("/data/skyblockitems/NpcLocations.json")
                ?: error("Bundled NPC locations are missing")
            stream.bufferedReader().use { reader ->
                JsonParser.parseReader(reader).asJsonObject.getAsJsonObject("npcs").entrySet().associate { (id, element) ->
                    val value = element.asJsonObject
                    val positions = value.getAsJsonArray("positions").map { parsePosition(it.asJsonObject) }
                    val aliases = value.getAsJsonArray("aliases")?.map { it.asString }.orEmpty()
                    id to Location(value.get("name").asString, value.get("island").asString,
                        value.get("island_id").asString, positions, aliases)
                }
            }
        } catch (exception: Exception) {
            logger.warn("Could not load bundled NPC locations", exception)
            emptyMap()
        }

    private fun parsePosition(point: JsonObject): Vec3 =
        Vec3(point.get("x").asDouble, point.get("y").asDouble, point.get("z").asDouble)
}
