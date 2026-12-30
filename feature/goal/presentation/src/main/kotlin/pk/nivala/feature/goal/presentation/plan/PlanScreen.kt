package pk.nivala.feature.goal.presentation.plan

import pk.nivala.core.designsystem.theme.AccentColors
import pk.nivala.core.designsystem.components.SettingsRow
import androidx.compose.material.icons.rounded.VolunteerActivism
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.BatteryAlert
import androidx.compose.material.icons.rounded.Alarm
import android.app.AlarmManager
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.compose.foundation.clickable
import android.content.Intent
import android.provider.Settings
import pk.nivala.core.domain.diary.Meal
import androidx.compose.material.icons.rounded.ReportProblem
import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material3.IconButton
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.SystemUpdate
import pk.nivala.core.domain.update.UpdateState
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.compose.viewmodel.koinViewModel
import pk.nivala.core.designsystem.components.NivalaCard
import pk.nivala.core.designsystem.components.Stat
import pk.nivala.core.designsystem.components.Stepper
import pk.nivala.core.designsystem.components.jaali
import pk.nivala.core.designsystem.theme.MacroColors
import pk.nivala.core.designsystem.theme.MealColors
import pk.nivala.core.designsystem.theme.NivalaTheme
import pk.nivala.core.designsystem.theme.Space
import pk.nivala.core.domain.profile.ActivityLevel
import pk.nivala.core.domain.profile.GoalType
import pk.nivala.core.presentation.Format
import pk.nivala.core.presentation.ObserveAsEvents
import pk.nivala.feature.goal.presentation.R
import java.util.Locale
import kotlin.math.abs

@Composable
fun PlanRoot(onEditPlan: () -> Unit, onOpenSettings: () -> Unit, viewModel: PlanViewModel = koinViewModel()) {
    PlanHost(viewModel, onEditPlan = onEditPlan, onOpenSettings = onOpenSettings) { state, onAction, snackbar ->
        PlanScreen(state = state, onAction = onAction, snackbarHostState = snackbar)
    }
}

@Composable
fun SettingsRoot(onBack: () -> Unit, viewModel: PlanViewModel = koinViewModel()) {
    PlanHost(viewModel, onEditPlan = {}, onOpenSettings = {}) { state, onAction, snackbar ->
        SettingsScreen(state = state, onAction = onAction, onBack = onBack, snackbarHostState = snackbar)
    }
}

/** File pickers, the notification permission and messages, shared by Plan and Settings. */
@Composable
private fun PlanHost(
    viewModel: PlanViewModel,
    onEditPlan: () -> Unit,
    onOpenSettings: () -> Unit,
    content: @Composable (PlanState, (PlanAction) -> Unit, SnackbarHostState) -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri: Uri? ->
        if (uri != null) viewModel.onAction(PlanAction.OnExportTargetChosen(uri.toString()))
    }
    val shareLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri: Uri? ->
        if (uri != null) viewModel.onAction(PlanAction.OnShareTargetChosen(uri.toString()))
    }
    // The reminder switch that asked for the permission, to turn on once it is granted.
    val waitingFor = remember { arrayOfNulls<PlanAction>(1) }
    val notificationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        viewModel.onAction(if (granted) waitingFor[0] ?: PlanAction.OnRemindersChange(true) else PlanAction.OnNotificationsDenied)
    }
    val onAction: (PlanAction) -> Unit = { action ->
        // Turning reminders on asks for the notification permission first (Android 13+).
        val turnsOn = (action is PlanAction.OnRemindersChange && action.enabled) || (action is PlanAction.OnMealRemindersChange && action.enabled)
        if (turnsOn) waitingFor[0] = action
        if (turnsOn && Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            viewModel.onAction(action)
        }
    }
    ObserveAsEvents(viewModel.events) { event ->
        when (event) {
            PlanEvent.OpenPlanEditor -> onEditPlan()
            PlanEvent.OpenSettings -> onOpenSettings()
            is PlanEvent.ChooseExportFile -> exportLauncher.launch(event.suggestedName)
            is PlanEvent.ChooseShareFile -> shareLauncher.launch(event.suggestedName)
            is PlanEvent.WriteExport -> scope.launch {
                // The file goes where the user chose in the system picker; nothing is uploaded.
                val ok = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openOutputStream(Uri.parse(event.uri))?.use { it.write(event.csv.toByteArray()) } != null
                    }.getOrDefault(false)
                }
                snackbar.showSnackbar(
                    when {
                        !ok -> context.getString(R.string.plan_export_failed)
                        event.kind == ExportKind.FOODS -> context.resources.getQuantityString(R.plurals.plan_share_done, event.rows, event.rows)
                        else -> context.resources.getQuantityString(R.plurals.plan_export_done, event.rows, event.rows)
                    },
                )
            }
            is PlanEvent.ShowMessage -> scope.launch { snackbar.showSnackbar(event.text.asString(context)) }
        }
    }
    content(state, onAction, snackbar)
}

