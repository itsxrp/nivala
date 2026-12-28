package pk.nivala.feature.progress.presentation

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import pk.nivala.core.designsystem.components.NivalaCard
import pk.nivala.core.designsystem.components.Stat
import pk.nivala.core.designsystem.theme.AccentColors
import pk.nivala.core.designsystem.theme.MacroColors
import pk.nivala.core.designsystem.theme.Space
import pk.nivala.core.domain.nutrition.NutritionMath
import pk.nivala.core.domain.nutrition.NutritionQuality
import pk.nivala.core.domain.nutrition.PeriodSummary
import pk.nivala.core.domain.nutrition.PeriodSummary.Concern
import pk.nivala.core.domain.nutrition.PeriodSummary.Focus
import pk.nivala.core.presentation.Format
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/** Totals and averages for a chosen stretch of days, what stood out, and which foods it came from. */
@Composable
internal fun PeriodCard(state: ProgressState, onAction: (ProgressAction) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val s = state.summary
    NivalaCard(Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.period_title), style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
        val fmt = DateTimeFormatter.ofPattern("d MMM", Locale.US)
        Text(
            stringResource(
                R.string.period_range, state.periodFrom.format(fmt), state.periodTo.format(fmt),
                s?.loggedDays ?: 0, s?.days ?: 0,
            ),
            style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(Space.sm))
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
            PeriodKind.entries.forEach { kind ->
                FilterChip(
                    selected = state.period == kind,
                    onClick = { onAction(ProgressAction.OnPeriodSelect(kind)) },
                    label = { Text(stringResource(periodLabel(kind))) },
                )
            }
        }
        if (s == null || s.loggedDays == 0) {
            Spacer(Modifier.height(Space.md))
            Text(stringResource(R.string.period_empty), style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
            return@NivalaCard
        }
        Spacer(Modifier.height(Space.lg))
        Row {
            Stat(Format.kcal(s.total.kcal), stringResource(R.string.period_total), Modifier.weight(1f))
            Stat(Format.kcal(s.average.kcal), stringResource(R.string.period_avg, Format.kcal(s.budgetKcal)), Modifier.weight(1f))
            Stat("${s.daysOverBudget}", stringResource(R.string.period_over_days), Modifier.weight(0.8f))
        }
        if (s.budgetKcal > 0) {
            Spacer(Modifier.height(Space.sm))
            val kg = abs(s.balanceKcal) / NutritionMath.KCAL_PER_KG
            Text(
                stringResource(
                    if (s.balanceKcal >= 0) R.string.period_balance_deficit else R.string.period_balance_surplus,
                    Format.kcal(abs(s.balanceKcal)), String.format(Locale.US, "%.2f", kg),
                ),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        if (s.days <= 31) {
            Spacer(Modifier.height(Space.md))
            DayBars(s)
        }

        Spacer(Modifier.height(Space.lg))
        Text(stringResource(R.string.period_split), style = MaterialTheme.typography.titleSmall)
        Spacer(Modifier.height(Space.sm))
        MacroSplit(s)

        Spacer(Modifier.height(Space.lg))
        Text(stringResource(R.string.period_per_day), style = MaterialTheme.typography.titleSmall)
        Spacer(Modifier.height(Space.xs))
        val a = s.average
        NutrientRow(stringResource(R.string.period_protein), "${Format.grams(a.proteinG)} g", null, false)
        NutrientRow(stringResource(R.string.period_fibre), "${Format.grams(a.fiberG ?: 0.0)} g",
            stringResource(R.string.period_goal_g, s.fibreGoalG), (a.fiberG ?: 0.0) < s.fibreGoalG * 0.8)
        NutrientRow(stringResource(R.string.period_sugar), "${Format.grams(a.sugarG ?: 0.0)} g", null, false)
        NutrientRow(stringResource(R.string.period_added_sugar), "${Format.grams(a.addedSugarG ?: 0.0)} g",
            stringResource(R.string.period_pct_kcal, s.addedSugarPctKcal.roundToInt()), s.addedSugarPctKcal > 10)
        NutrientRow(stringResource(R.string.period_fat), "${Format.grams(a.fatG)} g", null, false)
        NutrientRow(stringResource(R.string.period_sat_fat), "${Format.grams(a.saturatedFatG ?: 0.0)} g",
            stringResource(R.string.period_pct_kcal, s.satFatPctKcal.roundToInt()), s.satFatPctKcal > 10)
        NutrientRow(stringResource(R.string.period_sodium), "${Format.kcal(a.sodiumMg ?: 0.0)} mg",
            stringResource(R.string.period_limit_mg, Format.kcal(NutritionQuality.SODIUM_LIMIT_MG)),
            (a.sodiumMg ?: 0.0) > NutritionQuality.SODIUM_LIMIT_MG)

        Spacer(Modifier.height(Space.lg))
        Text(stringResource(R.string.period_stood_out), style = MaterialTheme.typography.titleSmall)
        Spacer(Modifier.height(Space.xs))
        if (s.concerns.isEmpty()) {
            Text(stringResource(R.string.period_all_good), style = MaterialTheme.typography.bodyMedium, color = MacroColors.Fiber)
        } else {
            s.concerns.forEach { c ->
                Row(Modifier.padding(vertical = 2.dp), verticalAlignment = Alignment.Top) {
                    Box(Modifier.padding(top = 7.dp).size(8.dp).background(scheme.error, CircleShape))
                    Spacer(Modifier.width(Space.sm))
                    Text(concernText(c, s), style = MaterialTheme.typography.bodyMedium)
                }
            }
        }

        Spacer(Modifier.height(Space.lg))
        Text(stringResource(R.string.period_sources), style = MaterialTheme.typography.titleSmall)
        Spacer(Modifier.height(Space.xs))
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
            Focus.entries.forEach { f ->
                FilterChip(
                    selected = state.focus == f,
                    onClick = { onAction(ProgressAction.OnFocusSelect(f)) },
                    label = { Text(stringResource(focusLabel(f))) },
                )
            }
        }
        val foods = s.topFoods[state.focus].orEmpty()
        if (foods.isEmpty()) {
            Text(stringResource(R.string.period_no_data), style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant,
                modifier = Modifier.padding(top = Space.sm))
        } else {
            foods.forEach { FoodShareRow(it, state.focus) }
        }
        if (state.focus == Focus.SUGAR) {
            Text(stringResource(R.string.period_sugar_note), style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant,
                modifier = Modifier.padding(top = Space.xs))
        }
    }
    if (state.isRangePickerOpen) RangeDialog(state, onAction)
}

