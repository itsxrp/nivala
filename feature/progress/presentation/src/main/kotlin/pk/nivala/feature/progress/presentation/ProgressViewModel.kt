package pk.nivala.feature.progress.presentation

import androidx.compose.runtime.Stable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.ExperimentalCoroutinesApi
import pk.nivala.core.domain.nutrition.PeriodSummary
import pk.nivala.core.domain.nutrition.EnergyBalance
import java.time.LocalTime
import java.time.DayOfWeek
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import pk.nivala.core.domain.body.BodyDataSource
import pk.nivala.core.domain.body.WeightEntry
import pk.nivala.core.domain.diary.DiaryDataSource
import pk.nivala.core.domain.nutrition.DailyPlan
import pk.nivala.core.domain.nutrition.NutritionMath
import pk.nivala.core.domain.nutrition.WeightTrend
import pk.nivala.core.domain.profile.GoalType
import pk.nivala.core.domain.profile.ProfileDataSource
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.abs
import kotlin.math.roundToInt

data class WeightPointUi(val dayIndex: Int, val kg: Double, val trendKg: Double)

data class DayBarUi(val date: LocalDate, val kcal: Int)

data class WaterDayUi(val date: LocalDate, val ml: Int)

@Stable
data class ProgressState(
    val weights: List<WeightPointUi> = emptyList(),
    val chartDays: Int = 1,
    val recentWeighIns: List<WeightEntry> = emptyList(),
    val startKg: Double? = null,
    val trendKg: Double? = null,
    val goalKg: Double? = null,
    val trendKgPerWeek: Double? = null,
    val weeksToGoal: Int? = null,
    val days: List<DayBarUi> = emptyList(),
    val waterDays: List<WaterDayUi> = emptyList(),
    val waterGoalMl: Int = 2500,
    val targetKcal: Int = 0,
    val avgKcal: Int? = null,
    val daysLogged: Int = 0,
    val formulaTdee: Int? = null,
    val adaptiveTdee: Int? = null,
    val adaptiveDays: Int = 0,
    val goal: GoalType = GoalType.LOSE,
    /** The stretch of days the summary covers. */
    val period: PeriodKind = PeriodKind.THIS_WEEK,
    val periodFrom: LocalDate = LocalDate.now().with(DayOfWeek.MONDAY),
    val periodTo: LocalDate = LocalDate.now().with(DayOfWeek.MONDAY).plusDays(6),
    val summary: PeriodSummary? = null,
    val focus: PeriodSummary.Focus = PeriodSummary.Focus.CALORIES,
    val isRangePickerOpen: Boolean = false,
)

enum class PeriodKind { THIS_WEEK, LAST_WEEK, LAST_7, LAST_30, CUSTOM }

sealed interface ProgressAction {
    data class OnDeleteWeight(val date: LocalDate) : ProgressAction
    data class OnPeriodSelect(val kind: PeriodKind) : ProgressAction
    data class OnCustomRange(val from: LocalDate, val to: LocalDate) : ProgressAction
    data object OnRangePickerDismiss : ProgressAction
    data class OnFocusSelect(val focus: PeriodSummary.Focus) : ProgressAction
}

