package SkyblockItems.Hotkeys

import com.mojang.blaze3d.platform.InputConstants
import net.minecraft.client.input.KeyEvent
import org.lwjgl.glfw.GLFW

internal data class Hotkey(val keys: List<HotkeyStep>, val command: String) {
    fun keyLabel() = keys.joinToString(" > ", transform = HotkeyStep::label)
}

internal data class HotkeyStep(val key: String, val modifiers: Int) {
    fun label(): String = buildString {
        if (modifiers and GLFW.GLFW_MOD_CONTROL != 0) append("Ctrl+")
        if (modifiers and GLFW.GLFW_MOD_SHIFT != 0) append("Shift+")
        if (modifiers and GLFW.GLFW_MOD_ALT != 0) append("Alt+")
        if (modifiers and GLFW.GLFW_MOD_SUPER != 0) append("Super+")
        append(InputConstants.getKey(key).displayName.string)
    }

    fun isValid(): Boolean {
        if (key.isNullOrEmpty()) return false
        val input = InputConstants.getKey(key)
        return input != InputConstants.UNKNOWN && input.type != InputConstants.Type.MOUSE &&
            (input.type != InputConstants.Type.KEYSYM || isBindable(input.value)) && modifiers and ModifierMask == modifiers
    }

    companion object {
        private const val ModifierMask = GLFW.GLFW_MOD_CONTROL or GLFW.GLFW_MOD_SHIFT or
            GLFW.GLFW_MOD_ALT or GLFW.GLFW_MOD_SUPER

        fun fromEvent(event: KeyEvent): HotkeyStep? {
            if (!isBindable(event.key())) return null
            val input = InputConstants.getKey(event)
            if (input == InputConstants.UNKNOWN) return null
            return HotkeyStep(input.name, event.modifiers() and ModifierMask)
        }

        private fun isBindable(key: Int) = key != GLFW.GLFW_KEY_ESCAPE &&
            key !in GLFW.GLFW_KEY_LEFT_SHIFT..GLFW.GLFW_KEY_RIGHT_SUPER
    }
}
