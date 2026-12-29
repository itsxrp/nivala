package pk.nivala.feature.today.presentation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Coffee
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MonitorWeight
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.ReportProblem
import pk.nivala.core.domain.nutrition.EatingWarnings
import pk.nivala.core.domain.nutrition.EatingWarnings.Warning
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import org.koin.compose.viewmodel.koinViewModel
import pk.nivala.core.designsystem.components.AccuracyBadge
import pk.nivala.core.designsystem.components.FoodTile
import pk.nivala.core.designsystem.components.IconTile
import pk.nivala.core.designsystem.components.MacroMeter
import pk.nivala.core.designsystem.components.NivalaCard
import pk.nivala.core.designsystem.components.SegmentedBar
import pk.nivala.core.designsystem.components.TickGauge
import pk.nivala.core.designsystem.theme.AccentColors
import pk.nivala.core.designsystem.theme.MacroColors
import pk.nivala.core.designsystem.theme.MealColors
import pk.nivala.core.designsystem.theme.NivalaTheme
import pk.nivala.core.designsystem.theme.Space
import pk.nivala.core.designsystem.theme.UrduStyle
import pk.nivala.core.domain.diary.Meal
import pk.nivala.core.domain.food.Accuracy
import pk.nivala.core.domain.food.Nutrients
import pk.nivala.core.presentation.Format
import pk.nivala.core.domain.nutrition.QualityReport
import pk.nivala.core.domain.nutrition.WeekBalance
import pk.nivala.core.presentation.ObserveAsEvents
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun TodayRoot(
    onOpenFoodSearch: (Meal, LocalDate) -> Unit,
    onScanLabel: (Meal, LocalDate) -> Unit,
    viewModel: TodayViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    ObserveAsEvents(viewModel.events) { event ->
        when (event) {
            is TodayEvent.OpenFoodSearch -> onOpenFoodSearch(event.meal, event.date)
            is TodayEvent.OpenScanLabel -> onScanLabel(event.meal, event.date)
            is TodayEvent.ShowUndo -> scope.launch {
                snackbar.currentSnackbarData?.dismiss()
                val result = snackbar.showSnackbar(
                    message = context.getString(R.string.today_removed, event.name),
                    actionLabel = context.getString(R.string.today_undo),
                    duration = SnackbarDuration.Long,
                )
                if (result == SnackbarResult.ActionPerformed) viewModel.onAction(TodayAction.OnUndoDelete)
            }
            is TodayEvent.ShowEdited -> scope.launch {
                snackbar.currentSnackbarData?.dismiss()
                snackbar.showSnackbar(context.getString(R.string.today_edited, event.name))
            }
            is TodayEvent.ShowMealSaved -> scope.launch {
                snackbar.currentSnackbarData?.dismiss()
                snackbar.showSnackbar(context.getString(R.string.today_meal_saved, event.name))
            }
            is TodayEvent.ShowCopied -> scope.launch {
                snackbar.currentSnackbarData?.dismiss()
                snackbar.showSnackbar(context.resources.getQuantityString(R.plurals.today_copied, event.count, event.count))
            }
        }
    }
    TodayScreen(state = state, onAction = viewModel::onAction, snackbarHostState = snackbar)
}

@Composable
fun TodayScreen(
    state: TodayState,
    onAction: (TodayAction) -> Unit,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
) {
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = Space.navClearance + 72.dp),
            verticalArrangement = Arrangement.spacedBy(Space.lg),
        ) {
            item(key = "header") { Header(state, onAction) }
            item(key = "week") { WeekStrip(state, onAction, Modifier.padding(horizontal = Space.md)) }
            item(key = "calories") { CalorieCard(state, onAction, Modifier.padding(horizontal = Space.gutter)) }
            item(key = "water") { WaterCard(state, onAction, Modifier.padding(horizontal = Space.gutter)) }
            if (state.warningsOn && state.warnings.isNotEmpty()) {
                item(key = "warnings") { WarningsCard(state.warnings, state.isToday, Modifier.padding(horizontal = Space.gutter)) }
            }
            state.quality?.takeIf { it.hasFood }?.let { q ->
                item(key = "quality") { QualityCard(q, state.calorieScore, state.isToday, Modifier.padding(horizontal = Space.gutter)) }
            }
            state.weekBalance?.takeIf { it.loggedDays > 0 }?.let { w ->
                item(key = "week_balance") { WeekBalanceCard(w, Modifier.padding(horizontal = Space.gutter)) }
            }
            items(state.meals, key = { it.meal.name }) { meal ->
                MealSection(meal, state.isToday, state.showUrdu, onAction, Modifier.padding(horizontal = Space.gutter))
            }
            item(key = "weight") { WeightCard(state, onAction, Modifier.padding(horizontal = Space.gutter)) }
        }
        Fabs(onAction, Modifier.align(Alignment.BottomEnd).navigationBarsPadding().padding(end = Space.gutter, bottom = Space.navClearance - 8.dp))
        SnackbarHost(
            snackbarHostState,
            Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = Space.navClearance + 72.dp, start = Space.lg, end = Space.lg),
        )
    }
    state.selectedEntry?.let { EntryDialog(it, onAction) }
    state.editingEntry?.let { EditEntryDialog(it, onAction) }
    if (state.isWeightDialogOpen) WeightDialog(state, onAction)
    state.savingMeal?.let { SaveMealDialog(it, onAction) }
    if (state.isDatePickerOpen) DateDialog(state.date, onAction)
}

