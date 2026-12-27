package pk.nivala.feature.today.presentation

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Coffee
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import pk.nivala.core.designsystem.theme.AccentColors
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.MonitorWeight
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import org.koin.compose.viewmodel.koinViewModel
import pk.nivala.core.designsystem.components.AccuracyBadge
import pk.nivala.core.designsystem.components.MacroBar
import pk.nivala.core.designsystem.components.NivalaCard
import pk.nivala.core.designsystem.components.RingSegment
import pk.nivala.core.designsystem.components.Stat
import pk.nivala.core.designsystem.components.ThaalRing
import pk.nivala.core.designsystem.components.jaali
import pk.nivala.core.designsystem.theme.MacroColors
import pk.nivala.core.designsystem.theme.MealColors
import pk.nivala.core.designsystem.theme.NivalaTheme
import pk.nivala.core.designsystem.theme.Space
import pk.nivala.core.designsystem.theme.UrduStyle
import pk.nivala.core.domain.diary.Meal
import pk.nivala.core.domain.food.Accuracy
import pk.nivala.core.domain.food.Nutrients
import pk.nivala.core.presentation.Format
import pk.nivala.core.presentation.ObserveAsEvents
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun TodayRoot(
    onOpenFoodSearch: (Meal, LocalDate) -> Unit,
    viewModel: TodayViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    ObserveAsEvents(viewModel.events) { event ->
        when (event) {
            is TodayEvent.OpenFoodSearch -> onOpenFoodSearch(event.meal, event.date)
            is TodayEvent.ShowUndo -> scope.launch {
                snackbar.currentSnackbarData?.dismiss()
                val result = snackbar.showSnackbar(
                    message = context.getString(R.string.today_removed, event.name),
                    actionLabel = context.getString(R.string.today_undo),
                    duration = SnackbarDuration.Long,
                )
                if (result == SnackbarResult.ActionPerformed) viewModel.onAction(TodayAction.OnUndoDelete)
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
    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = Space.xxxl),
            verticalArrangement = Arrangement.spacedBy(Space.lg),
        ) {
            item(key = "header") { Header(state, onAction) }
            item(key = "ring") { BudgetCard(state, Modifier.padding(horizontal = Space.gutter)) }
            if (state.estimatedShare >= 0.3) {
                item(key = "estimate") { EstimateNote(state.estimatedShare, Modifier.padding(horizontal = Space.gutter)) }
            }
            item(key = "glance") { GlanceRow(state, Modifier.padding(horizontal = Space.gutter)) }
            item(key = "water") { WaterCard(state, onAction, Modifier.padding(horizontal = Space.gutter)) }
            items(state.meals, key = { it.meal.name }) { meal ->
                MealCard(meal, state.isToday, state.showUrdu, onAction, Modifier.padding(horizontal = Space.gutter))
            }
            item(key = "weight") { WeightCard(state, onAction, Modifier.padding(horizontal = Space.gutter)) }
        }
        SnackbarHost(snackbarHostState, Modifier.align(Alignment.BottomCenter).padding(Space.lg))
    }
    state.selectedEntry?.let { EntryDialog(it, onAction) }
    if (state.isWeightDialogOpen) WeightDialog(state, onAction)
}

@Composable
private fun Header(state: TodayState, onAction: (TodayAction) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Column(
        Modifier
            .fillMaxWidth()
            .background(scheme.primaryContainer.copy(alpha = 0.35f))
            .clipToBounds()
            .jaali(scheme.primary, alpha = 0.08f)
            .statusBarsPadding()
            .padding(horizontal = Space.sm, vertical = Space.md),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { onAction(TodayAction.OnPreviousDay) }) {
                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, stringResource(R.string.today_prev_day))
            }
            Column(
                Modifier
                    .weight(1f)
                    .clickable(enabled = !state.isToday) { onAction(TodayAction.OnJumpToToday) },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    if (state.isToday) stringResource(if (state.showUrdu) R.string.today_title else R.string.today_title_en) else dayName(state.date),
                    style = MaterialTheme.typography.headlineMedium,
                    modifier = Modifier.semantics { heading() },
                )
                Text(
                    state.date.format(DateTimeFormatter.ofPattern("EEE, d MMMM", Locale.US)),
                    style = MaterialTheme.typography.labelLarge,
                    color = scheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = { onAction(TodayAction.OnNextDay) }, enabled = !state.isToday) {
                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, stringResource(R.string.today_next_day))
            }
        }
    }
}

