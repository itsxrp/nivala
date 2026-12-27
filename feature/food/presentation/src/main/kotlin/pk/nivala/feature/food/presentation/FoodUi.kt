package pk.nivala.feature.food.presentation

import androidx.annotation.StringRes
import pk.nivala.core.domain.diary.Meal
import pk.nivala.core.domain.food.Accuracy
import pk.nivala.core.domain.food.Food
import pk.nivala.core.domain.food.PortionCalculator
import pk.nivala.core.presentation.Format
import kotlin.math.roundToInt

data class FoodRowUi(
    val id: String,
    val name: String,
    val urdu: String?,
    val subtitle: String,
    val kcal: Int,
    val accuracy: Accuracy,
)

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