@Composable
private fun DayBars(s: PeriodSummary) {
    val bar = MaterialTheme.colorScheme.primary
    val over = MaterialTheme.colorScheme.error
    val track = MaterialTheme.colorScheme.surfaceVariant
    val line = MaterialTheme.colorScheme.onSurface
    val a11y = stringResource(R.string.period_bars_a11y, s.loggedDays, Format.kcal(s.budgetKcal))
    Canvas(Modifier.fillMaxWidth().height(90.dp).semantics { contentDescription = a11y }) {
        val max = (s.dailyKcal.maxOfOrNull { it.second } ?: 0).coerceAtLeast(s.budgetKcal).toFloat() * 1.1f
        if (max <= 0f) return@Canvas
        val slot = size.width / s.dailyKcal.size
        val w = minOf(slot * 0.62f, 28.dp.toPx())
        s.dailyKcal.forEachIndexed { i, (_, kcal) ->
            val left = i * slot + (slot - w) / 2
            drawRoundRect(track, Offset(left, 0f), Size(w, size.height), CornerRadius(w / 3))
            if (kcal > 0) {
                val h = size.height * kcal / max
                drawRoundRect(if (s.budgetKcal in 1 until kcal) over else bar, Offset(left, size.height - h), Size(w, h), CornerRadius(w / 3))
            }
        }
        if (s.budgetKcal > 0) {
            val y = size.height * (1 - s.budgetKcal / max)
            drawLine(line, Offset(0f, y), Offset(size.width, y), strokeWidth = 2f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f)))
        }
    }
}

