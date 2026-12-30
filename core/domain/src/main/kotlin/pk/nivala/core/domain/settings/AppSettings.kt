package pk.nivala.core.domain.settings

import kotlinx.coroutines.flow.Flow
import pk.nivala.core.domain.diary.Meal
import java.time.LocalDateTime
import java.time.LocalTime

data class WaterReminders(
    val enabled: Boolean = false,
    /** Minutes between reminders. */
    val everyMinutes: Int = 120,
    /** Reminders only between these hours (24 h clock, start inclusive, end exclusive). */
    val fromHour: Int = 9,
    val toHour: Int = 21,
) {
    fun isActiveAt(hour: Int): Boolean = if (fromHour <= toHour) hour in fromHour until toHour else hour >= fromHour || hour < toHour

    /**
     * The next reminder after [now]. Reminders sit on fixed clock slots (from the start hour, every
     * [everyMinutes]), so working this out again, after a restart or an update, never moves them.
     */
    fun nextAfter(now: LocalDateTime): LocalDateTime {
        val every = everyMinutes.coerceAtLeast(15).toLong()
        val length = ((toHour - fromHour + 24) % 24).let { if (it == 0) 24 else it } * 60L
        for (back in 1L downTo -1L) {
            val start = now.toLocalDate().minusDays(back).atTime(fromHour % 24, 0)
            var t = start
            while (t < start.plusMinutes(length)) {
                if (t > now) return t
                t = t.plusMinutes(every)
            }
        }
        return now.toLocalDate().plusDays(1).atTime(fromHour % 24, 0)
    }
}

/** "Logged your lunch?" when nothing is logged for a meal by its time. Times are minutes after midnight. */
data class MealReminders(
    val enabled: Boolean = true,
    val breakfastMinute: Int = 10 * 60 + 30,
    val lunchMinute: Int = 14 * 60 + 30,
    val snackMinute: Int = 18 * 60,
    val dinnerMinute: Int = 21 * 60 + 30,
) {
    fun minuteOf(meal: Meal): Int = when (meal) {
        Meal.BREAKFAST -> breakfastMinute
        Meal.LUNCH -> lunchMinute
        Meal.SNACK -> snackMinute
        Meal.DINNER -> dinnerMinute
    }

    fun with(meal: Meal, minute: Int): MealReminders {
        val m = ((minute % 1440) + 1440) % 1440
        return when (meal) {
            Meal.BREAKFAST -> copy(breakfastMinute = m)
            Meal.LUNCH -> copy(lunchMinute = m)
            Meal.SNACK -> copy(snackMinute = m)
            Meal.DINNER -> copy(dinnerMinute = m)
        }
    }

    /** Today at the meal's time if that is still ahead, otherwise tomorrow. */
    fun nextAfter(meal: Meal, now: LocalDateTime): LocalDateTime {
        val today = now.toLocalDate().atTime(LocalTime.of(minuteOf(meal) / 60, minuteOf(meal) % 60))
        return if (today > now) today else today.plusDays(1)
    }
}

data class AppSettings(
    /** Urdu script next to food and meal names. Off by default. */
    val showUrdu: Boolean = false,
    val waterReminders: WaterReminders = WaterReminders(),
    /** "Watch out" notes on Today when a fried, sweet or salty food comes up too often. On by default. */
    val eatingWarnings: Boolean = true,
    val mealReminders: MealReminders = MealReminders(),
)

interface SettingsDataSource {
    fun observeSettings(): Flow<AppSettings>

    suspend fun update(change: (AppSettings) -> AppSettings)
}
