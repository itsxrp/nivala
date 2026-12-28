package pk.nivala.core.domain.label

import java.util.Locale

/**
 * Turns the text read from a pack photo into a draft food: product name and brand (front of pack),
 * the nutrition table, the serving size and the ingredients list.
 *
 * Text recognition returns loose lines with boxes, so lines that sit at the same height are joined
 * back into table rows first. The result is only a draft: the user sees every value before saving.
 */
object NutritionLabelParser {

    private const val KJ_PER_KCAL = 4.184

    /** 1 g of salt holds about 393 mg of sodium. */
    private const val SODIUM_MG_PER_G_SALT = 393.0

    fun parse(lines: List<TextLine>, knownBrands: List<String> = emptyList()): ParsedLabel {
        val rows = rows(lines)
        val lower = rows.map { normalise(it).lowercase(Locale.ROOT) }
        val per100Column = per100Column(lower)
        val servingOnly = per100Column == null && lower.any { PER_SERVING_HEADER.containsMatchIn(it) }
        val column = per100Column ?: 0

        var label = ParsedLabel(
            basis = if (servingOnly) LabelBasis.PER_SERVING else LabelBasis.PER_100G,
            servingGrams = servingGrams(lower),
        )
        lower.forEach { row -> label = readRow(row, column, label) }
        // Fibre supplements often list only the fibre ingredient ("Wheat dextrin 3.55 g").
        if (label.fiberG == null) {
            lower.firstOrNull { FIBRE_SOURCE.containsMatchIn(it) }?.let { row ->
                val after = row.substring(FIBRE_SOURCE.find(row)!!.range.last + 1)
                values(after).firstOrNull { it.unit == "g" || it.unit == "gm" }?.number?.takeIf { it <= 100 }
                    ?.let { label = label.copy(fiberG = it) }
            }
        }

        val brand = brand(lines, knownBrands)
        return label.copy(
            name = name(lines, brand),
            brand = brand,
            ingredients = ingredients(rows),
        )
    }

    /** Joins lines whose vertical centre falls inside the first line of a row; left to right inside a row. */
    fun rows(lines: List<TextLine>): List<String> {
        val rows = mutableListOf<MutableList<TextLine>>()
        lines.filter { it.text.isNotBlank() }.sortedBy { it.centerY }.forEach { line ->
            val row = rows.lastOrNull()
            val anchor = row?.first()
            if (anchor != null && line.centerY in anchor.top..anchor.bottom) row.add(line) else rows.add(mutableListOf(line))
        }
        return rows.map { row -> row.sortedBy { it.left }.joinToString("  ") { it.text.trim() } }
    }

    // ---- nutrition table ----

    private val PER_100_HEADER = Regex("""100\s*(g|gm|gms|grams?|ml)\b""")
    private val PER_SERVING_HEADER = Regex("""per\s*(serving|portion|pack|piece|biscuit|bar|sachet|stick|scoop|cup|slice|(table|tea)?spoon(ful)?|tbsp|tsp)|serving\s*\(|per\s*\d+\s*(g|gm|ml)\b""")

    /** Which numeric column holds the per-100 g values: 0 if it comes first, 1 if a per-serving column is before it. */
    private fun per100Column(rows: List<String>): Int? {
        for (row in rows) {
            val a = PER_100_HEADER.find(row)?.range?.first ?: continue
            if (nutrientOf(row) != null && !row.startsWith("energy") && !row.contains("per")) continue
            val b = PER_SERVING_HEADER.findAll(row).map { it.range.first }.firstOrNull { it != a && !row.substring(it).startsWith("per 100") }
            return if (b != null && b < a) 1 else 0
        }
        return null
    }

    private val SERVING_WORD = Regex("""serving size|per serving|serving|portion|per pack|per piece|per biscuit|per bar|per sachet|per stick|per scoop|(?:table|tea)?spoon(?:ful)?|tbsp|tsp|scoop""")
    private val GRAMS = Regex("""(\d+(?:[.,]\d+)?)\s*(g|gm|gms|grams?|ml)\b""")
    private val NET_WEIGHT = Regex("""net\s*(wt|weight)\.?""")

    /** The first weight printed within a few words after "serving" (so "1 pack (18 g)" gives 18). */
    private fun servingGrams(rows: List<String>): Double? = gramsAfter(rows, SERVING_WORD)
        // A single-serve sachet prints its net weight instead ("Net Wt 3.6 g").
        ?: gramsAfter(rows, NET_WEIGHT)?.takeIf { it <= 60 }

