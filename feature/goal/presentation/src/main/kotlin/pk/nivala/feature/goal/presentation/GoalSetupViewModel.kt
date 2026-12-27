package pk.nivala.feature.goal.presentation

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import pk.nivala.core.domain.body.BodyDataSource
import pk.nivala.core.domain.body.WeightEntry
import pk.nivala.core.domain.nutrition.NutritionMath
import pk.nivala.core.domain.profile.GoalType
import pk.nivala.core.domain.profile.Profile
import pk.nivala.core.domain.profile.ProfileDataSource
import pk.nivala.core.presentation.UiText
import java.time.LocalDate
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.roundToInt

class GoalSetupViewModel(
    savedStateHandle: SavedStateHandle,
    private val profiles: ProfileDataSource,
    private val body: BodyDataSource,
) : ViewModel() {

    private val route = savedStateHandle.toRoute<GoalSetupRoute>()
    private val _state = MutableStateFlow(GoalSetupState(isEditing = route.editing))
    val state = _state.asStateFlow()

    private val _events = Channel<GoalSetupEvent>()
    val events = _events.receiveAsFlow()

    private var existing: Profile? = null

    init {
        viewModelScope.launch {
            val p = profiles.observeProfile().first() ?: return@launch
            existing = p
            // Start from the latest weigh-in, not the weight typed at the first setup.
            val latestKg = body.observeWeights().first().maxByOrNull { it.date }?.kg ?: p.weightKg
            val totalInches = p.heightCm / 2.54
            _state.update {
                it.copy(
                    sex = p.sex,
                    age = p.age.toString(),
                    heightCm = p.heightCm.roundToInt().toString(),
                    heightFeet = (totalInches / 12).toInt().toString(),
                    heightInches = (totalInches % 12).roundToInt().toString(),
                    weightKg = trim(latestKg),
                    targetWeightKg = trim(p.targetWeightKg),
                    bodyFat = p.bodyFatPercent?.let(::trim).orEmpty(),
                    activity = p.activity,
                    goal = p.goal,
                    weeklyRateKg = p.weeklyRateKg,
                ).recompute()
            }
        }
    }

    fun onAction(action: GoalSetupAction) {
        when (action) {
            is GoalSetupAction.OnSexSelect -> edit { copy(sex = action.sex) }
            is GoalSetupAction.OnAgeChange -> edit { copy(age = action.value.digits(3)) }
            is GoalSetupAction.OnHeightUnitChange -> edit { copy(heightUnit = action.unit) }
            is GoalSetupAction.OnHeightCmChange -> edit { copy(heightCm = action.value.digits(3)) }
            is GoalSetupAction.OnHeightFeetChange -> edit { copy(heightFeet = action.value.digits(1)) }
            is GoalSetupAction.OnHeightInchesChange -> edit { copy(heightInches = action.value.digits(2)) }
            is GoalSetupAction.OnWeightChange -> edit { copy(weightKg = action.value.decimal()) }
            is GoalSetupAction.OnTargetWeightChange -> edit { copy(targetWeightKg = action.value.decimal()) }
            is GoalSetupAction.OnBodyFatChange -> edit { copy(bodyFat = action.value.decimal()) }
            is GoalSetupAction.OnActivitySelect -> edit { copy(activity = action.activity) }
            is GoalSetupAction.OnGoalSelect -> edit { copy(goal = action.goal) }
            is GoalSetupAction.OnRateChange -> edit { copy(weeklyRateKg = action.kgPerWeek) }
            GoalSetupAction.OnNextClick -> next()
            GoalSetupAction.OnBackClick -> back()
        }
    }

    private fun edit(block: GoalSetupState.() -> GoalSetupState) {
        _state.update { it.block().copy(errors = emptyMap()).recompute() }
    }

    private fun back() {
        val s = _state.value
        if (s.step == GoalStep.ABOUT) {
            viewModelScope.launch { _events.send(GoalSetupEvent.Exit) }
        } else {
            _state.update { it.copy(step = GoalStep.entries[s.step.ordinal - 1], errors = emptyMap()) }
        }
    }

    private fun next() {
        val s = _state.value
        val errors = validate(s)
        if (errors.isNotEmpty()) {
            _state.update { it.copy(errors = errors) }
            return
        }
        if (s.step == GoalStep.PLAN) {
            save(s)
        } else {
            _state.update { it.copy(step = GoalStep.entries[s.step.ordinal + 1]).recompute() }
        }
    }

    private fun validate(s: GoalSetupState): Map<String, UiText> = buildMap {
        when (s.step) {
            GoalStep.ABOUT -> {
                if (s.sex == null) put(F_SEX, UiText.StringResource(R.string.goal_err_sex))
                val age = s.age.toIntOrNull()
                if (age == null || age !in 15..90) put(F_AGE, UiText.StringResource(R.string.goal_err_age))
            }
            GoalStep.BODY -> {
                val h = s.heightCmValue()
                if (h == null || h !in 120.0..230.0) put(F_HEIGHT, UiText.StringResource(R.string.goal_err_height))
                val w = s.weightKg.toDoubleOrNull()
                if (w == null || w !in 30.0..300.0) put(F_WEIGHT, UiText.StringResource(R.string.goal_err_weight))
                val t = s.targetWeightKg.toDoubleOrNull()
                if (s.targetWeightKg.isNotBlank() && (t == null || t !in 30.0..300.0)) {
                    put(F_TARGET, UiText.StringResource(R.string.goal_err_weight))
                }
                val bf = s.bodyFat.toDoubleOrNull()
                if (s.bodyFat.isNotBlank() && (bf == null || bf !in 3.0..60.0)) {
                    put(F_BODY_FAT, UiText.StringResource(R.string.goal_err_body_fat))
                }
            }
            GoalStep.GOAL -> {
                val w = s.weightKg.toDoubleOrNull() ?: 0.0
                val t = s.targetWeightKg.toDoubleOrNull() ?: w
                if (s.goal == GoalType.LOSE && t >= w) put(F_TARGET, UiText.StringResource(R.string.goal_err_target_lose))
                if (s.goal == GoalType.GAIN && t <= w) put(F_TARGET, UiText.StringResource(R.string.goal_err_target_gain))
            }
            else -> Unit
        }
    }

    private fun save(s: GoalSetupState) {
        val profile = s.toProfile() ?: return
        _state.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            profiles.save(profile)
            val latest = body.observeWeights().first().maxByOrNull { it.date }?.kg
            if (latest != profile.weightKg) {
                body.setWeight(WeightEntry(LocalDate.now(), profile.weightKg))
            }
            _events.send(GoalSetupEvent.Done)
        }
    }

    private fun GoalSetupState.recompute(): GoalSetupState {
        val w = weightKg.toDoubleOrNull()
        val maxRate = w?.let { (NutritionMath.maxWeeklyRateKg(it) * 4).roundToInt() / 4.0 }?.coerceAtLeast(0.25) ?: 1.0
        val rate = weeklyRateKg.coerceIn(0.25, maxRate)
        val withRate = copy(maxRateKg = maxRate, weeklyRateKg = rate)
        val profile = withRate.toProfile()
        val h = heightCmValue()
        return withRate.copy(
            targets = profile?.let { NutritionMath.targets(it) },
            bmi = if (w != null && h != null && h > 0) NutritionMath.bmi(w, h) else null,
            weeksToGoal = profile?.takeIf { it.goal != GoalType.MAINTAIN }?.let {
                val diff = abs(it.weightKg - it.targetWeightKg)
                val weekly = abs(NutritionMath.targets(it).effectiveWeeklyKg)
                if (weekly > 0.01) ceil(diff / weekly).toInt() else null
            },
        )
    }

    private fun GoalSetupState.toProfile(): Profile? {
        val sex = sex ?: return null
        val w = weightKg.toDoubleOrNull()?.takeIf { it in 30.0..300.0 } ?: return null
        val h = heightCmValue()?.takeIf { it in 120.0..230.0 } ?: return null
        return Profile(
            sex = sex,
            age = age.toIntOrNull()?.takeIf { it in 15..90 } ?: return null,
            heightCm = h,
            weightKg = w,
            activity = activity,
            goal = goal,
            weeklyRateKg = weeklyRateKg,
            targetWeightKg = targetWeightKg.toDoubleOrNull() ?: w,
            bodyFatPercent = bodyFat.toDoubleOrNull()?.takeIf { it in 3.0..60.0 },
            waterGoalMl = existing?.waterGoalMl ?: (w * 33).roundToInt().coerceIn(1500, 4000) / 250 * 250,
            useMeasuredBurn = existing?.useMeasuredBurn ?: false,
        )
    }

    private fun String.digits(max: Int) = filter(Char::isDigit).take(max)
    private fun String.decimal() = filter { it.isDigit() || it == '.' }.take(5)
    private fun trim(d: Double) = if (d % 1.0 == 0.0) d.toInt().toString() else String.format(java.util.Locale.US, "%.1f", d)

    companion object {
        const val F_SEX = "sex"
        const val F_AGE = "age"
        const val F_HEIGHT = "height"
        const val F_WEIGHT = "weight"
        const val F_TARGET = "target"
        const val F_BODY_FAT = "body_fat"
    }
}

internal fun GoalSetupState.heightCmValue(): Double? = when (heightUnit) {
    HeightUnit.CM -> heightCm.toDoubleOrNull()
    HeightUnit.FEET -> {
        val ft = heightFeet.toIntOrNull() ?: return null
        val inch = heightInches.toIntOrNull() ?: 0
        (ft * 12 + inch) * 2.54
    }
}
