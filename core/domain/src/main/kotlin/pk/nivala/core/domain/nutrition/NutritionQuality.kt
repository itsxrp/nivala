package pk.nivala.core.domain.nutrition

import pk.nivala.core.domain.food.Nutrients
import kotlin.math.roundToInt

/**
 * Nutrition quality for a day, next to (not inside) the calorie number.
 *
 * Limits follow WHO and the Dietary Guidelines for Americans 2020-2025: added (free) sugar and saturated fat
 * each under 10% of energy, sodium under 2,000 mg (WHO). Fibre: 14 g per 1,000 kcal, 25 to 38 g.
 * Limits use the day's budget, not what was eaten so far, so they do not shrink when you eat less.
 *
 * Calories always come from the food's stated energy (label or USDA), never re-added from macros:
 * label carbohydrate may or may not include fibre, and sugars and added sugars are part of carbohydrate,
 * so adding them again would count the same grams twice.
 */
object NutritionQuality {
    const val SODIUM_LIMIT_MG = 2000.0
    private const val SUGAR_SHARE = 0.10
    private const val SAT_FAT_SHARE = 0.10

    fun fibreGoalG(budgetKcal: Int): Int = (budgetKcal * 14 / 1000).coerceIn(25, 38)
    fun addedSugarLimitG(budgetKcal: Int): Double = budgetKcal * SUGAR_SHARE / 4
    fun satFatLimitG(budgetKcal: Int): Double = budgetKcal * SAT_FAT_SHARE / 9

    fun assess(foods: List<Nutrients>, budgetKcal: Int, waterMl: Int, waterGoalMl: Int, weightKg: Double?): QualityReport {
        val eatenKcal = foods.sumOf { it.kcal }
        fun total(pick: (Nutrients) -> Double?) = foods.sumOf { pick(it) ?: 0.0 }
        fun coverage(pick: (Nutrients) -> Double?): Double =
            if (eatenKcal <= 0) 1.0 else foods.filter { pick(it) != null }.sumOf { it.kcal } / eatenKcal
        fun pct(grams: Double, kcalPerG: Int) = if (eatenKcal > 0) grams * kcalPerG / eatenKcal * 100 else 0.0

        val fibre = total { it.fiberG }
        val sugar = total { it.addedSugarG }
        val sat = total { it.saturatedFatG }
        val sodium = total { it.sodiumMg }
        val protein = foods.sumOf { it.proteinG }
        return QualityReport(
            fibre = Goal(fibre, fibreGoalG(budgetKcal).toDouble(), coverage { it.fiberG }),
            addedSugar = Limit(sugar, addedSugarLimitG(budgetKcal), coverage { it.addedSugarG }, pct(sugar, 4)),
            saturatedFat = Limit(sat, satFatLimitG(budgetKcal), coverage { it.saturatedFatG }, pct(sat, 9)),
            sodium = Limit(sodium, SODIUM_LIMIT_MG, coverage { it.sodiumMg }, null),
            water = Goal(waterMl.toDouble(), waterGoalMl.toDouble(), 1.0),
            proteinPerKg = weightKg?.takeIf { it > 0 }?.let { protein / it },
            hasFood = foods.isNotEmpty(),
        )
    }

    /**
     * Calorie-goal score, 0..100. Over budget: 100 at the budget, 0 at 25% over.
     * For a finished day, eating far under the budget also costs: 100 down to 0 between 80% and 55% of it.
     */
    fun calorieScore(eatenKcal: Double, budgetKcal: Int, dayIsOver: Boolean): Int? {
        if (budgetKcal <= 0 || eatenKcal <= 0) return null
        val ratio = eatenKcal / budgetKcal
        val score = when {
            ratio > 1.0 -> 100 - (ratio - 1.0) * 400
            dayIsOver && ratio < 0.8 -> 100 - (0.8 - ratio) * 400
            else -> 100.0
        }
        return score.coerceIn(0.0, 100.0).roundToInt()
    }
}

/** Something to reach, such as fibre or water. */
data class Goal(val value: Double, val target: Double, val coverage: Double) {
    val progress: Double get() = if (target > 0) (value / target).coerceIn(0.0, 1.0) else 0.0
}

/** Something to stay under, such as sodium. [percentOfKcal] is the share of eaten calories, when it applies. */
data class Limit(val value: Double, val limit: Double, val coverage: Double, val percentOfKcal: Double?) {
    val isOver: Boolean get() = value > limit
    val progress: Double get() = if (limit > 0) value / limit else 0.0

    /** 1 while under the limit, falling to 0 at twice the limit. */
    val score: Double get() = if (limit <= 0) 1.0 else (2 - value / limit).coerceIn(0.0, 1.0)
}

data class QualityReport(
    val fibre: Goal,
    val addedSugar: Limit,
    val saturatedFat: Limit,
    val sodium: Limit,
    val water: Goal,
    val proteinPerKg: Double?,
    val hasFood: Boolean,
) {
    /** Some logged foods did not report one of these nutrients, so its total is a minimum. */
    val isPartial: Boolean get() = listOf(fibre.coverage, addedSugar.coverage, saturatedFat.coverage, sodium.coverage).any { it < 0.95 }

    /** Nutrition-quality score, 0..100: fibre, added sugar, saturated fat, sodium and water, 20 points each. */
    val score: Int? get() = if (!hasFood) null else
        ((fibre.progress + addedSugar.score + saturatedFat.score + sodium.score + water.progress) * 20).roundToInt()
}