    private fun gramsAfter(rows: List<String>, word: Regex): Double? = rows.firstNotNullOfOrNull { row ->
        word.findAll(row).firstNotNullOfOrNull { match ->
            val after = row.substring(match.range.last + 1).take(28)
            GRAMS.find(after)?.groupValues?.get(1)?.replace(',', '.')?.toDoubleOrNull()?.takeIf { it in 1.0..1000.0 && it != 100.0 }
        }
    }

    private enum class Nutrient { KCAL, PROTEIN, CARBS, FAT, FIBER, SUGAR, SAT_FAT, SODIUM, SALT }

    private val FIBRE_SOURCE = Regex("""dextrin|inulin|psyllium|isabgol|ispaghol|husk""")
    private val EQUIVALENT_FIBRE = Regex("""(?:eq|equivalent|equal)\w*\.?\s*(?:to)?\s*:?\s*(\d+(?:[.,]\d+)?)\s*g\w*\s*(?:of\s*)?(?:dietary\s*)?fib""")
    private val NIL = Regex("""\b(nil|none|trace)\b""")

    private val SKIP = Regex("""trans|mono|poly|cholesterol|from fat|added sugar|alcohol""")

    private fun nutrientOf(row: String): Pair<Nutrient, Int>? {
        if (SKIP.containsMatchIn(row)) return null
        val checks = listOf(
            Nutrient.SAT_FAT to Regex("""satur"""),
            Nutrient.SUGAR to Regex("""sugar"""),
            Nutrient.FIBER to Regex("""fib(re|er)"""),
            Nutrient.CARBS to Regex("""carbohydrate|\bcarbs?\b"""),
            Nutrient.PROTEIN to Regex("""protein"""),
            Nutrient.SODIUM to Regex("""sodium"""),
            Nutrient.SALT to Regex("""\bsalt\b"""),
            Nutrient.FAT to Regex("""\bfats?\b|lipid"""),
            Nutrient.KCAL to Regex("""energy|calorie|\bkcal\b"""),
        )
        return checks.firstNotNullOfOrNull { (n, re) -> re.find(row)?.let { n to it.range.last + 1 } }
    }

    private data class Value(val number: Double, val unit: String)

    private val NUMBER = Regex("""(\d+(?:\.\d+)?)\s*(kcal|kj|mg|mcg|µg|g|gm|gms|%)?""")

    private fun values(text: String): List<Value> = NUMBER.findAll(text)
        .map { Value(it.groupValues[1].toDouble(), it.groupValues[2]) }
        .filter { it.unit != "%" }
        .toList()

    private fun readRow(row: String, column: Int, label: ParsedLabel): ParsedLabel {
        val (nutrient, end) = nutrientOf(row) ?: return label
        var values = values(row.substring(end))
        // "Wheat Dextrin (Eq: 3g Dietary Fiber)  3.55g": the declared fibre is the 3 g, not the dextrin weight.
        if (nutrient == Nutrient.FIBER) EQUIVALENT_FIBRE.find(row)?.let { m ->
            m.groupValues[1].replace(',', '.').toDoubleOrNull()?.let { values = listOf(Value(it, "g")) }
        }
        // "(Eq: 3g Dietary Fiber)": the amount comes before the word.
        if (values.isEmpty() && nutrient == Nutrient.FIBER) values = values(row.substring(0, end)).takeLast(1)
        if (values.isEmpty() && NIL.containsMatchIn(row.substring(end))) values = listOf(Value(0.0, if (nutrient == Nutrient.SODIUM) "mg" else "g"))
        if (values.isEmpty()) return label
        fun pick(list: List<Double>): Double? = list.getOrNull(column) ?: list.firstOrNull()
        return when (nutrient) {
            Nutrient.KCAL -> if (label.kcal != null) label else label.copy(kcal = energyKcal(row, values, ::pick))
            Nutrient.SODIUM -> if (label.sodiumMg != null) label else {
                val v = values.getOrNull(column) ?: values.first()
                label.copy(sodiumMg = if (v.unit == "g" || v.unit == "gm" || (v.unit.isEmpty() && v.number < 5)) v.number * 1000 else v.number)
            }
            Nutrient.SALT -> if (label.sodiumMg != null) label else {
                val v = values.getOrNull(column) ?: values.first()
                label.copy(sodiumMg = if (v.unit == "mg") v.number else v.number * SODIUM_MG_PER_G_SALT)
            }
            else -> {
                val grams = values.filter { it.unit != "kcal" && it.unit != "kj" }.map { if (it.unit == "mg") it.number / 1000 else it.number }
                val v = pick(grams)?.takeIf { it <= 100 } ?: return label
                when (nutrient) {
                    Nutrient.PROTEIN -> label.copy(proteinG = label.proteinG ?: v)
                    Nutrient.CARBS -> label.copy(carbsG = label.carbsG ?: v)
                    Nutrient.FAT -> label.copy(fatG = label.fatG ?: v)
                    Nutrient.FIBER -> label.copy(fiberG = label.fiberG ?: v)
                    Nutrient.SUGAR -> label.copy(sugarG = label.sugarG ?: v)
                    Nutrient.SAT_FAT -> label.copy(saturatedFatG = label.saturatedFatG ?: v)
                    else -> label
                }
            }
        }
    }

