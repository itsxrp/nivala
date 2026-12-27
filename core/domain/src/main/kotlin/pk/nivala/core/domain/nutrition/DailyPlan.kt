package pk.nivala.core.domain.nutrition

import pk.nivala.core.domain.body.WeightEntry
import pk.nivala.core.domain.diary.DayIntake
import pk.nivala.core.domain.profile.Profile
import java.time.LocalDate

/**
 * The targets every screen shows. Uses the smoothed weight trend (not the weight typed at setup),
 * so the budget follows you down as you lose; and, if the user opted in, the burn measured from
 * their own log instead of the formula.
 */
object DailyPlan {
    /** A measured burn far from the formula usually means missed logging, so it is held to ±25%. */
    private const val MEASURED_LIMIT = 0.25

    fun currentWeightKg(profile: Profile, weights: List<WeightEntry>): Double =
        WeightTrend.smooth(weights).lastOrNull()?.kg ?: profile.weightKg

    fun targets(
        profile: Profile,
        weights: List<WeightEntry>,
        intake: List<DayIntake>,
        today: LocalDate = LocalDate.now(),
    ): Targets {
        val current = profile.copy(weightKg = currentWeightKg(profile, weights))
        val formula = NutritionMath.tdee(current)
        val measured = if (profile.useMeasuredBurn) WeightTrend.adaptiveTdee(weights, intake, today)?.tdee else null
        val tdee = measured?.toDouble()?.coerceIn(formula * (1 - MEASURED_LIMIT), formula * (1 + MEASURED_LIMIT))
        return NutritionMath.targets(current, tdeeOverride = tdee)
    }
}
