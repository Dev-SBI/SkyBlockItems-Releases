package SkyblockItems.Repo

import java.io.IOException
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.Path
import java.time.Duration
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import org.apache.logging.log4j.Logger

class HypixelSkinDownloader(configDir: Path, private val logger: Logger) {
    private val cacheFile = configDir.resolve("hypixel-items.json")

    private val httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(15)).build()

    fun fetchAndCache(): JsonObject? =
        try {
            val request = HttpRequest.newBuilder(URI.create(ENDPOINT)).timeout(Duration.ofSeconds(30)).GET().build()
            val response = httpClient.send(request, HttpResponse.BodyHandlers.limiting(HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8), MAX_RESPONSE_BYTES))
            if (response.statusCode() != 200) {
                throw IOException("Hypixel API returned HTTP " + response.statusCode())
            }
            val responseBody = response.body()
            val json = JsonParser.parseString(responseBody).asJsonObject
            if (json.get("success")?.asBoolean != true) {
                throw IOException("Hypixel API response did not report success")
            }
            Files.createDirectories(cacheFile.parent)
            Files.writeString(cacheFile, responseBody, StandardCharsets.UTF_8)
            logger.info("Fetched Hypixel SkyBlock item skins ({} bytes).", responseBody.toByteArray(StandardCharsets.UTF_8).size)
            json
        } catch (e: Exception) {
            logger.warn("Could not fetch Hypixel SkyBlock item skins ({}).", e.toString())
            null
        }

    fun loadFromDisk(): JsonObject? =
        try {
            if (Files.exists(cacheFile)) JsonParser.parseString(Files.readString(cacheFile, StandardCharsets.UTF_8)).asJsonObject else null
        } catch (e: Exception) {
            logger.warn("Could not read cached Hypixel SkyBlock item skins ({}).", e.toString())
            null
        }

    companion object {
        private const val ENDPOINT = "https://api.hypixel.net/v2/resources/skyblock/items"

        private const val MAX_RESPONSE_BYTES: Long = 64L * 1024 * 1024
    }
}
