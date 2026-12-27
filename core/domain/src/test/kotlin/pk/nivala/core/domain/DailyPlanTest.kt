package pk.nivala.core.domain

import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isLessThan
import org.junit.jupiter.api.Test
import pk.nivala.core.domain.body.WeightEntry
import pk.nivala.core.domain.diary.DayIntake
import pk.nivala.core.domain.nutrition.DailyPlan
import pk.nivala.core.domain.nutrition.NutritionMath
import pk.nivala.core.domain.profile.ActivityLevel
import pk.nivala.core.domain.profile.GoalType
import pk.nivala.core.domain.profile.Profile
import pk.nivala.core.domain.profile.Sex
import java.time.LocalDate
import kotlin.math.roundToInt

class DailyPlanTest {
    private val today = LocalDate.of(2026, 12, 27)
    private val profile = Profile(
        sex = Sex.MALE, age = 30, heightCm = 175.0, weightKg = 90.0, activity = ActivityLevel.LIGHT,
        goal = GoalType.LOSE, weeklyRateKg = 0.5, targetWeightKg = 75.0,
    )

    @Test
    fun `without weigh-ins the setup weight is used`() {
        assertThat(DailyPlan.targets(profile, emptyList(), emptyList(), today)).isEqualTo(NutritionMath.targets(profile))
    }

    @Test
    fun `budget follows the weight trend down`() {
        val weights = (0 until 30).map { WeightEntry(today.minusDays(29L - it), 90.0 - it * 0.1) }
        val now = DailyPlan.targets(profile, weights, emptyList(), today)
        assertThat(now.kcal).isLessThan(NutritionMath.targets(profile).kcal)
    }

    @Test
    fun `measured burn is ignored unless the user opts in`() {
        val weights = (0 until 28).map { WeightEntry(today.minusDays(27L - it), 90.0) }
        val intake = (0 until 28).map { DayIntake(today.minusDays(27L - it), 2900.0, 5) }
        val formula = DailyPlan.targets(profile, weights, intake, today)
        val measured = DailyPlan.targets(profile.copy(useMeasuredBurn = true), weights, intake, today)
        assertThat(formula.tdee).isEqualTo(NutritionMath.tdee(profile).roundToInt())
        // Flat weight while eating 2,900 a day: the real burn is about 2,900.
        assertThat(measured.tdee).isEqualTo(2900)
    }

    @Test
    fun `measured burn is held within 25 percent of the formula`() {
        val weights = (0 until 28).map { WeightEntry(today.minusDays(27L - it), 90.0) }
        // Logging only a snack a day would make the "measured" burn absurdly low.
        val intake = (0 until 28).map { DayIntake(today.minusDays(27L - it), 900.0, 1) }
        val measured = DailyPlan.targets(profile.copy(useMeasuredBurn = true), weights, intake, today)
        assertThat(measured.tdee).isEqualTo((NutritionMath.tdee(profile) * 0.75).roundToInt())
    }
}
