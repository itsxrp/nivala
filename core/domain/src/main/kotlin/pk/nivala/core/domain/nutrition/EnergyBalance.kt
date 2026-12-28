package pk.nivala.core.domain.nutrition

import pk.nivala.core.domain.diary.DayIntake
import java.time.LocalDate
import java.time.LocalTime
import kotlin.math.roundToInt

/**
 * Three separate numbers, never mixed:
 *  A. the daily budget, fixed: estimated burn minus the planned deficit (see [NutritionMath.targets]).
 *     Yesterday's surplus or deficit is never carried into today's budget.
 *  B. one day's actual estimated balance: estimated burn minus what was eaten.
 *  C. the week's balance: the sum of B over the days that were logged.
 * Positive numbers are a deficit (ate less than the estimated burn).
 */
object EnergyBalance {
    /** A logged day under half the budget is probably not fully logged. */
    private const val INCOMPLETE_SHARE = 0.5

    /** A: the gap between estimated burn and the fixed daily budget. */
    fun plannedDailyDeficit(tdee: Int, budgetKcal: Int): Int = tdee - budgetKcal

    /** Burn up to [now], spread evenly over the day: most of it is resting burn, which runs around the clock. */
    fun burnedSoFar(tdee: Int, now: LocalTime): Int = (tdee * (now.toSecondOfDay() / 86_400.0)).roundToInt()

    /** B: estimated burn minus intake for one day (pass [burnedSoFar] for a day still running). */
    fun actualDeficit(tdee: Int, eatenKcal: Double): Int = (tdee - eatenKcal).roundToInt()

    /** C: the week (Monday to Sunday) holding [anyDay], counting only days with food logged. */
    fun week(
        tdee: Int,
        budgetKcal: Int,
        days: List<DayIntake>,
        anyDay: LocalDate,
        today: LocalDate,
        todayBurnKcal: Int = tdee,
    ): WeekBalance {
        val monday = anyDay.minusDays((anyDay.dayOfWeek.value - 1).toLong())
        val inWeek = days.filter { it.entries > 0 && !it.date.isBefore(monday) && !it.date.isAfter(monday.plusDays(6)) && !it.date.isAfter(today) }
        val eaten = inWeek.sumOf { it.kcal }
        return WeekBalance(
            loggedDays = inWeek.size,
            eatenKcal = eaten.roundToInt(),
            actualDeficitKcal = inWeek.sumOf { (if (it.date == today) todayBurnKcal else tdee) - it.kcal }.roundToInt(),
            plannedDeficitKcal = plannedDailyDeficit(tdee, budgetKcal) * inWeek.size,
            weeklyBudgetKcal = budgetKcal * 7,
            incompleteDays = inWeek.count { budgetKcal > 0 && it.kcal < budgetKcal * INCOMPLETE_SHARE },
            includesToday = inWeek.any { it.date == today },
        )
    }
}

data class WeekBalance(
    val loggedDays: Int,
    val eatenKcal: Int,
    /** Sum over logged days of (estimated burn - eaten). */
    val actualDeficitKcal: Int,
    /** What the plan expects over the same logged days. */
    val plannedDeficitKcal: Int,
    /** Seven days of the fixed daily budget. Informational only: it never changes the daily budget. */
    val weeklyBudgetKcal: Int,
    /** Logged days under half the budget, which are probably not fully logged. */
    val incompleteDays: Int,
    val includesToday: Boolean,
) {
    val weeklyBudgetLeftKcal: Int get() = weeklyBudgetKcal - eatenKcal

    /** Fat the actual weekly deficit stands for, at 7,700 kcal per kg. */
    val estimatedKg: Double get() = actualDeficitKcal / NutritionMath.KCAL_PER_KG
}
