package pk.nivala.core.domain.food

import kotlinx.coroutines.flow.Flow
import pk.nivala.core.domain.util.DataError
import pk.nivala.core.domain.util.EmptyResult
import pk.nivala.core.domain.util.Result

data class CategoryCount(val category: String, val count: Int)

/** The food catalogue: the bundled database plus barcode lookups on Open Food Facts. */
interface FoodRepository {
    /** Makes sure the bundled catalogue is loaded. Safe to call more than once. */
    suspend fun ensureCatalogue(): EmptyResult<DataError.Local>

    fun search(query: String, category: String? = null, limit: Int = 80): Flow<List<Food>>

    fun categories(): Flow<List<CategoryCount>>

    suspend fun getFood(id: String): Food?

    /** Looks up a barcode in the local catalogue first, then on Open Food Facts. */
    suspend fun findByBarcode(barcode: String): Result<Food, DataError.Network>

    suspend fun saveCustomFood(food: Food): EmptyResult<DataError.Local>
}
