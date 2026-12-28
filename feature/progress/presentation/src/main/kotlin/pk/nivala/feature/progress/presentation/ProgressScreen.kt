package pk.nivala.feature.progress.presentation

import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.compose.viewmodel.koinViewModel
import pk.nivala.core.designsystem.components.NivalaCard
import pk.nivala.core.designsystem.components.Stat
import pk.nivala.core.designsystem.theme.AccentColors
import pk.nivala.core.designsystem.theme.NivalaTheme
import pk.nivala.core.designsystem.theme.Space
import pk.nivala.core.domain.body.WeightEntry
import pk.nivala.core.presentation.Format
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun ProgressRoot(viewModel: ProgressViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    ProgressScreen(state, viewModel::onAction)
}

@Composable
fun ProgressScreen(state: ProgressState, onAction: (ProgressAction) -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(start = Space.gutter, end = Space.gutter, top = Space.lg, bottom = Space.navClearance),
        verticalArrangement = Arrangement.spacedBy(Space.lg),
    ) {
        Text(stringResource(R.string.progress_title), style = MaterialTheme.typography.headlineLarge,
            modifier = Modifier.semantics { heading() })
        WeightCard(state)
        CaloriesCard(state)
        PeriodCard(state, onAction)
        WaterCard(state)
        BurnCard(state)
        if (state.recentWeighIns.isNotEmpty()) WeighInList(state.recentWeighIns, onAction)
    }
}

@Composable
private fun WeightCard(state: ProgressState) {
    NivalaCard(Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.progress_weight), style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(Space.md))
        WeightStats(state)
        Spacer(Modifier.height(Space.md))
        if (state.weights.size < 2) {
            Text(stringResource(R.string.progress_weight_empty), style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            return@NivalaCard
        }
        val a11y = stringResource(R.string.progress_weight_a11y, Format.kg(state.weights.first().kg), Format.kg(state.weights.last().trendKg))
        WeightChart(state, Modifier.fillMaxWidth().height(180.dp).semantics { contentDescription = a11y })
        Spacer(Modifier.height(Space.sm))
        Text(stringResource(R.string.progress_weight_legend), style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        state.weeksToGoal?.let {
            Spacer(Modifier.height(Space.sm))
            val date = java.time.LocalDate.now().plusWeeks(it.toLong())
                .format(java.time.format.DateTimeFormatter.ofPattern("MMMM yyyy", java.util.Locale.US))
            Text(stringResource(R.string.progress_eta, it, Format.kg(state.goalKg ?: 0.0), date), style = MaterialTheme.typography.bodyMedium)
        }
    }
}

/** Four numbers in a row, like a scoreboard: trend weight, goal, change so far, pace. */
@Composable
private fun WeightStats(state: ProgressState) {
    val trend = state.trendKg
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
        ScoreCell(trend?.let { "${Format.kg(it)} kg" } ?: "–", stringResource(R.string.progress_trend), MaterialTheme.colorScheme.primary, Modifier.weight(1f))
        ScoreDivider()
        ScoreCell(state.goalKg?.let { "${Format.kg(it)} kg" } ?: "–", stringResource(R.string.progress_goal), MaterialTheme.colorScheme.onSurface, Modifier.weight(1f))
        ScoreDivider()
        ScoreCell(
            state.startKg?.let { s -> trend?.let { t -> "${Format.signedKg(t - s)} kg" } } ?: "–",
            stringResource(R.string.progress_since_start), MaterialTheme.colorScheme.onSurface, Modifier.weight(1f),
        )
        ScoreDivider()
        ScoreCell(state.trendKgPerWeek?.let { "${Format.signedKg(it)} kg" } ?: "–", stringResource(R.string.progress_per_week),
            MaterialTheme.colorScheme.onSurface, Modifier.weight(1f))
    }
}

@Composable
private fun ScoreCell(value: String, label: String, color: Color, modifier: Modifier) {
    Column(modifier.semantics(mergeDescendants = true) {}, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleMedium, color = color, maxLines = 1)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2,
            textAlign = TextAlign.Center)
    }
}

@Composable
private fun ScoreDivider() {
    Box(Modifier.fillMaxHeight().width(1.dp).background(MaterialTheme.colorScheme.outlineVariant))
}

