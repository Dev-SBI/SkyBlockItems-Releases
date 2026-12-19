package SkyblockItems.Repo

import com.mojang.serialization.Dynamic
import io.github.moulberry.repo.data.NEUItem
import net.minecraft.SharedConstants
import net.minecraft.core.RegistryAccess
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.nbt.CompoundTag
import net.minecraft.nbt.NbtOps
import net.minecraft.nbt.TagParser
import net.minecraft.util.datafix.DataFixers
import net.minecraft.util.datafix.fixes.References
import net.minecraft.core.component.DataComponents
import net.minecraft.resources.Identifier
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.component.ItemAttributeModifiers
import org.apache.logging.log4j.LogManager

object SkyblockNbtApplier {
    private val LOGGER = LogManager.getLogger("SkyBlockItems/Nbt")

    private const val LEGACY_DATA_VERSION = 3337

    private val CURRENT_DATA_VERSION = SharedConstants.getCurrentVersion().dataVersion().version()

    val registryOps = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY).createSerializationContext(NbtOps.INSTANCE)

    fun apply(stack: ItemStack, neuItem: NEUItem?): ItemStack {
        if (neuItem == null || stack.isEmpty()) {
            return stack
        }
        val snbt = neuItem.nbttag
        if (snbt.isNullOrBlank()) {
            return stack
        }
        return try {
            val sanitized = stripLegacyListIndices(snbt)
            val capturedTag = TagParser.parseCompoundFully(sanitized)
            val legacyStack = CompoundTag()
            legacyStack.putString("id", BuiltInRegistries.ITEM.getKey(stack.item).toString())
            legacyStack.putByte("Count", 1.toByte())
            legacyStack.put("tag", capturedTag)
            val upgraded = DataFixers.getDataFixer().update(References.ITEM_STACK, Dynamic(NbtOps.INSTANCE, legacyStack), LEGACY_DATA_VERSION, CURRENT_DATA_VERSION)
            val result = ItemStack.CODEC.parse(registryOps, upgraded.value).resultOrPartial { error ->
                LOGGER.warn("Failed to parse upgraded NBT for skyblock item {}: {}", neuItem.skyblockItemId, error)
            }.orElse(ItemStack.EMPTY)
            if (result.isEmpty()) {
                return stack
            }
            result.set(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY)
            val modelId = capturedTag.getString("ItemModel").orElse(null)
            if (!modelId.isNullOrBlank()) {
                try {
                    result.set(DataComponents.ITEM_MODEL, Identifier.parse(modelId))
                } catch (badId: Exception) {
                    LOGGER.warn("Bad ItemModel id '{}' for skyblock item {}: {}", modelId, neuItem.skyblockItemId, badId.toString())
                }
            }
            result.count = stack.count
            result
        } catch (e: Exception) {
            LOGGER.warn("Failed to reconstruct NBT for skyblock item {}: {}", neuItem.skyblockItemId, e.toString())
            stack
        }
    }

    private fun stripLegacyListIndices(snbt: String): String = buildString(snbt.length) {
        var quote: Char? = null
        var index = 0
        while (index < snbt.length) {
            val char = snbt[index++]
            append(char)
            when {
                quote != null -> when {
                    char == '\\' && index < snbt.length -> append(snbt[index++])
                    char == quote -> quote = null
                }
                char == '"' || char == '\'' -> quote = char
                char == '[' || char == ',' -> {
                    var end = index
                    while (end < snbt.length && Character.isWhitespace(snbt[end])) end++
                    val start = end
                    while (end < snbt.length && snbt[end].isDigit()) end++
                    if (end > start && end < snbt.length && snbt[end] == ':') index = end + 1
                }
            }
        }
    }
}
