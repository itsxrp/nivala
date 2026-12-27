package pk.nivala.feature.goal.presentation

import androidx.compose.runtime.Stable
import pk.nivala.core.domain.nutrition.Targets
import pk.nivala.core.domain.profile.ActivityLevel
import pk.nivala.core.domain.profile.GoalType
import pk.nivala.core.domain.profile.Sex
import pk.nivala.core.presentation.UiText

enum class GoalStep { ABOUT, BODY, ACTIVITY, GOAL, PLAN }

enum class HeightUnit { CM, FEET }

@Stable
data class GoalSetupState(
    val step: GoalStep = GoalStep.ABOUT,
    val isEditing: Boolean = false,
    val sex: Sex? = null,
    val age: String = "",
    val heightUnit: HeightUnit = HeightUnit.FEET,
    val heightCm: String = "",
    val heightFeet: String = "",
    val heightInches: String = "",
    val weightKg: String = "",
    val targetWeightKg: String = "",
    val bodyFat: String = "",
    val activity: ActivityLevel = ActivityLevel.LIGHT,
    val goal: GoalType = GoalType.LOSE,
    val weeklyRateKg: Double = 0.5,
    val maxRateKg: Double = 1.0,
    val errors: Map<String, UiText> = emptyMap(),
    val targets: Targets? = null,
    val bmi: Double? = null,
    /** Weeks to reach the target at the planned rate, null when maintaining. */
    val weeksToGoal: Int? = null,
    val isSaving: Boolean = false,
)

sealed interface GoalSetupAction {
    data class OnSexSelect(val sex: Sex) : GoalSetupAction
    data class OnAgeChange(val value: String) : GoalSetupAction
    data class OnHeightUnitChange(val unit: HeightUnit) : GoalSetupAction
    data class OnHeightCmChange(val value: String) : GoalSetupAction
    data class OnHeightFeetChange(val value: String) : GoalSetupAction
    data class OnHeightInchesChange(val value: String) : GoalSetupAction
    data class OnWeightChange(val value: String) : GoalSetupAction
    data class OnTargetWeightChange(val value: String) : GoalSetupAction
    data class OnBodyFatChange(val value: String) : GoalSetupAction
    data class OnActivitySelect(val activity: ActivityLevel) : GoalSetupAction
    data class OnGoalSelect(val goal: GoalType) : GoalSetupAction
    data class OnRateChange(val kgPerWeek: Double) : GoalSetupAction
    data object OnNextClick : GoalSetupAction
    data object OnBackClick : GoalSetupAction
}

sealed interface GoalSetupEvent {
    data object Done : GoalSetupEvent
    data object Exit : GoalSetupEvent
}
