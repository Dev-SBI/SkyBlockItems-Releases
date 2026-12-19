package SkyblockItems.Mixins

import SkyblockItems.PotionHider
import net.minecraft.client.gui.screens.inventory.EffectsInInventory
import org.spongepowered.asm.mixin.Mixin
import org.spongepowered.asm.mixin.injection.At
import org.spongepowered.asm.mixin.injection.Inject
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable

@Mixin(EffectsInInventory::class)
abstract class EffectsInInventoryMixin {
    @Inject(method = ["extractRenderState"], at = [At("HEAD")], cancellable = true)
    private fun `skyblockitems$HideEffects`(Callback: CallbackInfo) {
        if (!PotionHider.ShowEffects) Callback.cancel()
    }

    @Inject(method = ["canSeeEffects"], at = [At("HEAD")], cancellable = true)
    private fun `skyblockitems$HideEffectVisibility`(Callback: CallbackInfoReturnable<Boolean>) {
        Callback.returnValue = PotionHider.ShowEffects
    }
}
