package SkyblockItems.Mixins.Accessors

import org.spongepowered.asm.mixin.Mixin
import org.spongepowered.asm.mixin.gen.Accessor
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen
import net.minecraft.world.inventory.Slot

@Mixin(AbstractContainerScreen::class)
interface AbstractContainerScreenAccessor {
    @get:Accessor("hoveredSlot")
    val hoveredSkyblockSlot: Slot?

    @get:Accessor("leftPos")
    val buttonLeftPos: Int

    @get:Accessor("topPos")
    val buttonTopPos: Int

    @get:Accessor("imageWidth")
    val buttonImageWidth: Int

    @get:Accessor("imageHeight")
    val buttonImageHeight: Int
}
