package pk.nivala.feature.goal.presentation.plan

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import pk.nivala.core.domain.update.AppUpdater
import pk.nivala.core.domain.update.UpdateState
import kotlinx.coroutines.launch
import pk.nivala.core.domain.body.BodyDataSource
import pk.nivala.core.domain.diary.DiaryDataSource
import pk.nivala.core.domain.food.FoodRepository
import pk.nivala.core.domain.food.FoodShare
import pk.nivala.core.domain.nutrition.DailyPlan
import pk.nivala.core.domain.nutrition.NutritionMath
import pk.nivala.core.domain.nutrition.WeightTrend
import pk.nivala.core.domain.profile.ActivityLevel
import pk.nivala.core.domain.profile.GoalType
import pk.nivala.core.domain.profile.ProfileDataSource
import pk.nivala.core.domain.settings.SettingsDataSource
import pk.nivala.core.domain.settings.WaterReminders
import pk.nivala.core.domain.settings.MealReminders
import pk.nivala.core.domain.diary.Meal
import pk.nivala.core.domain.util.Result
import pk.nivala.feature.goal.presentation.R
import pk.nivala.core.presentation.UiText
import pk.nivala.core.presentation.toUiText
import java.time.LocalDate
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.roundToInt

data class PlanState(
    val isLoading: Boolean = true,
    val budgetKcal: Int = 0,
    val proteinG: Int = 0,
    val carbsG: Int = 0,
    val fatG: Int = 0,
    val bmr: Int = 0,
    val formulaTdee: Int = 0,
    val usedTdee: Int = 0,
    val activity: ActivityLevel = ActivityLevel.LIGHT,
    val goal: GoalType = GoalType.LOSE,
    val weeklyKg: Double = 0.0,
    val clampedToFloor: Boolean = false,
    val currentKg: Double? = null,
    val goalKg: Double? = null,
    val bmi: Double? = null,
    val weeksToGoal: Int? = null,
    /** Burn measured from the log and weigh-ins; null until there is enough data. */
    val measuredTdee: Int? = null,
    val measuredDays: Int = 0,
    val useMeasuredBurn: Boolean = false,
    val waterGoalMl: Int = 2500,
    val isExporting: Boolean = false,
    val showUrdu: Boolean = false,
    val eatingWarnings: Boolean = true,
    val reminders: WaterReminders = WaterReminders(),
    val mealReminders: MealReminders = MealReminders(),
    val appVersion: String = "",
    val update: UpdateState = UpdateState.Idle,
)

sealed interface PlanAction {
    data object OnEditPlanClick : PlanAction
    data class OnUseMeasuredBurnChange(val enabled: Boolean) : PlanAction
    data class OnWaterGoalChange(val deltaMl: Int) : PlanAction
    data object OnExportClick : PlanAction
    data class OnExportTargetChosen(val uri: String) : PlanAction
    data object OnShareFoodsClick : PlanAction
    data class OnShareTargetChosen(val uri: String) : PlanAction
    data class OnShowUrduChange(val enabled: Boolean) : PlanAction
    data class OnEatingWarningsChange(val enabled: Boolean) : PlanAction
    /** Sent after the notification permission was granted (or is not needed). */
    data class OnRemindersChange(val enabled: Boolean) : PlanAction
    data class OnReminderIntervalChange(val minutes: Int) : PlanAction
    data class OnReminderFromChange(val delta: Int) : PlanAction
    data class OnReminderToChange(val delta: Int) : PlanAction
    data class OnMealRemindersChange(val enabled: Boolean) : PlanAction
    data class OnMealTimeChange(val meal: Meal, val deltaMinutes: Int) : PlanAction
    data object OnNotificationsDenied : PlanAction
    data object OnCheckUpdatesClick : PlanAction
    data object OnSettingsClick : PlanAction
}

enum class ExportKind { DIARY, FOODS }

sealed interface PlanEvent {
    data object OpenPlanEditor : PlanEvent
    data object OpenSettings : PlanEvent
    data class ChooseExportFile(val suggestedName: String) : PlanEvent
    data class WriteExport(val uri: String, val csv: String, val rows: Int, val kind: ExportKind = ExportKind.DIARY) : PlanEvent
    data class ChooseShareFile(val suggestedName: String) : PlanEvent
    data class ShowMessage(val text: UiText) : PlanEvent
}

