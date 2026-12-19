package SkyblockItems.Mixins

import SkyblockItems.Hotkeys.Hotkeys
import net.minecraft.client.KeyboardHandler
import net.minecraft.client.Minecraft
import net.minecraft.client.input.KeyEvent
import org.spongepowered.asm.mixin.Mixin
import org.spongepowered.asm.mixin.injection.At
import org.spongepowered.asm.mixin.injection.Inject
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo

@Mixin(KeyboardHandler::class)
abstract class KeyboardHandlerMixin {
    @Inject(method = ["keyPress"], at = [At("HEAD")], cancellable = true)
    private fun `skyblockitems$handleHotkeys`(window: Long, action: Int, event: KeyEvent, ci: CallbackInfo) {
        val client = Minecraft.getInstance()
        if (window == client.window.handle() && Hotkeys.handleKey(client, action, event)) ci.cancel()
    }
}
