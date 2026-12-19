package SkyblockItems.Rei

import java.util.Optional
import kotlin.jvm.optionals.getOrNull
import me.shedaniel.math.Rectangle
import me.shedaniel.rei.api.client.gui.Renderer
import me.shedaniel.rei.api.client.gui.compat.GuiGraphics
import me.shedaniel.rei.api.common.util.EntryStacks
import SkyblockItems.Repo.NpcShopIndex
import SkyblockItems.Repo.SkullProfileResolver
import net.minecraft.client.Minecraft
import net.minecraft.client.renderer.RenderPipelines
import net.minecraft.resources.Identifier
import net.minecraft.world.entity.player.PlayerModelType
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items

class NpcSkinRenderer(seller: NpcShopIndex.Seller?, icon: ItemStack) : Renderer {
    private val fallback = EntryStacks.of(if (icon.isEmpty) ItemStack(Items.PLAYER_HEAD) else icon)
    private val skin = seller?.texture?.let {
        Minecraft.getInstance().skinManager.get(SkullProfileResolver.buildProfile(it).partialProfile())
            .exceptionally { Optional.empty() }
    }

    override fun render(graphics: GuiGraphics, bounds: Rectangle, mouseX: Int, mouseY: Int, delta: Float) {
        val current = skin?.getNow(null)?.getOrNull()
        if (current == null) {
            fallback.render(graphics, Rectangle(bounds.centerX - 12, bounds.centerY - 12, 24, 24), mouseX, mouseY, delta)
            return
        }
        val scale = minOf(bounds.width / 16, bounds.height / 32).coerceAtLeast(1)
        val x = bounds.centerX - 8 * scale
        val y = bounds.centerY - 16 * scale
        val texture = current.body().texturePath()
        val armWidth = if (current.model() == PlayerModelType.SLIM) 3 else 4
        for (layer in 0..1) {
            part(graphics, texture, x + 4 * scale, y, 8, 8, 8 + layer * 32, 8, scale)
            part(graphics, texture, x + 4 * scale, y + 8 * scale, 8, 12, 20, 20 + layer * 16, scale)
            part(graphics, texture, x + (4 - armWidth) * scale, y + 8 * scale, armWidth, 12, 44, 20 + layer * 16, scale)
            part(graphics, texture, x + 12 * scale, y + 8 * scale, armWidth, 12, 36 + layer * 16, 52, scale)
            part(graphics, texture, x + 4 * scale, y + 20 * scale, 4, 12, 4, 20 + layer * 16, scale)
            part(graphics, texture, x + 8 * scale, y + 20 * scale, 4, 12, 20 - layer * 16, 52, scale)
        }
    }

    private fun part(graphics: GuiGraphics, texture: Identifier, x: Int, y: Int, width: Int, height: Int, u: Int, v: Int, scale: Int) {
        graphics.blit(RenderPipelines.GUI_TEXTURED, texture, x, y, u.toFloat(), v.toFloat(), width * scale, height * scale, width, height, 64, 64)
    }
}