@Composable
fun PlanScreen(
    state: PlanState,
    onAction: (PlanAction) -> Unit,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
) {
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = Space.navClearance),
            verticalArrangement = Arrangement.spacedBy(Space.lg),
        ) {
            item(key = "header") { Header(onSettings = { onAction(PlanAction.OnSettingsClick) }) }
            item(key = "budget") { BudgetCard(state, onAction, Modifier.padding(horizontal = Space.gutter)) }
            item(key = "how") { HowCard(state, Modifier.padding(horizontal = Space.gutter)) }
            item(key = "measured") { MeasuredCard(state, onAction, Modifier.padding(horizontal = Space.gutter)) }
            item(key = "water") { WaterGoalCard(state, onAction, Modifier.padding(horizontal = Space.gutter)) }
            item(key = "settings-link") {
                NivalaCard(Modifier.fillMaxWidth().padding(horizontal = Space.gutter), contentPadding = PaddingValues(vertical = Space.xs)) {
                    SettingsRow(
                        icon = Icons.Rounded.Settings,
                        color = MaterialTheme.colorScheme.primary,
                        title = stringResource(R.string.settings_title),
                        subtitle = stringResource(R.string.settings_link_body),
                        onClick = { onAction(PlanAction.OnSettingsClick) },
                    )
                }
            }
            item(key = "note") {
                Text(
                    stringResource(R.string.goal_disclaimer),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = Space.gutter),
                )
            }
        }
        SnackbarHost(snackbarHostState, Modifier.align(Alignment.BottomCenter).padding(start = Space.lg, end = Space.lg, bottom = Space.navClearance))
    }
}

@Composable
private fun Header(onSettings: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Row(
        Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(start = Space.gutter, end = Space.sm, top = Space.lg),
        verticalAlignment = Alignment.Top,
    ) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.plan_title), style = MaterialTheme.typography.headlineLarge,
                modifier = Modifier.semantics { heading() })
            Text(stringResource(R.string.plan_subtitle), style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
        }
        IconButton(onClick = onSettings) {
            Icon(Icons.Rounded.Settings, stringResource(R.string.settings_title), tint = scheme.primary)
        }
    }
}

