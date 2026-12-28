package pk.nivala.core.domain.diary

import kotlinx.coroutines.flow.Flow
import pk.nivala.core.domain.food.Accuracy
import pk.nivala.core.domain.food.FatLevel
import pk.nivala.core.domain.food.Nutrients
import pk.nivala.core.domain.util.DataError
import pk.nivala.core.domain.util.EmptyResult
import pk.nivala.core.domain.util.Result
import java.time.LocalDate
import java.time.LocalTime

enum class Meal {
    BREAKFAST, LUNCH, SNACK, DINNER;

    companion object {
        /** A sensible default for "log now", by the hour of the day. */
        fun forHour(hour: Int): Meal = forTime(LocalTime.of(hour.coerceIn(0, 23), 0))

        /**
         * The meal someone in Pakistan is most likely eating at [time]: breakfast until noon, lunch until 4 pm,
         * the evening snack (chai) until 7:30 pm, then dinner, which also covers late nights and sehri hours.
         * A late breakfast wins until 1 pm when no breakfast is logged yet that day.
         */
        fun forTime(time: LocalTime, loggedToday: Set<Meal> = emptySet()): Meal {
            val m = time.hour * 60 + time.minute
            val byClock = when {
                m < 4 * 60 -> DINNER
                m < 12 * 60 -> BREAKFAST
                m < 16 * 60 -> LUNCH
                m < 19 * 60 + 30 -> SNACK
                else -> DINNER
            }
            return if (byClock == LUNCH && m < 13 * 60 && BREAKFAST !in loggedToday) BREAKFAST else byClock
        }
    }
}

/**
 * One logged item. Nutrients are frozen at logging time, so later catalogue updates never change
 * what was eaten in the past.
 */
data class LogEntry(
    val id: Long = 0,
    val date: LocalDate,
    val meal: Meal,
    val foodId: String?,
    val name: String,
    val grams: Double?,
    val portionLabel: String,
    val fatLevel: FatLevel = FatLevel.NORMAL,
    val nutrients: Nutrients,
    val accuracy: Accuracy,
    val loggedAtMillis: Long,
)

data class DayIntake(val date: LocalDate, val kcal: Double, val entries: Int)

interface DiaryDataSource {
    fun observeDay(date: LocalDate): Flow<List<LogEntry>>

    /** One row per day that has entries, inclusive range. */
    fun observeDailyIntake(from: LocalDate, to: LocalDate): Flow<List<DayIntake>>

    /** Every entry between two dates, inclusive, oldest first. */
    fun observeRange(from: LocalDate, to: LocalDate): Flow<List<LogEntry>>

    /** Most recently logged distinct foods, for one-tap re-logging. */
    fun observeRecentFoodIds(limit: Int = 12): Flow<List<String>>

    /** Every entry, oldest first. For export. */
    suspend fun allEntries(): Result<List<LogEntry>, DataError.Local>

    suspend fun add(entry: LogEntry): EmptyResult<DataError.Local>

    /** Changes a logged entry in place (amount, meal, or its numbers). */
    suspend fun update(entry: LogEntry): EmptyResult<DataError.Local>

    suspend fun delete(id: Long): EmptyResult<DataError.Local>
}
