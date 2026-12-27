package pk.nivala.core.designsystem.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.unit.dp
import pk.nivala.core.designsystem.theme.Space

/** Flat card with a hairline border: the basic container on every screen. */
@Composable
fun NivalaCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(Space.xl),
    /** Optional accent: the card gets a light wash and border of this colour (meal cards, water). */
    tint: Color? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = MaterialTheme.shapes.large
    val base = MaterialTheme.colorScheme.surfaceContainer
    val border = BorderStroke(1.dp, tint?.copy(alpha = 0.35f) ?: MaterialTheme.colorScheme.outlineVariant)
    val color = tint?.copy(alpha = 0.09f)?.compositeOver(base) ?: base
    if (onClick != null) {
        Surface(onClick = onClick, modifier = modifier, shape = shape, color = color, border = border) {
            Column(Modifier.padding(contentPadding), content = content)
        }
    } else {
        Surface(modifier = modifier, shape = shape, color = color, border = border) {
            Column(Modifier.padding(contentPadding), content = content)
        }
    }
}