@Composable
private fun MacroSplit(s: PeriodSummary) {
    val parts = listOf(
        Triple(R.string.period_protein, s.proteinShare, MacroColors.Protein),
        Triple(R.string.period_carbs, s.carbsShare, MacroColors.Carbs),
        Triple(R.string.period_fat, s.fatShare, MacroColors.Fat),
    )
    Row(Modifier.fillMaxWidth().height(14.dp).clip(RoundedCornerShape(7.dp))) {
        parts.forEach { (_, share, color) ->
            if (share > 0.005) Box(Modifier.weight(share.toFloat()).height(14.dp).background(color))
        }
    }
    Spacer(Modifier.height(Space.xs))
    Row(horizontalArrangement = Arrangement.spacedBy(Space.lg)) {
        parts.forEach { (label, share, color) ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(8.dp).background(color, CircleShape))
                Spacer(Modifier.width(4.dp))
                Text("${stringResource(label)} ${(share * 100).roundToInt()}%", style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

@Composable
private fun NutrientRow(label: String, value: String, note: String?, flagged: Boolean) {
    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
        if (note != null) {
            Text(note, style = MaterialTheme.typography.labelMedium,
                color = if (flagged) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.width(Space.sm))
        }
        Text(value, style = MaterialTheme.typography.bodyMedium, color = if (flagged) MaterialTheme.colorScheme.error else Color.Unspecified)
    }
}

@Composable
private fun FoodShareRow(f: PeriodSummary.FoodShare, focus: Focus) {
    val color = when (focus) {
        Focus.CALORIES -> MaterialTheme.colorScheme.primary
        Focus.FAT, Focus.SAT_FAT -> MacroColors.Fat
        Focus.SUGAR -> MacroColors.Carbs
        Focus.SODIUM -> AccentColors.Streak
        Focus.PROTEIN -> MacroColors.Protein
        Focus.FIBRE -> MacroColors.Fiber
    }
    val amount = when (focus) {
        Focus.CALORIES -> "${Format.kcal(f.amount)} kcal"
        Focus.SODIUM -> "${Format.kcal(f.amount)} mg"
        else -> "${Format.grams(f.amount)} g"
    }
    Column(Modifier.padding(top = Space.sm)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(f.name, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            Text(pluralStringResource(R.plurals.period_times, f.times, f.times), style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.width(Space.sm))
            Text(amount, style = MaterialTheme.typography.bodyMedium)
        }
        Spacer(Modifier.height(3.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f).height(6.dp).clip(RoundedCornerShape(3.dp)).background(MaterialTheme.colorScheme.surfaceVariant)) {
                Box(Modifier.fillMaxWidth(f.share.toFloat().coerceIn(0.02f, 1f)).height(6.dp).background(color))
            }
            Spacer(Modifier.width(Space.sm))
            Text("${(f.share * 100).roundToInt()}%", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun concernText(c: Concern, s: PeriodSummary): String = when (c) {
    Concern.ADDED_SUGAR -> stringResource(R.string.period_c_sugar, s.addedSugarPctKcal.roundToInt(), topName(s, Focus.SUGAR))
    Concern.SAT_FAT -> stringResource(R.string.period_c_sat, s.satFatPctKcal.roundToInt(), topName(s, Focus.SAT_FAT))
    Concern.SODIUM -> stringResource(R.string.period_c_sodium, Format.kcal(s.average.sodiumMg ?: 0.0), topName(s, Focus.SODIUM))
    Concern.LOW_FIBRE -> stringResource(R.string.period_c_fibre, Format.grams(s.average.fiberG ?: 0.0), s.fibreGoalG)
    Concern.LOW_PROTEIN -> stringResource(R.string.period_c_protein, Format.grams(s.average.proteinG))
    Concern.OVER_BUDGET -> stringResource(R.string.period_c_budget, Format.kcal(s.average.kcal), Format.kcal(s.budgetKcal), topName(s, Focus.CALORIES))
}

private fun topName(s: PeriodSummary, f: Focus): String = s.topFoods[f]?.firstOrNull()?.name ?: "–"

private fun periodLabel(kind: PeriodKind) = when (kind) {
    PeriodKind.THIS_WEEK -> R.string.period_this_week
    PeriodKind.LAST_WEEK -> R.string.period_last_week
    PeriodKind.LAST_7 -> R.string.period_last_7
    PeriodKind.LAST_30 -> R.string.period_last_30
    PeriodKind.CUSTOM -> R.string.period_custom
}

private fun focusLabel(f: Focus) = when (f) {
    Focus.CALORIES -> R.string.period_f_kcal
    Focus.FAT -> R.string.period_fat
    Focus.SAT_FAT -> R.string.period_sat_fat
    Focus.SUGAR -> R.string.period_sugar
    Focus.SODIUM -> R.string.period_sodium
    Focus.PROTEIN -> R.string.period_protein
    Focus.FIBRE -> R.string.period_fibre
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RangeDialog(state: ProgressState, onAction: (ProgressAction) -> Unit) {
    fun millis(d: LocalDate) = d.atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli()
    fun date(m: Long) = Instant.ofEpochMilli(m).atZone(ZoneOffset.UTC).toLocalDate()
    val picker = rememberDateRangePickerState(
        initialSelectedStartDateMillis = millis(state.periodFrom),
        initialSelectedEndDateMillis = millis(state.periodTo),
    )
    DatePickerDialog(
        onDismissRequest = { onAction(ProgressAction.OnRangePickerDismiss) },
        confirmButton = {
            TextButton(
                onClick = {
                    val from = picker.selectedStartDateMillis?.let(::date) ?: return@TextButton
                    val to = picker.selectedEndDateMillis?.let(::date) ?: from
                    onAction(ProgressAction.OnCustomRange(from, to))
                },
                enabled = picker.selectedStartDateMillis != null,
            ) { Text(stringResource(R.string.period_apply)) }
        },
        dismissButton = { TextButton(onClick = { onAction(ProgressAction.OnRangePickerDismiss) }) { Text(stringResource(R.string.period_cancel)) } },
    ) {
        DateRangePicker(picker, Modifier.weight(1f), title = {
            Text(stringResource(R.string.period_pick), Modifier.padding(start = 24.dp, top = 16.dp))
        })
    }
}
