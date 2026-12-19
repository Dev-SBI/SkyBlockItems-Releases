package SkyblockItems.Repo

import net.minecraft.core.component.DataComponents
import net.minecraft.world.item.ItemStack
import kotlin.jvm.optionals.getOrNull

object SkyblockItemRealNbt {
    fun getId(stack: ItemStack): String? = getExtraAttributeString(stack, "id")

    fun getUuid(stack: ItemStack): String? = getExtraAttributeString(stack, "uuid")

    private fun getExtraAttributeString(stack: ItemStack, key: String): String? {
        if (stack.isEmpty) {
            return null
        }
        val tag = stack.get(DataComponents.CUSTOM_DATA)?.copyTag() ?: return null
        return tag.getString(key).getOrNull()?.takeIf { it.isNotBlank() }
            ?: tag.getCompound("ExtraAttributes").getOrNull()?.getString(key)?.getOrNull()?.takeIf { it.isNotBlank() }
    }
}
