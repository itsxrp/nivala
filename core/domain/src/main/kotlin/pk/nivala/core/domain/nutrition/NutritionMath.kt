package pk.nivala.core.domain.nutrition

import pk.nivala.core.domain.profile.GoalType
import pk.nivala.core.domain.profile.Profile
import pk.nivala.core.domain.profile.Sex
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

data class Targets(
    val kcal: Int,
    val proteinG: Int,
    val carbsG: Int,
    val fatG: Int,
    val bmr: Int,
    val tdee: Int,
    /** True when the plan was raised to the safe minimum intake. */
    val clampedToFloor: Boolean,
    /** Weekly change the targets actually produce, in kg (negative = loss). */
    val effectiveWeeklyKg: Double,
)

object NutritionMath {
    /** Energy in one kilogram of body fat tissue. */
    const val KCAL_PER_KG = 7700.0

    /** Mifflin-St Jeor (1990). */
    fun bmrMifflin(sex: Sex, weightKg: Double, heightCm: Double, age: Int): Double {
        val base = 10 * weightKg + 6.25 * heightCm - 5 * age
        return if (sex == Sex.MALE) base + 5 else base - 161
    }

    /** Katch-McArdle, used when body fat is known. */
    fun bmrKatch(weightKg: Double, bodyFatPercent: Double): Double =
        370 + 21.6 * weightKg * (1 - bodyFatPercent / 100)

    fun bmr(p: Profile): Double = p.bodyFatPercent
        ?.takeIf { it in 3.0..60.0 }
        ?.let { bmrKatch(p.weightKg, it) }
        ?: bmrMifflin(p.sex, p.weightKg, p.heightCm, p.age)

    fun tdee(p: Profile): Double = bmr(p) * p.activity.multiplier

    /** Safe minimum intake without medical supervision. */
    fun floorKcal(sex: Sex): Int = if (sex == Sex.MALE) 1500 else 1200

    /** Fastest sensible rate: 1% of body weight per week. */
    fun maxWeeklyRateKg(weightKg: Double): Double = weightKg * 0.01

    fun bmi(weightKg: Double, heightCm: Double): Double {
        val m = heightCm / 100
        return weightKg / (m * m)
    }

    /**
     * Daily targets. Calories come from TDEE plus or minus the planned weekly change
     * (7700 kcal per kg), never below the safe floor. Protein is 1.6 g per kg of goal weight
     * when losing (keeps muscle), 1.4 g/kg otherwise. Fat is 27% of calories; carbs fill the rest.
     */
    fun targets(p: Profile, tdeeOverride: Double? = null): Targets {
        val bmr = bmr(p)
        val tdee = tdeeOverride ?: (bmr * p.activity.multiplier)
        val rate = min(p.weeklyRateKg, maxWeeklyRateKg(p.weightKg))
        val dailyDelta = rate * KCAL_PER_KG / 7
        val planned = when (p.goal) {
            GoalType.LOSE -> tdee - dailyDelta
            GoalType.MAINTAIN -> tdee
            GoalType.GAIN -> tdee + dailyDelta
        }
        val floor = floorKcal(p.sex).toDouble()
        val kcal = max(planned, floor)
        val proteinRefKg = if (p.goal == GoalType.LOSE) min(p.weightKg, max(p.targetWeightKg, 1.0)) else p.weightKg
        val proteinPerKg = if (p.goal == GoalType.MAINTAIN) 1.4 else 1.6
        val protein = min(proteinRefKg * proteinPerKg, kcal * 0.35 / 4)
        val fat = kcal * 0.27 / 9
        val carbs = max(0.0, (kcal - protein * 4 - fat * 9) / 4)
        return Targets(
            kcal = kcal.roundTo10(),
            proteinG = protein.roundToInt(),
            carbsG = carbs.roundToInt(),
            fatG = fat.roundToInt(),
            bmr = bmr.roundToInt(),
            tdee = tdee.roundToInt(),
            clampedToFloor = planned < floor,
            effectiveWeeklyKg = (kcal - tdee) * 7 / KCAL_PER_KG,
        )
    }

    private fun Double.roundTo10(): Int = (this / 10).roundToInt() * 10
}