    private fun energyKcal(row: String, values: List<Value>, pick: (List<Double>) -> Double?): Double? {
        pick(values.filter { it.unit == "kcal" }.map { it.number })?.let { return it }
        pick(values.filter { it.unit == "kj" }.map { it.number })?.let { return it / KJ_PER_KCAL }
        val bare = values.filter { it.unit.isEmpty() }.map { it.number }
        val v = pick(bare) ?: return null
        // A bare number on an "energy" row is kJ when the row says so or when it is too big to be kcal.
        return if (row.contains("kj") && !row.contains("kcal") || v > 950) v / KJ_PER_KCAL else v
    }

    // ---- front of pack ----

    private val NOT_A_NAME = Regex(
        """ingredient|nutrition|net\s*w|weight|energy|per 100|halal|www|\.com|made in|manufactured|pakistan|best before|exp|mfg|batch|price|rs\.?\s*\d""",
        RegexOption.IGNORE_CASE,
    )

    private fun looksLikeName(text: String): Boolean {
        val letters = text.count { it.isLetter() }
        return letters >= 3 && letters >= text.count { !it.isWhitespace() } * 0.6 && !NOT_A_NAME.containsMatchIn(text)
    }

    /** The biggest printed words that are not the brand, plus a second line of the same size just under them. */
    private fun name(lines: List<TextLine>, brand: String?): String? {
        val candidates = lines.filter { looksLikeName(it.text) && !(brand != null && it.text.trim().equals(brand, ignoreCase = true)) }
        val top = candidates.maxByOrNull { it.height } ?: return null
        val next = candidates.firstOrNull {
            it !== top && it.height >= top.height * 0.8 && it.top >= top.bottom - top.height / 4 && it.top <= top.bottom + top.height
        }
        val text = listOfNotNull(top.text, next?.text).joinToString(" ") { it.trim() }
        return tidyCase(text).take(80)
    }

    private fun brand(lines: List<TextLine>, knownBrands: List<String>): String? {
        val texts = lines.map { it.text.lowercase(Locale.ROOT) }
        return knownBrands
            .filter { it.isNotBlank() }
            .sortedByDescending { it.length }
            .firstOrNull { brand ->
                val b = brand.lowercase(Locale.ROOT)
                if (b.length < 3) texts.any { it.trim() == b }
                else texts.any { Regex("""(^|\W)${Regex.escape(b)}(\W|$)""").containsMatchIn(it) }
            }
    }

    private fun tidyCase(text: String): String =
        if (text.any { it.isLowerCase() }) text
        else text.lowercase(Locale.ROOT).split(" ").joinToString(" ") { w -> w.replaceFirstChar { it.titlecase(Locale.ROOT) } }

    // ---- ingredients ----

    private val INGREDIENTS = Regex("""ingredients?\s*[:：\-]?""", RegexOption.IGNORE_CASE)
    private val INGREDIENTS_END = Regex(
        """allergen|contains\s*:|may contain|nutrition|storage|store in|best before|manufactured|net\s*w|mfg|exp\.|batch|keep in|marketed by""",
        RegexOption.IGNORE_CASE,
    )

    private fun ingredients(rows: List<String>): String? {
        val text = rows.joinToString(" ")
        val start = INGREDIENTS.find(text) ?: return null
        val rest = text.substring(start.range.last + 1)
        val end = INGREDIENTS_END.find(rest)?.range?.first ?: rest.length
        return rest.substring(0, end)
            .replace(Regex("""\s+"""), " ")
            .trim(' ', '.', ',', ';', ':')
            .take(600)
            .takeIf { it.length >= 10 }
    }

    /** OCR fixes: decimal commas, and the letter O read where a zero was printed. */
    private fun normalise(text: String): String = text
        .replace(Regex("""(?<=\d),(?=\d)"""), ".")
        .replace(Regex("""(?<=\d)[oO]|[oO](?=\.\d)"""), "0")
        .replace(Regex("""<\s*"""), "")
}
