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
     * Every word must appear somewhere (in any order): [t1]..[t3] are "%word%", or "%" when unused.
     * Name matches first, then word starts, then anywhere; within each, by [FoodEntity.rank] then name length.
     * [prefix] is "query%", [wordPrefix] is "% query%".
     */
    @Query(
        """
        SELECT * FROM foods
        WHERE searchText LIKE :t1 AND searchText LIKE :t2 AND searchText LIKE :t3
          AND (:category IS NULL OR category = :category)
        ORDER BY
          CASE WHEN lower(name) LIKE :prefix THEN 0 WHEN searchText LIKE :wordPrefix THEN 1 ELSE 2 END,
          rank, length(name)
        LIMIT :limit
        """
    )
    fun search(t1: String, t2: String, t3: String, prefix: String, wordPrefix: String, category: String?, limit: Int): Flow<List<FoodEntity>>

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

    /** Ids the user owns: their own foods, barcode lookups, and bundled foods they edited. */
    @Query("SELECT id FROM foods WHERE isBundled = 0")
    suspend fun userIds(): List<String>

    /** Foods the user created or edited (not plain barcode lookups), for sharing. */
    @Query("SELECT * FROM foods WHERE source = 'CUSTOM' OR isEdited = 1 ORDER BY name")
    suspend fun userFoods(): List<FoodEntity>

    @Query("SELECT DISTINCT brand FROM foods WHERE brand IS NOT NULL AND brand != ''")
    suspend fun brands(): List<String>

    @Query("SELECT value FROM meta WHERE `key` = :key")
    suspend fun meta(key: String): String?

    @Upsert
    suspend fun setMeta(meta: MetaEntity)

    /** Replaces the bundled catalogue in one transaction; user foods and barcode lookups stay. */
    @Transaction
    suspend fun replaceBundled(foods: List<FoodEntity>, version: String) {
        val keep = userIds().toSet()
        deleteBundled()
        insertAll(foods.filter { it.id !in keep })
        setMeta(MetaEntity(CATALOGUE_VERSION, version))
    }

    companion object {
        const val CATALOGUE_VERSION = "catalogue_version"
    }
}
