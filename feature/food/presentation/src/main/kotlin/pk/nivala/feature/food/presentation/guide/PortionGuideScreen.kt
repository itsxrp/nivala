package pk.nivala.feature.food.presentation.guide

import androidx.annotation.StringRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import pk.nivala.core.designsystem.components.NivalaCard
import pk.nivala.core.designsystem.theme.AccentColors
import pk.nivala.core.designsystem.theme.MacroColors
import pk.nivala.core.designsystem.theme.MealColors
import pk.nivala.core.designsystem.theme.NivalaTheme
import pk.nivala.core.designsystem.theme.Space
import pk.nivala.core.domain.diary.Meal
import pk.nivala.feature.food.presentation.R

/**
 * What the portions in the food list mean, so "1 katori" or "1 roti" is the same amount every time.
 * The sizes match the servings in the bundled catalogue (medium roti 55 g, katori 150 g, cup 200 ml).
 * Static content, so there is no ViewModel: the only action is going back.
 */
@Composable
fun PortionGuideScreen(onBack: () -> Unit) {
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).statusBarsPadding()) {
        Row(Modifier.padding(horizontal = Space.xs, vertical = Space.xs), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.food_back)) }
            Text(stringResource(R.string.guide_title), style = MaterialTheme.typography.headlineSmall, modifier = Modifier.semantics { heading() })
        }
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(start = Space.gutter, end = Space.gutter, bottom = Space.xxxl),
            verticalArrangement = Arrangement.spacedBy(Space.lg),
        ) {
            Text(stringResource(R.string.guide_intro), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            GuideCard(R.string.guide_roti, { Rotis(it) }, listOf(R.string.guide_cap_roti_s, R.string.guide_cap_roti_m, R.string.guide_cap_roti_l), listOf(R.string.guide_roti_1, R.string.guide_roti_2, R.string.guide_roti_3, R.string.guide_roti_4))
            GuideCard(R.string.guide_katori, { Katori(it) }, listOf(R.string.guide_cap_katori), listOf(R.string.guide_katori_1, R.string.guide_katori_2, R.string.guide_katori_3))
            GuideCard(R.string.guide_plate, { Plate(it) }, listOf(R.string.guide_cap_plate, R.string.guide_cap_cup_rice), listOf(R.string.guide_plate_1, R.string.guide_plate_2, R.string.guide_plate_3))
            GuideCard(R.string.guide_drinks, { Drinks(it) }, listOf(R.string.guide_cap_cup, R.string.guide_cap_glass), listOf(R.string.guide_drinks_1, R.string.guide_drinks_2, R.string.guide_drinks_3))
            GuideCard(R.string.guide_spoons, { Spoons(it) }, listOf(R.string.guide_cap_spoon, R.string.guide_cap_tbsp), listOf(R.string.guide_spoons_1, R.string.guide_spoons_2, R.string.guide_spoons_3, R.string.guide_spoons_4))
            GuideCard(R.string.guide_hand, { Hand(it) }, listOf(R.string.guide_cap_palm, R.string.guide_cap_handful, R.string.guide_cap_fist), listOf(R.string.guide_hand_1, R.string.guide_hand_2, R.string.guide_hand_3))
            NivalaCard(Modifier.fillMaxWidth(), tint = MacroColors.Fiber) {
                Text(stringResource(R.string.guide_scale), style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(Space.xs))
                Text(stringResource(R.string.guide_scale_body), style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
private fun GuideCard(
    @StringRes title: Int,
    art: DrawScope.(Colors) -> Unit,
    @StringRes captions: List<Int>,
    @StringRes lines: List<Int>,
) {
    val colors = Colors(
        ink = MaterialTheme.colorScheme.onSurface,
        soft = MaterialTheme.colorScheme.surfaceVariant,
        accent = MealColors.of(Meal.BREAKFAST),
        water = AccentColors.Water,
        food = MacroColors.Carbs,
    )
    NivalaCard(Modifier.fillMaxWidth()) {
        Text(stringResource(title), style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
        Spacer(Modifier.height(Space.md))
        // Drawings are decorative: every size is also written out below them.
        Canvas(Modifier.fillMaxWidth().height(110.dp)) { art(colors) }
        Spacer(Modifier.height(Space.sm))
        // Labels under each drawing, left to right, in the order the drawing shows them.
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            captions.forEach { caption ->
                Text(
                    stringResource(caption),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }
        Spacer(Modifier.height(Space.md))
        lines.forEach { line ->
            Row(Modifier.padding(vertical = 3.dp), verticalAlignment = Alignment.Top) {
                Spacer(Modifier.padding(top = 8.dp).size(6.dp).background(colors.accent, MaterialTheme.shapes.extraSmall))
                Spacer(Modifier.width(Space.sm))
                Text(stringResource(line), style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

private data class Colors(val ink: Color, val soft: Color, val accent: Color, val water: Color, val food: Color)

private val stroke = Stroke(width = 4f)

/** Three rotis drawn to scale with each other: 15, 18 and 23 cm across. */
private fun DrawScope.Rotis(c: Colors) {
    val sizes = listOf(15f, 18f, 23f)
    val unit = size.height / 24f
    var x = size.width / 2 - (sizes.sum() * unit + 2 * 16.dp.toPx()) / 2
    sizes.forEach { cm ->
        val r = cm * unit / 2
        val center = Offset(x + r, size.height / 2)
        drawCircle(c.food.copy(alpha = 0.35f), r, center)
        drawCircle(c.food, r, center, style = stroke)
        // A few toasted spots, like a roti off the tawa.
        listOf(Offset(-0.3f, -0.2f), Offset(0.25f, 0.1f), Offset(-0.05f, 0.35f)).forEach { o ->
            drawCircle(c.food.copy(alpha = 0.6f), r * 0.09f, Offset(center.x + o.x * r, center.y + o.y * r))
        }
        x += 2 * r + 16.dp.toPx()
    }
}

/** A katori, with the line a 150 g serving reaches (about three quarters full). */
private fun DrawScope.Katori(c: Colors) {
    val w = size.height * 1.7f
    val left = (size.width - w) / 2
    val top = size.height * 0.15f
    val bowl = Path().apply {
        moveTo(left, top)
        lineTo(left + w, top)
        cubicTo(left + w, size.height * 0.95f, left, size.height * 0.95f, left, top)
        close()
    }
    drawPath(bowl, c.soft)
    val fill = Path().apply {
        val y = top + (size.height - top) * 0.22f
        moveTo(left + w * 0.04f, y)
        lineTo(left + w * 0.96f, y)
        cubicTo(left + w * 0.94f, size.height * 0.9f, left + w * 0.06f, size.height * 0.9f, left + w * 0.04f, y)
        close()
    }
    drawPath(fill, c.food.copy(alpha = 0.7f))
    drawPath(bowl, c.ink, style = stroke)
}

/** A plate with rice on it, and one cup of rice beside it for scale. */
private fun DrawScope.Plate(c: Colors) {
    val r = size.height * 0.46f
    val center = Offset(size.width / 2 - r * 0.5f, size.height / 2)
    drawCircle(c.soft, r, center)
    drawCircle(c.ink, r, center, style = stroke)
    drawOval(Color.White.copy(alpha = 0.9f), Offset(center.x - r * 0.6f, center.y - r * 0.45f), Size(r * 1.2f, r * 0.9f))
    val cupW = r * 0.7f
    val cupLeft = center.x + r + 20.dp.toPx()
    drawRoundRect(c.soft, Offset(cupLeft, size.height * 0.35f), Size(cupW, size.height * 0.55f), CornerRadius(12f))
    drawRoundRect(Color.White.copy(alpha = 0.9f), Offset(cupLeft + 6f, size.height * 0.42f), Size(cupW - 12f, size.height * 0.45f), CornerRadius(8f))
    drawRoundRect(c.ink, Offset(cupLeft, size.height * 0.35f), Size(cupW, size.height * 0.55f), CornerRadius(12f), style = stroke)
}

/** A 200 ml chai cup and a 250 ml glass, to scale with each other. */
private fun DrawScope.Drinks(c: Colors) {
    val h = size.height * 0.85f
    val cupW = h * 0.75f
    val glassW = h * 0.6f
    val gap = 40.dp.toPx()
    val start = (size.width - cupW - glassW - gap) / 2
    val base = size.height * 0.95f
    // Cup: 200 ml, a little shorter than the glass.
    val cupH = h * 0.7f
    drawRoundRect(c.food.copy(alpha = 0.55f), Offset(start, base - cupH * 0.85f), Size(cupW, cupH * 0.85f), CornerRadius(14f))
    drawRoundRect(c.ink, Offset(start, base - cupH), Size(cupW, cupH), CornerRadius(14f), style = stroke)
    drawArc(c.ink, -90f, 180f, false, Offset(start + cupW - cupW * 0.15f, base - cupH * 0.8f), Size(cupW * 0.4f, cupH * 0.45f), style = stroke)
    // Glass: 250 ml.
    val gx = start + cupW + gap
    drawRect(c.water.copy(alpha = 0.45f), Offset(gx, base - h * 0.85f), Size(glassW, h * 0.85f))
    drawRect(c.ink, Offset(gx, base - h), Size(glassW, h), style = stroke)
}

/** Your spoon (5 ml) and a tablespoon (15 ml): the tablespoon holds three spoons. */
private fun DrawScope.Spoons(c: Colors) {
    fun spoon(x: Float, bowlW: Float, label: Int) {
        val y = size.height / 2
        drawOval(c.soft, Offset(x, y - bowlW * 0.35f), Size(bowlW, bowlW * 0.7f))
        drawOval(c.ink, Offset(x, y - bowlW * 0.35f), Size(bowlW, bowlW * 0.7f), style = stroke)
        drawRoundRect(c.ink, Offset(x + bowlW, y - 5f), Size(bowlW * 1.6f, 10f), CornerRadius(5f))
        repeat(label) { i -> drawCircle(c.accent, 7f, Offset(x + bowlW * (0.3f + 0.2f * i), y)) }
    }
    val small = size.height * 0.38f
    val big = size.height * 0.62f
    spoon(size.width * 0.06f, small, 1)
    spoon(size.width * 0.52f, big, 3)
}

/** Hand rules: the palm for meat, a cupped hand for nuts, a fist for a cup. */
private fun DrawScope.Hand(c: Colors) {
    val h = size.height * 0.8f
    val y = size.height * 0.1f
    val w = h * 0.7f
    val gap = (size.width - 3 * w) / 4
    // Palm with fingers.
    val x1 = gap
    drawRoundRect(c.soft, Offset(x1, y + h * 0.35f), Size(w, h * 0.65f), CornerRadius(w * 0.25f))
    repeat(4) { i -> drawRoundRect(c.soft, Offset(x1 + w * (0.05f + 0.23f * i), y), Size(w * 0.19f, h * 0.45f), CornerRadius(w * 0.1f)) }
    drawRoundRect(MacroColors.Protein.copy(alpha = 0.6f), Offset(x1 + w * 0.1f, y + h * 0.45f), Size(w * 0.8f, h * 0.45f), CornerRadius(w * 0.2f))
    // Cupped hand with nuts.
    val x2 = 2 * gap + w
    drawArc(c.soft, 0f, 180f, true, Offset(x2, y + h * 0.2f), Size(w, h * 0.7f))
    repeat(6) { i -> drawCircle(c.food, w * 0.07f, Offset(x2 + w * (0.25f + 0.1f * i), y + h * 0.55f - (i % 2) * w * 0.06f)) }
    // Fist.
    val x3 = 3 * gap + 2 * w
    drawRoundRect(c.soft, Offset(x3, y + h * 0.15f), Size(w, h * 0.75f), CornerRadius(w * 0.3f))
    repeat(3) { i -> drawLine(c.ink.copy(alpha = 0.4f), Offset(x3 + w * 0.15f, y + h * (0.35f + 0.15f * i)), Offset(x3 + w * 0.85f, y + h * (0.35f + 0.15f * i)), 3f) }
}

@Preview(showBackground = true, heightDp = 2200, backgroundColor = 0xFF0B0B0D)
@Composable
private fun PortionGuidePreview() {
    NivalaTheme(darkTheme = true) { PortionGuideScreen(onBack = {}) }
}
