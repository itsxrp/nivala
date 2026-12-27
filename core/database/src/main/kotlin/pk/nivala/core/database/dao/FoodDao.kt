package pk.nivala.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow
import pk.nivala.core.database.entity.CategoryCountRow
import pk.nivala.core.database.entity.FoodEntity
import pk.nivala.core.database.entity.MetaEntity

@Dao
interface FoodDao {
    /**
     * Name matches first, then matches anywhere; within each, by [FoodEntity.rank] then name length.
     * [pattern] is "%term%", [prefix] is "term%".
     */
    @Query(
        """
        SELECT * FROM foods
        WHERE searchText LIKE :pattern
          AND (:category IS NULL OR category = :category)
        ORDER BY
          CASE WHEN lower(name) LIKE :prefix THEN 0 WHEN searchText LIKE :wordPrefix THEN 1 ELSE 2 END,
          rank, length(name)
        LIMIT :limit
        """
    )
    fun search(pattern: String, prefix: String, wordPrefix: String, category: String?, limit: Int): Flow<List<FoodEntity>>

    @Query("SELECT * FROM foods WHERE (:category IS NULL OR category = :category) ORDER BY rank, name LIMIT :limit")
    fun browse(category: String?, limit: Int): Flow<List<FoodEntity>>

    @Query("SELECT category, COUNT(*) AS count FROM foods GROUP BY category ORDER BY MIN(rank), count DESC")
    fun categories(): Flow<List<CategoryCountRow>>

    @Query("SELECT * FROM foods WHERE id = :id")
    suspend fun get(id: String): FoodEntity?

    @Query("SELECT * FROM foods WHERE id IN (:ids)")
    suspend fun getAll(ids: List<String>): List<FoodEntity>

    @Query("SELECT * FROM foods WHERE barcode = :barcode LIMIT 1")
    suspend fun byBarcode(barcode: String): FoodEntity?

    @Upsert
    suspend fun upsert(food: FoodEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(foods: List<FoodEntity>)

    @Query("DELETE FROM foods WHERE isBundled = 1")
    suspend fun deleteBundled()

    @Query("SELECT value FROM meta WHERE `key` = :key")
    suspend fun meta(key: String): String?

    @Upsert
    suspend fun setMeta(meta: MetaEntity)

    /** Replaces the bundled catalogue in one transaction; user foods and barcode lookups stay. */
    @Transaction
    suspend fun replaceBundled(foods: List<FoodEntity>, version: String) {
        deleteBundled()
        insertAll(foods)
        setMeta(MetaEntity(CATALOGUE_VERSION, version))
    }

    companion object {
        const val CATALOGUE_VERSION = "catalogue_version"
    }
}
