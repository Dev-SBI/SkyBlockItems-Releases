package SkyblockItems.Rei

import java.util.concurrent.CompletableFuture
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import dev.architectury.event.EventResult
import me.shedaniel.rei.RoughlyEnoughItemsCoreClient
import me.shedaniel.rei.api.client.entry.filtering.base.BasicFilteringRule
import me.shedaniel.rei.api.client.plugins.REIClientPlugin
import me.shedaniel.rei.api.client.registry.category.CategoryRegistry
import me.shedaniel.rei.api.client.registry.category.visibility.CategoryVisibilityPredicate
import me.shedaniel.rei.api.client.registry.display.DisplayCategory
import me.shedaniel.rei.api.client.registry.display.DisplayRegistry
import me.shedaniel.rei.api.client.registry.display.visibility.DisplayVisibilityPredicate
import me.shedaniel.rei.api.client.registry.entry.EntryRegistry
import me.shedaniel.rei.api.client.registry.screen.ScreenRegistry
import me.shedaniel.rei.api.common.display.Display
import me.shedaniel.rei.api.common.entry.EntryStack
import me.shedaniel.rei.api.common.plugins.PluginManager
import me.shedaniel.rei.api.common.registry.ReloadStage
import me.shedaniel.rei.impl.common.plugins.ReloadManagerImpl
import SkyblockItems.SkyblockItems
import SkyblockItems.InventoryButtons.InventoryButtons
import SkyblockItems.Repo.HypixelSkinManager
import SkyblockItems.Repo.NeuRepoManager
import SkyblockItems.Repo.NeuRepoManager.RepositoryData
import SkyblockItems.Repo.NpcShopIndex
import SkyblockItems.Repo.SkullTextureCache
import SkyblockItems.Repo.SkyblockItemCache
import SkyblockItems.Repo.SkyblockItemResolver
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen
import net.minecraft.resources.Identifier
import net.minecraft.world.item.ItemStack

class SkyblockReiPlugin : REIClientPlugin {
    private var reloadSession = -1L

    private var registeredForReload: RepositoryData? = null

    private data class PreparedItems(val data: RepositoryData, val stacks: List<ItemStack>)

    private data class CachedItemLoad(val data: RepositoryData?, val stacks: List<SkyblockItemCache.CachedStack>)

    override fun preStage(manager: PluginManager<REIClientPlugin>, stage: ReloadStage) {
        if (stage == ReloadStage.START) {
            reloadSession = refreshState.session
            registeredForReload = null
        }
    }

    override fun postStage(manager: PluginManager<REIClientPlugin>, stage: ReloadStage) {
        if (stage != ReloadStage.END) {
            return
        }
        val completedSession = reloadSession
        val registered = registeredForReload
        Minecraft.getInstance().execute {
            if (completedSession != refreshState.session) {
                return@execute
            }
            reiPluginsRegistered = true
            val current = registered?.takeIf { it === NeuRepoManager.instance.repositoryData }
            refreshState.completed(completedSession, current)
            val count = if (current != null) preparedItems?.stacks?.size ?: 0 else 0
            SkyblockItems.logger.info("REI lifecycle completed for session {} with {} current SBI entries.", completedSession, count)
        }
    }

    override fun registerCategories(registry: CategoryRegistry) {
        SkyblockItemEntryDefinition.registerType()
        registry.add(SkyblockCraftingCategory())
        registry.registerVisibilityPredicate(SkyblockCraftingCategory.hideVanillaCrafting())
        registry.add(SkyblockReforgeCategory())
        registry.add(SkyblockReforgeStoneCategory())
        registry.add(SkyblockForgeCategory())
        registry.add(SkyblockEssenceCategory())
        registry.add(SkyblockItemUpgradeCategory())
        registry.add(SkyblockPetUpgradeCategory())
        registry.add(SkyblockMobDropCategory())
        registry.add(SkyblockNpcShopCategory())
        registry.add(SkyblockInfoCategory())
        registry.registerVisibilityPredicate(object : CategoryVisibilityPredicate {
            override fun getPriority(): Double = 1000.0

            override fun handleCategory(category: DisplayCategory<*>): EventResult = hideSkyblockerInfo(category)
        })
    }

    override fun registerBasicEntryFiltering(rule: BasicFilteringRule<*>) {
        rule.hide {
            EntryRegistry.getInstance().entryStacks.filter { stack ->
                (stack.value as? ItemStack)?.let(SkyblockItemEntryDefinition::getSkyblockId) == null
            }.toList()
        }
    }

