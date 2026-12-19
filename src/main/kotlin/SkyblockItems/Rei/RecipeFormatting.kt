package SkyblockItems.Rei

import java.util.Locale

object RecipeFormatting {
    fun coins(amount: Number): String = String.format(Locale.ROOT, "%,d", Math.round(amount.toDouble()))

    fun duration(value: Number): String {
        val totalSeconds = value.toLong().coerceAtLeast(0)
        val hours = totalSeconds / 3600
        val minutes = (totalSeconds % 3600) / 60
        val seconds = totalSeconds % 60
        return buildString {
            if (hours > 0) append(hours).append("h ")
            if (hours > 0 || minutes > 0) append(minutes).append("m ")
            append(seconds).append('s')
        }
    }

    fun prettifyStatId(statId: String?): String =
        statId.orEmpty().replace('_', ' ').split(' ').filter(String::isNotEmpty)
            .joinToString(" ") { it[0].uppercaseChar() + it.substring(1).lowercase() }

    fun signedNumber(value: Double): String {
        val sign = if (value >= 0) "+" else ""
        return if (value == Math.rint(value)) sign + value.toLong() else sign + value
    }
}
