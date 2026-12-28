package pk.nivala.core.domain.nutrition

import pk.nivala.core.domain.diary.LogEntry
import pk.nivala.core.domain.food.Nutrients
import pk.nivala.core.domain.food.sum
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.roundToInt

/** What a stretch of days added up to: totals, daily averages against the limits, and which foods it came from. */
data class PeriodSummary(
    val from: LocalDate,
    val to: LocalDate,
    val days: Int,
    val loggedDays: Int,
    val total: Nutrients,
    /** Per logged day. */
    val average: Nutrients,
    val budgetKcal: Int,
    val daysOverBudget: Int,
    /** Estimated burn minus intake, summed over logged days. Positive is a deficit. */
    val balanceKcal: Int,
    /** Share of calories from protein, carbs and fat, 0..1 each (Atwater 4/4/9). */
    val proteinShare: Double,
    val carbsShare: Double,
    val fatShare: Double,
    val addedSugarPctKcal: Double,
    val satFatPctKcal: Double,
    val fibreGoalG: Int,
    /** Over a limit or under a goal on average, worst first. */
    val concerns: List<Concern>,
    val topFoods: Map<Focus, List<FoodShare>>,
    val dailyKcal: List<Pair<LocalDate, Int>>,
) {
    enum class Focus { CALORIES, FAT, SAT_FAT, SUGAR, SODIUM, PROTEIN, FIBRE }

    enum class Concern { ADDED_SUGAR, SAT_FAT, SODIUM, LOW_FIBRE, LOW_PROTEIN, OVER_BUDGET }

    /** One food over the period: how often it was logged, how much of the focus it gave, and its share of the total. */
    data class FoodShare(val name: String, val times: Int, val amount: Double, val share: Double)

    companion object {
        fun of(
            entries: List<LogEntry>,
            from: LocalDate,
            to: LocalDate,
            budgetKcal: Int,
            tdee: Int,
            proteinGoalG: Int,
            today: LocalDate = LocalDate.now(),
            /** Burn up to now for today, so a day still running does not look like a huge deficit. */
            todayBurnKcal: Int = tdee,
        ): PeriodSummary {
            val inRange = entries.filter { !it.date.isBefore(from) && !it.date.isAfter(to) }
            val byDay = inRange.groupBy { it.date }
            val logged = byDay.size
            val total = inRange.map { it.nutrients }.sum()
            val average = if (logged > 0) total * (1.0 / logged) else Nutrients.ZERO
            val macroKcal = total.kcalFromMacros.takeIf { it > 0 } ?: 1.0
            val kcal = total.kcal.takeIf { it > 0 } ?: 1.0
            val addedPct = (total.addedSugarG ?: 0.0) * 4 / kcal * 100
            val satPct = (total.saturatedFatG ?: 0.0) * 9 / kcal * 100
            val fibreGoal = NutritionQuality.fibreGoalG(budgetKcal)

            val concerns = buildList {
                if (logged == 0) return@buildList
                if (addedPct > 10) add(Concern.ADDED_SUGAR to addedPct / 10)
                if (satPct > 10) add(Concern.SAT_FAT to satPct / 10)
                val sodium = average.sodiumMg ?: 0.0
                if (sodium > NutritionQuality.SODIUM_LIMIT_MG) add(Concern.SODIUM to sodium / NutritionQuality.SODIUM_LIMIT_MG)
                val fibre = average.fiberG ?: 0.0
                if (fibre < fibreGoal * 0.8) add(Concern.LOW_FIBRE to fibreGoal / fibre.coerceAtLeast(1.0))
                if (proteinGoalG > 0 && average.proteinG < proteinGoalG * 0.8) add(Concern.LOW_PROTEIN to proteinGoalG / average.proteinG.coerceAtLeast(1.0))
                if (budgetKcal > 0 && average.kcal > budgetKcal * 1.05) add(Concern.OVER_BUDGET to average.kcal / budgetKcal)
            }.sortedByDescending { it.second }.map { it.first }

            fun top(pick: (Nutrients) -> Double?): List<FoodShare> {
                val sum = inRange.sumOf { pick(it.nutrients) ?: 0.0 }
                if (sum <= 0) return emptyList()
                return inRange.groupBy { it.name.trim().lowercase() }.map { (_, items) ->
                    val amount = items.sumOf { pick(it.nutrients) ?: 0.0 }
                    FoodShare(items.first().name, items.size, amount, amount / sum)
                }.filter { it.amount > 0 }.sortedByDescending { it.amount }.take(6)
            }

            return PeriodSummary(
                from = from, to = to,
                days = ChronoUnit.DAYS.between(from, to).toInt() + 1,
                loggedDays = logged,
                total = total,
                average = average,
                budgetKcal = budgetKcal,
                daysOverBudget = byDay.values.count { day -> budgetKcal > 0 && day.sumOf { it.nutrients.kcal } > budgetKcal },
                balanceKcal = byDay.entries.sumOf { (d, day) -> (if (d == today) todayBurnKcal else tdee) - day.sumOf { it.nutrients.kcal } }.roundToInt(),
                proteinShare = total.proteinG * 4 / macroKcal,
                carbsShare = total.carbsG * 4 / macroKcal,
                fatShare = total.fatG * 9 / macroKcal,
                addedSugarPctKcal = addedPct,
                satFatPctKcal = satPct,
                fibreGoalG = fibreGoal,
                concerns = concerns,
                topFoods = mapOf(
                    Focus.CALORIES to top { it.kcal },
                    Focus.FAT to top { it.fatG },
                    Focus.SAT_FAT to top { it.saturatedFatG },
                    // Added sugar when known, otherwise total sugar: packs rarely print added sugar.
                    Focus.SUGAR to top { it.addedSugarG ?: it.sugarG },
                    Focus.SODIUM to top { it.sodiumMg },
                    Focus.PROTEIN to top { it.proteinG },
                    Focus.FIBRE to top { it.fiberG },
                ),
                dailyKcal = (0 until ChronoUnit.DAYS.between(from, to).toInt() + 1).map { i ->
                    val d = from.plusDays(i.toLong())
                    d to (byDay[d]?.sumOf { it.nutrients.kcal }?.roundToInt() ?: 0)
                },
            )
        }
    }
}
