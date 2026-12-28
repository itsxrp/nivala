package pk.nivala.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow
import pk.nivala.core.database.entity.SavedMealEntity
import pk.nivala.core.database.entity.SavedMealItemEntity
import pk.nivala.core.database.entity.SavedMealWithItems

@Dao
abstract class SavedMealDao {
    @Transaction
    @Query("SELECT * FROM saved_meals ORDER BY createdAt DESC")
    abstract fun observeAll(): Flow<List<SavedMealWithItems>>

    @Insert
    protected abstract suspend fun insertMeal(meal: SavedMealEntity): Long

    @Insert
    protected abstract suspend fun insertItems(items: List<SavedMealItemEntity>)

    @Query("DELETE FROM saved_meal_items WHERE mealId = :id")
    protected abstract suspend fun deleteItems(id: Long)

    @Query("DELETE FROM saved_meals WHERE id = :id")
    protected abstract suspend fun deleteMeal(id: Long)

    /** Saves the meal and its items together; [items] receives the new meal's id. */
    @Transaction
    open suspend fun insert(meal: SavedMealEntity, items: (Long) -> List<SavedMealItemEntity>) {
        val id = insertMeal(meal)
        insertItems(items(id))
    }

    @Transaction
    open suspend fun delete(id: Long) {
        deleteItems(id)
        deleteMeal(id)
    }
}
