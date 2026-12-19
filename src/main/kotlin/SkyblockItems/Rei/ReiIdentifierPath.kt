package SkyblockItems.Rei

object ReiIdentifierPath {
    fun normalize(skyblockId: String): String = buildString(skyblockId.length) {
        for (char in skyblockId.lowercase()) {
            when (char) {
                in 'a'..'z', in '0'..'9', '/', '.', '_', '-' -> append(char)
                else -> append('_').append(char.code.toString(16)).append('_')
            }
        }
    }.ifEmpty { "unknown" }
}
