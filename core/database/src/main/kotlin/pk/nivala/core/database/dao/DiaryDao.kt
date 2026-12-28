package pk.nivala.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow
import pk.nivala.core.database.entity.DayIntakeRow
import pk.nivala.core.database.entity.LogEntryEntity
import pk.nivala.core.database.entity.WaterEntity
import pk.nivala.core.database.entity.WeightEntity

@Dao
interface DiaryDao {
    @Query("SELECT * FROM log_entries WHERE date = :date ORDER BY loggedAt")
    fun observeDay(date: String): Flow<List<LogEntryEntity>>

    @Query(
        """
        SELECT date, SUM(kcal) AS kcal, COUNT(*) AS entries FROM log_entries
        WHERE date BETWEEN :from AND :to GROUP BY date ORDER BY date
        """
    )
    fun observeDailyIntake(from: String, to: String): Flow<List<DayIntakeRow>>

    @Query(
        """
        SELECT foodId FROM log_entries WHERE foodId IS NOT NULL
        GROUP BY foodId ORDER BY MAX(loggedAt) DESC LIMIT :limit
        """
    )
    fun observeRecentFoodIds(limit: Int): Flow<List<String>>

    @Query("SELECT * FROM log_entries WHERE date BETWEEN :from AND :to ORDER BY date, loggedAt")
    fun observeRange(from: String, to: String): Flow<List<LogEntryEntity>>

    @Query("SELECT * FROM log_entries ORDER BY date, loggedAt")
    suspend fun allEntries(): List<LogEntryEntity>

    @Insert
    suspend fun insert(entry: LogEntryEntity): Long

    @androidx.room.Update
    suspend fun update(entry: LogEntryEntity)

    @Query("DELETE FROM log_entries WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("SELECT * FROM weights ORDER BY date")
    fun observeWeights(): Flow<List<WeightEntity>>

    @Upsert
    suspend fun upsertWeight(weight: WeightEntity)

    @Query("DELETE FROM weights WHERE date = :date")
    suspend fun deleteWeight(date: String)

    @Query("SELECT ml FROM water WHERE date = :date")
    fun observeWater(date: String): Flow<Int?>

    @Query("SELECT ml FROM water WHERE date = :date")
    suspend fun water(date: String): Int?

    @Query("SELECT * FROM water WHERE date BETWEEN :from AND :to ORDER BY date")
    fun observeWaterRange(from: String, to: String): Flow<List<WaterEntity>>

    @Upsert
    suspend fun upsertWater(water: WaterEntity)
}
