package pk.nivala.core.designsystem.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Immutable
data class RingSegment(val kcal: Double, val color: Color)

/**
 * The "thaal" ring: one arc per meal, in meal colours, so the ring shows where the day's
 * calories came from. Anything over the goal is drawn as a second, error-coloured lap.
 * Purely visual: the caller must give the container a text contentDescription.
 */
@Composable
fun ThaalRing(
    segments: List<RingSegment>,
    goalKcal: Double,
    modifier: Modifier = Modifier,
    stroke: Dp = 18.dp,
    center: @Composable BoxScope.() -> Unit,
) {
    val track = MaterialTheme.colorScheme.surfaceVariant
    val over = MaterialTheme.colorScheme.error
    val progress = remember { Animatable(0f) }
    val total = segments.sumOf { it.kcal }
    LaunchedEffect(total, goalKcal) {
        progress.animateTo(1f, tween(durationMillis = 700))
    }
    Box(modifier.aspectRatio(1f), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val w = stroke.toPx()
            val inset = w / 2
            val arcSize = Size(size.width - w, size.height - w)
            val topLeft = Offset(inset, inset)
            drawArc(track, 0f, 360f, false, topLeft, arcSize, style = Stroke(w))
            if (goalKcal <= 0) return@Canvas
            val p = progress.value
            val gap = if (segments.count { it.kcal > 0 } > 1) 2.5f else 0f
            var start = -90f
            var remaining = goalKcal
            for (seg in segments) {
                if (seg.kcal <= 0 || remaining <= 0) continue
                val inGoal = minOf(seg.kcal, remaining)
                remaining -= inGoal
                val sweep = (inGoal / goalKcal * 360f).toFloat() * p
                drawArc(seg.color, start, (sweep - gap).coerceAtLeast(0.5f), false, topLeft, arcSize,
                    style = Stroke(w, cap = StrokeCap.Butt))
                start += sweep
            }
            if (total > goalKcal) {
                val overSweep = (((total - goalKcal) / goalKcal).coerceAtMost(1.0) * 360f).toFloat() * p
                val innerW = w * 0.45f
                val innerInset = w + innerW
                drawArc(over, -90f, overSweep, false, Offset(innerInset, innerInset),
                    Size(size.width - innerInset * 2, size.height - innerInset * 2),
                    style = Stroke(innerW, cap = StrokeCap.Round))
            }
        }
        center()
    }
}
