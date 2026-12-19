package SkyblockItems.Chat

import net.minecraft.ChatFormatting
import net.minecraft.client.Minecraft
import net.minecraft.network.chat.Component

object Output {
    const val PREFIX = "SkyblockItems >> "

    fun message(client: Minecraft, message: Component) {
        client.player?.sendSystemMessage(Component.literal(PREFIX).append(message))
    }

    fun toggle(client: Minecraft, feature: String, enabled: Boolean) {
        message(client, Component.literal("$feature ").withStyle(ChatFormatting.WHITE)
            .append(Component.literal(if (enabled) "ENABLED" else "DISABLED")
                .withStyle(if (enabled) ChatFormatting.GREEN else ChatFormatting.RED, ChatFormatting.BOLD)))
    }
}
