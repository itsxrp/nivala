package pk.nivala.feature.goal.presentation

import androidx.compose.foundation.background
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.compose.viewmodel.koinViewModel
import pk.nivala.core.designsystem.components.NivalaCard
import pk.nivala.core.designsystem.components.Stat
import pk.nivala.core.designsystem.components.jaali
import pk.nivala.core.designsystem.theme.MacroColors
import pk.nivala.core.designsystem.theme.NivalaTheme
import pk.nivala.core.designsystem.theme.Space
import pk.nivala.core.domain.nutrition.NutritionMath
import pk.nivala.core.domain.profile.ActivityLevel
import pk.nivala.core.domain.profile.GoalType
import pk.nivala.core.domain.profile.Sex
import pk.nivala.core.presentation.Format
import pk.nivala.core.presentation.ObserveAsEvents
import pk.nivala.feature.goal.presentation.GoalSetupViewModel.Companion.F_AGE
import pk.nivala.feature.goal.presentation.GoalSetupViewModel.Companion.F_BODY_FAT
import pk.nivala.feature.goal.presentation.GoalSetupViewModel.Companion.F_HEIGHT
import pk.nivala.feature.goal.presentation.GoalSetupViewModel.Companion.F_SEX
import pk.nivala.feature.goal.presentation.GoalSetupViewModel.Companion.F_TARGET
import pk.nivala.feature.goal.presentation.GoalSetupViewModel.Companion.F_WEIGHT
import java.util.Locale

@Composable
fun GoalSetupRoot(
    onDone: () -> Unit,
    onExit: () -> Unit,
    viewModel: GoalSetupViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    ObserveAsEvents(viewModel.events) { event ->
        when (event) {
            GoalSetupEvent.Done -> onDone()
            GoalSetupEvent.Exit -> onExit()
        }
    }
    BackHandler(enabled = state.step != GoalStep.ABOUT) { viewModel.onAction(GoalSetupAction.OnBackClick) }
    GoalSetupScreen(state = state, onAction = viewModel::onAction)
}

@Composable
fun GoalSetupScreen(state: GoalSetupState, onAction: (GoalSetupAction) -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .jaali(MaterialTheme.colorScheme.primary, alpha = 0.05f)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding(),
    ) {
        Row(Modifier.padding(horizontal = Space.sm, vertical = Space.sm), verticalAlignment = Alignment.CenterVertically) {
            if (state.step != GoalStep.ABOUT || state.isEditing) {
                IconButton(onClick = { onAction(GoalSetupAction.OnBackClick) }) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.goal_back))
                }
            } else {
                Spacer(Modifier.size(48.dp))
            }
            LinearProgressIndicator(
                progress = { (state.step.ordinal + 1f) / GoalStep.entries.size },
                modifier = Modifier.weight(1f).padding(horizontal = Space.md),
            )
            Text(
                stringResource(R.string.goal_step_of, state.step.ordinal + 1, GoalStep.entries.size),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(end = Space.md),
            )
        }
        AnimatedContent(
            targetState = state.step,
            transitionSpec = {
                val dir = if (targetState.ordinal > initialState.ordinal) 1 else -1
                (slideInHorizontally(tween(260)) { it / 6 * dir } + fadeIn(tween(220)))
                    .togetherWith(fadeOut(tween(150)))
            },
            modifier = Modifier.weight(1f),
            label = "goal-step",
        ) { step ->
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = Space.gutter),
                verticalArrangement = Arrangement.spacedBy(Space.lg),
            ) {
                when (step) {
                    GoalStep.ABOUT -> AboutStep(state, onAction)
                    GoalStep.BODY -> BodyStep(state, onAction)
                    GoalStep.ACTIVITY -> ActivityStep(state, onAction)
                    GoalStep.GOAL -> GoalStepContent(state, onAction)
                    GoalStep.PLAN -> PlanStep(state)
                }
                Spacer(Modifier.height(Space.lg))
            }
        }
        Button(
            onClick = { onAction(GoalSetupAction.OnNextClick) },
            enabled = !state.isSaving,
            modifier = Modifier
                .fillMaxWidth()
                .padding(Space.gutter)
                .heightIn(min = 56.dp),
        ) {
            Text(
                stringResource(if (state.step == GoalStep.PLAN) R.string.goal_start else R.string.goal_continue),
                style = MaterialTheme.typography.titleMedium,
            )
        }
    }
}

