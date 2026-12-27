package pk.nivala.core.designsystem.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import pk.nivala.core.designsystem.theme.Space
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** A rounded square with a tinted icon: marks meals, settings rows and stats. */
@Composable
fun IconTile(icon: ImageVector, color: Color, modifier: Modifier = Modifier, size: Dp = 44.dp) {
    Box(
        modifier.size(size).background(color.copy(alpha = 0.16f), RoundedCornerShape(size * 0.3f)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(size * 0.52f))
    }
}

/** A tile holding a food picture (an emoji), like a plate seen from above. */
@Composable
fun FoodTile(emoji: String, modifier: Modifier = Modifier, size: Dp = 52.dp) {
    Box(
        modifier
            .size(size)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(size * 0.3f))
            .clearAndSetSemantics { },
        contentAlignment = Alignment.Center,
    ) {
        Text(emoji, style = MaterialTheme.typography.headlineSmall)
    }
}

/**
 * A bar made of slanted segments that fill up from the left. Reads like a gauge at a glance; the
 * exact numbers are always printed next to it.
 */
@Composable
fun SegmentedBar(fraction: Float, color: Color, modifier: Modifier = Modifier, segments: Int = 10) {
    val track = MaterialTheme.colorScheme.surfaceVariant
    val animated by animateFloatAsState(fraction.coerceIn(0f, 1f), tween(600), label = "bar")
    Canvas(modifier.fillMaxWidth().height(10.dp)) {
        val gap = 4.dp.toPx()
        val w = (size.width - gap * (segments - 1)) / segments
        val slant = size.height * 0.35f
        val filled = animated * segments
        for (i in 0 until segments) {
            val x = i * (w + gap)
            val part = (filled - i).coerceIn(0f, 1f)
            drawSegment(x, w, slant, track)
            if (part > 0f) drawSegment(x, w * part, slant, color)
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawSegment(x: Float, w: Float, slant: Float, color: Color) {
    if (w <= 0f) return
    val path = Path().apply {
        moveTo(x + slant, 0f)
        lineTo(x + w, 0f)
        lineTo(x + w - slant, size.height)
        lineTo(x, size.height)
        close()
    }
    drawPath(path, color)
}

/** "Protein 62  ·  58 g left" with a segmented bar underneath. */
@Composable
fun MacroMeter(
    label: String,
    value: String,
    detail: String,
    fraction: Float,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Column(modifier.semantics(mergeDescendants = true) { contentDescription = "$label $value, $detail" }) {
        Row(verticalAlignment = Alignment.Bottom) {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.width(6.dp))
            Text(value, style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.weight(1f))
            Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
        Spacer(Modifier.height(6.dp))
        SegmentedBar(fraction, color)
    }
}

/**
 * A 240° gauge drawn as ticks, filled with [color] up to [fraction]; [overColor] marks the part
 * past the goal. The centre holds the number.
 */
@Composable
fun TickGauge(
    fraction: Float,
    color: Color,
    modifier: Modifier = Modifier,
    overColor: Color = color,
    ticks: Int = 44,
    content: @Composable BoxScope.() -> Unit,
) {
    val track = MaterialTheme.colorScheme.surfaceVariant
    val animated by animateFloatAsState(fraction.coerceAtLeast(0f), tween(800), label = "gauge")
    Box(modifier.aspectRatio(1.15f), contentAlignment = Alignment.Center) {
        Canvas(Modifier.matchParentSize()) {
            val sweep = 240f
            val start = 150f
            val radius = size.minDimension / 2 * 0.98f
            val center = Offset(size.width / 2, size.height * 0.56f)
            val tick = radius * 0.16f
            val stroke = 4.dp.toPx()
            val filled = (animated.coerceAtMost(1f) * ticks).toInt()
            val overTicks = ((animated - 1f).coerceIn(0f, 1f) * ticks).toInt()
            for (i in 0 until ticks) {
                val angle = (start + sweep * i / (ticks - 1)) * PI / 180
                val on = i < filled
                val len = if (on) tick * 1.25f else tick
                val outer = Offset(center.x + cos(angle).toFloat() * radius, center.y + sin(angle).toFloat() * radius)
                val inner = Offset(center.x + cos(angle).toFloat() * (radius - len), center.y + sin(angle).toFloat() * (radius - len))
                val c = when {
                    i < overTicks -> overColor
                    on -> color
                    else -> track
                }
                drawLine(c, inner, outer, strokeWidth = if (on) stroke * 1.2f else stroke, cap = StrokeCap.Round)
            }
        }
        Box(Modifier.padding(top = Space.xl), contentAlignment = Alignment.Center, content = content)
    }
}

/** A row in a grouped settings list: tinted icon tile, title, optional subtitle and trailing content. */
@Composable
fun SettingsRow(
    icon: ImageVector,
    color: Color,
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .heightIn(min = 60.dp)
            .padding(horizontal = Space.lg, vertical = Space.md),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.md),
    ) {
        IconTile(icon, color, size = 36.dp)
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
            subtitle?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        when {
            trailing != null -> trailing()
            onClick != null -> Icon(
                Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
