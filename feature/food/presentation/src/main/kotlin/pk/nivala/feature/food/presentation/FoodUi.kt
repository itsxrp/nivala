package pk.nivala.feature.food.presentation

import androidx.annotation.StringRes
import pk.nivala.core.domain.diary.Meal
import pk.nivala.core.domain.food.Accuracy
import pk.nivala.core.domain.food.Food
import pk.nivala.core.domain.food.PortionCalculator
import pk.nivala.core.presentation.FoodEmoji
import pk.nivala.core.presentation.Format
import kotlin.math.roundToInt

data class FoodRowUi(
    val id: String,
    val name: String,
    val urdu: String?,
    val subtitle: String,
    val kcal: Int,
    val accuracy: Accuracy,
    val flag: NutrientFlag? = null,
    val emoji: String = "🍽️",
)

/** One headline fact per food, so a list is easy to scan. Thresholds per 100 g from the UK FSA front-of-pack guide. */
enum class NutrientFlag { HIGH_PROTEIN, HIGH_SUGAR, HIGH_FAT, HIGH_SALT, LOW_CALORIE }

private val drinkCategories = setOf("soft_drinks", "juices", "drinks", "drinks_other", "energy_drinks", "tea_coffee", "water")

fun Food.nutrientFlag(): NutrientFlag? {
    val n = per100g
    // Drinks use the FSA per-100 ml limits, which are half of the food ones.
    val f = if (category in drinkCategories) 0.5 else 1.0
    return when {
        n.kcal > 0 && n.proteinG >= 10 && n.proteinG * 4 / n.kcal >= 0.25 -> NutrientFlag.HIGH_PROTEIN
        (n.sugarG ?: 0.0) > 22.5 * f -> NutrientFlag.HIGH_SUGAR
        n.fatG > 17.5 * f -> NutrientFlag.HIGH_FAT
        (n.sodiumMg ?: 0.0) > 600 * f -> NutrientFlag.HIGH_SALT
        n.kcal in 0.1..40.0 && category !in drinkCategories -> NutrientFlag.LOW_CALORIE
        else -> null
    }
}

@StringRes
fun NutrientFlag.label(): Int = when (this) {
    NutrientFlag.HIGH_PROTEIN -> R.string.flag_high_protein
    NutrientFlag.HIGH_SUGAR -> R.string.flag_high_sugar
    NutrientFlag.HIGH_FAT -> R.string.flag_high_fat
    NutrientFlag.HIGH_SALT -> R.string.flag_high_salt
    NutrientFlag.LOW_CALORIE -> R.string.flag_low_calorie
}

fun Food.toFoodRowUi(): FoodRowUi {
    val serving = defaultServing
    val kcal = PortionCalculator.nutrientsFor(this, serving.grams).kcal.roundToInt()
    val portion = if (serving.label.contains("g)") || serving.label.endsWith(" g")) serving.label
    else "${serving.label} · ${Format.grams(serving.grams)} g"
    return FoodRowUi(
        id = id,
        name = name,
        urdu = urdu,
        subtitle = listOfNotNull(brand, portion).joinToString(" · "),
        kcal = kcal,
        accuracy = accuracy,
        emoji = FoodEmoji.of(name, category),
        flag = nutrientFlag(),
    )
}

@StringRes
fun categoryLabel(key: String): Int? = when (key) {
    "roti_chawal" -> R.string.cat_roti_chawal
    "nashta" -> R.string.cat_nashta
    "dal" -> R.string.cat_dal
    "sabzi" -> R.string.cat_sabzi
    "salan" -> R.string.cat_salan
    "bbq" -> R.string.cat_bbq
    "fast_food" -> R.string.cat_fast_food
    "snacks" -> R.string.cat_snacks
    "meetha" -> R.string.cat_meetha
    "drinks" -> R.string.cat_drinks
    "fruit" -> R.string.cat_fruit
    "dry_fruit" -> R.string.cat_dry_fruit
    "salad" -> R.string.cat_salad
    "pantry" -> R.string.cat_pantry
    "ingredient" -> R.string.cat_ingredient
    "biscuits" -> R.string.cat_biscuits
    "chips_nimco" -> R.string.cat_chips_nimco
    "chocolate_sweets" -> R.string.cat_chocolate
    "bakery" -> R.string.cat_bakery
    "dairy" -> R.string.cat_dairy
    "frozen_meat" -> R.string.cat_frozen
    "soft_drinks" -> R.string.cat_soft_drinks
    "juices" -> R.string.cat_juices
    "energy_drinks" -> R.string.cat_energy
    "tea_coffee" -> R.string.cat_tea_coffee
    "noodles_pasta" -> R.string.cat_noodles
    "sauces" -> R.string.cat_sauces
    "masala_mixes" -> R.string.cat_masala
    "cereals" -> R.string.cat_cereals
    "oil_ghee" -> R.string.cat_oil_ghee
    "water" -> R.string.cat_water
    "spreads" -> R.string.cat_spreads
    "grocery" -> R.string.cat_grocery
    "ice_cream" -> R.string.cat_ice_cream
    "drinks_other" -> R.string.cat_drinks_other
    "packaged_other" -> R.string.cat_packaged_other
    "custom" -> R.string.cat_custom
    else -> null
}

@StringRes
fun mealLabel(meal: Meal): Int = when (meal) {
    Meal.BREAKFAST -> R.string.meal_breakfast
    Meal.LUNCH -> R.string.meal_lunch
    Meal.SNACK -> R.string.meal_snack
    Meal.DINNER -> R.string.meal_dinner
}
