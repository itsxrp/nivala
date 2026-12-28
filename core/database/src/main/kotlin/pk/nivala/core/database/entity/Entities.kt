package pk.nivala.core.database.entity

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Relation
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "foods",
    indices = [Index("category"), Index("barcode")],
)
data class FoodEntity(
    @PrimaryKey val id: String,
    val name: String,
    val urdu: String?,
    val brand: String?,
    val barcode: String?,
    val category: String,
    val source: String,
    val accuracy: String,
    val reference: String,
    val kcal: Double,
    val protein: Double,
    val carbs: Double,
    val fat: Double,
    val fiber: Double?,
    val sugar: Double?,
    val sodiumMg: Double?,
    val satFat: Double?,
    @ColumnInfo(defaultValue = "NULL") val addedSugar: Double? = null,
    @ColumnInfo(defaultValue = "NULL") val calciumMg: Double? = null,
    @ColumnInfo(defaultValue = "NULL") val ironMg: Double? = null,
    @ColumnInfo(defaultValue = "NULL") val potassiumMg: Double? = null,
    @ColumnInfo(defaultValue = "NULL") val magnesiumMg: Double? = null,
    @ColumnInfo(defaultValue = "NULL") val vitaminDMcg: Double? = null,
    @ColumnInfo(defaultValue = "NULL") val vitaminB12Mcg: Double? = null,
    @ColumnInfo(defaultValue = "NULL") val cholesterolMg: Double? = null,
    /** "label|grams;label|grams" */
    val servings: String,
    /** "key|name|gPer100|kcalPer100|fat(0/1);..." or null */
    val recipe: String?,
    /** Lowercase name, brand, Urdu name and aliases, for search. */
    val searchText: String,
    /** Lower values rank first in search (home dishes before ingredients). */
    val rank: Int,
    /** True for rows from the bundled foods.json; replaced when the catalogue updates. */
    val isBundled: Boolean = true,
    /** The ingredients list as printed on the pack, when known. */
    @ColumnInfo(defaultValue = "NULL") val ingredientsText: String? = null,
    /** A bundled food the user changed. Catalogue updates keep the user's version. */
    @ColumnInfo(defaultValue = "0") val isEdited: Boolean = false,
)

@Entity(tableName = "log_entries", indices = [Index("date"), Index("foodId")])
data class LogEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /** ISO date, yyyy-MM-dd */
    val date: String,
    val meal: String,
    val foodId: String?,
    val name: String,
    val grams: Double?,
    val portionLabel: String,
    val fatLevel: String,
    val kcal: Double,
    val protein: Double,
    val carbs: Double,
    val fat: Double,
    val fiber: Double?,
    val sugar: Double?,
    val sodiumMg: Double?,
    val satFat: Double?,
    @ColumnInfo(defaultValue = "NULL") val addedSugar: Double? = null,
    @ColumnInfo(defaultValue = "NULL") val calciumMg: Double? = null,
    @ColumnInfo(defaultValue = "NULL") val ironMg: Double? = null,
    @ColumnInfo(defaultValue = "NULL") val potassiumMg: Double? = null,
    @ColumnInfo(defaultValue = "NULL") val magnesiumMg: Double? = null,
    @ColumnInfo(defaultValue = "NULL") val vitaminDMcg: Double? = null,
    @ColumnInfo(defaultValue = "NULL") val vitaminB12Mcg: Double? = null,
    @ColumnInfo(defaultValue = "NULL") val cholesterolMg: Double? = null,
    val accuracy: String,
    val loggedAt: Long,
)

@Entity(tableName = "weights")
data class WeightEntity(@PrimaryKey val date: String, val kg: Double)

@Entity(tableName = "water")
data class WaterEntity(@PrimaryKey val date: String, val ml: Int)

@Entity(tableName = "meta")
data class MetaEntity(@PrimaryKey val key: String, val value: String)

data class DayIntakeRow(val date: String, val kcal: Double, val entries: Int)

data class CategoryCountRow(val category: String, val count: Int)

@Entity(tableName = "saved_meals")
data class SavedMealEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val createdAt: Long,
)

@Entity(
    tableName = "saved_meal_items",
    foreignKeys = [ForeignKey(entity = SavedMealEntity::class, parentColumns = ["id"], childColumns = ["mealId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("mealId")],
)
data class SavedMealItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val mealId: Long,
    val position: Int,
    val foodId: String?,
    val name: String,
    val grams: Double?,
    val portionLabel: String,
    val fatLevel: String,
    val kcal: Double,
    val protein: Double,
    val carbs: Double,
    val fat: Double,
    val fiber: Double?,
    val sugar: Double?,
    val sodiumMg: Double?,
    val satFat: Double?,
    val addedSugar: Double?,
    val calciumMg: Double?,
    val ironMg: Double?,
    val potassiumMg: Double?,
    val magnesiumMg: Double?,
    val vitaminDMcg: Double?,
    val vitaminB12Mcg: Double?,
    val cholesterolMg: Double?,
    val accuracy: String,
)

data class SavedMealWithItems(
    @Embedded val meal: SavedMealEntity,
    @Relation(parentColumn = "id", entityColumn = "mealId") val items: List<SavedMealItemEntity>,
)
