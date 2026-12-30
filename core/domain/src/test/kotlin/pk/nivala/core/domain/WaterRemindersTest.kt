package pk.nivala.core.domain

import assertk.assertThat
import assertk.assertions.isFalse
import assertk.assertions.isTrue
import org.junit.jupiter.api.Test
import assertk.assertions.isEqualTo
import pk.nivala.core.domain.diary.Meal
import pk.nivala.core.domain.settings.MealReminders
import pk.nivala.core.domain.settings.WaterReminders
import java.time.LocalDateTime

class WaterRemindersTest {
    @Test
    fun `day window includes start and excludes end`() {
        val r = WaterReminders(enabled = true, fromHour = 9, toHour = 21)
        assertThat(r.isActiveAt(8)).isFalse()
        assertThat(r.isActiveAt(9)).isTrue()
        assertThat(r.isActiveAt(20)).isTrue()
        assertThat(r.isActiveAt(21)).isFalse()
    }

    @Test
    fun `window running past midnight works`() {
        val r = WaterReminders(enabled = true, fromHour = 20, toHour = 2)
        assertThat(r.isActiveAt(23)).isTrue()
        assertThat(r.isActiveAt(1)).isTrue()
        assertThat(r.isActiveAt(12)).isFalse()
    }

    private fun at(day: Int, h: Int, m: Int = 0) = LocalDateTime.of(2026, 12, day, h, m)

    @Test
    fun `water slots stay on the clock however often they are worked out`() {
        val r = WaterReminders(enabled = true, everyMinutes = 60, fromHour = 9, toHour = 21)
        assertThat(r.nextAfter(at(30, 10, 5))).isEqualTo(at(30, 11))
        assertThat(r.nextAfter(at(30, 10, 59))).isEqualTo(at(30, 11))
        assertThat(r.nextAfter(at(30, 7))).isEqualTo(at(30, 9))
        // 20:00 is the last slot before 21:00; after it, tomorrow at 9.
        assertThat(r.nextAfter(at(30, 20, 1))).isEqualTo(at(31, 9))
        val every90 = r.copy(everyMinutes = 90)
        assertThat(every90.nextAfter(at(30, 10, 0))).isEqualTo(at(30, 10, 30))
    }

    @Test
    fun `water window past midnight`() {
        val r = WaterReminders(enabled = true, everyMinutes = 120, fromHour = 20, toHour = 2)
        assertThat(r.nextAfter(at(30, 23, 30))).isEqualTo(at(31, 0))
        assertThat(r.nextAfter(at(31, 0, 30))).isEqualTo(at(31, 20))
    }

    @Test
    fun `meal reminder is today while its time is ahead, else tomorrow`() {
        val m = MealReminders()
        assertThat(m.nextAfter(Meal.LUNCH, at(30, 12))).isEqualTo(at(30, 14, 30))
        assertThat(m.nextAfter(Meal.LUNCH, at(30, 14, 30))).isEqualTo(at(31, 14, 30))
        assertThat(m.with(Meal.DINNER, 23 * 60 + 30 + 60).dinnerMinute).isEqualTo(30)
    }
}