@Composable
private fun dayName(date: LocalDate): String =
    if (date == LocalDate.now().minusDays(1)) stringResource(R.string.today_yesterday)
    else date.format(DateTimeFormatter.ofPattern("EEEE", Locale.US))

@Composable
private fun BudgetCard(state: TodayState, modifier: Modifier) {
    val left = state.remainingKcal
    val over = left < 0
    val a11y = stringResource(R.string.today_ring_a11y, Format.kcal(state.eaten.kcal), Format.kcal(state.goalKcal))
    NivalaCard(modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ThaalRing(
                segments = state.meals.map { RingSegment(it.kcal.toDouble(), MealColors.of(it.meal)) },
                goalKcal = state.goalKcal.toDouble(),
                modifier = Modifier.width(168.dp).semantics { contentDescription = a11y },
                stroke = 16.dp,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        Format.kcal(abs(left)),
                        style = MaterialTheme.typography.displaySmall,
                        color = if (over) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        stringResource(if (over) R.string.today_kcal_over else R.string.today_kcal_left),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(Modifier.width(Space.xl))
            Column(verticalArrangement = Arrangement.spacedBy(Space.md)) {
                Stat(Format.kcal(state.goalKcal), stringResource(R.string.today_budget))
                Stat(Format.kcal(state.eaten.kcal), stringResource(R.string.today_eaten))
                state.meals.filter { it.kcal > 0 }.forEach { meal ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(10.dp).background(MealColors.of(meal.meal), CircleShape))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            "${stringResource(mealName(meal.meal))} ${Format.kcal(meal.kcal)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(Space.xl))
        Column(verticalArrangement = Arrangement.spacedBy(Space.md)) {
            MacroBar(stringResource(R.string.macro_protein), state.eaten.proteinG, state.goalProtein.toDouble(), MacroColors.Protein)
            MacroBar(stringResource(R.string.macro_carbs), state.eaten.carbsG, state.goalCarbs.toDouble(), MacroColors.Carbs)
            MacroBar(stringResource(R.string.macro_fat), state.eaten.fatG, state.goalFat.toDouble(), MacroColors.Fat)
        }
    }
}

@Composable
private fun EstimateNote(share: Double, modifier: Modifier) {
    Row(
        modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.shapes.medium)
            .padding(Space.lg),
        horizontalArrangement = Arrangement.spacedBy(Space.md),
    ) {
        Icon(Icons.Rounded.Info, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
        Text(
            stringResource(R.string.today_estimate_note, (share * 100).roundToInt()),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
        )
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

@Composable
private fun MealCard(meal: MealUi, isToday: Boolean, showUrdu: Boolean, onAction: (TodayAction) -> Unit, modifier: Modifier) {
    val name = stringResource(mealName(meal.meal))
    val color = MealColors.of(meal.meal)
    NivalaCard(modifier.fillMaxWidth(), contentPadding = PaddingValues(vertical = Space.md), tint = color) {
        Row(
            Modifier.padding(start = Space.lg, end = Space.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier.size(40.dp).background(color.copy(alpha = 0.22f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(mealIcon(meal.meal), contentDescription = null, tint = color, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.width(Space.md))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
                    Spacer(Modifier.width(Space.sm))
                    if (showUrdu) {
                        Text(stringResource(mealUrdu(meal.meal)), style = UrduStyle, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Text(
                    when {
                        meal.entries.isNotEmpty() && meal.targetKcal > 0 ->
                            stringResource(R.string.today_meal_of, Format.kcal(meal.kcal), Format.kcal(meal.targetKcal))
                        meal.entries.isNotEmpty() -> stringResource(R.string.today_kcal, Format.kcal(meal.kcal))
                        meal.targetKcal > 0 -> stringResource(R.string.today_meal_aim, Format.kcal(meal.targetKcal))
                        else -> stringResource(R.string.today_meal_empty)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            val addLabel = stringResource(R.string.today_add_to, name)
            FilledTonalButton(
                onClick = { onAction(TodayAction.OnAddFoodClick(meal.meal)) },
                modifier = Modifier.semantics { contentDescription = addLabel },
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text(stringResource(R.string.today_add))
            }
        }
        if (meal.entries.isEmpty() && meal.previousDayKcal > 0) {
            TextButton(
                onClick = { onAction(TodayAction.OnRepeatPreviousDay(meal.meal)) },
                modifier = Modifier.padding(start = Space.xl - Space.md, top = Space.xs).heightIn(min = 48.dp),
            ) {
                Icon(Icons.Rounded.Replay, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(Space.sm))
                Text(
                    stringResource(
                        if (isToday) R.string.today_repeat_yesterday else R.string.today_repeat_previous,
                        Format.kcal(meal.previousDayKcal),
                    ),
                )
            }
        }
        if (meal.entries.isNotEmpty()) {
            Spacer(Modifier.height(Space.sm))
            meal.entries.forEachIndexed { i, entry ->
                if (i > 0) HorizontalDivider(Modifier.padding(start = Space.xl), color = MaterialTheme.colorScheme.outlineVariant)
                EntryRow(entry) { onAction(TodayAction.OnEntryClick(entry)) }
            }
        }
    }
}

@Composable
private fun EntryRow(entry: EntryUi, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .heightIn(min = 56.dp)
            .padding(horizontal = Space.xl, vertical = Space.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(entry.name, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(entry.portion, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                if (entry.accuracy == Accuracy.ESTIMATED) {
                    Spacer(Modifier.width(Space.sm))
                    AccuracyBadge(entry.accuracy)
                }
            }
        }
        Spacer(Modifier.width(Space.md))
        Text(Format.kcal(entry.kcal), style = MaterialTheme.typography.titleMedium)
    }
}

@Composable
private fun WaterCard(state: TodayState, onAction: (TodayAction) -> Unit, modifier: Modifier) {
    val water = AccentColors.Water
    val glasses = state.waterMl / 250
    val goalGlasses = (state.waterGoalMl / 250).coerceAtLeast(1)
    val done = state.waterMl >= state.waterGoalMl
    NivalaCard(modifier.fillMaxWidth(), tint = water) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(40.dp).background(water.copy(alpha = 0.22f), CircleShape), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.WaterDrop, contentDescription = null, tint = water, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.width(Space.md))
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.today_water), style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.semantics { heading() })
                Text(
                    stringResource(R.string.today_water_litres, Format.litres(state.waterMl), Format.litres(state.waterGoalMl)),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            if (done) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = water)
                Spacer(Modifier.width(Space.xs))
                Text(stringResource(R.string.today_water_done), style = MaterialTheme.typography.labelLarge)
            }
        }
        Spacer(Modifier.height(Space.md))
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            repeat(goalGlasses.coerceAtMost(16)) { i ->
                Box(
                    Modifier
                        .weight(1f)
                        .height(10.dp)
                        .background(if (i < glasses) water else MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(5.dp)),
                )
            }
        }
        Spacer(Modifier.height(Space.xs))
        Text(
            stringResource(R.string.today_water_value, glasses, goalGlasses, state.waterMl),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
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

/** Three quick facts under the ring: protein still to eat, water, and the logging streak. */
@Composable
private fun GlanceRow(state: TodayState, modifier: Modifier) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
        GlanceTile(
            icon = Icons.Rounded.FitnessCenter,
            color = MacroColors.Protein,
            value = if (state.goalProtein == 0) "–" else if (state.proteinLeftG == 0) stringResource(R.string.today_glance_done) else "${state.proteinLeftG} g",
            label = stringResource(R.string.today_glance_protein),
            modifier = Modifier.weight(1f),
        )
        GlanceTile(
            icon = Icons.Rounded.WaterDrop,
            color = AccentColors.Water,
            value = "${state.waterMl / 250}/${(state.waterGoalMl / 250).coerceAtLeast(1)}",
            label = stringResource(R.string.today_glance_water),
            modifier = Modifier.weight(1f),
        )
        GlanceTile(
            icon = Icons.Rounded.LocalFireDepartment,
            color = AccentColors.Streak,
            value = pluralStringResource(R.plurals.today_glance_days, state.streakDays, state.streakDays),
            label = stringResource(R.string.today_glance_streak),
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun GlanceTile(icon: ImageVector, color: Color, value: String, label: String, modifier: Modifier) {
    Column(
        modifier
            .background(color.copy(alpha = 0.12f), MaterialTheme.shapes.medium)
            .padding(horizontal = Space.md, vertical = Space.md)
            .semantics(mergeDescendants = true) {},
    ) {
        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
        Spacer(Modifier.height(Space.sm))
        Text(value, style = MaterialTheme.typography.titleMedium, maxLines = 1)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
    }
}

private fun mealIcon(meal: Meal): ImageVector = when (meal) {
    Meal.BREAKFAST -> Icons.Rounded.WbTwilight
    Meal.LUNCH -> Icons.Rounded.LightMode
    Meal.SNACK -> Icons.Rounded.Coffee
    Meal.DINNER -> Icons.Rounded.DarkMode
}

@Composable
private fun WeightCard(state: TodayState, onAction: (TodayAction) -> Unit, modifier: Modifier) {
    NivalaCard(modifier.fillMaxWidth(), onClick = { onAction(TodayAction.OnWeighInClick) }) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.MonitorWeight, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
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
private fun EntryDialog(entry: EntryUi, onAction: (TodayAction) -> Unit) {
    AlertDialog(
        onDismissRequest = { onAction(TodayAction.OnEntryDismiss) },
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
            TextButton(onClick = { onAction(TodayAction.OnEntryDismiss) }) { Text(stringResource(R.string.today_close)) }
        },
        dismissButton = {
            TextButton(onClick = { onAction(TodayAction.OnDeleteEntry(entry.id)) }) {
                Text(stringResource(R.string.today_delete), color = MaterialTheme.colorScheme.error)
            }
        },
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

@Preview(showBackground = true, heightDp = 1400)
@Composable
private fun TodayPreview() {
    NivalaTheme {
        TodayScreen(
            state = TodayState(
                goalKcal = 1990, goalProtein = 120, goalCarbs = 220, goalFat = 60,
                eaten = Nutrients(kcal = 1240.0, proteinG = 52.0, carbsG = 150.0, fatG = 44.0),
                meals = listOf(
                    MealUi(Meal.BREAKFAST, 476, listOf(
                        EntryUi(1, "Paratha", "1 paratha (95 g)", 335, 6.0, 40.0, 17.0, Accuracy.ESTIMATED),
                        EntryUi(2, "Doodh patti chai", "1 cup", 141, 5.0, 17.0, 6.0, Accuracy.ESTIMATED),
                    )),
                    MealUi(Meal.LUNCH, 695, listOf(EntryUi(3, "Chicken biryani", "1 plate (350 g)", 695, 30.0, 85.0, 25.0, Accuracy.ESTIMATED))),
                    MealUi(Meal.SNACK, 69, listOf(EntryUi(4, "Rio biscuits", "2 biscuits", 69, 1.0, 9.0, 3.0, Accuracy.LABEL))),
                    MealUi(Meal.DINNER, 0, emptyList()),
                ),
                estimatedShare = 0.94, waterMl = 1250, latestWeightKg = 86.4, isLoading = false,
            ),
            onAction = {},
        )
    }
}
