package pk.nivala.core.data.diary

import android.database.sqlite.SQLiteFullException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import pk.nivala.core.database.dao.DiaryDao
import pk.nivala.core.database.entity.LogEntryEntity
import pk.nivala.core.domain.diary.DayIntake
import pk.nivala.core.domain.diary.DiaryDataSource
import pk.nivala.core.domain.diary.LogEntry
import pk.nivala.core.domain.diary.Meal
import pk.nivala.core.domain.food.Accuracy
import pk.nivala.core.domain.food.FatLevel
import pk.nivala.core.domain.food.Nutrients
import pk.nivala.core.domain.util.DataError
import pk.nivala.core.domain.util.EmptyResult
import pk.nivala.core.domain.util.Result
import java.time.LocalDate

class RoomDiaryDataSource(private val dao: DiaryDao) : DiaryDataSource {

    override fun observeDay(date: LocalDate): Flow<List<LogEntry>> =
        dao.observeDay(date.toString()).map { rows -> rows.map { it.toLogEntry() } }

    override fun observeRange(from: LocalDate, to: LocalDate): Flow<List<LogEntry>> =
        dao.observeRange(from.toString(), to.toString()).map { rows -> rows.map { it.toLogEntry() } }

    override fun observeDailyIntake(from: LocalDate, to: LocalDate): Flow<List<DayIntake>> =
        dao.observeDailyIntake(from.toString(), to.toString()).map { rows ->
            rows.map { DayIntake(LocalDate.parse(it.date), it.kcal, it.entries) }
        }

    override fun observeRecentFoodIds(limit: Int): Flow<List<String>> = dao.observeRecentFoodIds(limit)

    override suspend fun allEntries(): Result<List<LogEntry>, DataError.Local> = try {
        Result.Success(dao.allEntries().map { it.toLogEntry() })
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.Error(DataError.Local.UNKNOWN)
    }

    override suspend fun add(entry: LogEntry): EmptyResult<DataError.Local> = local { dao.insert(entry.toEntity()) }

    override suspend fun update(entry: LogEntry): EmptyResult<DataError.Local> = local { dao.update(entry.toEntity()) }

    override suspend fun delete(id: Long): EmptyResult<DataError.Local> = local { dao.delete(id) }
}

internal suspend fun local(block: suspend () -> Unit): EmptyResult<DataError.Local> = try {
    block()
    Result.Success(Unit)
} catch (e: CancellationException) {
    throw e
} catch (e: SQLiteFullException) {
    Result.Error(DataError.Local.DISK_FULL)
} catch (e: Exception) {
    Result.Error(DataError.Local.UNKNOWN)
}

fun LogEntryEntity.toLogEntry() = LogEntry(
    id = id,
    date = LocalDate.parse(date),
    meal = runCatching { Meal.valueOf(meal) }.getOrDefault(Meal.SNACK),
    foodId = foodId,
    name = name,
    grams = grams,
    portionLabel = portionLabel,
    fatLevel = runCatching { FatLevel.valueOf(fatLevel) }.getOrDefault(FatLevel.NORMAL),
    nutrients = Nutrients(
        kcal, protein, carbs, fat, fiber, sugar, sodiumMg, satFat,
        addedSugar, calciumMg, ironMg, potassiumMg, magnesiumMg, vitaminDMcg, vitaminB12Mcg, cholesterolMg,
    ),
    accuracy = runCatching { Accuracy.valueOf(accuracy) }.getOrDefault(Accuracy.USER),
    loggedAtMillis = loggedAt,
)

fun LogEntry.toEntity() = LogEntryEntity(
    id = id,
    date = date.toString(),
    meal = meal.name,
    foodId = foodId,
    name = name,
    grams = grams,
    portionLabel = portionLabel,
    fatLevel = fatLevel.name,
    kcal = nutrients.kcal,
    protein = nutrients.proteinG,
    carbs = nutrients.carbsG,
    fat = nutrients.fatG,
    fiber = nutrients.fiberG,
    sugar = nutrients.sugarG,
    sodiumMg = nutrients.sodiumMg,
    satFat = nutrients.saturatedFatG,
    addedSugar = nutrients.addedSugarG,
    calciumMg = nutrients.calciumMg,
    ironMg = nutrients.ironMg,
    potassiumMg = nutrients.potassiumMg,
    magnesiumMg = nutrients.magnesiumMg,
    vitaminDMcg = nutrients.vitaminDMcg,
    vitaminB12Mcg = nutrients.vitaminB12Mcg,
    cholesterolMg = nutrients.cholesterolMg,
    accuracy = accuracy.name,
    loggedAt = loggedAtMillis,
)
