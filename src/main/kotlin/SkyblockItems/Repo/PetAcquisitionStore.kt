package SkyblockItems.Repo

import com.google.gson.JsonParser
import java.nio.charset.StandardCharsets
import org.apache.logging.log4j.LogManager

object PetAcquisitionStore {
    enum class Method { CRAFT, FORGE, DROP, KAT, NPC }

    private val METHODS = load()

    private fun getMethods(skyblockId: String): Set<Method>? = METHODS[baseId(skyblockId)]

    fun hasMethod(skyblockId: String, method: Method): Boolean = getMethods(skyblockId)?.contains(method) == true

    fun isClassified(skyblockId: String): Boolean = getMethods(skyblockId) != null

    fun baseId(skyblockId: String): String = skyblockId.substringBefore(';')

    private fun load(): Map<String, Set<Method>> {
        val result = HashMap<String, Set<Method>>()
        try {
            val stream = PetAcquisitionStore::class.java.getResourceAsStream("/data/skyblockitems/pet_acquisition.json") ?: return result
            stream.bufferedReader(StandardCharsets.UTF_8).use { reader ->
                for ((id, value) in JsonParser.parseReader(reader).asJsonObject.entrySet()) {
                    if (!value.isJsonArray) {
                        continue
                    }
                    val methods = value.asJsonArray.mapNotNull { method ->
                        val name = method.asString.uppercase()
                        Method.entries.firstOrNull { it.name == name }
                    }
                    if (methods.isNotEmpty()) {
                        result[baseId(id)] = methods.toSet()
                    }
                }
            }
        } catch (e: Exception) {
            LogManager.getLogger("SkyBlockItems/Pets").warn("Could not read bundled pet acquisition data ({}).", e.toString())
        }
        return result
    }
}
