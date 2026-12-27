package pk.nivala.core.domain

import assertk.assertThat
import assertk.assertions.isBetween
import assertk.assertions.isEqualTo
import assertk.assertions.isNotNull
import assertk.assertions.isNull
import assertk.assertions.isTrue
import org.junit.jupiter.api.Test
import pk.nivala.core.domain.body.WeightEntry
import pk.nivala.core.domain.diary.DayIntake
import pk.nivala.core.domain.food.Accuracy
import pk.nivala.core.domain.food.FatLevel
import pk.nivala.core.domain.food.Food
import pk.nivala.core.domain.food.FoodSource
import pk.nivala.core.domain.food.Nutrients
import pk.nivala.core.domain.food.PortionCalculator
import pk.nivala.core.domain.food.RecipeIngredient
import pk.nivala.core.domain.nutrition.NutritionMath
import pk.nivala.core.domain.nutrition.WeightTrend
import pk.nivala.core.domain.profile.ActivityLevel
import pk.nivala.core.domain.profile.GoalType
import pk.nivala.core.domain.profile.Profile
import pk.nivala.core.domain.profile.Sex
import java.time.LocalDate

class NutritionMathTest {

    private val man = Profile(
        sex = Sex.MALE, age = 30, heightCm = 175.0, weightKg = 90.0,
        activity = ActivityLevel.LIGHT, goal = GoalType.LOSE, weeklyRateKg = 0.5, targetWeightKg = 75.0,
    )

    @Test
    fun mifflinMatchesPublishedFormula() {
        // 10*90 + 6.25*175 - 5*30 + 5 = 1848.75
        assertThat(NutritionMath.bmrMifflin(Sex.MALE, 90.0, 175.0, 30)).isEqualTo(1848.75)
        // 10*60 + 6.25*160 - 5*25 - 161 = 1314
        assertThat(NutritionMath.bmrMifflin(Sex.FEMALE, 60.0, 160.0, 25)).isEqualTo(1314.0)
    }

    @Test
    fun losingHalfKiloAWeekIs550UnderTdee() {
        val t = NutritionMath.targets(man)
        val tdee = 1848.75 * 1.375
        assertThat(t.tdee).isEqualTo(2542)
        assertThat(t.kcal.toDouble()).isBetween(tdee - 560, tdee - 540)
        assertThat(t.effectiveWeeklyKg).isBetween(-0.51, -0.49)
    }

    @Test
    fun neverBelowSafeFloor() {
        val small = man.copy(sex = Sex.FEMALE, weightKg = 50.0, heightCm = 150.0, age = 60,
            activity = ActivityLevel.SEDENTARY, weeklyRateKg = 1.0, targetWeightKg = 45.0)
        val t = NutritionMath.targets(small)
        assertThat(t.kcal).isEqualTo(1200)
        assertThat(t.clampedToFloor).isTrue()
    }

    @Test
    fun macrosAddUpToCalories() {
        val t = NutritionMath.targets(man)
        val fromMacros = t.proteinG * 4 + t.carbsG * 4 + t.fatG * 9
        assertThat(fromMacros.toDouble()).isBetween(t.kcal - 20.0, t.kcal + 20.0)
    }

    @Test
    fun fatLevelOnlyScalesCookingFat() {
        val karahi = Food(
            id = "d_x", name = "Karahi", urdu = null, brand = null, barcode = null, category = "salan",
            source = FoodSource.RECIPE, accuracy = Accuracy.ESTIMATED, reference = "",
            per100g = Nutrients(kcal = 200.0, proteinG = 15.0, carbsG = 4.0, fatG = 14.0),
            servings = emptyList(),
            recipe = listOf(
                RecipeIngredient("oil", "Oil", 9.0, 80.0, isFatSource = true),
                RecipeIngredient("chicken", "Chicken", 60.0, 110.0, isFatSource = false),
            ),
        )
        val normal = PortionCalculator.nutrientsFor(karahi, 200.0)
        val less = PortionCalculator.nutrientsFor(karahi, 200.0, FatLevel.LESS)
        assertThat(normal.kcal).isEqualTo(400.0)
        assertThat(less.kcal).isEqualTo(320.0) // 80 kcal oil per 100 g, half of it, times 2
        assertThat(less.proteinG).isEqualTo(normal.proteinG)
    }

    @Test
    fun adaptiveTdeeFromStableWeightEqualsIntake() {
        val today = LocalDate.of(2026, 12, 27)
        val weights = (0..20 step 3).map { WeightEntry(today.minusDays(it.toLong()), 80.0) }
        val intake = (0 until 21).map { DayIntake(today.minusDays(it.toLong()), 2300.0, 4) }
        val est = WeightTrend.adaptiveTdee(weights, intake, today)
        assertThat(est).isNotNull()
        assertThat(est!!.tdee).isEqualTo(2300)
    }

    @Test
    fun adaptiveTdeeNeedsEnoughData() {
        val today = LocalDate.of(2026, 12, 27)
        val est = WeightTrend.adaptiveTdee(
            listOf(WeightEntry(today, 80.0)),
            listOf(DayIntake(today, 2000.0, 3)),
            today,
        )
        assertThat(est).isNull()
    }
}
