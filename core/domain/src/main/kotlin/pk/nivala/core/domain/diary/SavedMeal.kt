package pk.nivala.core.domain.diary

import kotlinx.coroutines.flow.Flow
import pk.nivala.core.domain.food.Accuracy
import pk.nivala.core.domain.food.FatLevel
import pk.nivala.core.domain.food.Nutrients
import pk.nivala.core.domain.food.sum
import pk.nivala.core.domain.util.DataError
import pk.nivala.core.domain.util.EmptyResult
import java.time.LocalDate

/** A set meal the user saved ("My breakfast": chai, 2 roti, omelette) to log again in one tap. */
data class SavedMeal(
    val id: Long = 0,
    val name: String,
    val items: List<SavedMealItem>,
    val createdAtMillis: Long,
) {
    val nutrients: Nutrients get() = items.map { it.nutrients }.sum()

    /** Diary entries for [date] and [meal], in the saved order. */
    fun toEntries(date: LocalDate, meal: Meal, nowMillis: Long): List<LogEntry> = items.mapIndexed { i, it ->
        LogEntry(
            date = date, meal = meal, foodId = it.foodId, name = it.name, grams = it.grams,
            portionLabel = it.portionLabel, fatLevel = it.fatLevel, nutrients = it.nutrients,
            accuracy = it.accuracy, loggedAtMillis = nowMillis + i,
        )
    }

    companion object {
        fun from(name: String, entries: List<LogEntry>, nowMillis: Long) = SavedMeal(
            name = name.trim(),
            items = entries.sortedBy { it.loggedAtMillis }.map {
                SavedMealItem(it.foodId, it.name, it.grams, it.portionLabel, it.fatLevel, it.nutrients, it.accuracy)
            },
            createdAtMillis = nowMillis,
        )
    }
}

/** One food in a saved meal, with the amount and nutrients it was saved with. */
data class SavedMealItem(
    val foodId: String?,
    val name: String,
    val grams: Double?,
    val portionLabel: String,
    val fatLevel: FatLevel,
    val nutrients: Nutrients,
    val accuracy: Accuracy,
)

interface SavedMealDataSource {
    /** Newest first. */
    fun observeAll(): Flow<List<SavedMeal>>
    suspend fun save(meal: SavedMeal): EmptyResult<DataError.Local>
    suspend fun delete(id: Long): EmptyResult<DataError.Local>
}