@Composable
private fun Header(state: TodayState, onAction: (TodayAction) -> Unit) {
    Row(
        Modifier.fillMaxWidth().statusBarsPadding().padding(start = Space.gutter, end = Space.sm, top = Space.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            Modifier
                .weight(1f)
                .clickable(enabled = !state.isToday, onClickLabel = stringResource(R.string.today_jump)) { onAction(TodayAction.OnJumpToToday) },
        ) {
            Text(
                when {
                    state.isToday -> stringResource(if (state.showUrdu) R.string.today_title else R.string.today_title_en)
                    state.date == LocalDate.now().minusDays(1) -> stringResource(R.string.today_yesterday)
                    else -> state.date.format(DateTimeFormatter.ofPattern("EEE, d MMM", Locale.US))
                },
                style = MaterialTheme.typography.headlineLarge,
                modifier = Modifier.semantics { heading() },
            )
            if (!state.isToday) {
                Text(stringResource(R.string.today_jump), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            }
        }
        if (state.streakDays > 0) {
            val streak = pluralStringResource(R.plurals.today_glance_days, state.streakDays, state.streakDays)
            Row(
                Modifier
                    .background(AccentColors.Streak.copy(alpha = 0.14f), CircleShape)
                    .padding(horizontal = Space.md, vertical = 6.dp)
                    .semantics(mergeDescendants = true) { contentDescription = "$streak " },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.LocalFireDepartment, contentDescription = null, tint = AccentColors.Streak, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text(state.streakDays.toString(), style = MaterialTheme.typography.titleSmall)
            }
        }
        IconButton(onClick = { onAction(TodayAction.OnCalendarClick) }) {
            Icon(Icons.Rounded.CalendarMonth, stringResource(R.string.today_calendar), tint = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun WeekStrip(state: TodayState, onAction: (TodayAction) -> Unit, modifier: Modifier) {
    val today = LocalDate.now()
    Row(modifier.fillMaxWidth()) {
        state.week.forEach { day ->
            val selected = day.date == state.date
            val scheme = MaterialTheme.colorScheme
            val label = day.date.dayOfWeek.getDisplayName(TextStyle.NARROW, Locale.US)
            Column(
                Modifier
                    .weight(1f)
                    .selectable(selected = selected, enabled = !day.isFuture, role = Role.Tab) { onAction(TodayAction.OnDateSelect(day.date)) }
                    .semantics { contentDescription = day.date.format(DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.US)) }
                    .padding(vertical = Space.xs),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    label,
                    style = MaterialTheme.typography.labelLarge,
                    color = when {
                        selected || day.date == today -> scheme.primary
                        day.isFuture -> scheme.onSurfaceVariant.copy(alpha = 0.5f)
                        else -> scheme.onSurfaceVariant
                    },
                )
                Spacer(Modifier.height(Space.xs))
                Box(
                    Modifier
                        .size(44.dp)
                        .background(if (selected) scheme.primary else Color.Transparent, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        day.date.dayOfMonth.toString(),
                        style = MaterialTheme.typography.titleLarge,
                        color = when {
                            selected -> scheme.onPrimary
                            day.isFuture -> scheme.onSurface.copy(alpha = 0.35f)
                            else -> scheme.onSurface
                        },
                    )
                }
                Spacer(Modifier.height(4.dp))
                Box(
                    Modifier.size(5.dp).background(if (day.hasLog && !selected) scheme.primary else Color.Transparent, CircleShape),
                )
            }
        }
    }
}

@Composable
private fun CalorieCard(state: TodayState, onAction: (TodayAction) -> Unit, modifier: Modifier) {
    val scheme = MaterialTheme.colorScheme
    val eaten = state.eaten.kcal.roundToInt()
    val left = state.remainingKcal
    val fraction = if (state.goalKcal > 0) eaten.toFloat() / state.goalKcal else 0f
    val a11y = stringResource(R.string.today_ring_a11y, Format.kcal(eaten), Format.kcal(state.goalKcal))
    NivalaCard(modifier.fillMaxWidth(), contentPadding = PaddingValues(start = Space.xl, end = Space.xl, top = Space.lg, bottom = Space.xs)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TickGauge(
                fraction = fraction,
                color = scheme.primary,
                overColor = scheme.error,
                modifier = Modifier.weight(1.25f).semantics { contentDescription = a11y },
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Spacer(Modifier.height(Space.md))
                    Text(Format.kcal(eaten), style = MaterialTheme.typography.displaySmall, color = scheme.primary)
                    Text(
                        stringResource(R.string.today_calories).uppercase(Locale.US),
                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.12.em),
                        color = scheme.onSurfaceVariant,
                    )
                    Text(
                        if (left >= 0) stringResource(R.string.today_goal_left, Format.kcal(state.goalKcal), Format.kcal(left))
                        else stringResource(R.string.today_goal_over, Format.kcal(state.goalKcal), Format.kcal(abs(left))),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (left >= 0) scheme.onSurfaceVariant else scheme.error,
                        maxLines = 2,
                    )
                }
            }
            Spacer(Modifier.width(Space.md))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Space.md)) {
                if (state.maintenanceKcal > 0) {
                    SideStat("≈", null, scheme.primary, Format.kcal(state.maintenanceKcal), stringResource(R.string.today_maintenance))
                    // Planned: fixed by the plan. Actual: burn minus what was eaten. Never carried to another day.
                    val planned = state.plannedDeficitKcal
                    if (planned > 0) SideStat(null, Icons.AutoMirrored.Rounded.TrendingDown, scheme.primary, Format.kcal(planned), stringResource(R.string.today_planned_deficit))
                    else if (planned < 0) SideStat(null, Icons.AutoMirrored.Rounded.TrendingUp, MacroColors.Fiber, Format.kcal(-planned), stringResource(R.string.today_planned_surplus))
                    if (state.eaten.kcal > 0) {
                        val actual = state.actualDeficitKcal
                        SideStat(
                            "Δ", null, if (actual >= 0) MacroColors.Fiber else scheme.error, Format.kcal(abs(actual)),
                            stringResource(
                                when {
                                    actual >= 0 && state.isToday -> R.string.today_actual_deficit_so_far
                                    actual >= 0 -> R.string.today_actual_deficit
                                    else -> R.string.today_actual_surplus
                                },
                            ),
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(Space.md))
        Row(horizontalArrangement = Arrangement.spacedBy(Space.xl)) {
            MacroCell(R.string.macro_protein, state.eaten.proteinG, state.goalProtein, MacroColors.Protein, Modifier.weight(1f))
            MacroCell(R.string.macro_carbs, state.eaten.carbsG, state.goalCarbs, MacroColors.Carbs, Modifier.weight(1f))
        }
        Spacer(Modifier.height(Space.lg))
        Row(horizontalArrangement = Arrangement.spacedBy(Space.xl)) {
            MacroCell(R.string.macro_fat, state.eaten.fatG, state.goalFat, MacroColors.Fat, Modifier.weight(1f))
            MacroCell(R.string.macro_fiber, state.eaten.fiberG ?: 0.0, state.goalFiber, MacroColors.Fiber, Modifier.weight(1f))
        }
        Spacer(Modifier.height(Space.md))
        HorizontalDivider(color = scheme.outlineVariant)
        Row(
            Modifier
                .fillMaxWidth()
                .clickable(onClickLabel = stringResource(if (state.showDetails) R.string.today_view_less else R.string.today_view_more)) {
                    onAction(TodayAction.OnToggleDetails)
                }
                .heightIn(min = 52.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                stringResource(if (state.showDetails) R.string.today_view_less else R.string.today_view_more),
                style = MaterialTheme.typography.bodyLarge,
                color = scheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            Icon(
                if (state.showDetails) Icons.Rounded.KeyboardArrowDown else Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = scheme.onSurfaceVariant,
            )
        }
        AnimatedVisibility(state.showDetails, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
            Details(state)
        }
    }
}

/** "Watch out": a fried, sweet or salty food too often, or a day over a limit. At most four, worst first. */
@Composable
private fun WarningsCard(warnings: List<Warning>, isToday: Boolean, modifier: Modifier) {
    val scheme = MaterialTheme.colorScheme
    NivalaCard(modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconTile(Icons.Rounded.ReportProblem, AccentColors.Streak, size = 44.dp)
            Spacer(Modifier.width(Space.md))
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.today_warn_title), style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
                Text(
                    stringResource(if (isToday) R.string.today_warn_sub_today else R.string.today_warn_sub),
                    style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant,
                )
            }
        }
        warnings.take(4).forEach { w ->
            Row(Modifier.padding(top = Space.md), verticalAlignment = Alignment.Top) {
                Box(
                    Modifier.padding(top = 7.dp).size(8.dp)
                        .background(if (w.isToday()) AccentColors.Streak else MacroColors.Carbs, CircleShape),
                )
                Spacer(Modifier.width(Space.md))
                Text(warningText(w), style = MaterialTheme.typography.bodyMedium)
            }
        }
        Spacer(Modifier.height(Space.md))
        Text(stringResource(R.string.today_warn_how), style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
    }
}

private fun Warning.isToday() = this is Warning.OverLimitToday || this is Warning.RepeatedToday || this is Warning.ManyTreatsToday

@Composable
private fun warningText(w: Warning): String = when (w) {
    is Warning.OverLimitToday -> stringResource(
        when (w.nutrient) {
            EatingWarnings.Nutrient.ADDED_SUGAR -> R.string.today_warn_over_sugar
            EatingWarnings.Nutrient.SAT_FAT -> R.string.today_warn_over_sat_fat
            EatingWarnings.Nutrient.SODIUM -> R.string.today_warn_over_salt
        },
        w.percent, w.topFood,
    )
    is Warning.RepeatedToday -> stringResource(R.string.today_warn_repeat_today, w.name, w.times, reasonText(w.reason))
    is Warning.ManyTreatsToday -> stringResource(R.string.today_warn_many_today, w.count, w.names.joinToString(", "))
    is Warning.RepeatedThisWeek -> stringResource(R.string.today_warn_repeat_week, w.name, w.times, w.days, reasonText(w.reason))
    is Warning.OverLimitDays -> stringResource(
        when (w.nutrient) {
            EatingWarnings.Nutrient.ADDED_SUGAR -> R.string.today_warn_days_sugar
            EatingWarnings.Nutrient.SAT_FAT -> R.string.today_warn_days_sat_fat
            EatingWarnings.Nutrient.SODIUM -> R.string.today_warn_days_salt
        },
        w.days,
    )
    is Warning.ManyTreatsThisWeek -> stringResource(R.string.today_warn_many_week, w.count)
}

@Composable
private fun reasonText(r: EatingWarnings.Reason): String = stringResource(
    when (r) {
        EatingWarnings.Reason.FRIED -> R.string.today_warn_reason_fried
        EatingWarnings.Reason.FATTY -> R.string.today_warn_reason_fatty
        EatingWarnings.Reason.SUGARY -> R.string.today_warn_reason_sugary
        EatingWarnings.Reason.SALTY -> R.string.today_warn_reason_salty
    },
)

/** Nutrition quality: what the calories were made of, scored apart from the calorie number. */
@Composable
private fun QualityCard(q: QualityReport, calorieScore: Int?, isToday: Boolean, modifier: Modifier) {
    val scheme = MaterialTheme.colorScheme
    NivalaCard(modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconTile(Icons.Rounded.Spa, MacroColors.Fiber, size = 44.dp)
            Spacer(Modifier.width(Space.md))
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.today_quality), style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
                Text(
                    stringResource(if (isToday) R.string.today_quality_sub_today else R.string.today_quality_sub),
                    style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.height(Space.md))
        Row(horizontalArrangement = Arrangement.spacedBy(Space.md)) {
            ScoreTile(calorieScore, stringResource(R.string.today_score_calories), Modifier.weight(1f))
            ScoreTile(q.score, stringResource(R.string.today_score_quality), Modifier.weight(1f))
        }
        Spacer(Modifier.height(Space.lg))
        Row(horizontalArrangement = Arrangement.spacedBy(Space.xl)) {
            val fibreLeft = q.fibre.target - q.fibre.value
            MacroMeter(
                label = stringResource(R.string.macro_fiber),
                value = "${Format.grams(q.fibre.value)} g",
                detail = if (fibreLeft > 0) stringResource(R.string.today_quality_to_go, Format.grams(fibreLeft))
                else stringResource(R.string.today_quality_goal_met),
                fraction = q.fibre.progress.toFloat(), color = MacroColors.Fiber, modifier = Modifier.weight(1f),
            )
            LimitMeter(R.string.today_added_sugar, q.addedSugar.value, q.addedSugar.limit, "g", q.addedSugar.percentOfKcal,
                q.addedSugar.isOver, MacroColors.Carbs, Modifier.weight(1f))
        }
        Spacer(Modifier.height(Space.lg))
        Row(horizontalArrangement = Arrangement.spacedBy(Space.xl)) {
            LimitMeter(R.string.today_sat_fat, q.saturatedFat.value, q.saturatedFat.limit, "g", q.saturatedFat.percentOfKcal,
                q.saturatedFat.isOver, MacroColors.Fat, Modifier.weight(1f))
            LimitMeter(R.string.today_sodium, q.sodium.value, q.sodium.limit, "mg", null,
                q.sodium.isOver, AccentColors.Streak, Modifier.weight(1f))
        }
        q.proteinPerKg?.let {
            Spacer(Modifier.height(Space.md))
            Text(
                stringResource(R.string.today_protein_per_kg, String.format(Locale.US, "%.1f", it)),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        Spacer(Modifier.height(Space.sm))
        Text(stringResource(R.string.today_quality_how), style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
        if (q.isPartial) {
            Row(Modifier.padding(top = Space.sm)) {
                Icon(Icons.Rounded.Info, contentDescription = null, tint = MealColors.Breakfast, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(Space.sm))
                Text(stringResource(R.string.today_quality_partial), style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun ScoreTile(score: Int?, label: String, modifier: Modifier) {
    val color = when {
        score == null -> MaterialTheme.colorScheme.onSurfaceVariant
        score >= 80 -> MacroColors.Fiber
        score >= 50 -> MacroColors.Carbs
        else -> MaterialTheme.colorScheme.error
    }
    Column(
        modifier
            .background(color.copy(alpha = 0.12f), RoundedCornerShape(16.dp))
            .padding(horizontal = Space.md, vertical = Space.sm)
            .semantics(mergeDescendants = true) {},
    ) {
        Text(score?.toString() ?: "–", style = MaterialTheme.typography.headlineSmall, color = color, fontWeight = FontWeight.Bold)
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun LimitMeter(label: Int, value: Double, limit: Double, unit: String, percent: Double?, isOver: Boolean, color: Color, modifier: Modifier) {
    val number = if (unit == "mg") Format.kcal(value) else Format.grams(value)
    val max = if (unit == "mg") Format.kcal(limit) else Format.grams(limit)
    MacroMeter(
        label = stringResource(label),
        value = "$number $unit",
        detail = if (percent != null) stringResource(R.string.today_limit_pct, max, unit, percent.roundToInt())
        else stringResource(R.string.today_limit, max, unit),
        fraction = (value / limit).toFloat(),
        color = if (isOver) MaterialTheme.colorScheme.error else color,
        modifier = modifier,
    )
}

/** C: the week's estimated energy balance over logged days. The daily budget is never changed by it. */
@Composable
private fun WeekBalanceCard(w: WeekBalance, modifier: Modifier) {
    val scheme = MaterialTheme.colorScheme
    val deficit = w.actualDeficitKcal >= 0
    NivalaCard(modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconTile(Icons.Rounded.DateRange, scheme.primary, size = 44.dp)
            Spacer(Modifier.width(Space.md))
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.today_week_title), style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
                Text(
                    pluralStringResource(R.plurals.today_week_days, w.loggedDays, w.loggedDays),
                    style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.height(Space.md))
        Row(horizontalArrangement = Arrangement.spacedBy(Space.xl)) {
            Column(Modifier.weight(1f)) {
                Text(Format.kcal(abs(w.actualDeficitKcal)), style = MaterialTheme.typography.titleLarge,
                    color = if (deficit) MacroColors.Fiber else scheme.error)
                Text(stringResource(if (deficit) R.string.today_week_actual_deficit else R.string.today_week_actual_surplus),
                    style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
            }
            Column(Modifier.weight(1f)) {
                Text(Format.kcal(w.plannedDeficitKcal), style = MaterialTheme.typography.titleLarge)
                Text(stringResource(R.string.today_week_planned), style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
            }
        }
        Spacer(Modifier.height(Space.sm))
        Text(
            stringResource(R.string.today_week_kg, String.format(Locale.US, "%.2f", abs(w.estimatedKg)),
                stringResource(if (deficit) R.string.today_week_lost else R.string.today_week_gained)),
            style = MaterialTheme.typography.bodyMedium,
        )
        Spacer(Modifier.height(Space.sm))
        HorizontalDivider(color = scheme.outlineVariant)
        Spacer(Modifier.height(Space.sm))
        DetailLine(stringResource(R.string.today_week_budget), Format.kcal(w.weeklyBudgetKcal))
        DetailLine(
            stringResource(if (w.weeklyBudgetLeftKcal >= 0) R.string.today_week_budget_left else R.string.today_week_budget_over),
            Format.kcal(abs(w.weeklyBudgetLeftKcal)),
        )
        Text(stringResource(R.string.today_week_fixed), style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant,
            modifier = Modifier.padding(top = Space.xs))
        if (w.incompleteDays > 0) {
            Row(Modifier.padding(top = Space.sm)) {
                Icon(Icons.Rounded.Info, contentDescription = null, tint = MealColors.Breakfast, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(Space.sm))
                Text(pluralStringResource(R.plurals.today_week_incomplete, w.incompleteDays, w.incompleteDays),
                    style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun SideStat(symbol: String?, icon: ImageVector?, color: Color, value: String, label: String) {
    Row(verticalAlignment = Alignment.Top, modifier = Modifier.semantics(mergeDescendants = true) {}) {
        Box(Modifier.width(24.dp).padding(top = 2.dp), contentAlignment = Alignment.Center) {
            if (icon != null) Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
            else Text(symbol.orEmpty(), style = MaterialTheme.typography.titleLarge, color = color, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.width(6.dp))
        Column {
            Text(value, style = MaterialTheme.typography.titleLarge)
            Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun MacroCell(label: Int, eaten: Double, goal: Int, color: Color, modifier: Modifier) {
    val left = goal - eaten
    MacroMeter(
        label = stringResource(label),
        value = Format.grams(eaten),
        detail = when {
            goal <= 0 -> ""
            left >= 0 -> stringResource(R.string.today_g_left, Format.grams(left))
            else -> stringResource(R.string.today_g_over, Format.grams(-left))
        },
        fraction = if (goal > 0) (eaten / goal).toFloat() else 0f,
        color = color,
        modifier = modifier,
    )
}

/** "View more": the rest of the label, where today's calories came from, and how sure we are. */
@Composable
private fun Details(state: TodayState) {
    val e = state.eaten
    Column(Modifier.padding(bottom = Space.lg), verticalArrangement = Arrangement.spacedBy(Space.sm)) {
        DetailLine(stringResource(R.string.today_sugar), e.sugarG?.let { "${Format.grams(it)} g" } ?: "–")
        DetailLine(stringResource(R.string.today_sat_fat), e.saturatedFatG?.let { "${Format.grams(it)} g" } ?: "–")
        DetailLine(stringResource(R.string.today_sodium), e.sodiumMg?.let { "${Format.kcal(it)} mg" } ?: "–")
        Spacer(Modifier.height(Space.xs))
        Text(stringResource(R.string.today_by_meal), style = MaterialTheme.typography.titleSmall)
        state.meals.forEach { meal ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(10.dp).background(MealColors.of(meal.meal), CircleShape))
                Spacer(Modifier.width(Space.sm))
                Text(stringResource(mealName(meal.meal)), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                Text(stringResource(R.string.today_kcal, Format.kcal(meal.kcal)), style = MaterialTheme.typography.bodyMedium)
            }
        }
        if (state.estimatedShare >= 0.3) {
            Row(Modifier.padding(top = Space.sm)) {
                Icon(Icons.Rounded.Info, contentDescription = null, tint = MealColors.Breakfast, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(Space.sm))
                Text(
                    stringResource(R.string.today_estimate_note, (state.estimatedShare * 100).roundToInt()),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun DetailLine(label: String, value: String) {
    Row {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
        Text(value, style = MaterialTheme.typography.bodyMedium)
    }
}

internal fun mealName(meal: Meal) = when (meal) {
    Meal.BREAKFAST -> R.string.meal_breakfast
    Meal.LUNCH -> R.string.meal_lunch
    Meal.SNACK -> R.string.meal_snack
    Meal.DINNER -> R.string.meal_dinner
}

private fun mealUrdu(meal: Meal) = when (meal) {
    Meal.BREAKFAST -> R.string.meal_breakfast_ur
    Meal.LUNCH -> R.string.meal_lunch_ur
    Meal.SNACK -> R.string.meal_snack_ur
    Meal.DINNER -> R.string.meal_dinner_ur
}

private fun mealIcon(meal: Meal): ImageVector = when (meal) {
    Meal.BREAKFAST -> Icons.Rounded.WbTwilight
    Meal.LUNCH -> Icons.Rounded.LightMode
    Meal.SNACK -> Icons.Rounded.Coffee
    Meal.DINNER -> Icons.Rounded.DarkMode
}

@Composable
private fun MealSection(meal: MealUi, isToday: Boolean, showUrdu: Boolean, onAction: (TodayAction) -> Unit, modifier: Modifier) {
    val name = stringResource(mealName(meal.meal))
    val color = MealColors.of(meal.meal)
    Column(modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconTile(mealIcon(meal.meal), color, size = 48.dp)
            Spacer(Modifier.width(Space.md))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(name, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.semantics { heading() })
                    if (showUrdu) {
                        Spacer(Modifier.width(Space.sm))
                        Text(stringResource(mealUrdu(meal.meal)), style = UrduStyle, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                if (meal.entries.isNotEmpty()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(R.string.today_kcal, Format.kcal(meal.kcal)), style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(Space.sm))
                        Text(
                            stringResource(R.string.today_meal_macros, meal.proteinG, meal.carbsG, meal.fatG),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    Text(
                        if (meal.targetKcal > 0) stringResource(R.string.today_meal_aim, Format.kcal(meal.targetKcal))
                        else stringResource(R.string.today_meal_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (meal.entries.isEmpty() && meal.previousDayKcal > 0) {
                IconButton(onClick = { onAction(TodayAction.OnRepeatPreviousDay(meal.meal)) }) {
                    Icon(
                        Icons.Rounded.Replay,
                        stringResource(if (isToday) R.string.today_repeat_yesterday else R.string.today_repeat_previous, Format.kcal(meal.previousDayKcal)),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (meal.entries.isNotEmpty()) {
                IconButton(onClick = { onAction(TodayAction.OnSaveMealClick(meal.meal)) }) {
                    Icon(Icons.Rounded.BookmarkAdd, stringResource(R.string.today_save_meal, name), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            IconButton(onClick = { onAction(TodayAction.OnAddFoodClick(meal.meal)) }) {
                Icon(Icons.Rounded.Add, stringResource(R.string.today_add_to, name), tint = MaterialTheme.colorScheme.primary)
            }
        }
        if (meal.entries.isNotEmpty()) {
            Spacer(Modifier.height(Space.md))
            NivalaCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(vertical = Space.xs)) {
                meal.entries.forEachIndexed { i, entry ->
                    if (i > 0) HorizontalDivider(Modifier.padding(start = 96.dp), color = MaterialTheme.colorScheme.outlineVariant)
                    EntryRow(entry) { onAction(TodayAction.OnEntryClick(entry)) }
                }
            }
        }
    }
}

@Composable
private fun EntryRow(entry: EntryUi, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = Space.lg, vertical = Space.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(64.dp)) {
            FoodTile(entry.emoji, size = 56.dp)
            if (entry.time.isNotEmpty()) {
                Spacer(Modifier.height(4.dp))
                Text(entry.time, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            }
        }
        Spacer(Modifier.width(Space.md))
        Column(Modifier.weight(1f)) {
            Text(entry.name, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.today_kcal, Format.kcal(entry.kcal)), style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary)
                Text(
                    " · " + (entry.grams?.let { "$it g" } ?: entry.portion),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (entry.accuracy == Accuracy.ESTIMATED) {
                    Spacer(Modifier.width(Space.sm))
                    AccuracyBadge(entry.accuracy)
                }
            }
            Text(
                stringResource(R.string.today_entry_macros, Format.grams(entry.proteinG), Format.grams(entry.carbsG), Format.grams(entry.fatG)),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun WaterCard(state: TodayState, onAction: (TodayAction) -> Unit, modifier: Modifier) {
    val water = AccentColors.Water
    val glasses = state.waterMl / 250
    val goalGlasses = (state.waterGoalMl / 250).coerceAtLeast(1)
    val done = state.waterMl >= state.waterGoalMl
    NivalaCard(modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconTile(Icons.Rounded.WaterDrop, water, size = 44.dp)
            Spacer(Modifier.width(Space.md))
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.today_water), style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
                Text(
                    stringResource(R.string.today_water_litres, Format.litres(state.waterMl), Format.litres(state.waterGoalMl)),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (done) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = water)
                Spacer(Modifier.width(Space.xs))
                Text(stringResource(R.string.today_water_done), style = MaterialTheme.typography.labelLarge)
            } else {
                Text("$glasses/$goalGlasses", style = MaterialTheme.typography.titleLarge)
            }
        }
        Spacer(Modifier.height(Space.md))
        SegmentedBar(state.waterMl.toFloat() / state.waterGoalMl.coerceAtLeast(1), water, segments = goalGlasses.coerceIn(4, 16))
        Spacer(Modifier.height(Space.md))
        Row(horizontalArrangement = Arrangement.spacedBy(Space.sm), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { onAction(TodayAction.OnWaterChange(-250)) }, enabled = state.waterMl > 0) {
                Icon(Icons.Rounded.Remove, stringResource(R.string.today_water_less))
            }
            FilledTonalButton(onClick = { onAction(TodayAction.OnWaterChange(250)) }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                Text(stringResource(R.string.today_water_glass), maxLines = 1)
            }
            FilledTonalButton(onClick = { onAction(TodayAction.OnWaterChange(500)) }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                Text(stringResource(R.string.today_water_bottle), maxLines = 1)
            }
        }
        Text(
            if (state.remindersOn) stringResource(R.string.today_water_reminders_on, Format.interval(state.reminderEveryMinutes))
            else stringResource(R.string.today_water_reminders_off),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = Space.xs),
        )
    }
}

@Composable
private fun WeightCard(state: TodayState, onAction: (TodayAction) -> Unit, modifier: Modifier) {
    NivalaCard(modifier.fillMaxWidth(), onClick = { onAction(TodayAction.OnWeighInClick) }) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconTile(Icons.Rounded.MonitorWeight, MacroColors.Fiber, size = 44.dp)
            Spacer(Modifier.width(Space.md))
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.today_weight), style = MaterialTheme.typography.titleMedium)
                Text(
                    state.latestWeightKg?.let { stringResource(R.string.today_weight_latest, Format.kg(it)) }
                        ?: stringResource(R.string.today_weight_none),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                stringResource(if (state.weighedToday) R.string.today_weight_update else R.string.today_weight_log),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
private fun Fabs(onAction: (TodayAction) -> Unit, modifier: Modifier) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(Space.md), verticalAlignment = Alignment.CenterVertically) {
        SmallFloatingActionButton(
            onClick = { onAction(TodayAction.OnFabScanClick) },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = Color.White,
            shape = CircleShape,
            modifier = Modifier.size(48.dp),
        ) {
            Icon(Icons.Rounded.PhotoCamera, stringResource(R.string.today_scan_pack))
        }
        FloatingActionButton(
            onClick = { onAction(TodayAction.OnFabAddClick) },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = Color.White,
            shape = CircleShape,
            modifier = Modifier.size(60.dp),
        ) {
            Icon(Icons.Rounded.Add, stringResource(R.string.today_add_food), modifier = Modifier.size(32.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DateDialog(date: LocalDate, onAction: (TodayAction) -> Unit) {
    val todayMillis = LocalDate.now().atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
    val picker = rememberDatePickerState(
        initialSelectedDateMillis = date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
        selectableDates = object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long) = utcTimeMillis <= todayMillis
        },
    )
    DatePickerDialog(
        onDismissRequest = { onAction(TodayAction.OnCalendarDismiss) },
        confirmButton = {
            TextButton(onClick = {
                picker.selectedDateMillis?.let { ms ->
                    onAction(TodayAction.OnDateSelect(Instant.ofEpochMilli(ms).atZone(ZoneOffset.UTC).toLocalDate()))
                } ?: onAction(TodayAction.OnCalendarDismiss)
            }) { Text(stringResource(R.string.today_go)) }
        },
        dismissButton = { TextButton(onClick = { onAction(TodayAction.OnCalendarDismiss) }) { Text(stringResource(R.string.today_cancel)) } },
    ) {
        DatePicker(picker)
    }
}

@Composable
private fun EntryDialog(entry: EntryUi, onAction: (TodayAction) -> Unit) {
    AlertDialog(
        onDismissRequest = { onAction(TodayAction.OnEntryDismiss) },
        icon = { FoodTile(entry.emoji) },
        title = { Text(entry.name) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(Space.sm)) {
                Text(entry.portion, style = MaterialTheme.typography.bodyMedium)
                Text(
                    stringResource(
                        R.string.today_entry_detail,
                        Format.kcal(entry.kcal), Format.grams(entry.proteinG), Format.grams(entry.carbsG), Format.grams(entry.fatG),
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                )
                AccuracyBadge(entry.accuracy)
            }
        },
        confirmButton = {
            Row {
                TextButton(onClick = { onAction(TodayAction.OnEntryDismiss) }) { Text(stringResource(R.string.today_close)) }
                FilledTonalButton(onClick = { onAction(TodayAction.OnEditEntryClick(entry.id)) }) {
                    Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(Space.xs))
                    Text(stringResource(R.string.today_edit))
                }
            }
        },
        dismissButton = {
            TextButton(onClick = { onAction(TodayAction.OnDeleteEntry(entry.id)) }) {
                Text(stringResource(R.string.today_delete), color = MaterialTheme.colorScheme.error)
            }
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EditEntryDialog(form: EntryEditUi, onAction: (TodayAction) -> Unit) {
    AlertDialog(
        onDismissRequest = { onAction(TodayAction.OnEditDismiss) },
        title = { Text(stringResource(R.string.today_edit_title, form.name)) },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(Space.sm),
            ) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(Space.xs)) {
                    Meal.entries.forEach { meal ->
                        FilterChip(
                            selected = form.meal == meal,
                            onClick = { onAction(TodayAction.OnEditMealChange(meal)) },
                            label = { Text(stringResource(mealName(meal))) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MealColors.of(meal).copy(alpha = 0.22f),
                            ),
                        )
                    }
                }
                form.grams?.let { grams ->
                    NumberField(grams, R.string.today_edit_grams, { onAction(TodayAction.OnEditGramsChange(it)) })
                    Text(
                        stringResource(R.string.today_edit_scale_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                NumberField(form.kcal, R.string.today_edit_kcal, { onAction(TodayAction.OnEditKcalChange(it)) })
                Row(horizontalArrangement = Arrangement.spacedBy(Space.xs)) {
                    NumberField(form.protein, R.string.today_edit_protein, { onAction(TodayAction.OnEditProteinChange(it)) }, Modifier.weight(1f))
                    NumberField(form.carbs, R.string.today_edit_carbs, { onAction(TodayAction.OnEditCarbsChange(it)) }, Modifier.weight(1f))
                    NumberField(form.fat, R.string.today_edit_fat, { onAction(TodayAction.OnEditFatChange(it)) }, Modifier.weight(1f))
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onAction(TodayAction.OnSaveEntryEdit) }, enabled = form.isValid) {
                Text(stringResource(R.string.today_save))
            }
        },
        dismissButton = {
            TextButton(onClick = { onAction(TodayAction.OnEditDismiss) }) { Text(stringResource(R.string.today_cancel)) }
        },
    )
}

@Composable
private fun NumberField(value: String, label: Int, onChange: (String) -> Unit, modifier: Modifier = Modifier) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(stringResource(label), maxLines = 1, overflow = TextOverflow.Ellipsis) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = modifier.fillMaxWidth(),
    )
}

@Composable
private fun SaveMealDialog(form: SaveMealUi, onAction: (TodayAction) -> Unit) {
    AlertDialog(
        onDismissRequest = { onAction(TodayAction.OnSaveMealDismiss) },
        icon = { Icon(Icons.Rounded.BookmarkAdd, contentDescription = null) },
        title = { Text(stringResource(R.string.today_save_meal_title)) },
        text = {
            Column {
                Text(
                    pluralStringResource(R.plurals.today_save_meal_body, form.itemCount, form.itemCount, Format.kcal(form.kcal)),
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(Space.md))
                OutlinedTextField(
                    value = form.name,
                    onValueChange = { onAction(TodayAction.OnSaveMealNameChange(it)) },
                    label = { Text(stringResource(R.string.today_save_meal_name)) },
                    singleLine = true,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onAction(TodayAction.OnSaveMealConfirm) }, enabled = form.name.isNotBlank()) {
                Text(stringResource(R.string.today_save))
            }
        },
        dismissButton = { TextButton(onClick = { onAction(TodayAction.OnSaveMealDismiss) }) { Text(stringResource(R.string.today_cancel)) } },
    )
}

@Composable
private fun WeightDialog(state: TodayState, onAction: (TodayAction) -> Unit) {
    AlertDialog(
        onDismissRequest = { onAction(TodayAction.OnWeightDismiss) },
        title = { Text(stringResource(R.string.today_weight_dialog)) },
        text = {
            Column {
                Text(stringResource(R.string.today_weight_tip), style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(Space.md))
                OutlinedTextField(
                    value = state.weightInput,
                    onValueChange = { onAction(TodayAction.OnWeightInputChange(it)) },
                    suffix = { Text("kg") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onAction(TodayAction.OnSaveWeight) },
                enabled = state.weightInput.toDoubleOrNull()?.let { it in 30.0..300.0 } == true,
            ) { Text(stringResource(R.string.today_save)) }
        },
        dismissButton = {
            TextButton(onClick = { onAction(TodayAction.OnWeightDismiss) }) { Text(stringResource(R.string.today_cancel)) }
        },
    )
}

@Preview(showBackground = true, heightDp = 1800, backgroundColor = 0xFF0B0B0D)
@Composable
private fun TodayPreview() {
    val monday = LocalDate.now().with(DayOfWeek.MONDAY)
    NivalaTheme(darkTheme = true) {
        TodayScreen(
            state = TodayState(
                goalKcal = 1990, goalProtein = 120, goalCarbs = 220, goalFat = 60, goalFiber = 28, maintenanceKcal = 2490,
                eaten = Nutrients(kcal = 1240.0, proteinG = 52.0, carbsG = 150.0, fatG = 44.0, fiberG = 11.0),
                week = (0L..6L).map { DayUi(monday.plusDays(it), it < 3, monday.plusDays(it) > LocalDate.now()) },
                meals = listOf(
                    MealUi(Meal.BREAKFAST, 476, listOf(
                        EntryUi(1, "Paratha", "1 paratha (95 g)", 335, 6.0, 40.0, 17.0, Accuracy.ESTIMATED, "8:10 am", "🫓", 95),
                        EntryUi(2, "Doodh patti chai", "1 cup", 141, 5.0, 17.0, 6.0, Accuracy.ESTIMATED, "8:12 am", "☕", 200),
                    ), proteinG = 11, carbsG = 57, fatG = 23),
                    MealUi(Meal.LUNCH, 695, listOf(EntryUi(3, "Chicken biryani", "1 plate (350 g)", 695, 30.0, 85.0, 25.0, Accuracy.ESTIMATED, "2:36 pm", "🍚", 350)),
                        proteinG = 30, carbsG = 85, fatG = 25),
                    MealUi(Meal.SNACK, 0, emptyList(), targetKcal = 200),
                    MealUi(Meal.DINNER, 0, emptyList(), targetKcal = 600),
                ),
                streakDays = 4, waterMl = 1250, latestWeightKg = 86.4, isLoading = false,
            ),
            onAction = {},
        )
    }
}
