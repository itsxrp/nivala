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

    /**
     * Saves the user's changes to any food, bundled or not. A bundled food keeps its id, so search
     * and recent foods show the edited version, and catalogue updates no longer replace it.
     */
    suspend fun saveEditedFood(food: Food): EmptyResult<DataError.Local>

    /** Puts back the bundled version of an edited food. Returns the restored food, or null if it was never bundled. */
    suspend fun restoreOriginal(id: String): Food?

    /** True when [id] is a bundled food the user edited, so the edit can be undone. */
    suspend fun hasOriginal(id: String): Boolean

    /** Foods the user added or edited, newest catalogue first. For sharing back to the Nivala database. */
    suspend fun userFoods(): List<Food>

    /** Brand names in the catalogue, for recognising the brand on a photographed pack. */
    suspend fun knownBrands(): List<String>
}
