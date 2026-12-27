package pk.nivala.core.domain.nutrition

import pk.nivala.core.domain.body.WeightEntry
import pk.nivala.core.domain.diary.DayIntake
import java.time.LocalDate
import java.time.temporal.ChronoUnit

data class TrendPoint(val date: LocalDate, val kg: Double)

data class AdaptiveEstimate(
    /** Estimated real maintenance calories from what you ate and how your weight moved. */
    val tdee: Int,
    val days: Int,
    val avgIntake: Int,
    val trendKgPerWeek: Double,
)

object WeightTrend {
    /**
     * Smoothed weight: an exponential moving average over days (missing days carry the trend),
     * so day-to-day water swings do not look like fat gain or loss.
     */
    fun smooth(entries: List<WeightEntry>, alpha: Double = 0.1): List<TrendPoint> {
        val sorted = entries.sortedBy { it.date }
        if (sorted.isEmpty()) return emptyList()
        val out = ArrayList<TrendPoint>(sorted.size)
        var trend = sorted.first().kg
        var lastDate = sorted.first().date
        out += TrendPoint(lastDate, trend)
        for (e in sorted.drop(1)) {
            val gap = ChronoUnit.DAYS.between(lastDate, e.date).coerceAtLeast(1)
            // Apply the smoothing once per elapsed day, so gaps weigh the new reading more.
            val a = 1 - Math.pow(1 - alpha, gap.toDouble())
            trend += a * (e.kg - trend)
            lastDate = e.date
            out += TrendPoint(e.date, trend)
        }
        return out
    }

    /** Least-squares slope of the trend in kg per day. */
    fun slopePerDay(points: List<TrendPoint>): Double? {
        if (points.size < 2) return null
        val t0 = points.first().date
        val xs = points.map { ChronoUnit.DAYS.between(t0, it.date).toDouble() }
        val ys = points.map { it.kg }
        val mx = xs.average()
        val my = ys.average()
        val den = xs.sumOf { (it - mx) * (it - mx) }
        if (den == 0.0) return null
        return xs.indices.sumOf { (xs[it] - mx) * (ys[it] - my) } / den
    }

    /**
     * Adaptive TDEE: average intake minus the energy stored or lost (trend slope x 7700).
     * Needs at least 14 days with weigh-ins on 2+ days and food logged on most days, else null.
     */
    fun adaptiveTdee(
        weights: List<WeightEntry>,
        intake: List<DayIntake>,
        today: LocalDate,
        windowDays: Int = 28,
    ): AdaptiveEstimate? {
        val from = today.minusDays(windowDays.toLong() - 1)
        val w = weights.filter { !it.date.isBefore(from) && !it.date.isAfter(today) }
        val days = intake.filter { !it.date.isBefore(from) && !it.date.isAfter(today) && it.kcal > 300 }
        if (w.size < 2 || days.size < 14) return null
        val span = ChronoUnit.DAYS.between(w.minOf { it.date }, w.maxOf { it.date })
        if (span < 10) return null
        val slope = slopePerDay(smooth(w)) ?: return null
        val avg = days.map { it.kcal }.average()
        val tdee = avg - slope * NutritionMath.KCAL_PER_KG
        return AdaptiveEstimate(
            tdee = tdee.toInt(),
            days = days.size,
            avgIntake = avg.toInt(),
            trendKgPerWeek = slope * 7,
        )
    }
}