@Composable
private fun BudgetCard(state: PlanState, onAction: (PlanAction) -> Unit, modifier: Modifier) {
    NivalaCard(modifier.fillMaxWidth()) {
        Text(stringResource(R.string.goal_plan_daily), style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(verticalAlignment = Alignment.Bottom) {
            Text(Format.kcal(state.budgetKcal), style = MaterialTheme.typography.displayMedium, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(Space.sm))
            Text(stringResource(R.string.goal_kcal_day), style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(bottom = Space.sm))
        }
        Spacer(Modifier.height(Space.lg))
        Row(horizontalArrangement = Arrangement.spacedBy(Space.lg)) {
            MacroStat(stringResource(R.string.macro_protein), state.proteinG, MacroColors.Protein, Modifier.weight(1f))
            MacroStat(stringResource(R.string.macro_carbs), state.carbsG, MacroColors.Carbs, Modifier.weight(1f))
            MacroStat(stringResource(R.string.macro_fat), state.fatG, MacroColors.Fat, Modifier.weight(1f))
        }
        Spacer(Modifier.height(Space.lg))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Spacer(Modifier.height(Space.lg))
        Row(horizontalArrangement = Arrangement.spacedBy(Space.lg)) {
            Stat(state.currentKg?.let { Format.kg(it) + " kg" } ?: "–", stringResource(R.string.plan_now), Modifier.weight(1f))
            Stat(state.goalKg?.let { Format.kg(it) + " kg" } ?: "–", stringResource(R.string.plan_goal), Modifier.weight(1f))
            Stat(state.bmi?.let { String.format(Locale.US, "%.1f", it) } ?: "–", stringResource(R.string.plan_bmi), Modifier.weight(1f))
        }
        Spacer(Modifier.height(Space.md))
        Text(paceText(state), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(Space.lg))
        Button(
            onClick = { onAction(PlanAction.OnEditPlanClick) },
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        ) {
            Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(Space.sm))
            Text(stringResource(R.string.plan_edit))
        }
    }
}

@Composable
private fun paceText(state: PlanState): String = when {
    state.goal == GoalType.MAINTAIN -> stringResource(R.string.plan_pace_maintain)
    state.weeksToGoal != null -> stringResource(
        if (state.goal == GoalType.LOSE) R.string.plan_pace_lose else R.string.plan_pace_gain,
        Format.kg(abs(state.weeklyKg)), state.weeksToGoal,
    )
    else -> stringResource(R.string.plan_pace_reached)
}