@Composable
private fun Heading(title: String, body: String) {
    Column(Modifier.padding(top = Space.lg)) {
        Text(title, style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.onBackground)
        Spacer(Modifier.height(Space.sm))
        Text(body, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun ErrorText(state: GoalSetupState, key: String) {
    state.errors[key]?.let {
        Text(it.asString(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun NumberField(
    value: String,
    onChange: (String) -> Unit,
    label: String,
    suffix: String,
    isError: Boolean,
    modifier: Modifier = Modifier,
    decimal: Boolean = false,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        suffix = { Text(suffix) },
        singleLine = true,
        isError = isError,
        keyboardOptions = KeyboardOptions(keyboardType = if (decimal) KeyboardType.Decimal else KeyboardType.Number),
        modifier = modifier,
    )
}

@Composable
private fun ChoiceCard(
    title: String,
    body: String?,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .selectable(selected = selected, onClick = onClick, role = Role.RadioButton),
        shape = MaterialTheme.shapes.medium,
        color = if (selected) scheme.primaryContainer else scheme.surfaceContainer,
        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) scheme.primary else scheme.outlineVariant),
    ) {
        Row(Modifier.padding(Space.lg).heightIn(min = 24.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium,
                    color = if (selected) scheme.onPrimaryContainer else scheme.onSurface)
                if (body != null) {
                    Text(body, style = MaterialTheme.typography.bodyMedium,
                        color = if (selected) scheme.onPrimaryContainer else scheme.onSurfaceVariant)
                }
            }
            if (selected) Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = scheme.primary)
        }
    }
}

@Composable
private fun AboutStep(state: GoalSetupState, onAction: (GoalSetupAction) -> Unit) {
    Heading(stringResource(R.string.goal_about_title), stringResource(R.string.goal_about_body))
    Text(stringResource(R.string.goal_sex), style = MaterialTheme.typography.titleSmall)
    Row(horizontalArrangement = Arrangement.spacedBy(Space.md)) {
        Box(Modifier.weight(1f)) {
            ChoiceCard(stringResource(R.string.goal_male), null, state.sex == Sex.MALE) { onAction(GoalSetupAction.OnSexSelect(Sex.MALE)) }
        }
        Box(Modifier.weight(1f)) {
            ChoiceCard(stringResource(R.string.goal_female), null, state.sex == Sex.FEMALE) { onAction(GoalSetupAction.OnSexSelect(Sex.FEMALE)) }
        }
    }
    ErrorText(state, F_SEX)
    NumberField(
        value = state.age,
        onChange = { onAction(GoalSetupAction.OnAgeChange(it)) },
        label = stringResource(R.string.goal_age),
        suffix = stringResource(R.string.goal_years),
        isError = F_AGE in state.errors,
        modifier = Modifier.fillMaxWidth(),
    )
    ErrorText(state, F_AGE)
}

@Composable
private fun BodyStep(state: GoalSetupState, onAction: (GoalSetupAction) -> Unit) {
    Heading(stringResource(R.string.goal_body_title), stringResource(R.string.goal_body_body))
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        HeightUnit.entries.forEachIndexed { i, unit ->
            SegmentedButton(
                selected = state.heightUnit == unit,
                onClick = { onAction(GoalSetupAction.OnHeightUnitChange(unit)) },
                shape = SegmentedButtonDefaults.itemShape(i, HeightUnit.entries.size),
            ) {
                Text(stringResource(if (unit == HeightUnit.FEET) R.string.goal_unit_feet else R.string.goal_unit_cm))
            }
        }
    }
    if (state.heightUnit == HeightUnit.FEET) {
        Row(horizontalArrangement = Arrangement.spacedBy(Space.md)) {
            NumberField(state.heightFeet, { onAction(GoalSetupAction.OnHeightFeetChange(it)) },
                stringResource(R.string.goal_height), "ft", F_HEIGHT in state.errors, Modifier.weight(1f))
            NumberField(state.heightInches, { onAction(GoalSetupAction.OnHeightInchesChange(it)) },
                " ", "in", F_HEIGHT in state.errors, Modifier.weight(1f))
        }
    } else {
        NumberField(state.heightCm, { onAction(GoalSetupAction.OnHeightCmChange(it)) },
            stringResource(R.string.goal_height), "cm", F_HEIGHT in state.errors, Modifier.fillMaxWidth())
    }
    ErrorText(state, F_HEIGHT)
    NumberField(state.weightKg, { onAction(GoalSetupAction.OnWeightChange(it)) },
        stringResource(R.string.goal_weight), "kg", F_WEIGHT in state.errors, Modifier.fillMaxWidth(), decimal = true)
    ErrorText(state, F_WEIGHT)
    NumberField(state.targetWeightKg, { onAction(GoalSetupAction.OnTargetWeightChange(it)) },
        stringResource(R.string.goal_target_weight), "kg", F_TARGET in state.errors, Modifier.fillMaxWidth(), decimal = true)
    ErrorText(state, F_TARGET)
    NumberField(state.bodyFat, { onAction(GoalSetupAction.OnBodyFatChange(it)) },
        stringResource(R.string.goal_body_fat), "%", F_BODY_FAT in state.errors, Modifier.fillMaxWidth(), decimal = true)
    Text(stringResource(R.string.goal_body_fat_help), style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant)
    ErrorText(state, F_BODY_FAT)
    state.bmi?.let {
        Text(stringResource(R.string.goal_bmi, String.format(Locale.US, "%.1f", it)),
            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun ActivityStep(state: GoalSetupState, onAction: (GoalSetupAction) -> Unit) {
    Heading(stringResource(R.string.goal_activity_title), stringResource(R.string.goal_activity_body))
    ActivityLevel.entries.forEach { level ->
        val (title, body) = when (level) {
            ActivityLevel.SEDENTARY -> R.string.act_sedentary to R.string.act_sedentary_body
            ActivityLevel.LIGHT -> R.string.act_light to R.string.act_light_body
            ActivityLevel.MODERATE -> R.string.act_moderate to R.string.act_moderate_body
            ActivityLevel.ACTIVE -> R.string.act_active to R.string.act_active_body
            ActivityLevel.VERY_ACTIVE -> R.string.act_very to R.string.act_very_body
        }
        ChoiceCard(stringResource(title), stringResource(body), state.activity == level) {
            onAction(GoalSetupAction.OnActivitySelect(level))
        }
    }
}

@Composable
private fun GoalStepContent(state: GoalSetupState, onAction: (GoalSetupAction) -> Unit) {
    Heading(stringResource(R.string.goal_goal_title), stringResource(R.string.goal_goal_body))
    GoalType.entries.forEach { g ->
        val title = when (g) {
            GoalType.LOSE -> R.string.goal_lose
            GoalType.MAINTAIN -> R.string.goal_maintain
            GoalType.GAIN -> R.string.goal_gain
        }
        ChoiceCard(stringResource(title), null, state.goal == g) { onAction(GoalSetupAction.OnGoalSelect(g)) }
    }
    ErrorText(state, F_TARGET)
    if (state.goal != GoalType.MAINTAIN) {
        NivalaCard(Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.goal_pace), style = MaterialTheme.typography.titleSmall)
            Text(
                stringResource(R.string.goal_pace_value, Format.kg(state.weeklyRateKg)),
                style = MaterialTheme.typography.headlineMedium,
            )
            val steps = ((state.maxRateKg - 0.25) / 0.25).toInt() - 1
            Slider(
                value = state.weeklyRateKg.toFloat(),
                onValueChange = { onAction(GoalSetupAction.OnRateChange((it * 4).toInt() / 4.0)) },
                valueRange = 0.25f..state.maxRateKg.toFloat().coerceAtLeast(0.5f),
                steps = steps.coerceAtLeast(0),
            )
            Text(stringResource(R.string.goal_pace_help), style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun PlanStep(state: GoalSetupState) {
    val t = state.targets ?: return
    Heading(stringResource(R.string.goal_plan_title), stringResource(R.string.goal_plan_body))
    NivalaCard(Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.goal_plan_daily), style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(Format.kcal(t.kcal), style = MaterialTheme.typography.displayLarge, color = MaterialTheme.colorScheme.primary)
        Text(stringResource(R.string.goal_kcal_day), style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.height(Space.lg))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            MacroStat(stringResource(R.string.macro_protein), t.proteinG, MacroColors.Protein)
            MacroStat(stringResource(R.string.macro_carbs), t.carbsG, MacroColors.Carbs)
            MacroStat(stringResource(R.string.macro_fat), t.fatG, MacroColors.Fat)
        }
    }
    NivalaCard(Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.goal_how), style = MaterialTheme.typography.titleSmall)
        Spacer(Modifier.height(Space.sm))
        Text(
            stringResource(R.string.goal_how_body, Format.kcal(t.bmr), Format.kcal(t.tdee), Format.kcal(t.kcal)),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        state.weeksToGoal?.let {
            Spacer(Modifier.height(Space.sm))
            Text(stringResource(R.string.goal_eta, it), style = MaterialTheme.typography.bodyMedium)
        }
    }
    if (t.clampedToFloor) {
        Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
            Icon(Icons.Rounded.Info, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
            Text(
                stringResource(R.string.goal_floor_note, NutritionMath.floorKcal(state.sex ?: Sex.FEMALE)),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
    Text(stringResource(R.string.goal_disclaimer), style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun MacroStat(label: String, grams: Int, color: androidx.compose.ui.graphics.Color) {
    Column {
        androidx.compose.foundation.Canvas(Modifier.size(width = 28.dp, height = 4.dp)) { drawRect(color) }
        Spacer(Modifier.height(6.dp))
        Stat(value = "$grams g", label = label)
    }
}

@Preview(showBackground = true, heightDp = 860)
@Composable
private fun GoalPlanPreview() {
    NivalaTheme {
        val base = GoalSetupState(sex = Sex.MALE, age = "32", heightFeet = "5", heightInches = "9", weightKg = "88",
            targetWeightKg = "76", step = GoalStep.PLAN)
        val profile = pk.nivala.core.domain.profile.Profile(Sex.MALE, 32, 175.0, 88.0, ActivityLevel.LIGHT,
            GoalType.LOSE, 0.5, 76.0)
        GoalSetupScreen(state = base.copy(targets = NutritionMath.targets(profile), weeksToGoal = 24), onAction = {})
    }
}

@Preview(showBackground = true, heightDp = 860)
@Composable
private fun GoalAboutPreview() {
    NivalaTheme(darkTheme = true) {
        GoalSetupScreen(state = GoalSetupState(sex = Sex.FEMALE, age = "28"), onAction = {})
    }
}
