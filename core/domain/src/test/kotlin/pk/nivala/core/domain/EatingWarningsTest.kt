package pk.nivala.core.domain

import assertk.assertThat
import assertk.assertions.contains
import assertk.assertions.isEmpty
import assertk.assertions.isEqualTo
import assertk.assertions.isInstanceOf
import assertk.assertions.isNull
import org.junit.jupiter.api.Test
import pk.nivala.core.domain.diary.LogEntry
import pk.nivala.core.domain.diary.Meal
import pk.nivala.core.domain.food.Accuracy
import pk.nivala.core.domain.food.Nutrients
import pk.nivala.core.domain.nutrition.EatingWarnings
import pk.nivala.core.domain.nutrition.EatingWarnings.Reason
import pk.nivala.core.domain.nutrition.EatingWarnings.Warning
import java.time.LocalDate

class EatingWarningsTest {
    private val day = LocalDate.of(2026, 12, 29)

    private fun entry(daysAgo: Long, name: String, grams: Double, n: Nutrients, id: String? = null) = LogEntry(
        date = day.minusDays(daysAgo), meal = Meal.SNACK, foodId = id, name = name, grams = grams,
        portionLabel = "${grams.toInt()} g", nutrients = n, accuracy = Accuracy.LAB, loggedAtMillis = daysAgo,
    )

    private val samosa = Nutrients(237.0, 9.0, 20.0, 13.0, saturatedFatG = 2.0, sodiumMg = 200.0, fiberG = 1.0, addedSugarG = 0.0)
    private val daal = Nutrients(150.0, 9.0, 20.0, 4.0, saturatedFatG = 0.5, sodiumMg = 300.0, fiberG = 5.0, addedSugarG = 0.0)
    private val almonds = Nutrients(174.0, 6.0, 6.0, 15.0, saturatedFatG = 1.1, sodiumMg = 0.0, fiberG = 3.8, addedSugarG = 0.0)
    private val dates = Nutrients(85.0, 0.6, 22.0, 0.1, sugarG = 19.0, addedSugarG = 0.0, fiberG = 2.4)
    private val cola = Nutrients(210.0, 0.0, 53.0, 0.0, sugarG = 53.0, sodiumMg = 20.0)

    @Test
    fun `fried food by name, sugary drink by portion, but not nuts or dates`() {
        assertThat(EatingWarnings.reasonFor(entry(0, "Aloo Samosa", 75.0, samosa))).isEqualTo(Reason.FRIED)
        assertThat(EatingWarnings.reasonFor(entry(0, "Cola 500 ml", 500.0, cola))).isEqualTo(Reason.SUGARY)
        assertThat(EatingWarnings.reasonFor(entry(0, "Almonds", 30.0, almonds))).isNull()
        assertThat(EatingWarnings.reasonFor(entry(0, "Dates", 30.0, dates))).isNull()
        assertThat(EatingWarnings.reasonFor(entry(0, "Daal Mash", 200.0, daal))).isNull()
    }

    @Test
    fun `same treat twice today and many treats today`() {
        val log = listOf(
            entry(0, "Aloo Samosa", 75.0, samosa, "d_samosa_aloo"),
            entry(0, "Aloo Samosa", 75.0, samosa, "d_samosa_aloo"),
            entry(0, "Cola 500 ml", 500.0, cola),
            entry(0, "Daal Mash", 200.0, daal),
        )
        val w = EatingWarnings.of(log, day, budgetKcal = 1600)
        assertThat(w).contains(Warning.RepeatedToday("Aloo Samosa", Reason.FRIED, 2))
        assertThat(w.filterIsInstance<Warning.ManyTreatsToday>().single().count).isEqualTo(3)
        // 53 g of sugar on a 1,600 kcal budget (40 g limit) comes first, naming the cola.
        assertThat(w.first()).isInstanceOf(Warning.OverLimitToday::class)
        assertThat((w.first() as Warning.OverLimitToday).topFood).isEqualTo("Cola 500 ml")
    }

    @Test
    fun `a treat on most days of the week is flagged, healthy food never is`() {
        val log = (0L..4L).map { entry(it, "Zinger Burger", 205.0, samosa * 2.5, "d_zinger_burger") } +
            (0L..6L).map { entry(it, "Daal Mash", 200.0, daal) }
        val w = EatingWarnings.of(log, day, budgetKcal = 1600)
        assertThat(w).contains(Warning.RepeatedThisWeek("Zinger Burger", Reason.FRIED, 5, 5))
        assertThat(w.none { it is Warning.RepeatedThisWeek && it.name == "Daal Mash" }).isEqualTo(true)
    }

    @Test
    fun `days over the limit are counted and old days are ignored`() {
        val salty = Nutrients(300.0, 10.0, 30.0, 10.0, sodiumMg = 2400.0, saturatedFatG = 1.0, addedSugarG = 0.0)
        val log = listOf(1L, 2L, 3L, 9L, 10L).map { entry(it, "Nimco", 100.0, salty) }
        val w = EatingWarnings.of(log, day, budgetKcal = 1600)
        assertThat(w).contains(Warning.OverLimitDays(EatingWarnings.Nutrient.SODIUM, 3))
    }

    @Test
    fun `a clean day gives no warnings`() {
        val log = listOf(entry(0, "Daal Mash", 200.0, daal), entry(0, "Almonds", 30.0, almonds))
        assertThat(EatingWarnings.of(log, day, budgetKcal = 1600)).isEmpty()
    }
}
