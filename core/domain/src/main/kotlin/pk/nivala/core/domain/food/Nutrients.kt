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