@Composable
private fun MacroStat(label: String, grams: Int, color: Color, modifier: Modifier) {
    Column(modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(10.dp).background(color, CircleShape))
            Spacer(Modifier.width(6.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text("$grams g", style = MaterialTheme.typography.titleLarge)
    }
}

@Composable
private fun HowCard(state: PlanState, modifier: Modifier) {
    NivalaCard(modifier.fillMaxWidth()) {
        Text(stringResource(R.string.goal_how), style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.semantics { heading() })
        Spacer(Modifier.height(Space.md))
        MathRow(stringResource(R.string.plan_math_rest), Format.kcal(state.bmr))
        MathRow(stringResource(R.string.plan_math_activity, stringResource(activityLabel(state.activity))), "× " + state.activity.multiplier)
        MathRow(
            stringResource(if (state.useMeasuredBurn && state.measuredTdee != null) R.string.plan_math_burn_measured else R.string.plan_math_burn),
            Format.kcal(state.usedTdee),
        )
        val delta = state.budgetKcal - state.usedTdee
        if (delta != 0) {
            MathRow(
                stringResource(if (delta < 0) R.string.plan_math_deficit else R.string.plan_math_surplus),
                (if (delta < 0) "− " else "+ ") + Format.kcal(abs(delta)),
            )
        }
        HorizontalDivider(Modifier.padding(vertical = Space.sm), color = MaterialTheme.colorScheme.outlineVariant)
        MathRow(stringResource(R.string.goal_plan_daily), Format.kcal(state.budgetKcal) + " kcal", strong = true)
        Spacer(Modifier.height(Space.sm))
        Text(stringResource(R.string.plan_math_note), style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (state.clampedToFloor) {
            Spacer(Modifier.height(Space.sm))
            Text(stringResource(R.string.goal_floor_note, state.budgetKcal), style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.secondary)
        }
    }
}

@Composable
private fun MathRow(label: String, value: String, strong: Boolean = false) {
    Row(Modifier.fillMaxWidth().padding(vertical = Space.xs), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = if (strong) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f))
        Text(value, style = if (strong) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun MeasuredCard(state: PlanState, onAction: (PlanAction) -> Unit, modifier: Modifier) {
    val enabled = state.measuredTdee != null
    NivalaCard(modifier.fillMaxWidth()) {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .toggleable(
                    value = state.useMeasuredBurn,
                    enabled = enabled,
                    role = Role.Switch,
                    onValueChange = { onAction(PlanAction.OnUseMeasuredBurnChange(it)) },
                ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.plan_measured_title), style = MaterialTheme.typography.titleMedium)
                Text(
                    if (state.measuredTdee != null)
                        stringResource(R.string.plan_measured_value, Format.kcal(state.measuredTdee), Format.kcal(state.formulaTdee))
                    else stringResource(R.string.plan_measured_wait, state.measuredDays),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.width(Space.md))
            Switch(checked = state.useMeasuredBurn, onCheckedChange = null, enabled = enabled)
        }
        Spacer(Modifier.height(Space.sm))
        Text(stringResource(R.string.plan_measured_help), style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun WaterGoalCard(state: PlanState, onAction: (PlanAction) -> Unit, modifier: Modifier) {
    NivalaCard(modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.plan_water_title), style = MaterialTheme.typography.titleMedium)
                Text(stringResource(R.string.plan_water_value, state.waterGoalMl / 250),
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Stepper(
                value = String.format(Locale.US, "%.2f", state.waterGoalMl / 1000.0).trimEnd('0').trimEnd('.') + " L",
                onMinus = { onAction(PlanAction.OnWaterGoalChange(-250)) },
                onPlus = { onAction(PlanAction.OnWaterGoalChange(250)) },
                minusIcon = Icons.Rounded.Remove,
                plusIcon = Icons.Rounded.Add,
                minusLabel = stringResource(R.string.plan_water_less),
                plusLabel = stringResource(R.string.plan_water_more),
            )
        }
    }
}

@Composable
internal fun SettingsCard(state: PlanState, onAction: (PlanAction) -> Unit, modifier: Modifier) {
    val r = state.reminders
    Column(modifier) {
        GroupTitle(stringResource(R.string.plan_settings_title))
        NivalaCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(vertical = Space.xs)) {
            SettingsRow(
                icon = Icons.Rounded.Translate,
                color = MacroColors.Fat,
                title = stringResource(R.string.plan_urdu_title),
                subtitle = stringResource(R.string.plan_urdu_body),
                modifier = Modifier.toggleable(value = state.showUrdu, role = Role.Switch) { onAction(PlanAction.OnShowUrduChange(it)) },
                trailing = { Switch(checked = state.showUrdu, onCheckedChange = null) },
            )
            HorizontalDivider(Modifier.padding(start = 68.dp), color = MaterialTheme.colorScheme.outlineVariant)
            SettingsRow(
                icon = Icons.Rounded.ReportProblem,
                color = AccentColors.Streak,
                title = stringResource(R.string.plan_warnings_title),
                subtitle = stringResource(R.string.plan_warnings_body),
                modifier = Modifier.toggleable(value = state.eatingWarnings, role = Role.Switch) { onAction(PlanAction.OnEatingWarningsChange(it)) },
                trailing = { Switch(checked = state.eatingWarnings, onCheckedChange = null) },
            )
            HorizontalDivider(Modifier.padding(start = 68.dp), color = MaterialTheme.colorScheme.outlineVariant)
            SettingsRow(
                icon = Icons.Rounded.NotificationsActive,
                color = AccentColors.Water,
                title = stringResource(R.string.plan_reminders_title),
                subtitle = stringResource(R.string.plan_reminders_body),
                modifier = Modifier.toggleable(value = r.enabled, role = Role.Switch) { onAction(PlanAction.OnRemindersChange(it)) },
                trailing = { Switch(checked = r.enabled, onCheckedChange = null) },
            )
            if (r.enabled) {
                Column(Modifier.padding(horizontal = Space.lg, vertical = Space.sm)) {
                    Text(stringResource(R.string.plan_reminders_every), style = MaterialTheme.typography.labelLarge)
                    Spacer(Modifier.height(Space.xs))
                    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                        val options = listOf(60, 90, 120, 180)
                        options.forEachIndexed { i, minutes ->
                            SegmentedButton(
                                selected = r.everyMinutes == minutes,
                                onClick = { onAction(PlanAction.OnReminderIntervalChange(minutes)) },
                                shape = SegmentedButtonDefaults.itemShape(i, options.size),
                                modifier = Modifier.heightIn(min = 48.dp),
                                icon = {},
                            ) { Text(if (minutes % 60 == 0) "${minutes / 60} h" else "${minutes / 60}½ h", maxLines = 1) }
                        }
                    }
                    Spacer(Modifier.height(Space.md))
                    HourRow(stringResource(R.string.plan_reminders_from), r.fromHour,
                        { onAction(PlanAction.OnReminderFromChange(-1)) }, { onAction(PlanAction.OnReminderFromChange(1)) })
                    HourRow(stringResource(R.string.plan_reminders_to), r.toHour,
                        { onAction(PlanAction.OnReminderToChange(-1)) }, { onAction(PlanAction.OnReminderToChange(1)) })
                    Text(stringResource(R.string.plan_reminders_note), style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            HorizontalDivider(Modifier.padding(start = 68.dp), color = MaterialTheme.colorScheme.outlineVariant)
            val m = state.mealReminders
            SettingsRow(
                icon = Icons.Rounded.Restaurant,
                color = MealColors.Lunch,
                title = stringResource(R.string.plan_meal_reminders_title),
                subtitle = stringResource(R.string.plan_meal_reminders_body),
                modifier = Modifier.toggleable(value = m.enabled, role = Role.Switch) { onAction(PlanAction.OnMealRemindersChange(it)) },
                trailing = { Switch(checked = m.enabled, onCheckedChange = null) },
            )
            if (m.enabled) {
                Column(Modifier.padding(horizontal = Space.lg, vertical = Space.sm)) {
                    Meal.entries.forEach { meal ->
                        val label = stringResource(mealLabel(meal))
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                            Stepper(
                                value = timeLabel(m.minuteOf(meal)),
                                onMinus = { onAction(PlanAction.OnMealTimeChange(meal, -30)) },
                                onPlus = { onAction(PlanAction.OnMealTimeChange(meal, 30)) },
                                minusIcon = Icons.Rounded.Remove,
                                plusIcon = Icons.Rounded.Add,
                                minusLabel = stringResource(R.string.plan_hour_earlier, label),
                                plusLabel = stringResource(R.string.plan_hour_later, label),
                            )
                        }
                    }
                }
            }
            HorizontalDivider(Modifier.padding(start = 68.dp), color = MaterialTheme.colorScheme.outlineVariant)
            val context = LocalContext.current
            if (Build.VERSION.SDK_INT >= 31) {
                // Read again on every return to this screen: the user may have just allowed it.
                var exact by remember { mutableStateOf(true) }
                LifecycleResumeEffect(Unit) {
                    exact = context.getSystemService(AlarmManager::class.java).canScheduleExactAlarms()
                    onPauseOrDispose {}
                }
                if (!exact) {
                    SettingsRow(
                        icon = Icons.Rounded.Alarm,
                        color = AccentColors.Water,
                        title = stringResource(R.string.plan_exact_title),
                        subtitle = stringResource(R.string.plan_exact_body),
                        modifier = Modifier.clickable {
                            context.startActivity(
                                Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.fromParts("package", context.packageName, null))
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                            )
                        },
                        trailing = {},
                    )
                    HorizontalDivider(Modifier.padding(start = 68.dp), color = MaterialTheme.colorScheme.outlineVariant)
                }
            }
            SettingsRow(
                icon = Icons.Rounded.BatteryAlert,
                color = AccentColors.Streak,
                title = stringResource(R.string.plan_battery_title),
                subtitle = stringResource(R.string.plan_battery_body),
                modifier = Modifier.clickable {
                    context.startActivity(
                        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                    )
                },
                trailing = {},
            )
        }
    }
}

@Composable
internal fun GroupTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = Space.xs, bottom = Space.sm).semantics { heading() },
    )
}

