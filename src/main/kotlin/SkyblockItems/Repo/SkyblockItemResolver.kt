package SkyblockItems.Repo

import io.github.moulberry.repo.NEURepository
import io.github.moulberry.repo.data.NEUIngredient
import io.github.moulberry.repo.data.NEUItem
import SkyblockItems.Rei.RecipeFormatting
import SkyblockItems.Rei.SkyblockItemEntryDefinition
import net.minecraft.ChatFormatting
import net.minecraft.core.component.DataComponents
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.network.chat.Component
import net.minecraft.resources.Identifier
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import net.minecraft.world.item.component.ItemLore
import net.minecraft.world.item.component.ResolvableProfile
import net.minecraft.world.item.component.TooltipDisplay
import org.apache.logging.log4j.LogManager
import java.nio.charset.StandardCharsets
import java.util.Base64
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

object SkyblockItemResolver {
    private val LOGGER = LogManager.getLogger("SkyBlockItems/Items")

    private val RESOLVED_CACHE = ConcurrentHashMap<String, ItemStack>()

    @Volatile
    private var cachedForRepo: NEURepository? = null

    @Synchronized
    fun invalidateCacheIfRepoChanged(repository: NEURepository?) {
        if (repository != null && repository !== cachedForRepo) {
            invalidateCache(repository)
        }
    }

    @Synchronized
    fun invalidateCache(repository: NEURepository?) {
        RESOLVED_CACHE.clear()
        cachedForRepo = repository
    }

    fun primeCache(skyblockId: String?, stack: ItemStack?) {
        if (skyblockId == null || stack == null || stack.isEmpty()) {
            return
        }
        RESOLVED_CACHE.putIfAbsent(skyblockId, stack.copy())
    }

    fun snapshotResolvedCache(): Map<String, ItemStack> = java.util.Map.copyOf(RESOLVED_CACHE)

    fun isEmptySlot(ingredient: NEUIngredient?): Boolean = ingredient == null || ingredient === NEUIngredient.SENTINEL_EMPTY

    private const val COINS_SKYBLOCK_ID = "SKYBLOCK_COIN"

    fun resolve(repository: NEURepository, ingredient: NEUIngredient): ItemStack {
        if (isEmptySlot(ingredient)) {
            return ItemStack.EMPTY
        }
        val skyblockId = ingredient.itemId
        if (COINS_SKYBLOCK_ID.equals(skyblockId, ignoreCase = true)) {
            return buildCoinStack(ingredient.amount)
        }
        invalidateCacheIfRepoChanged(repository)
        val neuItem = repository.items.getItemBySkyblockId(skyblockId)
        val stack = resolveItemStack(neuItem, skyblockId)
        val amount = Math.round(ingredient.amount).toInt().coerceAtLeast(1)
        if (amount > stack.maxStackSize) {
            stack.count = 1
            val baseName = stack.get(DataComponents.CUSTOM_NAME) ?: Component.translatable(stack.item.descriptionId)
            stack.set(DataComponents.CUSTOM_NAME, Component.empty().append(baseName).append(Component.literal(" x" + RecipeFormatting.coins(amount)).withStyle { style ->
                style.withColor(ChatFormatting.GRAY).withItalic(false)
            }))
        } else {
            stack.count = amount
        }
        return stack
    }

    fun resolveItemStack(neuItem: NEUItem?, skyblockIdHint: String?): ItemStack {
        skyblockIdHint?.let { RESOLVED_CACHE[it] }?.let { return it.copy() }
        val stack = SkyblockNbtApplier.apply(resolveBaseItem(neuItem, skyblockIdHint), neuItem)
        val petReplacements = PetStatResolver.identifyPet(neuItem?.nbttag)?.let { pet ->
            PetStatResolver.resolveReplacements(NeuRepoManager.instance.repoDir, pet)
        }.orEmpty()
        fun parseText(text: String?) = LegacyTextParser.parseLegacyText(PetStatResolver.substitute(text, petReplacements))

        neuItem?.displayName?.let {
            stack.set(DataComponents.CUSTOM_NAME, parseText(it))
        }
        val lore = neuItem?.lore
        if (!lore.isNullOrEmpty()) {
            stack.set(DataComponents.LORE, ItemLore(lore.map(::parseText)))
        }
        val currentDisplay = stack.get(DataComponents.TOOLTIP_DISPLAY)
        if (currentDisplay != null && (currentDisplay.hideTooltip() || !currentDisplay.shows(DataComponents.LORE) || !currentDisplay.shows(DataComponents.CUSTOM_NAME))) {
            stack.set(DataComponents.TOOLTIP_DISPLAY, TooltipDisplay.DEFAULT)
        }
        val withRepoSkin = applyDirectSkullProfile(stack, neuItem, skyblockIdHint)
        val resolved = applySkullSkinIfPresent(withRepoSkin, skyblockIdHint)
        if (skyblockIdHint != null) {
            SkyblockItemEntryDefinition.tagWithSkyblockId(resolved, skyblockIdHint)
            RESOLVED_CACHE[skyblockIdHint] = resolved.copy()
        }
        return resolved
    }

