package pk.nivala.core.domain

import assertk.assertThat
import assertk.assertions.isCloseTo
import assertk.assertions.isEqualTo
import assertk.assertions.isNotNull
import assertk.assertions.isNull
import assertk.assertions.startsWith
import org.junit.jupiter.api.Test
import pk.nivala.core.domain.label.LabelBasis
import pk.nivala.core.domain.label.NutritionLabelParser
import pk.nivala.core.domain.label.TextLine

class NutritionLabelParserTest {

    /** Lays out cells like a photographed table: each row at its own height, cells left to right. */
    private fun table(vararg rows: List<String>, rowHeight: Int = 40): List<TextLine> =
        rows.flatMapIndexed { r, cells ->
            cells.mapIndexed { c, text -> TextLine(text, left = c * 300, top = r * rowHeight + c * 3, right = c * 300 + 250, bottom = r * rowHeight + 30 + c * 3) }
        }

    @Test
    fun readsPer100ColumnWhenItComesFirst() {
        val label = NutritionLabelParser.parse(
            table(
                listOf("Nutrition Information", "Per 100g", "Per serving (30g)", "%GDA"),
                listOf("Energy", "2050kJ / 490kcal", "615kJ / 147kcal", "7%"),
                listOf("Protein", "6.5g", "2.0g"),
                listOf("Carbohydrate", "68,0g", "20.4g"),
                listOf("of which sugars", "28g", "8.4g"),
                listOf("Fat", "21g", "6.3g"),
                listOf("of which saturates", "10g", "3g"),
                listOf("Sodium", "350mg", "105mg"),
            ),
        )
        assertThat(label.basis).isEqualTo(LabelBasis.PER_100G)
        assertThat(label.kcal).isEqualTo(490.0)
        assertThat(label.proteinG).isEqualTo(6.5)
        assertThat(label.carbsG).isEqualTo(68.0)
        assertThat(label.sugarG).isEqualTo(28.0)
        assertThat(label.fatG).isEqualTo(21.0)
        assertThat(label.saturatedFatG).isEqualTo(10.0)
        assertThat(label.sodiumMg).isEqualTo(350.0)
        assertThat(label.servingGrams).isEqualTo(30.0)
    }

    @Test
    fun readsSecondColumnWhenServingComesFirst() {
        val label = NutritionLabelParser.parse(
            table(
                listOf("Per serving (25 g)", "Per 100 g"),
                listOf("Energy (kcal)", "120", "480"),
                listOf("Total Fat", "5 g", "20 g"),
                listOf("Protein", "1.5 g", "6 g"),
                listOf("Carbohydrates", "17 g", "68 g"),
            ),
        )
        assertThat(label.kcal).isEqualTo(480.0)
        assertThat(label.fatG).isEqualTo(20.0)
        assertThat(label.proteinG).isEqualTo(6.0)
        assertThat(label.carbsG).isEqualTo(68.0)
        assertThat(label.servingGrams).isEqualTo(25.0)
    }

    @Test
    fun servingOnlyLabelsAreMarkedPerServing() {
        val label = NutritionLabelParser.parse(
            table(
                listOf("Serving size 1 pack (18g)"),
                listOf("Amount per serving"),
                listOf("Calories", "95"),
                listOf("Fat", "6g"),
            ),
        )
        assertThat(label.basis).isEqualTo(LabelBasis.PER_SERVING)
        assertThat(label.servingGrams).isEqualTo(18.0)
        assertThat(label.kcal).isEqualTo(95.0)
    }

    @Test
    fun kilojoulesOnlyAreConvertedAndSaltBecomesSodium() {
        val label = NutritionLabelParser.parse(
            table(
                listOf("Typical values", "per 100g"),
                listOf("Energy", "1674 kJ"),
                listOf("Salt", "1.0 g"),
            ),
        )
        assertThat(label.kcal!!).isCloseTo(400.1, 0.1)
        assertThat(label.sodiumMg!!).isCloseTo(393.0, 0.1)
    }

    @Test
    fun ignoresTransAndPolyunsaturatedRows() {
        val label = NutritionLabelParser.parse(
            table(
                listOf("per 100g"),
                listOf("Polyunsaturated fat", "3g"),
                listOf("Trans fat", "0g"),
                listOf("Saturated fat", "9g"),
                listOf("Total fat", "24g"),
            ),
        )
        assertThat(label.saturatedFatG).isEqualTo(9.0)
        assertThat(label.fatG).isEqualTo(24.0)
    }

