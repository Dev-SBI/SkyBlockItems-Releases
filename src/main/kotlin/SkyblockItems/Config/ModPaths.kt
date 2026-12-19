package SkyblockItems.Config

import java.io.IOException
import java.nio.file.DirectoryIteratorException
import java.nio.file.Path
import kotlin.io.path.createDirectories
import kotlin.io.path.exists
import kotlin.io.path.forEachDirectoryEntry
import kotlin.io.path.isDirectory
import kotlin.io.path.isRegularFile
import kotlin.io.path.moveTo
import kotlin.io.path.writeText
import net.fabricmc.loader.api.FabricLoader
import org.apache.logging.log4j.LogManager

object ModPaths {
    private val logger = LogManager.getLogger("SkyBlockItems/Config")

    val configDir by lazy { prepareStorage() }

    private fun prepareStorage(): Path {
        val loader = FabricLoader.getInstance()
        val config = loader.configDir
        val target = config.resolve("skyblockitems")
        try {
            target.createDirectories()
            val marker = target.resolve(".legacy-migration-complete")
            if (!marker.exists()) {
                migrate(config.resolve("skyblockrecipeviewer"), target)
                migratePriceCaches(loader.gameDir, target)
                marker.writeText("Migrated existing SkyBlockItems data.\n")
            }
        } catch (error: IOException) {
            logger.error("Could not prepare SkyBlockItems storage at {}. Existing data is preserved.", target, error)
        } catch (error: DirectoryIteratorException) {
            logger.error("Could not migrate SkyBlockItems storage at {}. Existing data is preserved.", target, error)
        }
        return target
    }

    internal fun migrate(legacy: Path, target: Path) {
        target.createDirectories()
        if (!legacy.isDirectory()) return
        var moved = 0
        legacy.forEachDirectoryEntry { source ->
            if (moveIfMissing(source, target.resolve(source.fileName))) moved++
        }
        if (moved > 0) logger.info("Moved {} existing data entries into {}.", moved, target)
    }

    internal fun migratePriceCaches(gameDir: Path, target: Path) {
        target.createDirectories()
        for (name in listOf("bazaar-prices.json", "auction-bin-prices.json")) {
            val source = gameDir.resolve("skyblockrecipeviewer-$name")
            if (source.isRegularFile()) moveIfMissing(source, target.resolve(name))
        }
    }

    private fun moveIfMissing(source: Path, destination: Path): Boolean {
        if (destination.exists()) return false
        source.moveTo(destination)
        return true
    }
}