@Composable
private fun HourRow(label: String, hour: Int, onMinus: () -> Unit, onPlus: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Stepper(
            value = hourLabel(hour),
            onMinus = onMinus,
            onPlus = onPlus,
            minusIcon = Icons.Rounded.Remove,
            plusIcon = Icons.Rounded.Add,
            minusLabel = stringResource(R.string.plan_hour_earlier, label),
            plusLabel = stringResource(R.string.plan_hour_later, label),
        )
    }
}

private fun mealLabel(meal: Meal): Int = when (meal) {
    Meal.BREAKFAST -> R.string.plan_meal_breakfast
    Meal.LUNCH -> R.string.plan_meal_lunch
    Meal.SNACK -> R.string.plan_meal_snack
    Meal.DINNER -> R.string.plan_meal_dinner
}

private fun timeLabel(minute: Int): String {
    val h = minute / 60
    val mm = minute % 60
    val h12 = if (h % 12 == 0) 12 else h % 12
    return "$h12:${mm.toString().padStart(2, '0')} ${if (h < 12) "am" else "pm"}"
}

private fun hourLabel(hour: Int): String = when (val h = hour % 24) {
    0 -> "12 am"
    12 -> "12 pm"
    in 1..11 -> "$h am"
    else -> "${h - 12} pm"
}

