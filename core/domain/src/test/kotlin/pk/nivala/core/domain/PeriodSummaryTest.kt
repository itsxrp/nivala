package pk.nivala.core.domain

import assertk.assertThat
import assertk.assertions.contains
import assertk.assertions.isEqualTo
import assertk.assertions.isTrue
import org.junit.jupiter.api.Test
import pk.nivala.core.domain.diary.LogEntry
import pk.nivala.core.domain.diary.Meal
import pk.nivala.core.domain.food.Accuracy
import pk.nivala.core.domain.food.Nutrients
import pk.nivala.core.domain.nutrition.PeriodSummary
import java.time.LocalDate

class PeriodSummaryTest {
    private val monday = LocalDate.of(2026, 12, 28)

    private fun entry(day: Long, name: String, n: Nutrients) = LogEntry(
        date = monday.plusDays(day), meal = Meal.LUNCH, foodId = null, name = name, grams = 100.0,
        portionLabel = "100 g", nutrients = n, accuracy = Accuracy.LAB, loggedAtMillis = day,
    )

    @Test
    fun `averages over logged days and names the sources`() {
        val chai = Nutrients(80.0, 3.0, 11.0, 3.0, sugarG = 10.0, addedSugarG = 8.4, saturatedFatG = 1.8, sodiumMg = 40.0, fiberG = 0.0)
        val paratha = Nutrients(320.0, 6.0, 40.0, 15.0, saturatedFatG = 6.0, sodiumMg = 300.0, fiberG = 3.0, addedSugarG = 0.0)
        val entries = listOf(
            entry(0, "Chai", chai), entry(0, "Chai", chai), entry(0, "Paratha", paratha),
            entry(2, "Chai", chai), entry(2, "Paratha", paratha),
        )
        val s = PeriodSummary.of(entries, monday, monday.plusDays(6), budgetKcal = 1600, tdee = 2400, proteinGoalG = 120)
        assertThat(s.days).isEqualTo(7)
        assertThat(s.loggedDays).isEqualTo(2)
        assertThat(s.average.kcal).isEqualTo(440.0)
        assertThat(s.balanceKcal).isEqualTo(2400 * 2 - 880)
        assertThat(s.topFoods.getValue(PeriodSummary.Focus.SUGAR).first().name).isEqualTo("Chai")
        assertThat(s.topFoods.getValue(PeriodSummary.Focus.SAT_FAT).first().name).isEqualTo("Paratha")
        assertThat(s.topFoods.getValue(PeriodSummary.Focus.CALORIES).first().times).isEqualTo(2)
        assertThat(s.concerns).contains(PeriodSummary.Concern.SAT_FAT)
        assertThat(s.concerns).contains(PeriodSummary.Concern.LOW_FIBRE)
        assertThat(s.dailyKcal[1].second).isEqualTo(0)
        assertThat(s.satFatPctKcal > 10).isTrue()
    }
}