@Composable
private fun WeightChart(state: ProgressState, modifier: Modifier) {
    val line = MaterialTheme.colorScheme.primary
    val dot = MaterialTheme.colorScheme.onSurfaceVariant
    val goalColor = MaterialTheme.colorScheme.secondary
    val grid = MaterialTheme.colorScheme.outlineVariant
    Canvas(modifier) {
        val pts = state.weights
        val values = pts.flatMap { listOf(it.kg, it.trendKg) } + listOfNotNull(state.goalKg?.takeIf { g ->
            g > (pts.minOf { it.kg } - 3) && g < (pts.maxOf { it.kg } + 3)
        })
        val min = values.min() - 0.5
        val max = values.max() + 0.5
        val range = (max - min).coerceAtLeast(1.0)
        fun x(day: Int) = size.width * day / state.chartDays.toFloat()
        fun y(kg: Double) = (size.height * (1 - (kg - min) / range)).toFloat()
        for (i in 0..3) {
            val gy = size.height * i / 3f
            drawLine(grid, Offset(0f, gy), Offset(size.width, gy), strokeWidth = 1f)
        }
        state.goalKg?.let { g ->
            if (g in min..max) drawLine(goalColor, Offset(0f, y(g)), Offset(size.width, y(g)), strokeWidth = 2f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f)))
        }
        pts.forEach { drawCircle(dot.copy(alpha = 0.55f), radius = 3.5.dp.toPx(), center = Offset(x(it.dayIndex), y(it.kg))) }
        val path = Path()
        pts.forEachIndexed { i, p -> if (i == 0) path.moveTo(x(p.dayIndex), y(p.trendKg)) else path.lineTo(x(p.dayIndex), y(p.trendKg)) }
        drawPath(path, line, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round))
    }
}

@Composable
private fun WaterCard(state: ProgressState) {
    val water = AccentColors.Water
    val logged = state.waterDays.filter { it.ml > 0 }
    val met = state.waterDays.count { it.ml >= state.waterGoalMl }
    NivalaCard(Modifier.fillMaxWidth(), tint = water) {
        Text(stringResource(R.string.progress_water), style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.semantics { heading() })
        Text(
            if (logged.isEmpty()) stringResource(R.string.progress_water_empty)
            else stringResource(R.string.progress_water_avg, Format.litres(logged.map { it.ml }.average().roundToInt()), met),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(Space.lg))
        val track = MaterialTheme.colorScheme.surfaceVariant
        val goalColor = MaterialTheme.colorScheme.onSurface
        val a11y = stringResource(R.string.progress_water_a11y, met, Format.litres(state.waterGoalMl))
        Canvas(Modifier.fillMaxWidth().height(110.dp).semantics { contentDescription = a11y }) {
            if (state.waterDays.isEmpty()) return@Canvas
            val maxMl = (state.waterDays.maxOf { it.ml }).coerceAtLeast(state.waterGoalMl).toFloat() * 1.1f
            val slot = size.width / state.waterDays.size
            val barW = slot * 0.62f
            state.waterDays.forEachIndexed { i, d ->
                val left = i * slot + (slot - barW) / 2
                drawRoundRect(track, Offset(left, 0f), Size(barW, size.height), CornerRadius(barW / 3))
                if (d.ml > 0) {
                    val h = size.height * d.ml / maxMl
                    // Days that met the goal are full colour; the rest lighter, and the text above gives the count.
                    drawRoundRect(if (d.ml >= state.waterGoalMl) water else water.copy(alpha = 0.45f),
                        Offset(left, size.height - h), Size(barW, h), CornerRadius(barW / 3))
                }
            }
            val gy = size.height * (1 - state.waterGoalMl / maxMl)
            drawLine(goalColor, Offset(0f, gy), Offset(size.width, gy), strokeWidth = 2f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f)))
        }
        Spacer(Modifier.height(Space.xs))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            val fmt = DateTimeFormatter.ofPattern("d MMM", Locale.US)
            Text(state.waterDays.firstOrNull()?.date?.format(fmt).orEmpty(), style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(stringResource(R.string.progress_today), style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text(stringResource(R.string.progress_water_legend, Format.litres(state.waterGoalMl)), style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = Space.sm))
    }
}

