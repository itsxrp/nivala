package pk.nivala.feature.goal.presentation.plan

import pk.nivala.core.domain.body.WeightEntry
import pk.nivala.core.domain.diary.LogEntry
import java.util.Locale

/** Plain CSV of everything logged, readable in Excel or Google Sheets. */
internal object DiaryCsv {
    private val header = listOf(
        "date", "type", "meal", "name", "portion", "grams", "kcal", "protein_g", "carbs_g", "fat_g",
        "fibre_g", "sugar_g", "sodium_mg", "source", "weight_kg",
    )

    fun build(entries: List<LogEntry>, weights: List<WeightEntry>): String {
        val rows = entries.map { e ->
            e.date.toString() to listOf(
                e.date.toString(), "food", e.meal.name.lowercase(), e.name, e.portionLabel, num(e.grams),
                num(e.nutrients.kcal, 0), num(e.nutrients.proteinG), num(e.nutrients.carbsG), num(e.nutrients.fatG),
                num(e.nutrients.fiberG), num(e.nutrients.sugarG), num(e.nutrients.sodiumMg, 0),
                e.accuracy.name.lowercase(), "",
            )
        } + weights.map { w ->
            w.date.toString() to listOf(w.date.toString(), "weigh-in", "", "", "", "", "", "", "", "", "", "", "", "", num(w.kg))
        }
        return buildString {
            appendLine(header.joinToString(","))
            rows.sortedBy { it.first }.forEach { (_, cells) -> appendLine(cells.joinToString(",") { escape(it) }) }
        }
    }

    private fun num(v: Double?, decimals: Int = 1): String =
        v?.let { String.format(Locale.US, "%.${decimals}f", it) } ?: ""

    private fun escape(cell: String): String =
        if (cell.any { it == ',' || it == '"' || it == '\n' }) "\"" + cell.replace("\"", "\"\"") + "\"" else cell
}
