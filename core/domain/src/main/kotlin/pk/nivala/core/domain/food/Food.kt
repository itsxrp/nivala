package pk.nivala.core.domain.food

/** Where a food's numbers come from. Shown to the user on every food. */
enum class Accuracy {
    /** Laboratory analysis (USDA FoodData Central). */
    LAB,

    /** Printed nutrition label on the pack (Open Food Facts or the user). */
    LABEL,

    /** Home recipe modelled from lab-analysed ingredients; real dishes vary about ±15%. */
    ESTIMATED,

    /** Typed in by the user. */
    USER,
}

/** COMMUNITY: shared by app users from pack labels, energy-checked when the catalogue was built. */
/** TABLE: a national food composition table other than USDA (e.g. isphagol). */
enum class FoodSource { USDA, RECIPE, OFF, CUSTOM, COMMUNITY, TABLE }

data class Serving(val label: String, val grams: Double)

data class RecipeIngredient(
    val key: String,
    val name: String,
    val gramsPer100: Double,
    val kcalPer100: Double,
    val isFatSource: Boolean,
)

data class Food(
    val id: String,
    val name: String,
    val urdu: String?,
    val brand: String?,
    val barcode: String?,
    val category: String,
    val source: FoodSource,
    val accuracy: Accuracy,
    val reference: String,
    val per100g: Nutrients,
    val servings: List<Serving>,
    val recipe: List<RecipeIngredient>?,
    /** The ingredients list as printed on the pack, when known. */
    val ingredientsText: String? = null,
    /** True when the user changed a food from the bundled catalogue. Catalogue updates keep the edit. */
    val isEdited: Boolean = false,
) {
    /** True when the dish is cooked with oil, ghee or butter we can scale. */
    val hasAdjustableFat: Boolean get() = recipe?.any { it.isFatSource } == true

    val defaultServing: Serving get() = servings.firstOrNull() ?: Serving("100 g", 100.0)
}
