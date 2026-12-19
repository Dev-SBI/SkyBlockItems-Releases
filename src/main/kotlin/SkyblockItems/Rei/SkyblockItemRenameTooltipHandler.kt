package SkyblockItems.Rei

import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback
import net.minecraft.network.chat.Component
import net.minecraft.world.item.ItemStack
import SkyblockItems.Repo.SkyblockItemRealNbt
import SkyblockItems.Repo.SkyblockItemRenameManager

object SkyblockItemRenameTooltipHandler {
    fun register() {
        ItemTooltipCallback.EVENT.register { stack, _, _, lines -> rename(stack, lines) }
    }

    private fun rename(stack: ItemStack, lines: MutableList<Component>) {
        val original = lines.firstOrNull() ?: return
        val uuid = SkyblockItemRealNbt.getUuid(stack) ?: return
        val customName = SkyblockItemRenameManager.getName(uuid)?.takeUnless(String::isBlank) ?: return
        lines[0] = Component.literal(customName).setStyle(original.style)
    }
}
