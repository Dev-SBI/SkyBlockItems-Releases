package SkyblockItems.Repo

object ItemCategoryResolver {
    fun getCategory(skyblockId: String): String? =
        when (val category = HypixelSkinManager.getCategory(skyblockId)) {
            "DRILL" -> "PICKAXE"
            "FISHING_ROD" -> "ROD"
            else -> category
        }
}
