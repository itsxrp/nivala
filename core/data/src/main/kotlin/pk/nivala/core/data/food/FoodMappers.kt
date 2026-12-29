package pk.nivala.core.data.food

import pk.nivala.core.database.entity.FoodEntity
import pk.nivala.core.domain.food.Accuracy
import pk.nivala.core.domain.food.Food
import pk.nivala.core.domain.food.FoodSource
import pk.nivala.core.domain.food.Nutrients
import pk.nivala.core.domain.food.RecipeIngredient
import pk.nivala.core.domain.food.Serving

private const val ITEM = ";"
private const val FIELD = "|"

internal fun rankOf(id: String, source: String): Int = when {
    source == "CUSTOM" -> 0
    source == "RECIPE" -> 0
    id.startsWith("g_") || id.startsWith("b_") -> 1 // generic foods and chain menu items
    source == "OFF" || source == "COMMUNITY" -> 2
    else -> 3 // raw ingredients
}

internal fun CatalogueFoodDto.toFoodEntity(): FoodEntity = FoodEntity(
    id = id,
    name = name,
    urdu = urdu,
    brand = brand,
    barcode = barcode,
    category = category,
    source = source,
    accuracy = accuracy,
    reference = ref,
    kcal = per100.kcal,
    protein = per100.protein,
    carbs = per100.carbs,
    fat = per100.fat,
    fiber = per100.fiber,
    sugar = per100.sugar,
    sodiumMg = per100.sodiumMg,
    satFat = per100.satFat,
    addedSugar = per100.addedSugar,
    calciumMg = per100.calciumMg,
    ironMg = per100.ironMg,
    potassiumMg = per100.potassiumMg,
    magnesiumMg = per100.magnesiumMg,
    vitaminDMcg = per100.vitaminDMcg,
    vitaminB12Mcg = per100.vitaminB12Mcg,
    cholesterolMg = per100.cholesterolMg,
    servings = servings.joinToString(ITEM) { "${it.label.clean()}$FIELD${it.g}" },
    recipe = recipe?.joinToString(ITEM) {
        listOf(it.key, it.name.clean(), it.gPer100, it.kcalPer100, if (it.fatSource) 1 else 0).joinToString(FIELD)
    },
    searchText = SearchAliases.searchText(name, brand, urdu, category),
    rank = rankOf(id, source),
    isBundled = true,
    ingredientsText = ingredients,
)

private fun String.clean() = replace(ITEM, ",").replace(FIELD, "/")

fun FoodEntity.toFood(): Food = Food(
    id = id,
    name = name,
    urdu = urdu,
    brand = brand,
    barcode = barcode,
    category = category,
    source = runCatching { FoodSource.valueOf(source) }.getOrDefault(FoodSource.CUSTOM),
    accuracy = runCatching { Accuracy.valueOf(accuracy) }.getOrDefault(Accuracy.USER),
    reference = reference,
    per100g = Nutrients(
        kcal, protein, carbs, fat, fiber, sugar, sodiumMg, satFat,
        addedSugar, calciumMg, ironMg, potassiumMg, magnesiumMg, vitaminDMcg, vitaminB12Mcg, cholesterolMg,
    ),
    servings = servings.split(ITEM).filter { it.isNotBlank() }.mapNotNull {
        val parts = it.split(FIELD)
        val g = parts.getOrNull(1)?.toDoubleOrNull() ?: return@mapNotNull null
        Serving(parts[0], g)
    },
    recipe = recipe?.split(ITEM)?.mapNotNull {
        val p = it.split(FIELD)
        if (p.size < 5) return@mapNotNull null
        RecipeIngredient(p[0], p[1], p[2].toDouble(), p[3].toDouble(), p[4] == "1")
    },
    ingredientsText = ingredientsText,
    isEdited = isEdited,
)

fun Food.toFoodEntity(isBundled: Boolean = false): FoodEntity = FoodEntity(
    id = id,
    name = name,
    urdu = urdu,
    brand = brand,
    barcode = barcode,
    category = category,
    source = source.name,
    accuracy = accuracy.name,
    reference = reference,
    kcal = per100g.kcal,
    protein = per100g.proteinG,
    carbs = per100g.carbsG,
    fat = per100g.fatG,
    fiber = per100g.fiberG,
    sugar = per100g.sugarG,
    sodiumMg = per100g.sodiumMg,
    satFat = per100g.saturatedFatG,
    addedSugar = per100g.addedSugarG,
    calciumMg = per100g.calciumMg,
    ironMg = per100g.ironMg,
    potassiumMg = per100g.potassiumMg,
    magnesiumMg = per100g.magnesiumMg,
    vitaminDMcg = per100g.vitaminDMcg,
    vitaminB12Mcg = per100g.vitaminB12Mcg,
    cholesterolMg = per100g.cholesterolMg,
    servings = servings.joinToString(ITEM) { "${it.label.clean()}$FIELD${it.grams}" },
    recipe = recipe?.joinToString(ITEM) {
        listOf(it.key, it.name.clean(), it.gramsPer100, it.kcalPer100, if (it.isFatSource) 1 else 0).joinToString(FIELD)
    },
    searchText = SearchAliases.searchText(name, brand, urdu, category),
    rank = rankOf(id, source.name),
    isBundled = isBundled,
    ingredientsText = ingredientsText,
    isEdited = isEdited,
)
