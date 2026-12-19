package SkyblockItems.Render

import net.fabricmc.fabric.api.event.EventFactory
import net.minecraft.client.Minecraft
import net.minecraft.core.BlockPos
import net.minecraft.gizmos.GizmoStyle
import net.minecraft.gizmos.Gizmos as MinecraftGizmos

object Gizmos {
    @JvmField val RENDER = EventFactory.createArrayBacked(Runnable::class.java) { listeners ->
        Runnable { for (listener in listeners) listener.run() }
    }

    @JvmStatic fun renderWorld() {
        val client = Minecraft.getInstance()
        if (client.level == null) return
        client.levelRenderer.collectPerFrameRenderThreadGizmos().use {
            RENDER.invoker().run()
        }
    }

    @JvmStatic fun blockHighlight(pos: BlockPos, colour: Int) {
        val level = Minecraft.getInstance().level ?: return
        val style = GizmoStyle.fill(colour)
        for (box in level.getBlockState(pos).getShape(level, pos).toAabbs()) {
            MinecraftGizmos.cuboid(box.move(pos), style).setAlwaysOnTop()
        }
    }
}
