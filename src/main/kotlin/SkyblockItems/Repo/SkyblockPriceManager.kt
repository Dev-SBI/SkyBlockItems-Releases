package SkyblockItems.Repo

import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import SkyblockItems.Config.ModPaths
import org.apache.logging.log4j.LogManager
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.Path
import java.time.Duration
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.zip.GZIPInputStream
import kotlin.random.Random

object SkyblockPriceManager {
    data class BazaarPrice(val instantBuyPrice: Double, val instantSellPrice: Double)

    private val LOGGER = LogManager.getLogger("SkyBlockItems/Price")
    private const val PRICES_URL = "https://api.skyblockitems.dev/prices"
    private const val PUBLISH_SECONDS = 300L
    private const val RETRY_SECONDS = 60L
    private const val MAX_RESPONSE_BYTES = 16 * 1024 * 1024
    private val VALID_ID = Regex("[A-Z0-9_;-]{1,96}")
    private val VALID_ETAG = Regex("(W/)?\"[0-9a-f]{16,64}\"")
    private val BAZAAR_CACHE_FILE = ModPaths.configDir.resolve("bazaar-prices.json")
    private val AUCTION_CACHE_FILE = ModPaths.configDir.resolve("auction-bin-prices.json")

    private val http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build()

    private val scheduler = Executors.newSingleThreadScheduledExecutor { r ->
        Thread(r, "SkyBlockItems-PriceRefresh").apply { isDaemon = true }
    }

    @Volatile
    private var bazaarPrices: Map<String, BazaarPrice> = emptyMap()

    @Volatile
    private var auctionLowestBin: Map<String, Double> = emptyMap()

    private var etag: String? = null

    init {
        bazaarPrices = readCache(BAZAAR_CACHE_FILE, ::readBazaarPrice)
        auctionLowestBin = readCache(AUCTION_CACHE_FILE, ::readPrice)
        scheduler.execute(::refresh)
    }

    fun getBazaarPrice(skyblockId: String?): BazaarPrice? = skyblockId?.let { bazaarPrices[it] }

    fun getAuctionLowestBin(skyblockId: String?): Double? = skyblockId?.let { auctionLowestBin[it] }

    private fun refresh() {
        val delay = try {
            fetch()
            PUBLISH_SECONDS - System.currentTimeMillis() / 1000 % PUBLISH_SECONDS + Random.nextLong(15, 60)
        } catch (e: Exception) {
            LOGGER.warn("Price refresh failed ({}).", e.javaClass.simpleName)
            RETRY_SECONDS
        }
        scheduler.schedule(::refresh, delay, TimeUnit.SECONDS)
    }

    private fun fetch() {
        val request = HttpRequest.newBuilder(URI.create(PRICES_URL))
            .timeout(Duration.ofSeconds(20))
            .header("Accept-Encoding", "gzip")
            .apply { etag?.let { header("If-None-Match", it) } }
            .GET()
            .build()
        val response = http.send(request, HttpResponse.BodyHandlers.ofInputStream())
        val bytes = response.body().use { body ->
            if (response.statusCode() == 304) return
            check(response.statusCode() == 200) { "HTTP ${response.statusCode()}" }
            val gzip = response.headers().firstValue("Content-Encoding").orElse("") == "gzip"
            (if (gzip) GZIPInputStream(body) else body).readNBytes(MAX_RESPONSE_BYTES + 1)
        }
        check(bytes.size <= MAX_RESPONSE_BYTES) { "Response too large" }
        val root = JsonParser.parseString(String(bytes, StandardCharsets.UTF_8)).asJsonObject
        bazaarPrices = readPrices(root.getAsJsonObject("Bazaar"), ::readBazaarPrice)
        auctionLowestBin = readPrices(root.getAsJsonObject("Auction"), ::readPrice)
        etag = response.headers().firstValue("ETag").filter(VALID_ETAG::matches).orElse(null)
        LOGGER.info("Received {} Bazaar and {} Auction House prices.", bazaarPrices.size, auctionLowestBin.size)
        writeCaches()
    }

    private fun <T : Any> readPrices(prices: JsonObject?, read: (JsonElement) -> T?): Map<String, T> = buildMap {
        for ((id, value) in prices?.entrySet().orEmpty()) {
            if (VALID_ID.matches(id)) read(value)?.let { put(id, it) }
        }
    }

    private fun readPrice(value: JsonElement): Double? =
        value.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isNumber }?.asDouble?.takeIf { it.isFinite() && it > 0 }

    private fun readBazaarPrice(value: JsonElement): BazaarPrice? {
        if (!value.isJsonObject) return null
        val entry = value.asJsonObject
        val buy = entry.get("Buy")?.let(::readPrice) ?: Double.NaN
        val sell = entry.get("Sell")?.let(::readPrice) ?: Double.NaN
        return if (buy.isNaN() && sell.isNaN()) null else BazaarPrice(buy, sell)
    }

    private fun <T : Any> readCache(file: Path, read: (JsonElement) -> T?): Map<String, T> = try {
        if (!Files.exists(file)) emptyMap()
        else readPrices(JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8)).asJsonObject, read)
    } catch (e: Exception) {
        LOGGER.warn("Could not read price cache {} ({}).", file.fileName, e.javaClass.simpleName)
        emptyMap()
    }

    private fun writeCaches() {
        try {
            val bazaar = JsonObject()
            for ((id, price) in bazaarPrices) {
                bazaar.add(id, JsonObject().apply {
                    if (!price.instantBuyPrice.isNaN()) addProperty("Buy", price.instantBuyPrice)
                    if (!price.instantSellPrice.isNaN()) addProperty("Sell", price.instantSellPrice)
                })
            }
            val auction = JsonObject()
            for ((id, price) in auctionLowestBin) auction.addProperty(id, price)
            Files.writeString(BAZAAR_CACHE_FILE, bazaar.toString(), StandardCharsets.UTF_8)
            Files.writeString(AUCTION_CACHE_FILE, auction.toString(), StandardCharsets.UTF_8)
        } catch (e: Exception) {
            LOGGER.error("Failed to write price caches ({}).", e.javaClass.simpleName)
        }
    }
}
