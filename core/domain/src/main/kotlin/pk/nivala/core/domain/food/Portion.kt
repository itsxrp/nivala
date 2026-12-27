package pk.nivala.core.domain.food

/** How much oil or ghee went into a home dish, relative to the standard recipe. */
enum class FatLevel(val factor: Double) {
    LESS(0.5),
    NORMAL(1.0),
    MORE(1.5),
}

object PortionCalculator {

    /**
     * Nutrients for [grams] of [food]. For recipes cooked with oil or ghee, [fatLevel] scales only the
     * cooking fat: the extra (or missing) fat is added to the fat grams and kcal of the same portion.
     */
    fun nutrientsFor(food: Food, grams: Double, fatLevel: FatLevel = FatLevel.NORMAL): Nutrients {
        val base = food.per100g * (grams / 100.0)
        if (fatLevel == FatLevel.NORMAL || !food.hasAdjustableFat) return base
        val fatKcalPer100 = food.recipe.orEmpty().filter { it.isFatSource }.sumOf { it.kcalPer100 }
        val deltaKcal = fatKcalPer100 * (fatLevel.factor - 1.0) * (grams / 100.0)
        val deltaFat = deltaKcal / 9.0
        return base.copy(
            kcal = (base.kcal + deltaKcal).coerceAtLeast(0.0),
            fatG = (base.fatG + deltaFat).coerceAtLeast(0.0),
        )
    }
}
