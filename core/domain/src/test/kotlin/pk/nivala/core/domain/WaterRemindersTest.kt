package pk.nivala.core.domain

import assertk.assertThat
import assertk.assertions.isFalse
import assertk.assertions.isTrue
import org.junit.jupiter.api.Test
import pk.nivala.core.domain.settings.WaterReminders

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
}