class PlanViewModel(
    private val profiles: ProfileDataSource,
    private val body: BodyDataSource,
    private val diary: DiaryDataSource,
    private val settings: SettingsDataSource,
    private val foods: FoodRepository,
    private val updater: AppUpdater,
) : ViewModel() {

    private val _state = MutableStateFlow(PlanState())
    val state = _state.asStateFlow()

    private val _events = Channel<PlanEvent>()
    val events = _events.receiveAsFlow()

    init {
        _state.update { it.copy(appVersion = updater.currentVersion.toString()) }
        updater.state.onEach { u -> _state.update { it.copy(update = u) } }.launchIn(viewModelScope)
        val today = LocalDate.now()
        combine(
            profiles.observeProfile(),
            body.observeWeights(),
            diary.observeDailyIntake(today.minusDays(27), today),
        ) { profile, weights, intake ->
            if (profile == null) return@combine
            val currentKg = DailyPlan.currentWeightKg(profile, weights)
            val current = profile.copy(weightKg = currentKg)
            val targets = DailyPlan.targets(profile, weights, intake, today)
            val measured = WeightTrend.adaptiveTdee(weights, intake, today)
            val weekly = targets.effectiveWeeklyKg
            val toGo = profile.targetWeightKg - currentKg
            _state.update {
                it.copy(
                    isLoading = false,
                    budgetKcal = targets.kcal,
                    proteinG = targets.proteinG,
                    carbsG = targets.carbsG,
                    fatG = targets.fatG,
                    bmr = targets.bmr,
                    formulaTdee = NutritionMath.tdee(current).roundToInt(),
                    usedTdee = targets.tdee,
                    activity = profile.activity,
                    goal = profile.goal,
                    weeklyKg = weekly,
                    clampedToFloor = targets.clampedToFloor,
                    currentKg = currentKg,
                    goalKg = profile.targetWeightKg,
                    bmi = NutritionMath.bmi(currentKg, profile.heightCm),
                    weeksToGoal = if (profile.goal != GoalType.MAINTAIN && abs(weekly) > 0.01 && toGo * weekly > 0)
                        ceil(abs(toGo / weekly)).toInt() else null,
                    measuredTdee = measured?.tdee,
                    measuredDays = intake.count { d -> d.kcal > 300 },
                    useMeasuredBurn = profile.useMeasuredBurn,
                    waterGoalMl = profile.waterGoalMl,
                )
            }
        }.launchIn(viewModelScope)
        settings.observeSettings()
            .onEach { s -> _state.update { it.copy(showUrdu = s.showUrdu, eatingWarnings = s.eatingWarnings, reminders = s.waterReminders, mealReminders = s.mealReminders) } }
            .launchIn(viewModelScope)
    }

    fun onAction(action: PlanAction) {
        when (action) {
            PlanAction.OnEditPlanClick -> send(PlanEvent.OpenPlanEditor)
            PlanAction.OnCheckUpdatesClick -> updater.check(manual = true)
            PlanAction.OnSettingsClick -> send(PlanEvent.OpenSettings)
            is PlanAction.OnUseMeasuredBurnChange -> updateProfile { it.copy(useMeasuredBurn = action.enabled) }
            is PlanAction.OnWaterGoalChange -> updateProfile {
                it.copy(waterGoalMl = (it.waterGoalMl + action.deltaMl).coerceIn(1000, 5000))
            }
            PlanAction.OnExportClick -> send(PlanEvent.ChooseExportFile("nivala-diary-${LocalDate.now()}.csv"))
            is PlanAction.OnExportTargetChosen -> export(action.uri)
            PlanAction.OnShareFoodsClick -> viewModelScope.launch {
                if (foods.userFoods().isEmpty()) _events.send(PlanEvent.ShowMessage(UiText.StringResource(R.string.plan_share_none)))
                else _events.send(PlanEvent.ChooseShareFile("nivala-foods-${LocalDate.now()}.json"))
            }
            is PlanAction.OnShareTargetChosen -> shareFoods(action.uri)
            is PlanAction.OnShowUrduChange -> viewModelScope.launch { settings.update { it.copy(showUrdu = action.enabled) } }
            is PlanAction.OnEatingWarningsChange -> viewModelScope.launch { settings.update { it.copy(eatingWarnings = action.enabled) } }
            is PlanAction.OnRemindersChange -> reminders { it.copy(enabled = action.enabled) }
            is PlanAction.OnReminderIntervalChange -> reminders { it.copy(everyMinutes = action.minutes) }
            is PlanAction.OnReminderFromChange -> reminders { r ->
                r.copy(fromHour = (r.fromHour + action.delta).coerceIn(5, r.toHour - 1))
            }
            is PlanAction.OnReminderToChange -> reminders { r ->
                r.copy(toHour = (r.toHour + action.delta).coerceIn(r.fromHour + 1, 24))
            }
            is PlanAction.OnMealRemindersChange -> viewModelScope.launch {
                settings.update { it.copy(mealReminders = it.mealReminders.copy(enabled = action.enabled)) }
            }
            is PlanAction.OnMealTimeChange -> viewModelScope.launch {
                settings.update { s -> s.copy(mealReminders = s.mealReminders.with(action.meal, s.mealReminders.minuteOf(action.meal) + action.deltaMinutes)) }
            }
            PlanAction.OnNotificationsDenied -> send(PlanEvent.ShowMessage(UiText.StringResource(R.string.plan_reminders_denied)))
        }
    }

    private fun updateProfile(change: (pk.nivala.core.domain.profile.Profile) -> pk.nivala.core.domain.profile.Profile) {
        viewModelScope.launch {
            val p = profiles.observeProfile().first() ?: return@launch
            profiles.save(change(p))
        }
    }

    private fun reminders(change: (WaterReminders) -> WaterReminders) {
        viewModelScope.launch { settings.update { it.copy(waterReminders = change(it.waterReminders)) } }
    }

    private fun export(uri: String) {
        _state.update { it.copy(isExporting = true) }
        viewModelScope.launch {
            when (val result = diary.allEntries()) {
                is Result.Success -> {
                    val weights = body.observeWeights().first()
                    val csv = DiaryCsv.build(result.data, weights)
                    _events.send(PlanEvent.WriteExport(uri, csv, result.data.size + weights.size))
                }
                is Result.Error -> _events.send(PlanEvent.ShowMessage(result.error.toUiText()))
            }
            _state.update { it.copy(isExporting = false) }
        }
    }

    /** Only the foods the user made or corrected, never the diary: see [FoodShare]. */
    private fun shareFoods(uri: String) {
        viewModelScope.launch {
            val list = foods.userFoods()
            val json = FoodShare.toJson(list, appVersion = "nivala-android", exportedOn = LocalDate.now().toString())
            _events.send(PlanEvent.WriteExport(uri, json, list.size, ExportKind.FOODS))
        }
    }

    private fun send(event: PlanEvent) {
        viewModelScope.launch { _events.send(event) }
    }

}