@OptIn(ExperimentalCoroutinesApi::class)
class ProgressViewModel(
    diary: DiaryDataSource,
    private val body: BodyDataSource,
    private val profiles: ProfileDataSource,
) : ViewModel() {

    private val _state = MutableStateFlow(ProgressState())
    val state = _state.asStateFlow()

    init {
        val today = LocalDate.now()
        combine(
            body.observeWeights(),
            diary.observeDailyIntake(today.minusDays(59), today),
            profiles.observeProfile(),
        ) { weights, intake, profile ->
            val windowStart = today.minusDays(89)
            val recent = weights.filter { !it.date.isBefore(windowStart) }
            val trend = WeightTrend.smooth(weights)
            val trendByDate = trend.associateBy { it.date }
            val chartStart = recent.minOfOrNull { it.date } ?: today
            val last28 = trend.filter { !it.date.isBefore(today.minusDays(27)) }
            val slopeWeek = WeightTrend.slopePerDay(last28)?.times(7)
            val targets = profile?.let { DailyPlan.targets(it, weights, intake, today) }
            val adaptive = WeightTrend.adaptiveTdee(weights, intake, today)
            val last14 = (13 downTo 0).map { today.minusDays(it.toLong()) }
            val byDate = intake.associateBy { it.date }
            val logged = intake.filter { !it.date.isBefore(today.minusDays(13)) && it.kcal > 0 }
            val currentTrend = trend.lastOrNull()?.kg
            val goalKg = profile?.targetWeightKg
            val weeks = if (currentTrend != null && goalKg != null && slopeWeek != null && abs(slopeWeek) > 0.05 &&
                (goalKg - currentTrend) / slopeWeek > 0) ((goalKg - currentTrend) / slopeWeek).roundToInt() else null
            _state.update {
                it.copy(
                    weights = recent.map { w ->
                        WeightPointUi(ChronoUnit.DAYS.between(chartStart, w.date).toInt(), w.kg, trendByDate[w.date]?.kg ?: w.kg)
                    },
                    chartDays = ChronoUnit.DAYS.between(chartStart, today).toInt().coerceAtLeast(1),
                    recentWeighIns = weights.sortedByDescending { w -> w.date }.take(10),
                    startKg = weights.minByOrNull { w -> w.date }?.kg,
                    trendKg = currentTrend,
                    goalKg = goalKg,
                    trendKgPerWeek = slopeWeek?.takeIf { last28.size >= 3 },
                    weeksToGoal = weeks,
                    days = last14.map { d -> DayBarUi(d, byDate[d]?.kcal?.roundToInt() ?: 0) },
                    targetKcal = targets?.kcal ?: 0,
                    avgKcal = logged.takeIf { l -> l.isNotEmpty() }?.map { l -> l.kcal }?.average()?.roundToInt(),
                    daysLogged = logged.size,
                    formulaTdee = profile?.let { p -> NutritionMath.tdee(p.copy(weightKg = DailyPlan.currentWeightKg(p, weights))).roundToInt() },
                    adaptiveTdee = adaptive?.tdee,
                    adaptiveDays = intake.count { d -> !d.date.isBefore(today.minusDays(27)) && d.kcal > 300 },
                    goal = profile?.goal ?: GoalType.LOSE,
                )
            }
        }.launchIn(viewModelScope)
    }

    init {
        val today = LocalDate.now()
        combine(body.observeWaterRange(today.minusDays(13), today), profiles.observeProfile()) { water, profile ->
            _state.update {
                it.copy(
                    waterDays = (13 downTo 0).map { back -> today.minusDays(back.toLong()).let { d -> WaterDayUi(d, water[d] ?: 0) } },
                    waterGoalMl = profile?.waterGoalMl ?: 2500,
                )
            }
        }.launchIn(viewModelScope)
    }

    private val range = MutableStateFlow(_state.value.periodFrom to _state.value.periodTo)

    init {
        val today = LocalDate.now()
        range.flatMapLatest { (from, to) ->
            combine(
                diary.observeRange(from, to),
                profiles.observeProfile(),
                body.observeWeights(),
                diary.observeDailyIntake(today.minusDays(27), today),
            ) { entries, profile, weights, intake ->
                val targets = profile?.let { DailyPlan.targets(it, weights, intake, today) }
                PeriodSummary.of(
                    entries = entries, from = from, to = to,
                    budgetKcal = targets?.kcal ?: 0, tdee = targets?.tdee ?: 0, proteinGoalG = targets?.proteinG ?: 0,
                    today = today,
                    todayBurnKcal = targets?.let { t -> EnergyBalance.burnedSoFar(t.tdee, LocalTime.now()) } ?: 0,
                )
            }
        }.onEach { summary -> _state.update { it.copy(summary = summary) } }
            .launchIn(viewModelScope)
    }

    fun onAction(action: ProgressAction) {
        when (action) {
            is ProgressAction.OnDeleteWeight -> viewModelScope.launch { body.deleteWeight(action.date) }
            is ProgressAction.OnPeriodSelect -> {
                val today = LocalDate.now()
                val monday = today.with(DayOfWeek.MONDAY)
                val span = when (action.kind) {
                    PeriodKind.THIS_WEEK -> monday to monday.plusDays(6)
                    PeriodKind.LAST_WEEK -> monday.minusWeeks(1) to monday.minusDays(1)
                    PeriodKind.LAST_7 -> today.minusDays(6) to today
                    PeriodKind.LAST_30 -> today.minusDays(29) to today
                    PeriodKind.CUSTOM -> null
                }
                if (span == null) _state.update { it.copy(isRangePickerOpen = true) }
                else setRange(action.kind, span.first, span.second)
            }
            is ProgressAction.OnCustomRange -> {
                val to = minOf(action.to, LocalDate.now())
                setRange(PeriodKind.CUSTOM, minOf(action.from, to), to)
            }
            ProgressAction.OnRangePickerDismiss -> _state.update { it.copy(isRangePickerOpen = false) }
            is ProgressAction.OnFocusSelect -> _state.update { it.copy(focus = action.focus) }
        }
    }

    private fun setRange(kind: PeriodKind, from: LocalDate, to: LocalDate) {
        _state.update { it.copy(period = kind, periodFrom = from, periodTo = to, isRangePickerOpen = false) }
        range.value = from to to
    }
}
