package pk.nivala.core.domain

import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isGreaterThan
import assertk.assertions.isLessThan
import assertk.assertions.isNull
import org.junit.jupiter.api.Test
import pk.nivala.core.domain.update.AppVersion

class AppVersionTest {
    private fun v(s: String) = AppVersion.parse(s)!!

    @Test
    fun `parses tags with and without v`() {
        assertThat(v("v1.0.0")).isEqualTo(AppVersion(1, 0, 0))
        assertThat(v("0.3")).isEqualTo(AppVersion(0, 3, 0))
        assertThat(v("2.1.4-beta.2")).isEqualTo(AppVersion(2, 1, 4, "beta.2"))
        assertThat(AppVersion.parse("latest")).isNull()
    }

    @Test
    fun `orders by numbers, not by text`() {
        assertThat(v("1.10.0")).isGreaterThan(v("1.9.9"))
        assertThat(v("1.0.0")).isGreaterThan(v("0.3.0"))
        assertThat(v("1.0.0")).isEqualTo(v("v1.0"))
    }

    @Test
    fun `a pre-release is older than its release`() {
        assertThat(v("1.0.0-rc.1")).isLessThan(v("1.0.0"))
        assertThat(v("1.0.0-rc.1")).isGreaterThan(v("0.9.0"))
    }
}
