package SkyblockItems.Repo

import java.nio.file.Files
import java.nio.file.Path
import java.util.concurrent.CompletableFuture
import java.util.concurrent.Executors
import io.github.moulberry.repo.NEURepository
import io.github.moulberry.repo.data.NEUCraftingRecipe
import io.github.moulberry.repo.data.NEUForgeRecipe
import io.github.moulberry.repo.data.NEUKatUpgradeRecipe
import io.github.moulberry.repo.data.NEUMobDropRecipe
import SkyblockItems.Config.ModPaths
import SkyblockItems.Repo.Essence.EssenceStore
import SkyblockItems.Repo.Reforge.ReforgeStore
import org.apache.logging.log4j.LogManager

class NeuRepoManager(private val downloader: RepoDownloader) {
    @Volatile
    var repositoryData: RepositoryData? = null
        private set

    val loadedRepository: NEURepository? get() = repositoryData?.repository

    val repoDir: Path get() = downloader.repoDir

    @Volatile
    var statusListener: (String) -> Unit = {}

    private var fetchAnnounced = false

    private var failureAnnounced = false

    private var loadInFlight: CompletableFuture<NEURepository?>? = null

    private var changeCheckInFlight: CompletableFuture<Boolean>? = null

    private val executor = Executors.newSingleThreadExecutor { r ->
        Thread(r, "skyblock-repo-loader").apply { isDaemon = true }
    }

    private fun announceFetching() {
        if (fetchAnnounced) {
            return
        }
        fetchAnnounced = true
        statusListener("Fetching new repo...")
    }

    private fun announceFailure() {
        if (failureAnnounced) {
            return
        }
        failureAnnounced = true
        statusListener(if (repositoryData == null) "Repo unavailable - see the log for details." else "Repo update failed - see the log for details.")
    }

    @Synchronized
    fun ensureLoaded(): CompletableFuture<NEURepository?> {
        val cached = loadedRepository
        if (cached != null && hasCompleteRepository()) {
            return CompletableFuture.completedFuture(cached)
        }
        return loadAsync()
    }

    @Synchronized
    fun loadAsync(): CompletableFuture<NEURepository?> {
        loadInFlight?.let { return it }
        val created = CompletableFuture.supplyAsync(::loadOrDownload, executor)
        loadInFlight = created
        created.whenComplete { _, _ ->
            synchronized(this) {
                loadInFlight = null
            }
        }
        return created
    }

    @Synchronized
    fun checkForDiskChanges(): CompletableFuture<Boolean> {
        changeCheckInFlight?.let { return it }
        val created = CompletableFuture.supplyAsync(::reloadIfDiskChanged, executor)
        changeCheckInFlight = created
        created.whenComplete { _, _ ->
            synchronized(this) {
                changeCheckInFlight = null
            }
        }
        return created
    }

    private fun reloadIfDiskChanged(): Boolean {
        if (!hasCompleteRepository()) {
            announceFailure()
            return false
        }
        val sha = downloader.loadSavedSha()
        val current = repositoryData
        if (current != null && current.revisionKey == sha) return false
        LOGGER.info("NEU repo change detected on disk ({} -> {}).", current?.revisionKey, sha)
        return loadFromDisk(sha)
    }

    fun checkForUpdatesOnJoin(): CompletableFuture<Boolean> =
        CompletableFuture.supplyAsync({
            val incomplete = !hasCompleteRepository()
            if (incomplete) {
                announceFetching()
            }
            val newSha = downloader.checkForUpdate(incomplete)
            if (newSha == null) {
                if (incomplete) {
                    announceFailure()
                }
                return@supplyAsync false
            }
            announceFetching()
            if (!downloader.downloadAndApply(newSha)) {
                announceFailure()
                return@supplyAsync false
            }
            LOGGER.info("NEU repo change detected after downloading {}.", newSha)
            loadFromDisk(downloader.loadSavedSha())
        }, executor)

    private fun loadOrDownload(): NEURepository? {
        if (!hasCompleteRepository()) {
            LOGGER.info("NEU repository at {} is missing or incomplete; downloading repository data.", repoDir)
            announceFetching()
            val sha = downloader.checkForUpdate(true)
            if (sha == null || !downloader.downloadAndApply(sha)) {
                announceFailure()
                return loadedRepository
            }
        }
        loadFromDisk(downloader.loadSavedSha())
        return loadedRepository
    }

