package SkyblockItems.Repo

import net.minecraft.ChatFormatting
import net.minecraft.network.chat.Component
import net.minecraft.network.chat.Style

object LegacyTextParser {
    private const val MARKER = "\u00a7"

    private fun normalizeLegacyFormatting(value: String?): String {
        if (value.isNullOrBlank()) {
            return ""
        }
        return value.replace("Ãƒâ€šÃ‚Â§", MARKER).replace("Ã‚Â§", MARKER).replace("Â§", MARKER).replace("Ã‚", "").replace("Ãƒâ€š", "").replace("ÃƒÆ’Ã¢â‚¬Å¡", "")
    }

    fun parseLegacyText(rawText: String?): Component {
        val input = normalizeLegacyFormatting(rawText)
        if (input.isBlank()) {
            return Component.empty()
        }
        val root = Component.empty()
        var style = Style.EMPTY
        var start = 0
        while (true) {
            val marker = input.indexOf(MARKER, start)
            if (marker < 0 || marker == input.lastIndex) break
            if (start < marker) root.append(Component.literal(input.substring(start, marker)).setStyle(style))
            style = when (val formatting = ChatFormatting.getByCode(input[marker + 1])) {
                null -> style
                ChatFormatting.RESET -> Style.EMPTY
                ChatFormatting.BOLD -> style.withBold(true)
                ChatFormatting.ITALIC -> style.withItalic(true)
                ChatFormatting.UNDERLINE -> style.withUnderlined(true)
                ChatFormatting.STRIKETHROUGH -> style.withStrikethrough(true)
                ChatFormatting.OBFUSCATED -> style.withObfuscated(true)
                else -> Style.EMPTY.withColor(formatting)
            }
            start = marker + 2
        }
        if (start < input.length) root.append(Component.literal(input.substring(start)).setStyle(style))
        return root
    }
}
