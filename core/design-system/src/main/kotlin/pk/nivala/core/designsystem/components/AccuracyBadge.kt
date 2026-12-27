package pk.nivala.core.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import pk.nivala.core.designsystem.R
import pk.nivala.core.domain.food.Accuracy

/** Where the numbers come from. Shown on every food so users know how far to trust them. */
@Composable
fun AccuracyBadge(accuracy: Accuracy, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val (bg, fg, label) = when (accuracy) {
        Accuracy.LAB -> Triple(scheme.primaryContainer, scheme.onPrimaryContainer, R.string.badge_lab)
        Accuracy.LABEL -> Triple(scheme.surfaceContainerHighest, scheme.onSurface, R.string.badge_label)
        Accuracy.ESTIMATED -> Triple(scheme.secondaryContainer, scheme.onSecondaryContainer, R.string.badge_estimated)
        Accuracy.USER -> Triple(scheme.surfaceVariant, scheme.onSurfaceVariant, R.string.badge_user)
    }
    Text(
        text = stringResource(label),
        style = MaterialTheme.typography.labelSmall,
        color = fg,
        modifier = modifier
            .background(bg, RoundedCornerShape(6.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp),
    )
}
