package pk.nivala.core.domain

import assertk.assertThat
import assertk.assertions.isEqualTo
import org.junit.jupiter.api.Test
import pk.nivala.core.domain.diary.Meal
import java.time.LocalTime

class MealTimeTest {
    @Test
    fun `picks the meal by the clock`() {
        assertThat(Meal.forTime(LocalTime.of(8, 0))).isEqualTo(Meal.BREAKFAST)
        assertThat(Meal.forTime(LocalTime.of(11, 23))).isEqualTo(Meal.BREAKFAST)
        assertThat(Meal.forTime(LocalTime.of(14, 0))).isEqualTo(Meal.LUNCH)
        assertThat(Meal.forTime(LocalTime.of(17, 30))).isEqualTo(Meal.SNACK)
        assertThat(Meal.forTime(LocalTime.of(21, 0))).isEqualTo(Meal.DINNER)
        assertThat(Meal.forTime(LocalTime.of(2, 0))).isEqualTo(Meal.DINNER)
    }

    @Test
    fun `late breakfast until 1 pm when none is logged`() {
        assertThat(Meal.forTime(LocalTime.of(12, 30))).isEqualTo(Meal.BREAKFAST)
        assertThat(Meal.forTime(LocalTime.of(12, 30), setOf(Meal.BREAKFAST))).isEqualTo(Meal.LUNCH)
        assertThat(Meal.forTime(LocalTime.of(13, 30))).isEqualTo(Meal.LUNCH)
    }
}