@Composable
private fun CaloriesCard(state: ProgressState) {
    NivalaCard(Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.progress_calories), style = MaterialTheme.typography.titleMedium)
        Text(
            state.avgKcal?.let { stringResource(R.string.progress_avg, Format.kcal(it), state.daysLogged) }
                ?: stringResource(R.string.progress_calories_empty),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(Space.lg))
        val under = MaterialTheme.colorScheme.primary
        val over = MaterialTheme.colorScheme.error
        val track = MaterialTheme.colorScheme.surfaceVariant
        val targetColor = MaterialTheme.colorScheme.onSurface
        val a11y = stringResource(R.string.progress_calories_a11y, state.days.count { it.kcal > 0 }, Format.kcal(state.targetKcal))
        Canvas(Modifier.fillMaxWidth().height(140.dp).semantics { contentDescription = a11y }) {
            val maxKcal = (state.days.maxOfOrNull { it.kcal } ?: 0).coerceAtLeast(state.targetKcal).toFloat() * 1.1f
            if (maxKcal <= 0f) return@Canvas
            val slot = size.width / state.days.size
            val barW = slot * 0.62f
            state.days.forEachIndexed { i, d ->
                val left = i * slot + (slot - barW) / 2
                drawRoundRect(track, Offset(left, 0f), Size(barW, size.height), CornerRadius(barW / 3))
                if (d.kcal > 0) {
                    val h = size.height * d.kcal / maxKcal
                    drawRoundRect(if (state.targetKcal > 0 && d.kcal > state.targetKcal * 1.05) over else under,
                        Offset(left, size.height - h), Size(barW, h), CornerRadius(barW / 3))
                }
            }
            if (state.targetKcal > 0) {
                val ty = size.height * (1 - state.targetKcal / maxKcal)
                drawLine(targetColor, Offset(0f, ty), Offset(size.width, ty), strokeWidth = 2f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f)))
            }
        }
        Spacer(Modifier.height(Space.xs))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            val fmt = DateTimeFormatter.ofPattern("d MMM", Locale.US)
            Text(state.days.firstOrNull()?.date?.format(fmt).orEmpty(), style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(stringResource(R.string.progress_today), style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text(stringResource(R.string.progress_calories_legend), style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = Space.sm))
    }
}

@Composable
private fun BurnCard(state: ProgressState) {
    NivalaCard(Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.progress_burn), style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(Space.sm))
        if (state.adaptiveTdee != null) {
            Text(Format.kcal(state.adaptiveTdee) + " kcal", style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.primary)
            Text(stringResource(R.string.progress_burn_body, Format.kcal(state.formulaTdee ?: 0)),
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            Text(stringResource(R.string.progress_burn_locked, state.adaptiveDays.coerceAtMost(14)),
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            state.formulaTdee?.let {
                Spacer(Modifier.height(Space.xs))
                Text(stringResource(R.string.progress_burn_formula, Format.kcal(it)), style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
private fun WeighInList(entries: List<WeightEntry>, onAction: (ProgressAction) -> Unit) {
    NivalaCard(Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.progress_weigh_ins), style = MaterialTheme.typography.titleMedium)
        val fmt = DateTimeFormatter.ofPattern("EEE d MMM", Locale.US)
        entries.forEach { e ->
            Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(e.date.format(fmt), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                Text("${Format.kg(e.kg)} kg", style = MaterialTheme.typography.titleSmall)
                IconButton(onClick = { onAction(ProgressAction.OnDeleteWeight(e.date)) }) {
                    Icon(Icons.Rounded.Delete, stringResource(R.string.progress_delete_weight, e.date.format(fmt)),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Preview(showBackground = true, heightDp = 1500)
@Composable
private fun ProgressPreview() {
    val today = LocalDate.of(2026, 12, 27)
    val kg = listOf(88.0, 87.6, 88.1, 87.2, 87.0, 86.8, 87.1, 86.4, 86.1, 86.3, 85.8)
    NivalaTheme {
        ProgressScreen(
            ProgressState(
                weights = kg.mapIndexed { i, k -> WeightPointUi(i * 3, k, 88.0 - i * 0.2) },
                chartDays = 30, startKg = 88.0, trendKg = 86.0, goalKg = 76.0, trendKgPerWeek = -0.45, weeksToGoal = 22,
                days = (13 downTo 0).map { DayBarUi(today.minusDays(it.toLong()), listOf(1800, 2100, 1950, 0, 2300, 1700, 1900)[it % 7]) },
                targetKcal = 1990, avgKcal = 1940, daysLogged = 12, formulaTdee = 2540, adaptiveTdee = 2410,
                recentWeighIns = listOf(WeightEntry(today, 85.8), WeightEntry(today.minusDays(3), 86.3)),
            ),
            {},
        )
    }
}
