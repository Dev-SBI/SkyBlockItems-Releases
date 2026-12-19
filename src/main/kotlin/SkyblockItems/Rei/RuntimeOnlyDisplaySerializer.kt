package SkyblockItems.Rei

import com.mojang.serialization.MapCodec
import me.shedaniel.rei.api.common.display.Display
import me.shedaniel.rei.api.common.display.DisplaySerializer
import net.minecraft.network.codec.StreamCodec

object RuntimeOnlyDisplaySerializer {
    fun <D : Display> create(displayClassName: String): DisplaySerializer<D> {
        val message = "$displayClassName is generated at runtime and is not persisted or networked."
        fun unsupported(): Nothing = throw UnsupportedOperationException(message)

        return DisplaySerializer.of(
            MapCodec.unit(::unsupported),
            StreamCodec.of({ _, _ -> unsupported() }, { unsupported() }),
            false,
        )
    }
}
