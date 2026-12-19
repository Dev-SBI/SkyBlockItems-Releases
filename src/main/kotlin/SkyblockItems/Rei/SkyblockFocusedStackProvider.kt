package SkyblockItems.Rei

import dev.architectury.event.CompoundEventResult
import me.shedaniel.math.Point
import me.shedaniel.rei.api.client.registry.screen.FocusedStackProvider
import me.shedaniel.rei.api.common.entry.EntryStack
import me.shedaniel.rei.api.common.util.EntryStacks
import SkyblockItems.Mixins.Accessors.AbstractContainerScreenAccessor
import net.minecraft.client.gui.screens.Screen
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen

class SkyblockFocusedStackProvider : FocusedStackProvider {
    override fun getPriority(): Double = 1_000_000.0

    override fun provide(screen: Screen, point: Point): CompoundEventResult<EntryStack<*>> {
        if (screen !is AbstractContainerScreen<*>) return CompoundEventResult.pass()
        val slot = (screen as AbstractContainerScreenAccessor).hoveredSkyblockSlot ?: return CompoundEventResult.pass()
        if (!slot.hasItem() || slot.item.isEmpty) return CompoundEventResult.pass()
        return CompoundEventResult.interruptTrue(EntryStacks.of(slot.item))
    }
}
