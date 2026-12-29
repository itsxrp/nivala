package pk.nivala.core.domain.nutrition

import pk.nivala.core.domain.diary.LogEntry
import pk.nivala.core.domain.food.Nutrients
import java.time.LocalDate
import kotlin.math.roundToInt

/**
 * "Watch out" notes: a fried, sweet or salty food eaten again and again, or a day over a WHO limit.
 *
 * A logged food counts as a treat when it is high by the UK FSA front-of-pack rules, per 100 g
 * (fat over 17.5 g, saturated fat over 5 g, sugar over 22.5 g, sodium over 600 mg) or per portion
 * (over 30% of the adult reference intake: fat 21 g, saturated fat 6 g, sugar 27 g, sodium 720 mg),
 * or when it is deep-fried street or fast food by name. Added sugar is used when the food lists it, so
 * fruit and dates do not count as sugary. Fatty foods rich in fibre (nuts, seeds) are left out.
 */
object EatingWarnings {
    enum class Reason { FRIED, FATTY, SUGARY, SALTY }

    enum class Nutrient { ADDED_SUGAR, SAT_FAT, SODIUM }

    sealed interface Warning {
        /** Today is over a WHO limit; [percent] of the limit, [topFood] gave the most. */
        data class OverLimitToday(val nutrient: Nutrient, val percent: Int, val topFood: String) : Warning

        /** The same treat logged [times] times today. */
        data class RepeatedToday(val name: String, val reason: Reason, val times: Int) : Warning

        /** [count] treats today, the worst [names] first. */
        data class ManyTreatsToday(val count: Int, val names: List<String>) : Warning

        /** The same treat [times] times on [days] different days this week. */
        data class RepeatedThisWeek(val name: String, val reason: Reason, val times: Int, val days: Int) : Warning

        /** Over the limit on [days] of the last 7 days. */
        data class OverLimitDays(val nutrient: Nutrient, val days: Int) : Warning

        /** [count] treats over the last 7 days. */
        data class ManyTreatsThisWeek(val count: Int) : Warning
    }

    const val REPEAT_TODAY = 2
    const val MANY_TODAY = 3
    const val REPEAT_WEEK = 4
    const val LIMIT_DAYS = 3
    const val MANY_WEEK = 10

    private val friedByName = Regex(
        "\\b(fried|fry|samosa|pakora|pakoda|broast|zinger|nugget|fries|french fries|kachori|puri|jalebi|" +
            "spring roll|onion ring|hash brown|crispy|popcorn chicken|burger|pizza|hot dog|shawarma|chips|crisps)",
        RegexOption.IGNORE_CASE,
    )

    /** Why this logged food is a treat, or null when it is not. */
    fun reasonFor(entry: LogEntry): Reason? {
        val n = entry.nutrients
        val per100 = entry.grams?.takeIf { it > 0 }?.let { n * (100 / it) }
        val sugar = n.addedSugarG ?: n.sugarG
        val sugar100 = per100?.let { it.addedSugarG ?: it.sugarG }
        val fibreRich = per100?.fiberG?.let { it >= 3 } ?: false
        return when {
            friedByName.containsMatchIn(entry.name) -> Reason.FRIED
            (sugar100 ?: 0.0) > 22.5 || (sugar ?: 0.0) > 27 -> Reason.SUGARY
            (per100?.saturatedFatG ?: 0.0) > 5 || (n.saturatedFatG ?: 0.0) > 6 -> Reason.FATTY
            !fibreRich && ((per100?.fatG ?: 0.0) > 17.5 || n.fatG > 21) -> Reason.FATTY
            (per100?.sodiumMg ?: 0.0) > 600 || (n.sodiumMg ?: 0.0) > 720 -> Reason.SALTY
            else -> null
        }
    }

    /**
     * Warnings for [day], worst first, using the 7 days that end on it.
     * [entries] may hold more days; only that week is read.
     */
    fun of(entries: List<LogEntry>, day: LocalDate, budgetKcal: Int): List<Warning> {
        val week = entries.filter { !it.date.isAfter(day) && it.date.isAfter(day.minusDays(7)) }
        val today = week.filter { it.date == day }
        val treats = week.mapNotNull { e -> reasonFor(e)?.let { e to it } }
        val todayTreats = treats.filter { it.first.date == day }
        fun key(e: LogEntry) = e.foodId ?: e.name.trim().lowercase()

        val out = mutableListOf<Pair<Warning, Double>>()

        if (budgetKcal > 0 && today.isNotEmpty()) {
            for (nutrient in Nutrient.entries) {
                val limit = limit(nutrient, budgetKcal)
                val total = today.sumOf { amount(nutrient, it.nutrients) }
                if (total > limit) {
                    val top = today.maxBy { amount(nutrient, it.nutrients) }
                    out += Warning.OverLimitToday(nutrient, (total / limit * 100).roundToInt(), top.name) to 300 + total / limit
                }
            }
        }

        todayTreats.groupBy { key(it.first) }.values
            .filter { it.size >= REPEAT_TODAY }
            .forEach { items -> out += Warning.RepeatedToday(items.first().first.name, items.first().second, items.size) to 250.0 + items.size }

        if (todayTreats.size >= MANY_TODAY) {
            val names = todayTreats.sortedByDescending { it.first.nutrients.kcal }.map { it.first.name }.distinct().take(3)
            out += Warning.ManyTreatsToday(todayTreats.size, names) to 200.0 + todayTreats.size
        }

        treats.groupBy { key(it.first) }.values
            .filter { it.size >= REPEAT_WEEK }
            .forEach { items ->
                val days = items.map { it.first.date }.distinct().size
                if (days >= 2) out += Warning.RepeatedThisWeek(items.first().first.name, items.first().second, items.size, days) to 100.0 + items.size
            }

        if (budgetKcal > 0) {
            val byDay = week.groupBy { it.date }.values
            for (nutrient in Nutrient.entries) {
                val days = byDay.count { d -> d.sumOf { amount(nutrient, it.nutrients) } > limit(nutrient, budgetKcal) }
                if (days >= LIMIT_DAYS) out += Warning.OverLimitDays(nutrient, days) to 50.0 + days
            }
        }

        if (treats.size >= MANY_WEEK) out += Warning.ManyTreatsThisWeek(treats.size) to treats.size.toDouble()

        return out.sortedByDescending { it.second }.map { it.first }
    }

    private fun limit(nutrient: Nutrient, budgetKcal: Int): Double = when (nutrient) {
        Nutrient.ADDED_SUGAR -> NutritionQuality.addedSugarLimitG(budgetKcal)
        Nutrient.SAT_FAT -> NutritionQuality.satFatLimitG(budgetKcal)
        Nutrient.SODIUM -> NutritionQuality.SODIUM_LIMIT_MG
    }

    private fun amount(nutrient: Nutrient, n: Nutrients): Double = when (nutrient) {
        // Packs rarely print added sugar; their sugar is then counted, as Progress does.
        Nutrient.ADDED_SUGAR -> n.addedSugarG ?: n.sugarG ?: 0.0
        Nutrient.SAT_FAT -> n.saturatedFatG ?: 0.0
        Nutrient.SODIUM -> n.sodiumMg ?: 0.0
    }
}
