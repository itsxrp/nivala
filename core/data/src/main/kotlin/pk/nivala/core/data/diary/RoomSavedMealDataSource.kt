package pk.nivala.core.data.diary

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import pk.nivala.core.database.dao.SavedMealDao
import pk.nivala.core.database.entity.SavedMealEntity
import pk.nivala.core.database.entity.SavedMealItemEntity
import pk.nivala.core.database.entity.SavedMealWithItems
import pk.nivala.core.domain.diary.SavedMeal
import pk.nivala.core.domain.diary.SavedMealDataSource
import pk.nivala.core.domain.diary.SavedMealItem
import pk.nivala.core.domain.food.Accuracy
import pk.nivala.core.domain.food.FatLevel
import pk.nivala.core.domain.food.Nutrients
import pk.nivala.core.domain.util.DataError
import pk.nivala.core.domain.util.EmptyResult

class RoomSavedMealDataSource(private val dao: SavedMealDao) : SavedMealDataSource {

    override fun observeAll(): Flow<List<SavedMeal>> = dao.observeAll().map { rows -> rows.map { it.toSavedMeal() } }

    override suspend fun save(meal: SavedMeal): EmptyResult<DataError.Local> = local {
        dao.insert(SavedMealEntity(name = meal.name, createdAt = meal.createdAtMillis)) { id ->
            meal.items.mapIndexed { i, it -> it.toEntity(id, i) }
        }
    }

    override suspend fun delete(id: Long): EmptyResult<DataError.Local> = local { dao.delete(id) }
}

private fun SavedMealWithItems.toSavedMeal() = SavedMeal(
    id = meal.id,
    name = meal.name,
    createdAtMillis = meal.createdAt,
    items = items.sortedBy { it.position }.map {
        SavedMealItem(
            foodId = it.foodId,
            name = it.name,
            grams = it.grams,
            portionLabel = it.portionLabel,
            fatLevel = runCatching { FatLevel.valueOf(it.fatLevel) }.getOrDefault(FatLevel.NORMAL),
            nutrients = Nutrients(
                it.kcal, it.protein, it.carbs, it.fat, it.fiber, it.sugar, it.sodiumMg, it.satFat,
                it.addedSugar, it.calciumMg, it.ironMg, it.potassiumMg, it.magnesiumMg, it.vitaminDMcg, it.vitaminB12Mcg, it.cholesterolMg,
            ),
            accuracy = runCatching { Accuracy.valueOf(it.accuracy) }.getOrDefault(Accuracy.USER),
        )
    },
)

private fun SavedMealItem.toEntity(mealId: Long, position: Int) = SavedMealItemEntity(
    mealId = mealId,
    position = position,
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
)
