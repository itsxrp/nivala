package pk.nivala.core.data.food

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Shape of assets/foods.json, written by tools/foodbuild/build.py. */
@Serializable
data class CatalogueDto(
    val version: String,
    val sources: List<String> = emptyList(),
    val foods: List<CatalogueFoodDto>,
)

@Serializable
data class CatalogueFoodDto(
    val id: String,
    val name: String,
    val urdu: String? = null,
    val brand: String? = null,
    val barcode: String? = null,
    val category: String,
    val source: String,
    val accuracy: String,
    val ref: String,
    val per100: Per100Dto,
    val servings: List<ServingDto> = emptyList(),
    val recipe: List<RecipeItemDto>? = null,
    /** Ingredients printed on the pack (community foods). */
    val ingredients: String? = null,
)

@Serializable
data class Per100Dto(
    val kcal: Double,
    val protein: Double,
    val carbs: Double,
    val fat: Double,
    val fiber: Double? = null,
    val sugar: Double? = null,
    @SerialName("sodium_mg") val sodiumMg: Double? = null,
    @SerialName("sat_fat") val satFat: Double? = null,
)

@Serializable
data class ServingDto(val label: String, val g: Double)

@Serializable
data class RecipeItemDto(
    val key: String,
    val name: String,
    @SerialName("g_per100") val gPer100: Double,
    @SerialName("kcal_per100") val kcalPer100: Double,
    @SerialName("fat_source") val fatSource: Boolean,
)