    private fun loadFromDisk(sha: String?): Boolean {
        if (!hasCompleteRepository()) {
            announceFailure()
            return false
        }
        val previous = repositoryData
        val replacement = try {
            val repository = NEURepository.of(repoDir)
            repository.reload()
            buildRepositoryData(repository, sha)
        } catch (e: Exception) {
            LOGGER.warn("NEU repo load failed. Keeping the previous valid repository at {}.", previous?.revisionKey ?: "none", e)
            announceFailure()
            return false
        }
        val repository = replacement.repository
        val oldForgeCount = previous?.forgeRecipes?.size ?: 0
        repositoryData = replacement
        LOGGER.info("Successfully replaced the active NEU repository at revision {} ({} items).", replacement.revisionKey, repository.items.items.size)
        try {
            invalidateDerivedCaches(repository)
            LOGGER.info("Invalidated caches and indexes derived from the previous NEU repository.")
            ReforgeStore.reload(repoDir)
            EssenceStore.reload(repoDir)
            NpcShopIndex.ensureBuilt(this, repository).handle { entries, error ->
                if (error != null) {
                    LOGGER.warn("Failed to rebuild the NPC shop index.", error)
                }
                entries
            }.join()
        } catch (e: Exception) {
            LOGGER.error("The NEU repository was replaced, but a derived cache rebuild failed.", e)
            announceFailure()
            return true
        }
        LOGGER.info("Rebuilt repository indexes ({} crafting, {} Forge, {} mob-drop, {} Kat upgrade, {} NPC shop). Forge recipe count: {} -> {}.", replacement.craftingRecipes.size, replacement.forgeRecipes.size, replacement.mobDropRecipes.size, replacement.petUpgradeRecipes.size, NpcShopIndex.getEntries(this).size, oldForgeCount, replacement.forgeRecipes.size)
        if (previous == null || fetchAnnounced || failureAnnounced) {
            statusListener("Repo loaded - refreshing items and recipes.")
        }
        fetchAnnounced = false
        failureAnnounced = false
        return true
    }

    private fun invalidateDerivedCaches(repository: NEURepository) {
        NpcShopIndex.invalidate()
        ReforgeStore.invalidate()
        EssenceStore.invalidate()
        PetStatResolver.invalidateCache()
        SkyblockWikiManager.invalidateCache()
        SkyblockItemResolver.invalidateCache(repository)
    }

    fun hasCompleteRepository(): Boolean =
        Files.isDirectory(repoDir.resolve("items")) && Files.isDirectory(repoDir.resolve("constants"))

    data class RepositoryData(
        val repository: NEURepository,
        val revisionKey: String?,
        val craftingRecipes: List<NEUCraftingRecipe>,
        val forgeRecipes: List<NEUForgeRecipe>,
        val mobDropRecipes: List<NEUMobDropRecipe>,
        val petUpgradeRecipes: List<NEUKatUpgradeRecipe>,
    )

    companion object {
        private val LOGGER = LogManager.getLogger("SkyBlockItems/Repo")

        val instance by lazy { NeuRepoManager(RepoDownloader(ModPaths.configDir.resolve("NEUrepo"), LOGGER)) }

        private fun buildRepositoryData(repo: NEURepository, sha: String?): RepositoryData {
            val crafting = ArrayList<NEUCraftingRecipe>()
            val forge = ArrayList<NEUForgeRecipe>()
            val mobDrops = ArrayList<NEUMobDropRecipe>()
            val petUpgrades = ArrayList<NEUKatUpgradeRecipe>()
            for (item in repo.items.items.values) {
                val recipes = item.recipes
                if (recipes.isNullOrEmpty()) {
                    continue
                }
                crafting += RecipeDedup.dedupe(recipes.filterIsInstance<NEUCraftingRecipe>(), RecipeDedup::craftingSignature)
                forge += RecipeDedup.dedupe(recipes.filterIsInstance<NEUForgeRecipe>(), RecipeDedup::forgeSignature)
                mobDrops += RecipeDedup.dedupe(recipes.filterIsInstance<NEUMobDropRecipe>(), RecipeDedup::mobDropSignature)
                petUpgrades += RecipeDedup.dedupe(recipes.filterIsInstance<NEUKatUpgradeRecipe>(), RecipeDedup::katUpgradeSignature)
            }
            DungeonRewards.addMissingRewards(repo, mobDrops)
            return RepositoryData(
                repo, sha, java.util.List.copyOf(crafting), java.util.List.copyOf(forge),
                java.util.List.copyOf(mobDrops), java.util.List.copyOf(petUpgrades),
            )
        }
    }
}
