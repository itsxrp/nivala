package pk.nivala.core.data

import assertk.assertThat
import assertk.assertions.isEmpty
import assertk.assertions.isEqualTo
import assertk.assertions.isGreaterThan
import assertk.assertions.isNotNull
import assertk.assertions.isNull
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive
import org.junit.jupiter.api.Test
import pk.nivala.core.data.food.CatalogueDto
import pk.nivala.core.data.food.OffProductDto
import pk.nivala.core.data.food.toFood
import pk.nivala.core.data.food.toFoodEntity
import java.io.File
import kotlin.math.abs

class CatalogueTest {

    private val catalogue: CatalogueDto by lazy {
        val file = File("../database/src/main/assets/foods.json")
        Json { ignoreUnknownKeys = true }.decodeFromString(CatalogueDto.serializer(), file.readText())
    }

    @Test
    fun bundledCatalogueParsesAndRoundTrips() {
        assertThat(catalogue.foods.size).isGreaterThan(700)
        catalogue.foods.forEach { dto ->
            val food = dto.toFoodEntity().toFood()
            assertThat(food.per100g.kcal).isEqualTo(dto.per100.kcal)
            assertThat(food.servings.size).isEqualTo(dto.servings.size)
            assertThat(food.recipe?.size).isEqualTo(dto.recipe?.size)
        }
    }

    /**
     * USDA uses food-specific Atwater factors for cocoa (protein 1.83, fat 8.37, carbs 1.33),
     * so its lab value is correct but far from 4/4/9.
     */
    private val specificFactors = setOf("i_cocoa")

    @Test
    fun everyFoodPassesTheEnergyCheck() {
        val bad = catalogue.foods.filter { f -> f.id !in specificFactors }.filter { f ->
            val n = f.per100
            val fiber = (n.fiber ?: 0.0).coerceAtMost(n.carbs)
            val tol = if (f.source == "OFF") 0.15 else 0.20
            fun off(calc: Double) = if (n.kcal < 25) abs(calc - n.kcal) > 12 else abs(calc - n.kcal) / n.kcal > tol
            // Labels count fibre two ways: inside carbs at about 2 kcal/g (USDA, US labels),
            // or outside carbs (EU-style labels). A food passes if it matches either.
            val fibreInCarbs = n.protein * 4 + (n.carbs - fiber) * 4 + fiber * 2 + n.fat * 9
            val plain = n.protein * 4 + n.carbs * 4 + n.fat * 9
            // EU energy rule: fibre listed outside carbs and counted at 2 kcal/g (isphagol is 78% fibre).
            val fibreOutside = plain + (n.fiber ?: 0.0) * 2
            off(fibreInCarbs) && off(plain) && off(fibreOutside)
        }.map { it.id }
        assertThat(bad).isEmpty()
    }

    @Test
    fun idsAreUniqueAndServingsPositive() {
        assertThat(catalogue.foods.groupBy { it.id }.filterValues { it.size > 1 }.keys).isEmpty()
        assertThat(catalogue.foods.filter { f -> f.servings.any { it.g <= 0 } }.map { it.id }).isEmpty()
    }

    @Test
    fun romanUrduSearchTextIsAdded() {
        val egg = catalogue.foods.first { it.id.startsWith("g_") && it.name.contains("Egg", ignoreCase = true) }
        assertThat(egg.toFoodEntity().searchText.contains("anda")).isEqualTo(true)
    }

    /** Common spellings people type find the dish, e.g. "machhli fry", "golgappe", "ladoo". */
    @Test
    fun commonSpellingsFindNewDishes() {
        fun text(id: String) = catalogue.foods.first { it.id == id }.toFoodEntity().searchText
        assertThat(text("d_fried_fish_lahori").contains("machhli")).isEqualTo(true)
        assertThat(text("d_grilled_fish").contains("bbq")).isEqualTo(true)
        assertThat(text("d_gol_gappay").contains("golgappe")).isEqualTo(true)
        assertThat(text("d_besan_laddu").contains("ladoo")).isEqualTo(true)
        assertThat(text("d_fried_prawns").contains("jhinga")).isEqualTo(true)
        assertThat(text("d_chicken_shawarma").contains("shwarma")).isEqualTo(true)
    }

    /** Fast food: "anda burger", brand names and the chains' usual spellings all find something. */
    @Test
    fun fastFoodAndChainsAreSearchable() {
        fun text(id: String) = catalogue.foods.first { it.id == id }.toFoodEntity().searchText
        assertThat(text("d_egg_burger").contains("anda burger")).isEqualTo(true)
        assertThat(text("d_anda_shami_burger").contains("fast food")).isEqualTo(true)
        assertThat(text("b_mcd_big_mac").contains("mcdonalds")).isEqualTo(true)
        assertThat(text("b_kfc_original_breast").contains("kfc")).isEqualTo(true)
        assertThat(text("b_pizzahut_pepperoni_12").contains("pizzahut")).isEqualTo(true)
        val chains = catalogue.foods.filter { it.id.startsWith("b_") }
        assertThat(chains.all { it.brand != null && it.category == "fast_food" && it.source == "USDA" }).isEqualTo(true)
    }

    @Test
    fun offLabelWithWrongEnergyIsRejected() {
        val ok = OffProductDto(
            name = "Test biscuit",
            nutriments = mapOf(
                "energy-kcal_100g" to JsonPrimitive(480), "proteins_100g" to JsonPrimitive(7),
                "carbohydrates_100g" to JsonPrimitive(68), "fat_100g" to JsonPrimitive(20),
            ),
        )
        assertThat(ok.toFood("1234567890123")).isNotNull()
        val wrong = ok.copy(nutriments = ok.nutriments + ("energy-kcal_100g" to JsonPrimitive(92)))
        assertThat(wrong.toFood("1234567890123")).isNull()
    }
}
