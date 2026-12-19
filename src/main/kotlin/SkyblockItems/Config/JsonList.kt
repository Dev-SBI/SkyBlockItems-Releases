package SkyblockItems.Config

import com.google.gson.GsonBuilder
import com.google.gson.JsonParser
import java.nio.file.Files
import java.nio.file.StandardCopyOption.REPLACE_EXISTING
import kotlin.io.path.bufferedReader
import kotlin.io.path.createDirectories
import kotlin.io.path.isRegularFile
import kotlin.io.path.writeText
import SkyblockItems.SkyblockItems

internal class JsonList<T : Any>(name: String, type: Class<T>, normalize: (T) -> T?) {
    private val file = ModPaths.configDir.resolve(name)
    private val gson = GsonBuilder().setPrettyPrinting().create()
    private var CanSave = true

    var entries: List<T> = try {
        if (file.isRegularFile()) {
            file.bufferedReader().use { reader ->
                JsonParser.parseReader(reader).asJsonArray.mapNotNull { element ->
                    runCatching { gson.fromJson(element, type)?.let(normalize) }.getOrNull()
                }
            }
        } else {
            emptyList()
        }
    } catch (error: Exception) {
        SkyblockItems.logger.warn("Could not read {}", file, error)
        runCatching { Files.copy(file, file.resolveSibling("$name.broken"), REPLACE_EXISTING) }.onFailure {
            CanSave = false
            SkyblockItems.logger.warn("Could not back up {}", file, it)
        }
        emptyList()
    }
        private set

    fun save(updated: List<T>): Boolean {
        if (!CanSave) return false
        return try {
            file.parent.createDirectories()
            val temp = file.resolveSibling("${file.fileName}.tmp")
            temp.writeText(gson.toJson(updated))
            Files.move(temp, file, REPLACE_EXISTING)
            entries = updated.toList()
            true
        } catch (error: Exception) {
            SkyblockItems.logger.warn("Could not save {}", file, error)
            false
        }
    }
}
