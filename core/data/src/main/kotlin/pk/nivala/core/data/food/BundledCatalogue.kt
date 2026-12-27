package pk.nivala.core.data.food

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import pk.nivala.core.database.dao.FoodDao
import pk.nivala.core.database.entity.FoodEntity

/** Loads assets/foods.json into Room on first run and whenever the bundled version changes. */
class BundledCatalogue(
    private val context: Context,
    private val foodDao: FoodDao,
) {
    private val json = Json { ignoreUnknownKeys = true }

    private suspend fun read(): CatalogueDto = withContext(Dispatchers.IO) {
        val text = context.assets.open(ASSET).bufferedReader().use { it.readText() }
        json.decodeFromString(CatalogueDto.serializer(), text)
    }

    /** The food as shipped, before any user edit. */
    suspend fun original(id: String): FoodEntity? = read().foods.firstOrNull { it.id == id }?.toFoodEntity()

    suspend fun ensureLoaded() = withContext(Dispatchers.IO) {
        val catalogue = read()
        if (foodDao.meta(FoodDao.CATALOGUE_VERSION) == catalogue.version) return@withContext
        foodDao.replaceBundled(catalogue.foods.map { it.toFoodEntity() }, catalogue.version)
    }

    private companion object {
        const val ASSET = "foods.json"
    }
}
