package SkyblockItems.Repo

import io.github.moulberry.repo.data.NEUCraftingRecipe
import io.github.moulberry.repo.data.NEUForgeRecipe
import io.github.moulberry.repo.data.NEUIngredient
import io.github.moulberry.repo.data.NEUKatUpgradeRecipe
import io.github.moulberry.repo.data.NEUMobDropRecipe

object RecipeDedup {
    fun <T> dedupe(recipes: List<T>, signature: (T) -> String): List<T> =
        if (recipes.size < 2) recipes else recipes.distinctBy(signature)

    fun craftingSignature(recipe: NEUCraftingRecipe): String =
        "crafting|" + ingredientSig(recipe.output) + ingredientsSig(recipe.inputs?.asList())

    fun forgeSignature(recipe: NEUForgeRecipe): String =
        "forge|" + ingredientSig(recipe.outputStack) + "|" + recipe.duration + ingredientsSig(recipe.inputs)

    fun katUpgradeSignature(recipe: NEUKatUpgradeRecipe): String =
        "katupgrade|" + ingredientSig(recipe.input) + "|" + ingredientSig(recipe.output) + ingredientsSig(recipe.items)

    fun mobDropSignature(recipe: NEUMobDropRecipe): String {
        val sb = StringBuilder("mobdrop|").append(recipe.name).append('|').append(recipe.level).append('|').append(recipe.panorama).append('|').append(recipe.render).append('|').append(recipe.extra)
        recipe.drops?.forEach { drop ->
            sb.append('|').append(ingredientSig(drop.dropItem)).append('|').append(drop.chance).append('|').append(drop.extra)
        }
        return sb.toString()
    }

    private fun ingredientsSig(ingredients: Collection<NEUIngredient?>?): String =
        ingredients?.joinToString("") { "|" + ingredientSig(it) }.orEmpty()

    private fun ingredientSig(ingredient: NEUIngredient?): String =
        ingredient?.let { it.itemId.orEmpty() + "x" + it.amount } ?: "-"
}