    private fun applySkullSkinIfPresent(stack: ItemStack, skyblockId: String?): ItemStack {
        val skin = HypixelSkinManager.getSkin(skyblockId) ?: return stack
        val entry = SkullTextureCache.Entry(UUID.nameUUIDFromBytes(skin.toByteArray()).toString(), skin, null)
        return applyProfile(stack, SkullProfileResolver.buildProfile(entry))
    }

    private fun applyDirectSkullProfile(stack: ItemStack, neuItem: NEUItem?, skyblockId: String?): ItemStack {
        if (neuItem == null) {
            return stack
        }
        val repoSha = NeuRepoManager.instance.repositoryData?.revisionKey
        val entry = SkullTextureCache.get(repoSha, skyblockId)
            ?: SkullProfileResolver.resolveFromRawNbt(skyblockId, neuItem.nbttag)
                ?.also { SkullTextureCache.put(repoSha, skyblockId, it) }
            ?: return stack
        return applyProfile(stack, SkullProfileResolver.buildProfile(entry))
    }

    private fun applyProfile(stack: ItemStack, profile: ResolvableProfile): ItemStack {
        val headStack = if (stack.item === Items.PLAYER_HEAD) stack else ItemStack(Items.PLAYER_HEAD, stack.count).apply {
            stack.get(DataComponents.CUSTOM_NAME)?.let { set(DataComponents.CUSTOM_NAME, it) }
            stack.get(DataComponents.LORE)?.let { set(DataComponents.LORE, it) }
        }
        headStack.set(DataComponents.PROFILE, profile)
        return headStack
    }

    private fun buildCoinStack(amount: Double): ItemStack {
        val (uuid, texture) = when {
            amount >= 10_000_000 ->
                "0af8df1f-098c-3b72-ac6b-65d65fd0b668" to "7b951fed6a7b2cbc2036916dec7a46c4a56481564d14f945b6ebc03382766d3b"
            amount >= 100_000 ->
                "94fa2455-2881-31fe-bb4e-e3e24d58dbe3" to "c9b77999fed3a2758bfeaf0793e52283817bea64044bf43ef29433f954bb52f6"
            else ->
                "2070f6cb-f5db-367a-acd0-64d39a7e5d1b" to "538071721cc5b4cd406ce431a13f86083a8973e1064d2f8897869930ee6e5237"
        }
        val texturesJson = """{"textures":{"SKIN":{"url":"http://textures.minecraft.net/texture/$texture"}}}"""
        val base64Value = Base64.getEncoder().encodeToString(texturesJson.toByteArray(StandardCharsets.UTF_8))
        val stack = ItemStack(Items.PLAYER_HEAD)
        stack.set(DataComponents.PROFILE, SkullProfileResolver.buildProfile(SkullTextureCache.Entry(uuid, base64Value, null)))
        stack.set(DataComponents.CUSTOM_NAME, Component.literal(RecipeFormatting.coins(amount) + " Coins").withStyle { style ->
            style.withColor(ChatFormatting.GOLD).withItalic(false)
        })
        return stack
    }

    private fun resolveBaseItem(neuItem: NEUItem?, skyblockIdHint: String?): ItemStack {
        val minecraftId = neuItem?.minecraftItemId
        if (minecraftId.isNullOrBlank()) {
            LOGGER.debug("No minecraft item id for skyblock item {}", skyblockIdHint)
            return ItemStack(Items.BARRIER)
        }
        val namespaced = if (':' in minecraftId) minecraftId else "minecraft:$minecraftId"
        val id = Identifier.tryParse(namespaced.lowercase())
        val item = id?.let { BuiltInRegistries.ITEM.getValue(it) }
        if (item == null || item === Items.AIR) {
            LOGGER.debug("Unknown minecraft item id '{}' for skyblock item {}", minecraftId, skyblockIdHint)
            return ItemStack(Items.BARRIER)
        }
        return ItemStack(item)
    }
}
