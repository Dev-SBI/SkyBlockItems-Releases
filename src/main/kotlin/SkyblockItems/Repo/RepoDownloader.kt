package SkyblockItems.Repo

import com.google.gson.JsonObject
import com.google.gson.JsonParser
import java.io.IOException
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.nio.file.Files
import java.nio.file.Path
import java.time.Duration
import java.util.Comparator
import java.util.zip.ZipFile
import org.apache.logging.log4j.Logger

class RepoDownloader(
    repoPath: Path,
    private val logger: Logger,
    private val latestCommitUrl: URI = URI.create("https://api.github.com/repos/$OWNER/$REPO/commits/$BRANCH"),
    private val archiveBaseUrl: URI = URI.create("https://github.com/$OWNER/$REPO/archive/"),
) {
    val repoDir = repoPath.toAbsolutePath().normalize()
    private val commitFile = repoDir.resolve("currentCommit.json")
    private val httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(15)).followRedirects(HttpClient.Redirect.NORMAL).build()

    init {
        try {
            Files.createDirectories(repoDir)
        } catch (e: IOException) {
            logger.error("Could not create NEU repository directory {}. Repository operations will retry later.", repoDir, e)
        }
    }

    fun loadSavedSha(): String? = try {
        if (Files.isRegularFile(commitFile)) {
            JsonParser.parseString(Files.readString(commitFile)).asJsonObject.get("sha")?.asString
        } else null
    } catch (e: Exception) {
        logger.debug("Could not read saved NEU repo commit ({}).", e.toString())
        null
    }

    private fun saveSha(sha: String) {
        val json = JsonObject()
        json.addProperty("sha", sha)
        json.addProperty("time", System.currentTimeMillis())
        Files.writeString(commitFile, json.toString())
    }

    private fun fetchLatestSha(): String {
        val request = HttpRequest.newBuilder(latestCommitUrl).header("Accept", "application/vnd.github+json").timeout(Duration.ofSeconds(15)).GET().build()
        val response = httpClient.send(request, HttpResponse.BodyHandlers.ofString())
        if (response.statusCode() != 200) {
            throw IOException("GitHub API returned HTTP " + response.statusCode())
        }
        return JsonParser.parseString(response.body()).asJsonObject.get("sha").asString
    }

    fun checkForUpdate(force: Boolean): String? {
        val latestSha = try {
            fetchLatestSha()
        } catch (e: Exception) {
            logger.warn("Could not reach GitHub to check for SkyBlock item repo updates ({}).", e.toString())
            return null
        }
        if (!force && latestSha == loadSavedSha()) {
            logger.debug("SkyBlock item repo already up to date ({})", latestSha)
            return null
        }
        return latestSha
    }

    fun downloadAndApply(sha: String): Boolean {
        var zip: Path? = null
        var stagingDir: Path? = null
        try {
            Files.createDirectories(repoDir.parent)
            zip = Files.createTempFile("skyblock-repo", ".zip")
            logger.info("Downloading SkyBlock item repo (-> {})", sha)
            downloadArchive(archiveBaseUrl.resolve("$sha.zip"), zip)
            stagingDir = Files.createTempDirectory(repoDir.parent, "${repoDir.fileName}.update-staging-")
            extract(zip, stagingDir)
            deleteRecursively(repoDir)
            Files.move(stagingDir, repoDir)
            saveSha(sha)
            logger.info("SkyBlock item repo updated to {}.", sha)
            return true
        } catch (e: Exception) {
            logger.error("Failed to prepare/install SkyBlock item repo.", e)
            return false
        } finally {
            zip?.let(::deleteQuietly)
            stagingDir?.let(::deleteQuietly)
        }
    }

    private fun downloadArchive(url: URI, zip: Path) {
        val request = HttpRequest.newBuilder(url).timeout(Duration.ofSeconds(60)).GET().build()
        val response = httpClient.send(request, HttpResponse.BodyHandlers.ofFile(zip))
        if (response.statusCode() != 200) {
            throw IOException("GitHub archive download returned HTTP " + response.statusCode())
        }
    }

    private fun extract(zipFile: Path, targetDir: Path) {
        ZipFile(zipFile.toFile()).use { zip ->
            for (entry in zip.entries()) {
                val relative = entry.name.substringAfter('/', "")
                if (relative.isEmpty()) continue
                val outPath = targetDir.resolve(relative).normalize()
                if (!outPath.startsWith(targetDir)) throw IOException("Zip entry escapes target directory (zip-slip): ${entry.name}")
                if (entry.isDirectory) {
                    Files.createDirectories(outPath)
                } else {
                    Files.createDirectories(outPath.parent)
                    zip.getInputStream(entry).use { Files.copy(it, outPath) }
                }
            }
        }
    }

    private fun deleteQuietly(path: Path) {
        try {
            deleteRecursively(path)
        } catch (e: IOException) {
            logger.warn("Could not clean up temporary repository path {} ({}).", path, e.toString())
        }
    }

    private fun deleteRecursively(path: Path) {
        if (!Files.exists(path)) return
        Files.walk(path).use { paths ->
            for (entry in paths.sorted(Comparator.reverseOrder()).toList()) {
                Files.delete(entry)
            }
        }
    }

    companion object {
        private const val OWNER = "NotEnoughUpdates"
        private const val REPO = "NotEnoughUpdates-REPO"
        private const val BRANCH = "master"
    }
}
