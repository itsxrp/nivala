package pk.nivala.core.domain

import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isTrue
import org.junit.jupiter.api.Test
import pk.nivala.core.domain.diary.DayIntake
import pk.nivala.core.domain.food.Nutrients
import pk.nivala.core.domain.nutrition.DailyPlan
import pk.nivala.core.domain.nutrition.EnergyBalance
import pk.nivala.core.domain.nutrition.NutritionQuality
import pk.nivala.core.domain.profile.ActivityLevel
import pk.nivala.core.domain.profile.GoalType
import pk.nivala.core.domain.profile.Profile
import pk.nivala.core.domain.profile.Sex
import java.time.LocalDate

class EnergyQualityTest {
    private val monday = LocalDate.of(2026, 12, 28)

    @Test
    fun `yesterday's surplus never changes today's budget`() {
        val p = Profile(sex = Sex.MALE, age = 30, heightCm = 175.0, weightKg = 90.0, activity = ActivityLevel.LIGHT,
            goal = GoalType.LOSE, weeklyRateKg = 0.5, targetWeightKg = 75.0)
        val calm = DailyPlan.targets(p, emptyList(), listOf(DayIntake(monday, 1600.0, 5)), monday.plusDays(1))
        val feast = DailyPlan.targets(p, emptyList(), listOf(DayIntake(monday, 4200.0, 9)), monday.plusDays(1))
        assertThat(feast.kcal).isEqualTo(calm.kcal)
    }

    @Test
    fun `week balance counts logged days only`() {
        val days = listOf(DayIntake(monday, 1600.0, 4), DayIntake(monday.plusDays(1), 2600.0, 6), DayIntake(monday.plusDays(2), 0.0, 0))
        val w = EnergyBalance.week(tdee = 2425, budgetKcal = 1600, days = days, anyDay = monday.plusDays(3), today = monday.plusDays(3))
        assertThat(w.loggedDays).isEqualTo(2)
        assertThat(w.actualDeficitKcal).isEqualTo(825 + -175)
        assertThat(w.plannedDeficitKcal).isEqualTo(1650)
        assertThat(w.weeklyBudgetLeftKcal).isEqualTo(1600 * 7 - 4200)
        assertThat(w.includesToday).isFalse()
    }

    @Test
    fun `planned and actual deficit are separate`() {
        assertThat(EnergyBalance.plannedDailyDeficit(2425, 1600)).isEqualTo(825)
        assertThat(EnergyBalance.actualDeficit(2425, 1900.0)).isEqualTo(525)
        assertThat(EnergyBalance.burnedSoFar(2400, java.time.LocalTime.NOON)).isEqualTo(1200)
    }

    @Test
    fun `limits use the budget and flag missing data`() {
        val chai = Nutrients(100.0, 3.0, 13.0, 3.5, fiberG = 0.0, sugarG = 12.0, sodiumMg = 50.0, saturatedFatG = 2.0, addedSugarG = 8.4)
        val biscuit = Nutrients(300.0, 4.0, 45.0, 12.0, sugarG = 20.0) // label without added sugar or fibre
        val r = NutritionQuality.assess(listOf(chai, biscuit), budgetKcal = 1600, waterMl = 1000, waterGoalMl = 2500, weightKg = 80.0)
        assertThat(r.addedSugar.limit).isEqualTo(40.0)
        assertThat(r.addedSugar.value).isEqualTo(8.4)
        assertThat(r.addedSugar.coverage).isEqualTo(0.25)
        assertThat(r.isPartial).isTrue()
        assertThat(r.fibre.target).isEqualTo(25.0)
        assertThat(r.proteinPerKg).isEqualTo(7.0 / 80.0)
    }

    @Test
    fun `calorie score`() {
        assertThat(NutritionQuality.calorieScore(1600.0, 1600, dayIsOver = true)).isEqualTo(100)
        assertThat(NutritionQuality.calorieScore(1760.0, 1600, dayIsOver = false)).isEqualTo(60)
        assertThat(NutritionQuality.calorieScore(800.0, 1600, dayIsOver = false)).isEqualTo(100)
        assertThat(NutritionQuality.calorieScore(1040.0, 1600, dayIsOver = true)).isEqualTo(40)
    }
}