    override fun registerEntries(registry: EntryRegistry) {
        SkyblockItemEntryDefinition.registerType()
        startBootstrap()
        pushPreparedItemEntries(registry)
        SkyblockItems.logger.info("Using only asynchronously prepared SkyBlock item data during REI initialization.")
    }

    private fun pushPreparedItemEntries(registry: EntryRegistry) {
        val prepared = preparedItems
        if (reloadSession != refreshState.session || prepared == null || prepared.data !== NeuRepoManager.instance.repositoryData) {
            return
        }
        val started = System.nanoTime()
        val entries = prepared.stacks.map { EntryStack.of(SkyblockItemEntryDefinition.TYPE, it) }
        registry.addEntries(entries)
        registeredForReload = prepared.data
        SkyblockItems.logger.info("Registered {} prepared SkyBlock item entries for session {} in {} ms.", entries.size, reloadSession, TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - started))
    }

    override fun registerScreens(registry: ScreenRegistry) {
        registry.registerFocusedStack(SkyblockFocusedStackProvider())
        registry.exclusionZones().register(AbstractContainerScreen::class.java, InventoryButtons::ExclusionZones)
    }

    override fun registerDisplays(registry: DisplayRegistry) {
        registry.registerDisplayGenerator(SkyblockCraftingCategory.ID, SkyblockCraftingDisplayGenerator)
        registry.registerDisplayGenerator(SkyblockReforgeCategory.ID, SkyblockReforgeDisplayGenerator)
        registry.registerDisplayGenerator(SkyblockReforgeStoneCategory.ID, SkyblockReforgeStoneDisplayGenerator)
        registry.registerDisplayGenerator(SkyblockForgeCategory.ID, SkyblockForgeDisplayGenerator)
        registry.registerDisplayGenerator(SkyblockEssenceCategory.ID, SkyblockEssenceDisplayGenerator)
        registry.registerDisplayGenerator(SkyblockItemUpgradeCategory.ID, SkyblockItemUpgradeDisplayGenerator)
        registry.registerDisplayGenerator(SkyblockPetUpgradeCategory.ID, SkyblockPetUpgradeDisplayGenerator)
        registry.registerDisplayGenerator(SkyblockMobDropCategory.ID, SkyblockMobDropDisplayGenerator)
        registry.registerDisplayGenerator(SkyblockNpcShopCategory.ID, SkyblockNpcShopDisplayGenerator)
        registry.registerDisplayGenerator(SkyblockInfoCategory.ID, SkyblockInfoDisplayGenerator)
        registry.registerVisibilityPredicate(object : DisplayVisibilityPredicate {
            override fun getPriority(): Double = 1000.0

            override fun handleDisplay(category: DisplayCategory<*>, display: Display): EventResult = hideSkyblockerInfo(category)
        })
        val repository = NeuRepoManager.instance.loadedRepository
        if (repository != null) {
            SkyblockItemResolver.invalidateCacheIfRepoChanged(repository)
        } else {
            SkyblockItems.logger.info("SkyBlock item repo is not loaded yet; dynamic display generators will use it as soon as the background repo load completes.")
        }
    }

    override fun getPriority(): Double = 100.0

    companion object {
        private val SKYBLOCKER_INFO_ID: Identifier = Identifier.fromNamespaceAndPath("skyblocker", "skyblock_info")

        @Volatile
        private var reiPluginsRegistered = false

        @Volatile
        private var preparedItems: PreparedItems? = null

        @Volatile
        private var bootstrapFuture: CompletableFuture<Void>? = null

        private val itemResolveExecutor = Executors.newSingleThreadExecutor { r ->
            Thread(r, "skyblock-rei-resolver").apply { isDaemon = true }
        }

        private val refreshState = ReiRefreshState()

        private var activeConnection: Any? = null

        private var livePushInProgress = false

        private var failedPreparation: RepositoryData? = null

        private var pendingCachedStacks: List<SkyblockItemCache.CachedStack> = emptyList()

        private var pendingCacheIndex = 0

        private val decodedCachedStacks = mutableListOf<ItemStack>()

        private var cacheReadComplete = false

        private val cacheDecodeBudgetNanos = TimeUnit.MILLISECONDS.toNanos(2)

        private var pendingCacheData: RepositoryData? = null

        private var reloadIdleTicks = 0

        private fun hideSkyblockerInfo(category: DisplayCategory<*>): EventResult =
            if (category.categoryIdentifier.identifier == SKYBLOCKER_INFO_ID) EventResult.interruptFalse() else EventResult.pass()

        @Synchronized
        private fun clearBootstrap(future: CompletableFuture<Void>) {
            if (bootstrapFuture === future) {
                bootstrapFuture = null
            }
        }

        @Synchronized
        fun startBootstrap() {
            if (bootstrapFuture != null) return
            val manager = NeuRepoManager.instance
            val repoReady = manager.ensureLoaded().thenCompose { repository ->
                repository?.let { NpcShopIndex.ensureBuilt(manager, it).handle { _, _ -> null } }
                    ?: CompletableFuture.completedFuture(null)
            }
            val loading = CompletableFuture.allOf(repoReady, HypixelSkinManager.ensureLoaded())
            bootstrapFuture = loading
            loading.whenComplete { _, error ->
                if (error != null) {
                    clearBootstrap(loading)
                    SkyblockItems.logger.error("SkyBlock REI bootstrap failed; a later join can retry.", error)
                    return@whenComplete
                }
                SkyblockItems.logger.info("SkyBlock REI data bootstrap completed.")
                readCachedItems(manager, loading)
            }
        }

        private fun readCachedItems(manager: NeuRepoManager, loading: CompletableFuture<Void>) {
            CompletableFuture.supplyAsync({
                val data = manager.repositoryData
                val stacks = data?.let { SkyblockItemCache.readCachedStacks(it.revisionKey) }.orEmpty()
                CachedItemLoad(data, stacks)
            }, itemResolveExecutor).whenComplete { cached, error ->
                Minecraft.getInstance().execute {
                    when {
                        error != null -> {
                            SkyblockItems.logger.warn("Could not prepare the resolved-item cache; resolving repository items.", error)
                            cacheReadComplete = true
                        }
                        cached.data === manager.repositoryData -> {
                            pendingCachedStacks = cached.stacks
                            pendingCacheData = cached.data
                            pendingCacheIndex = 0
                            decodedCachedStacks.clear()
                            cacheReadComplete = cached.stacks.isEmpty()
                            if (cached.data == null) clearBootstrap(loading)
                        }
                        pendingCachedStacks.isEmpty() -> cacheReadComplete = true
                    }
                    tryLivePushOnClient()
                }
            }
        }

        fun onConnectionJoined(connection: Any) {
            if (connection === activeConnection) {
                return
            }
            activeConnection = connection
            refreshState.connect()
            reiPluginsRegistered = false
            reloadIdleTicks = 0
            failedPreparation = null
            startBootstrap()
            tryLivePushOnClient()
            preparedItems?.let { refreshState.request(it.data) }
            SkyblockItems.logger.info("SBI REI connection ready for session {}.", refreshState.session)
        }

        fun onConnectionClosed(connection: Any) {
            if (connection !== activeConnection) {
                return
            }
            activeConnection = null
            refreshState.disconnect()
            reiPluginsRegistered = false
            reloadIdleTicks = 0
        }

        fun tryLivePush() {
            Minecraft.getInstance().execute(SkyblockReiPlugin::tryLivePushOnClient)
        }

        fun processPendingItemCache() {
            if (pendingCachedStacks.isEmpty() || Minecraft.getInstance().connection == null) {
                return
            }
            val data = pendingCacheData
            if (data == null || data !== NeuRepoManager.instance.repositoryData) {
                clearPendingCache()
                tryLivePushOnClient()
                return
            }
            if (pendingCacheIndex == 0) {
                SkyblockItemResolver.invalidateCacheIfRepoChanged(data.repository)
            }
            pendingCacheIndex = processCacheBatch(pendingCachedStacks, pendingCacheIndex, { cached ->
                val stack = SkyblockItemCache.decodeCachedStack(cached)
                if (!stack.isEmpty) decodedCachedStacks.add(stack)
            }, System::nanoTime)
            if (pendingCacheIndex < pendingCachedStacks.size) {
                return
            }
            if (decodedCachedStacks.size == data.repository.items.items.size) {
                val prepared = PreparedItems(data, decodedCachedStacks.toList())
                preparedItems = prepared
                refreshState.request(data)
                SkyblockItems.logger.info("Loaded {} SkyBlock items from the local resolved-item cache.", prepared.stacks.size)
            } else {
                SkyblockItems.logger.warn("Resolved-item cache is incomplete; resolving the repository before REI registration.")
            }
            clearPendingCache()
            tryLivePushOnClient()
        }

        private fun clearPendingCache() {
            pendingCachedStacks = emptyList()
            pendingCacheData = null
            pendingCacheIndex = 0
            decodedCachedStacks.clear()
            cacheReadComplete = true
        }

        internal fun <T> processCacheBatch(items: List<T>, start: Int, decode: (T) -> Unit, clock: () -> Long): Int {
            val started = clock()
            val end = minOf(start + 100, items.size)
            var index = start
            while (index < end) {
                decode(items[index++])
                if (clock() - started >= cacheDecodeBudgetNanos) {
                    break
                }
            }
            return index
        }

        fun onRepositoryReloaded() {
            Minecraft.getInstance().execute {
                val data = NeuRepoManager.instance.repositoryData ?: return@execute
                clearPendingCache()
                failedPreparation = null
                refreshState.request(data)
                refreshState.retry()
                tryLivePushOnClient()
            }
        }

        private fun tryLivePushOnClient() {
            if (!cacheReadComplete || pendingCachedStacks.isNotEmpty() || Minecraft.getInstance().connection == null) {
                return
            }
            val data = NeuRepoManager.instance.repositoryData
            if (data == null || livePushInProgress || failedPreparation === data) {
                return
            }
            if (preparedItems?.data === data) {
                refreshState.request(data)
                return
            }
            livePushInProgress = true
            CompletableFuture.supplyAsync({
                SkyblockItemResolver.invalidateCacheIfRepoChanged(data.repository)
                resolveAllItemStacks(data)
            }, itemResolveExecutor).whenComplete { stacks, error ->
                Minecraft.getInstance().execute { finishLivePush(data, stacks, error) }
            }
        }

        private fun finishLivePush(data: RepositoryData, stacks: List<ItemStack>?, error: Throwable?) {
            livePushInProgress = false
            if (data !== NeuRepoManager.instance.repositoryData) {
                SkyblockItemResolver.invalidateCache(NeuRepoManager.instance.loadedRepository)
                tryLivePushOnClient()
                return
            }
            if (error != null || stacks == null) {
                failedPreparation = data
                SkyblockItems.logger.error("Preparing SkyBlock REI entries failed; a later readiness event can retry.", error)
                return
            }
            preparedItems = PreparedItems(data, stacks)
            refreshState.request(data)
            SkyblockItems.logger.info("Prepared {} SkyBlock item entries for repository {}.", stacks.size, data.revisionKey)
            val snapshot = SkyblockItemResolver.snapshotResolvedCache()
            CompletableFuture.runAsync({
                if (data !== NeuRepoManager.instance.repositoryData) {
                    return@runAsync
                }
                val json = SkyblockItemCache.serialize(data.revisionKey, snapshot)
                if (json != null && data === NeuRepoManager.instance.repositoryData) {
                    SkyblockItemCache.writeSerialized(json)
                }
                SkullTextureCache.flush()
            }, itemResolveExecutor)
        }

        fun processPendingReiRefresh() {
            val reloading = isReiReloading()
            val running = refreshState.running
            if (running != null) {
                if (reloading) {
                    reloadIdleTicks = 0
                } else if (++reloadIdleTicks >= 2) {
                    refreshState.failed(running)
                    SkyblockItems.logger.warn("REI reload ended before SBI completed registration; retaining its refresh request.")
                }
                return
            }
            val minecraft = Minecraft.getInstance()
            val level = minecraft.level ?: return
            val prepared = preparedItems ?: return
            val ready = activeConnection != null && minecraft.connection === activeConnection &&
                prepared.stacks.isNotEmpty() && prepared.data === NeuRepoManager.instance.repositoryData
            val request = refreshState.begin(ready, reloading) ?: return
            reloadIdleTicks = 0
            SkyblockItems.logger.info("SBI requested REI {} for session {} and repository {}.", if (reiPluginsRegistered) "refresh" else "initialization", request.session, prepared.data.revisionKey)
            try {
                RoughlyEnoughItemsCoreClient.reloadPlugins(null, null, level.registryAccess())
            } catch (error: RuntimeException) {
                refreshState.failed(request)
                SkyblockItems.logger.error("Could not request the SBI REI reload.", error)
            }
        }

        private fun isReiReloading(): Boolean = PluginManager.areAnyReloading() || ReloadManagerImpl.countRunningReloadTasks() > 0

        private fun resolveAllItemStacks(data: RepositoryData): List<ItemStack> =
            data.repository.items.items.values.mapNotNull { item ->
                if (data !== NeuRepoManager.instance.repositoryData) return emptyList()
                SkyblockItemResolver.resolveItemStack(item, item.skyblockItemId).takeUnless { it.isEmpty }
            }
    }
}
