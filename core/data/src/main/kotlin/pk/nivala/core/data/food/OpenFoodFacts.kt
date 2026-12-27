package pk.nivala.core.data.food

import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.doubleOrNull
import pk.nivala.core.data.network.safeCall
import pk.nivala.core.domain.food.Accuracy
import pk.nivala.core.domain.food.Food
import pk.nivala.core.domain.food.FoodSource
import pk.nivala.core.domain.food.Nutrients
import pk.nivala.core.domain.food.Serving
import pk.nivala.core.domain.util.DataError
import pk.nivala.core.domain.util.Result
import kotlin.math.abs

@Serializable
data class OffProductResponse(
    val status: Int = 0,
    val code: String? = null,
    val product: OffProductDto? = null,
)

@Serializable
data class OffProductDto(
    @SerialName("product_name_en") val nameEn: String? = null,
    @SerialName("product_name") val name: String? = null,
    val brands: String? = null,
    val quantity: String? = null,
    @SerialName("product_quantity") val productQuantity: JsonElement? = null,
    @SerialName("serving_size") val servingSize: String? = null,
    @SerialName("serving_quantity") val servingQuantity: JsonElement? = null,
    val nutriments: Map<String, JsonElement> = emptyMap(),
)

/** Barcode lookup on Open Food Facts (ODbL). Only the barcode is sent. */
class KtorOpenFoodFactsDataSource(private val httpClient: HttpClient) {

    suspend fun product(barcode: String): Result<Food, DataError.Network> {
        val result = safeCall<OffProductResponse> {
            httpClient.get("https://world.openfoodfacts.org/api/v2/product/$barcode.json") {
                parameter("fields", FIELDS)
            }
        }
        return when (result) {
            is Result.Error -> result
            is Result.Success -> {
                val product = result.data.product
                if (result.data.status != 1 || product == null) Result.Error(DataError.Network.NOT_FOUND)
                else product.toFood(barcode)?.let { Result.Success(it) }
                    ?: Result.Error(DataError.Network.SERIALIZATION)
            }
        }
    }

    private companion object {
        const val FIELDS = "product_name,product_name_en,brands,quantity,product_quantity,serving_size,serving_quantity,nutriments"
    }
}

private fun JsonElement?.asDouble(): Double? = (this as? JsonPrimitive)?.let { it.doubleOrNull ?: it.content.toDoubleOrNull() }

/**
 * Same checks as the catalogue build: name and the four macros present, plausible values,
 * and energy within 15% of protein*4 + carbs*4 + fat*9. Returns null when the label data is unusable.
 */
internal fun OffProductDto.toFood(barcode: String): Food? {
    val title = (nameEn ?: name)?.trim().orEmpty()
    if (title.isEmpty()) return null
    fun n(key: String) = nutriments[key].asDouble()
    val kcal = n("energy-kcal_100g") ?: n("energy-kj_100g")?.div(4.184) ?: return null
    val protein = n("proteins_100g") ?: return null
    val carbs = n("carbohydrates_100g") ?: return null
    val fat = n("fat_100g") ?: return null
    if (kcal > 900 || listOf(protein, carbs, fat).any { it < 0 || it > 100 } || protein + carbs + fat > 102) return null
    val calc = protein * 4 + carbs * 4 + fat * 9
    val ok = if (kcal < 25) abs(calc - kcal) <= 12 else abs(calc - kcal) / kcal <= 0.15
    if (!ok) return null
    val servings = buildList {
        servingQuantity.asDouble()?.takeIf { it > 0 && it < 2000 }?.let {
            add(Serving("1 serving (${servingSize ?: "${it.fmt()} g"})", it))
        }
        productQuantity.asDouble()?.takeIf { it > 0 && it < 3000 }?.let {
            add(Serving("Whole pack (${quantity ?: "${it.fmt()} g"})", it))
        }
        add(Serving("100 g", 100.0))
    }
    val brand = brands?.split(",")?.map { it.trim() }?.filter { it.isNotEmpty() }?.distinct()?.joinToString(", ")
    return Food(
        id = "p_$barcode",
        name = title,
        urdu = null,
        brand = brand?.ifEmpty { null },
        barcode = barcode,
        category = "packaged_other",
        source = FoodSource.OFF,
        accuracy = Accuracy.LABEL,
        reference = "Open Food Facts product $barcode (label, per 100 g)",
        per100g = Nutrients(
            kcal = kcal, proteinG = protein, carbsG = carbs, fatG = fat,
            fiberG = n("fiber_100g"), sugarG = n("sugars_100g"),
            sodiumMg = n("sodium_100g")?.takeIf { it < 40 }?.times(1000),
            saturatedFatG = n("saturated-fat_100g"),
        ),
        servings = servings,
        recipe = null,
    )
}

private fun Double.fmt() = if (this % 1.0 == 0.0) toInt().toString() else toString()
