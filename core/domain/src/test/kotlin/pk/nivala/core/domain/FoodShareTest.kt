package pk.nivala.core.domain

import assertk.assertThat
import assertk.assertions.contains
import assertk.assertions.doesNotContain
import org.junit.jupiter.api.Test
import pk.nivala.core.domain.food.Accuracy
import pk.nivala.core.domain.food.Food
import pk.nivala.core.domain.food.FoodShare
import pk.nivala.core.domain.food.FoodSource
import pk.nivala.core.domain.food.Nutrients
import pk.nivala.core.domain.food.Serving

class FoodShareTest {

    private val biscuit = Food(
        id = "u_1", name = "Zeera \"plus\" biscuit", urdu = null, brand = "Bisconni", barcode = "8964000000001",
        category = "custom", source = FoodSource.CUSTOM, accuracy = Accuracy.USER, reference = "Read from photos",
        per100g = Nutrients(480.0, 7.0, 64.0, 21.5, sugarG = 18.0), servings = listOf(Serving("1 pack", 38.0)),
        recipe = null, ingredientsText = "Wheat flour, sugar,\nzeera",
    )

    @Test
    fun writesNewFoodsWithEscapedText() {
        val json = FoodShare.toJson(listOf(biscuit), "test", "2026-12-27")
        assertThat(json).contains("\"format\": \"nivala-foods\"")
        assertThat(json).contains("\"name\": \"Zeera \\\"plus\\\" biscuit\"")
        assertThat(json).contains("\"edited_from\": null")
        assertThat(json).contains("\"kcal\": 480")
        assertThat(json).contains("\"fat\": 21.5")
        assertThat(json).contains("\"fiber\": null")
        assertThat(json).contains("\"ingredients\": \"Wheat flour, sugar,\\nzeera\"")
    }

    @Test
    fun marksEditsOfBundledFoods() {
        val json = FoodShare.toJson(listOf(biscuit.copy(id = "d_roti", isEdited = true)), "test", "2026-12-27")
        assertThat(json).contains("\"edited_from\": \"d_roti\"")
        assertThat(json).doesNotContain("diary")
    }
}
