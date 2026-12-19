package SkyblockItems.Rei

import com.google.gson.JsonParser
import java.util.stream.Stream
import kotlin.jvm.optionals.getOrNull
import me.shedaniel.rei.api.client.entry.renderer.EntryRenderer
import me.shedaniel.rei.api.client.gui.widgets.TooltipContext
import me.shedaniel.rei.api.common.entry.EntrySerializer
import me.shedaniel.rei.api.common.entry.EntryStack
import me.shedaniel.rei.api.common.entry.comparison.ComparisonContext
import me.shedaniel.rei.api.common.entry.type.EntryDefinition
import me.shedaniel.rei.api.common.entry.type.EntryType
import me.shedaniel.rei.api.common.entry.type.EntryTypeRegistry
import me.shedaniel.rei.api.common.entry.type.VanillaEntryTypes
import SkyblockItems.SkyblockItems
import net.minecraft.CrashReport
import net.minecraft.CrashReportCategory
import net.minecraft.core.component.DataComponents
import net.minecraft.core.registries.Registries
import net.minecraft.nbt.CompoundTag
import net.minecraft.network.chat.Component
import net.minecraft.resources.Identifier
import net.minecraft.tags.TagKey
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.component.CustomData

object SkyblockItemEntryDefinition : EntryDefinition<ItemStack> {
    private const val SKYBLOCK_ID_KEY = "SkyBlockItemsId"

    private val typeId = Identifier.fromNamespaceAndPath(SkyblockItems.MOD_ID, "skyblock_item")
    val TYPE: EntryType<ItemStack> = EntryType.deferred(typeId)

    private val vanilla by lazy { VanillaEntryTypes.ITEM.definition }

    fun registerType() {
        EntryTypeRegistry.getInstance().register(typeId, this)
    }

    fun tagWithSkyblockId(stack: ItemStack, skyblockId: String?) {
        skyblockId ?: return
        val tag = stack.get(DataComponents.CUSTOM_DATA)?.copyTag() ?: CompoundTag()
        tag.putString(SKYBLOCK_ID_KEY, skyblockId)
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag))
    }

    fun getSkyblockId(stack: ItemStack): String? {
        val tag = stack.get(DataComponents.CUSTOM_DATA)?.copyTag() ?: return null
        return tag.getString(SKYBLOCK_ID_KEY).getOrNull() ?: tag.getString("SkyblockRecipeViewerId").getOrNull()
    }

    fun getSkyblockId(entry: EntryStack<*>): String? {
        val type = entry.type
        if (type !== TYPE && type !== VanillaEntryTypes.ITEM) return null
        val stack = entry.value as? ItemStack ?: return null
        getSkyblockId(stack)?.let { return it }

        val tag = stack.get(DataComponents.CUSTOM_DATA)?.copyTag() ?: return null
        val flatId = tag.getString("id").getOrNull()
        resolvePetId(flatId, tag)?.let { return it }
        if (!flatId.isNullOrBlank()) return flatId

        val extra = tag.getCompound("ExtraAttributes").getOrNull() ?: return null
        val nestedId = extra.getString("id").getOrNull()
        return resolvePetId(nestedId, extra) ?: nestedId
    }

    private fun resolvePetId(id: String?, tag: CompoundTag): String? {
        if (id != "PET") return null
        val petInfo = tag.getString("petInfo").getOrNull()?.takeUnless { it.isBlank() } ?: return null
        return try {
            JsonParser.parseString(petInfo).asJsonObject.get("type")?.asString?.takeUnless { it.isBlank() }
        } catch (_: Exception) {
            null
        }
    }

    override fun getValueType(): Class<ItemStack> = ItemStack::class.java

    override fun getType(): EntryType<ItemStack> = TYPE

    override fun getRenderer(): EntryRenderer<ItemStack> = vanilla.renderer

    override fun getIdentifier(entry: EntryStack<ItemStack>, value: ItemStack): Identifier? {
        val skyblockId = getSkyblockId(value) ?: return vanilla.getIdentifier(entry, value)
        return Identifier.fromNamespaceAndPath(SkyblockItems.MOD_ID, ReiIdentifierPath.normalize(skyblockId))
    }

    override fun getContainingNamespace(entry: EntryStack<ItemStack>, value: ItemStack): String? =
        if (getSkyblockId(value) == null) vanilla.getContainingNamespace(entry, value) else "SkyBlockItems"

    override fun isEmpty(entry: EntryStack<ItemStack>, value: ItemStack): Boolean = vanilla.isEmpty(entry, value)

    override fun copy(entry: EntryStack<ItemStack>, value: ItemStack): ItemStack? = vanilla.copy(entry, value)

    override fun normalize(entry: EntryStack<ItemStack>, value: ItemStack): ItemStack = vanilla.normalize(entry, value)

    override fun wildcard(entry: EntryStack<ItemStack>, value: ItemStack): ItemStack = vanilla.wildcard(entry, value)

    override fun cheatsAs(entry: EntryStack<ItemStack>, value: ItemStack): ItemStack? = vanilla.cheatsAs(entry, value)

    override fun add(o1: ItemStack, o2: ItemStack): ItemStack? = vanilla.add(o1, o2)

    override fun hash(entry: EntryStack<ItemStack>, value: ItemStack, context: ComparisonContext): Long {
        val skyblockId = getSkyblockId(value) ?: return vanilla.hash(entry, value, context)
        val hash = skyblockId.hashCode().toLong()
        return if (context.isExact) hash * 31 + value.count else hash
    }

    override fun equals(o1: ItemStack, o2: ItemStack, context: ComparisonContext): Boolean {
        val firstId = getSkyblockId(o1)
        val secondId = getSkyblockId(o2)
        if (firstId == null || secondId == null) return vanilla.equals(o1, o2, context)
        return firstId == secondId && (!context.isExact || o1.count == o2.count)
    }

    override fun getSerializer(): EntrySerializer<ItemStack>? = vanilla.serializer

    override fun asFormattedText(entry: EntryStack<ItemStack>, value: ItemStack): Component =
        vanilla.asFormattedText(entry, value)

    override fun asFormattedText(entry: EntryStack<ItemStack>, value: ItemStack, context: TooltipContext): Component =
        vanilla.asFormattedText(entry, value, context)

    override fun getTagsFor(entry: EntryStack<ItemStack>, value: ItemStack): Stream<out TagKey<*>> {
        val skyblockId = getSkyblockId(value) ?: return vanilla.getTagsFor(entry, value)
        val tag = TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("skyblock", ReiIdentifierPath.normalize(skyblockId)))
        return Stream.concat(vanilla.getTagsFor(entry, value), Stream.of(tag))
    }

    override fun fillCrashReport(report: CrashReport, category: CrashReportCategory, entry: EntryStack<ItemStack>) {
        vanilla.fillCrashReport(report, category, entry)
    }
}
