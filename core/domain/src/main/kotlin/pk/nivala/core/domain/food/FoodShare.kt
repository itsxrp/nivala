package pk.nivala.core.domain.food

import java.util.Locale

/**
 * The file a user sends to grow the shared Nivala food database. tools/foodbuild/build.py reads
 * these from tools/foodbuild/contributions/: new foods are energy-checked and added to the bundled
 * catalogue; edits to existing foods are listed for a person to review, never applied blindly.
 * Nothing personal is included: no diary, no weight, no name.
 */
object FoodShare {
    const val FORMAT = "nivala-foods"
    const val VERSION = 1

    fun toJson(foods: List<Food>, appVersion: String, exportedOn: String): String = buildString {
        append("{\n")
        append("  \"format\": ").append(str(FORMAT)).append(",\n")
        append("  \"version\": ").append(VERSION).append(",\n")
        append("  \"app\": ").append(str(appVersion)).append(",\n")
        append("  \"exported\": ").append(str(exportedOn)).append(",\n")
        append("  \"foods\": [")
        foods.forEachIndexed { i, f ->
            if (i > 0) append(",")
            append("\n    ").append(food(f))
        }
        append("\n  ]\n}\n")
    }

    private fun food(f: Food): String {
        val n = f.per100g
        val fields = listOf(
            "id" to str(f.id),
            "edited_from" to if (f.isEdited) str(f.id) else "null",
            "name" to str(f.name),
            "brand" to (f.brand?.let(::str) ?: "null"),
            "barcode" to (f.barcode?.let(::str) ?: "null"),
            "category" to str(f.category),
            "per100" to "{" + listOf(
                "kcal" to num(n.kcal), "protein" to num(n.proteinG), "carbs" to num(n.carbsG), "fat" to num(n.fatG),
                "fiber" to opt(n.fiberG), "sugar" to opt(n.sugarG), "sat_fat" to opt(n.saturatedFatG), "sodium_mg" to opt(n.sodiumMg),
            ).joinToString(", ") { (k, v) -> "\"$k\": $v" } + "}",
            "servings" to f.servings.joinToString(", ", "[", "]") { s -> "{\"label\": ${str(s.label)}, \"g\": ${num(s.grams)}}" },
            "recipe" to (f.recipe?.joinToString(", ", "[", "]") { r ->
                "{\"key\": ${str(r.key)}, \"name\": ${str(r.name)}, \"g_per100\": ${num(r.gramsPer100)}, \"fat_source\": ${r.isFatSource}}"
            } ?: "null"),
            "ingredients" to (f.ingredientsText?.let(::str) ?: "null"),
            "note" to str(f.reference),
        )
        return fields.joinToString(", ", "{", "}") { (k, v) -> "\"$k\": $v" }
    }

    private fun num(v: Double): String = String.format(Locale.US, "%.2f", v).trimEnd('0').trimEnd('.')

    private fun opt(v: Double?): String = v?.let(::num) ?: "null"

    private fun str(s: String): String = buildString {
        append('"')
        s.forEach { c ->
            when (c) {
                '"' -> append("\\\"")
                '\\' -> append("\\\\")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                else -> if (c < ' ') append(String.format(Locale.US, "\\u%04x", c.code)) else append(c)
            }
        }
        append('"')
    }
}
