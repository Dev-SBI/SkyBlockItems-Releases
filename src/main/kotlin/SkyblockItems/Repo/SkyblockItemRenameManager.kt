package SkyblockItems.Repo

import java.io.IOException
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.util.concurrent.ConcurrentHashMap
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import SkyblockItems.Config.ModPaths
import org.apache.logging.log4j.LogManager

object SkyblockItemRenameManager {
    private val LOGGER = LogManager.getLogger("SkyBlockItems/Rename")

    private val saveFile = ModPaths.configDir.resolve("item-renames.json")

    private val renames = ConcurrentHashMap<String, String>()

    private var loaded = false

    @Synchronized
    private fun ensureLoaded() {
        if (loaded) {
            return
        }
        loaded = true
        if (!Files.exists(saveFile)) {
            return
        }
        try {
            val json = Files.readString(saveFile, StandardCharsets.UTF_8)
            val root = JsonParser.parseString(json).asJsonObject
            for ((uuid, value) in root.entrySet()) {
                renames[uuid] = value.asString
            }
        } catch (e: Exception) {
            LOGGER.warn("Could not read saved item renames ({}) - starting with none.", e.toString())
        }
    }

    @Synchronized
    private fun save() {
        try {
            val root = JsonObject()
            for ((uuid, name) in renames) {
                root.addProperty(uuid, name)
            }
            Files.createDirectories(saveFile.parent)
            Files.writeString(saveFile, root.toString(), StandardCharsets.UTF_8)
        } catch (e: IOException) {
            LOGGER.warn("Could not save item renames ({}).", e.toString())
        }
    }

    fun getName(itemUuid: String?): String? {
        if (itemUuid == null) {
            return null
        }
        ensureLoaded()
        return renames[itemUuid]
    }

    fun setName(itemUuid: String?, name: String) {
        if (itemUuid == null) {
            return
        }
        ensureLoaded()
        renames[itemUuid] = name
        save()
    }

    fun clearName(itemUuid: String?) {
        if (itemUuid == null) {
            return
        }
        ensureLoaded()
        if (renames.remove(itemUuid) != null) {
            save()
        }
    }
}
