package pk.nivala.core.data.food

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import pk.nivala.core.database.dao.FoodDao
import pk.nivala.core.domain.food.CategoryCount
import pk.nivala.core.domain.food.Food
import pk.nivala.core.domain.food.FoodRepository
import pk.nivala.core.domain.util.DataError
import pk.nivala.core.domain.util.EmptyResult
import pk.nivala.core.domain.util.Result
import pk.nivala.core.domain.util.onSuccess

class OfflineFirstFoodRepository(
    private val foodDao: FoodDao,
    private val catalogue: BundledCatalogue,
    private val openFoodFacts: KtorOpenFoodFactsDataSource,
) : FoodRepository {

    private val loadLock = Mutex()
    private var loaded = false

    override suspend fun ensureCatalogue(): EmptyResult<DataError.Local> = loadLock.withLock {
        if (loaded) return Result.Success(Unit)
        try {
            catalogue.ensureLoaded()
            loaded = true
            Result.Success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.Error(DataError.Local.UNKNOWN)
        }
    }

    override fun search(query: String, category: String?, limit: Int): Flow<List<Food>> {
        val q = query.trim().lowercase().replace(Regex("[%_]"), " ")
        val flow = if (q.isEmpty()) {
            foodDao.browse(category, limit)
        } else {
            val words = q.split(Regex("\\s+")).filter { it.isNotEmpty() }
            val terms = (words.take(2) + listOfNotNull(words.drop(2).joinToString("%").takeIf { it.isNotEmpty() }))
                .map { "%$it%" }
            foodDao.search(
                t1 = terms.getOrElse(0) { "%" },
                t2 = terms.getOrElse(1) { "%" },
                t3 = terms.getOrElse(2) { "%" },
                prefix = "$q%",
                wordPrefix = "% $q%",
                category = category,
                limit = limit,
            )
        }
        return flow.map { rows -> rows.map { it.toFood() } }
    }

    override fun categories(): Flow<List<CategoryCount>> =
        foodDao.categories().map { rows -> rows.map { CategoryCount(it.category, it.count) } }

    override suspend fun getFood(id: String): Food? = foodDao.get(id)?.toFood()

    override suspend fun findByBarcode(barcode: String): Result<Food, DataError.Network> {
        foodDao.byBarcode(barcode)?.let { return Result.Success(it.toFood()) }
        return openFoodFacts.product(barcode).onSuccess { food ->
            // Keep it so the next scan works offline. Not bundled, so catalogue updates keep it.
            foodDao.upsert(food.toFoodEntity(isBundled = false))
        }
    }

    override suspend fun saveEditedFood(food: Food): EmptyResult<DataError.Local> = try {
        val wasBundled = foodDao.get(food.id)?.let { it.isBundled || it.isEdited } == true
        foodDao.upsert(food.copy(isEdited = wasBundled || food.isEdited).toFoodEntity(isBundled = false))
        Result.Success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.Error(DataError.Local.UNKNOWN)
    }

    override suspend fun restoreOriginal(id: String): Food? {
        val original = catalogue.original(id) ?: return null
        foodDao.upsert(original)
        return original.toFood()
    }

    override suspend fun hasOriginal(id: String): Boolean = foodDao.get(id)?.isEdited == true

    override suspend fun userFoods(): List<Food> = foodDao.userFoods().map { it.toFood() }

    override suspend fun knownBrands(): List<String> = foodDao.brands()

    override suspend fun saveCustomFood(food: Food): EmptyResult<DataError.Local> = try {
        foodDao.upsert(food.toFoodEntity(isBundled = false))
        Result.Success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.Error(DataError.Local.UNKNOWN)
    }
}
