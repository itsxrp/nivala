package pk.nivala.core.data.food

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import pk.nivala.core.database.dao.FoodDao

/** Loads assets/foods.json into Room on first run and whenever the bundled version changes. */
class BundledCatalogue(
    private val context: Context,
    private val foodDao: FoodDao,
) {
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun ensureLoaded() = withContext(Dispatchers.IO) {
        val text = context.assets.open(ASSET).bufferedReader().use { it.readText() }
        val catalogue = json.decodeFromString(CatalogueDto.serializer(), text)
        if (foodDao.meta(FoodDao.CATALOGUE_VERSION) == catalogue.version) return@withContext
        foodDao.replaceBundled(catalogue.foods.map { it.toFoodEntity() }, catalogue.version)
    }

    private companion object {
        const val ASSET = "foods.json"
    }
}