@Composable
internal fun DataCard(state: PlanState, onAction: (PlanAction) -> Unit, modifier: Modifier) {
    Column(modifier) {
        GroupTitle(stringResource(R.string.plan_data_title))
        NivalaCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(vertical = Space.xs)) {
            SettingsRow(
                icon = Icons.Rounded.VolunteerActivism,
                color = MaterialTheme.colorScheme.primary,
                title = stringResource(R.string.plan_share_title),
                subtitle = stringResource(R.string.plan_share_body),
                onClick = { onAction(PlanAction.OnShareFoodsClick) },
            )
            HorizontalDivider(Modifier.padding(start = 68.dp), color = MaterialTheme.colorScheme.outlineVariant)
            SettingsRow(
                icon = Icons.Rounded.FileDownload,
                color = MacroColors.Fiber,
                title = stringResource(R.string.plan_export),
                subtitle = stringResource(R.string.plan_data_body),
                onClick = if (state.isExporting) null else ({ onAction(PlanAction.OnExportClick) }),
            )
            HorizontalDivider(Modifier.padding(start = 68.dp), color = MaterialTheme.colorScheme.outlineVariant)
            val update = state.update
            SettingsRow(
                icon = Icons.Rounded.SystemUpdate,
                color = MealColors.Dinner,
                title = stringResource(R.string.plan_update_title),
                subtitle = when (update) {
                    UpdateState.Checking -> stringResource(R.string.plan_update_checking)
                    UpdateState.UpToDate -> stringResource(R.string.plan_update_latest, state.appVersion)
                    is UpdateState.Available -> stringResource(R.string.plan_update_available, update.release.version.toString())
                    is UpdateState.Downloading -> stringResource(R.string.plan_update_downloading, ((update.progress ?: 0f) * 100).toInt())
                    is UpdateState.Ready -> stringResource(R.string.plan_update_ready, update.release.version.toString())
                    else -> stringResource(R.string.plan_update_version, state.appVersion)
                },
                onClick = { onAction(PlanAction.OnCheckUpdatesClick) },
            )
        }
    }
}

private fun activityLabel(level: ActivityLevel) = when (level) {
    ActivityLevel.SEDENTARY -> R.string.act_sedentary
    ActivityLevel.LIGHT -> R.string.act_light
    ActivityLevel.MODERATE -> R.string.act_moderate
    ActivityLevel.ACTIVE -> R.string.act_active
    ActivityLevel.VERY_ACTIVE -> R.string.act_very
}

@Preview(showBackground = true, heightDp = 1600)
@Composable
private fun PlanPreview() {
    NivalaTheme {
        PlanScreen(
            state = PlanState(
                isLoading = false, budgetKcal = 2150, proteinG = 120, carbsG = 272, fatG = 64, bmr = 1760,
                formulaTdee = 2425, usedTdee = 2425, weeklyKg = -0.5, currentKg = 84.2, goalKg = 72.0, bmi = 27.5,
                weeksToGoal = 25, measuredDays = 5, waterGoalMl = 2750,
            ),
            onAction = {},
        )
    }
}
