package SkyblockItems.Mixins

import net.minecraft.client.renderer.LevelRenderer
import org.spongepowered.asm.mixin.Mixin
import org.spongepowered.asm.mixin.injection.At
import org.spongepowered.asm.mixin.injection.Inject
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo
import SkyblockItems.Render.Gizmos

@Mixin(LevelRenderer::class)
abstract class LevelRendererMixin {
    @Inject(method = ["submitFeatures"], at = [At("HEAD")])
    private fun `skyblockitems$emitGizmos`(ci: CallbackInfo) {
        Gizmos.renderWorld()
    }
}