    @Test
    fun findsNameBrandAndIngredients() {
        val lines = listOf(
            TextLine("Peek Freans", 100, 40, 500, 100),
            TextLine("CHOCOLATE CHIP", 80, 140, 900, 260),
            TextLine("Net Wt. 38g", 80, 900, 300, 940),
            TextLine("Ingredients: Wheat flour, sugar, vegetable oil,", 50, 1000, 900, 1030),
            TextLine("chocolate chips (12%), salt. Contains: wheat, milk.", 50, 1040, 900, 1070),
        )
        val label = NutritionLabelParser.parse(lines, knownBrands = listOf("Peek Freans", "LU"))
        assertThat(label.brand).isEqualTo("Peek Freans")
        assertThat(label.name).isEqualTo("Chocolate Chip")
        assertThat(label.ingredients).isNotNull().startsWith("Wheat flour, sugar")
        assertThat(label.ingredients!!.contains("Contains")).isEqualTo(false)
    }

    @Test
    fun emptyPhotoGivesNothing() {
        val label = NutritionLabelParser.parse(emptyList())
        assertThat(label.kcal).isNull()
        assertThat(label.name).isNull()
        assertThat(label.nutrientCount).isEqualTo(0)
    }

    @Test
    fun readsSpoonServingOfFibrePowder() {
        val label = NutritionLabelParser.parse(
            table(
                listOf("Nutrition Facts"),
                listOf("Per tablespoon (4 g)"),
                listOf("Energy", "7 kcal"),
                listOf("Protein", "0 g"),
                listOf("Carbohydrate", "0.4 g"),
                listOf("Dietary Fiber", "3.5 g"),
            ),
        )
        assertThat(label.basis).isEqualTo(LabelBasis.PER_SERVING)
        assertThat(label.servingGrams).isEqualTo(4.0)
        assertThat(label.fiberG).isEqualTo(3.5)
        assertThat(label.kcal).isEqualTo(7.0)
    }

    /** The Fibo jar (Hinucon): fibre is printed as "Wheat Dextrin 3.55g (Eq: 3g Dietary Fiber)". */
    @Test
    fun readsFiboLabel() {
        val label = NutritionLabelParser.parse(
            table(
                listOf("INGREDIENTS:"),
                listOf("Net Wt 3.6g (0.12oz)"),
                listOf("Each single serving contains:"),
                listOf("Wheat Dextrin:", "3.55g"),
                listOf("Green Tea Extract:", "15mg"),
                listOf("SUPPLEMENT FACTS:"),
                listOf("1 Serving size: 2 teaspoons (3.6g)"),
                listOf("Amount per serving:"),
                listOf("Energy", "7 kcal (29.5 KJ)"),
                listOf("Protein", "<0.002g"),
                listOf("Carbohydrate", "0.4g"),
                listOf("Fat", "0g"),
                listOf("Wheat Dextrin", "3.55g"),
                listOf("(Eq: 3g Dietary Fiber)"),
                listOf("Sodium", "NIL"),
            ),
        )
        assertThat(label.basis).isEqualTo(LabelBasis.PER_SERVING)
        assertThat(label.servingGrams).isEqualTo(3.6)
        assertThat(label.kcal).isEqualTo(7.0)
        assertThat(label.carbsG).isEqualTo(0.4)
        assertThat(label.fatG).isEqualTo(0.0)
        assertThat(label.fiberG).isEqualTo(3.0)
        assertThat(label.sodiumMg).isEqualTo(0.0)
    }

    @Test
    fun servingFallsBackToSachetNetWeight() {
        val label = NutritionLabelParser.parse(table(listOf("Net Wt 3,6 g"), listOf("Per sachet"), listOf("Energy", "7 kcal")))
        assertThat(label.servingGrams).isEqualTo(3.6)
    }

    /** Same label when the scanner keeps the fibre note and the value on one row. */
    @Test
    fun readsDeclaredFibreFromOneRow() {
        val label = NutritionLabelParser.parse(
            table(
                listOf("1 Serving size: 2 teaspoons (3.6g)"),
                listOf("Amount per serving:"),
                listOf("Energy", "7 kcal (29.5 kJ)"),
                listOf("Carbohydrate", "0.4g"),
                listOf("Wheat Dextrin (Eq: 3g Dietary Fiber)", "3.55g"),
                listOf("Sodium", "NIL"),
            ),
        )
        assertThat(label.fiberG).isEqualTo(3.0)
        assertThat(label.servingGrams).isEqualTo(3.6)
        assertThat(label.sodiumMg).isEqualTo(0.0)
    }
}
