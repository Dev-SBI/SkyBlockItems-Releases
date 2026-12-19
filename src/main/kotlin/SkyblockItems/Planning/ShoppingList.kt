package SkyblockItems.Planning

import com.google.gson.JsonObject
import com.google.gson.JsonParser
import java.nio.file.Files
import java.nio.file.StandardCopyOption.REPLACE_EXISTING
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlin.io.path.bufferedReader
import kotlin.io.path.createDirectories
import kotlin.io.path.isRegularFile
import kotlin.io.path.writeText
import SkyblockItems.Config.ModPaths
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents
import org.apache.logging.log4j.LogManager

object ShoppingList {
    private const val MAX_AMOUNT = 9_000_000_000_000_000.0
    private val logger = LogManager.getLogger("SkyBlockItems/ShoppingList")
    private val writer = Executors.newSingleThreadExecutor { task -> Thread(task, "sbi-shopping-list").apply { isDaemon = true } }
    private val file = ModPaths.configDir.resolve("shopping-list.json")
    private val entries = linkedMapOf<String, Double>()
    var revision = 0
        private set

    init {
        ClientLifecycleEvents.CLIENT_STOPPING.register {
            writer.shutdown()
            try {
                writer.awaitTermination(2, TimeUnit.SECONDS)
            } catch (interrupted: InterruptedException) {
                Thread.currentThread().interrupt()
            }
        }

        try {
            if (file.isRegularFile()) file.bufferedReader().use { reader ->
                for ((id, amount) in JsonParser.parseReader(reader).asJsonObject.entrySet()) {
                    val value = amount.asDouble
                    if (id.isNotBlank() && value > 0 && value <= MAX_AMOUNT) entries[id] = value
                }
            }
        } catch (error: Exception) {
            logger.warn("Could not load the shopping list", error)
        }
    }

    fun snapshot(): Map<String, Double> = entries.toMap()

    fun add(materials: Map<String, Double>) = replace(null, materials)

    fun replace(itemId: String?, materials: Map<String, Double>): Boolean {
        val updated = entries.toMutableMap()
        itemId?.let(updated::remove)
        for ((id, amount) in materials) {
            if (id.isBlank() || !amount.isFinite() || amount < 0) return false
            val total = updated.getOrDefault(id, 0.0) + amount
            if (total > MAX_AMOUNT) return false
            if (total > 0) updated[id] = total
        }
        entries.clear()
        entries.putAll(updated)
        save()
        return true
    }

    fun remove(id: String) {
        entries.remove(id)
        save()
    }

    fun clear() {
        entries.clear()
        save()
    }

    private fun save() {
        revision++
        val json = JsonObject().apply { entries.forEach { (id, amount) -> addProperty(id, amount) } }.toString()
        writer.execute {
            try {
                file.parent.createDirectories()
                val temp = file.resolveSibling("shopping-list.json.tmp")
                temp.writeText(json)
                Files.move(temp, file, REPLACE_EXISTING)
            } catch (error: Exception) {
                logger.warn("Could not save the shopping list", error)
            }
        }
    }
}
