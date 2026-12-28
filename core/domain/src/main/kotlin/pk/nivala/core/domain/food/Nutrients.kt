package pk.nivala.core.domain.food

/** Nutrients for some amount of food. Optional values are null when the source does not report them. */
data class Nutrients(
    val kcal: Double,
    val proteinG: Double,
    val carbsG: Double,
    val fatG: Double,
    val fiberG: Double? = null,
    val sugarG: Double? = null,
    val sodiumMg: Double? = null,
    val saturatedFatG: Double? = null,
    /** Sugars added in cooking or manufacture (sugar, gur, honey, syrups); part of [sugarG]. */
    val addedSugarG: Double? = null,
    val calciumMg: Double? = null,
    val ironMg: Double? = null,
    val potassiumMg: Double? = null,
    val magnesiumMg: Double? = null,
    val vitaminDMcg: Double? = null,
    val vitaminB12Mcg: Double? = null,
    val cholesterolMg: Double? = null,
) {
    operator fun times(factor: Double) = Nutrients(
        kcal = kcal * factor,
        proteinG = proteinG * factor,
        carbsG = carbsG * factor,
        fatG = fatG * factor,
        fiberG = fiberG?.times(factor),
        sugarG = sugarG?.times(factor),
        sodiumMg = sodiumMg?.times(factor),
        saturatedFatG = saturatedFatG?.times(factor),
        addedSugarG = addedSugarG?.times(factor),
        calciumMg = calciumMg?.times(factor),
        ironMg = ironMg?.times(factor),
        potassiumMg = potassiumMg?.times(factor),
        magnesiumMg = magnesiumMg?.times(factor),
        vitaminDMcg = vitaminDMcg?.times(factor),
        vitaminB12Mcg = vitaminB12Mcg?.times(factor),
        cholesterolMg = cholesterolMg?.times(factor),
    )

    operator fun plus(other: Nutrients) = Nutrients(
        kcal = kcal + other.kcal,
        proteinG = proteinG + other.proteinG,
        carbsG = carbsG + other.carbsG,
        fatG = fatG + other.fatG,
        fiberG = sumOrNull(fiberG, other.fiberG),
        sugarG = sumOrNull(sugarG, other.sugarG),
        sodiumMg = sumOrNull(sodiumMg, other.sodiumMg),
        saturatedFatG = sumOrNull(saturatedFatG, other.saturatedFatG),
        addedSugarG = sumOrNull(addedSugarG, other.addedSugarG),
        calciumMg = sumOrNull(calciumMg, other.calciumMg),
        ironMg = sumOrNull(ironMg, other.ironMg),
        potassiumMg = sumOrNull(potassiumMg, other.potassiumMg),
        magnesiumMg = sumOrNull(magnesiumMg, other.magnesiumMg),
        vitaminDMcg = sumOrNull(vitaminDMcg, other.vitaminDMcg),
        vitaminB12Mcg = sumOrNull(vitaminB12Mcg, other.vitaminB12Mcg),
        cholesterolMg = sumOrNull(cholesterolMg, other.cholesterolMg),
    )

    /** kcal implied by the macros (Atwater 4/4/9). */
    val kcalFromMacros: Double get() = proteinG * 4 + carbsG * 4 + fatG * 9

    companion object {
        val ZERO = Nutrients(0.0, 0.0, 0.0, 0.0)

        private fun sumOrNull(a: Double?, b: Double?): Double? =
            if (a == null && b == null) null else (a ?: 0.0) + (b ?: 0.0)
    }
}

fun Iterable<Nutrients>.sum(): Nutrients = fold(Nutrients.ZERO) { acc, n -> acc + n }
