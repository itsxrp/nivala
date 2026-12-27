package pk.nivala.feature.food.presentation

import pk.nivala.core.domain.diary.Meal
import java.time.LocalDate
import java.time.LocalTime

/** Which meal and day a food will be logged to. */
data class LogTarget(val meal: Meal, val date: LocalDate) {
    companion object {
        fun from(meal: String?, date: String?) = LogTarget(
            meal = meal?.let { runCatching { Meal.valueOf(it) }.getOrNull() } ?: Meal.forHour(LocalTime.now().hour),
            date = date?.let { runCatching { LocalDate.parse(it) }.getOrNull() } ?: LocalDate.now(),
        )
    }
}
