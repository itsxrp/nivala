package pk.nivala.core.designsystem.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import pk.nivala.core.domain.diary.Meal

// Night-first, like a dashboard you glance at: near-black canvas, soft graphite cards, one coral
// accent for what matters (calories, actions), and food colours for meals, macros and water.
internal object Palette {
    val Coral = Color(0xFFFF4D6D)
    val CoralDeep = Color(0xFFD61F45)
    val OnCoral = Color(0xFF2A0010)

    val Canvas = Color(0xFF0B0B0D)
    val Card = Color(0xFF1C1C1F)
    val CardRaised = Color(0xFF26262A)
    val CardHigh = Color(0xFF2F2F34)
    val Track = Color(0xFF2C2C31)
    val Line = Color(0xFF2C2C30)
    val Text = Color(0xFFF5F5F7)
    val TextSoft = Color(0xFFA1A1A8)

    val Paper = Color(0xFFF2F2F7)
    val Ink = Color(0xFF111114)
    val InkSoft = Color(0xFF5F5F67)
    val PaperTrack = Color(0xFFE4E4EA)
    val PaperLine = Color(0xFFE0E0E6)

    val Mint = Color(0xFF34C77B)
    val Amber = Color(0xFFF5A524)
}

internal val LightColors = lightColorScheme(
    primary = Palette.CoralDeep,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFD9DF),
    onPrimaryContainer = Color(0xFF40000F),
    secondary = Color(0xFF1F8A56),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD3F5E2),
    onSecondaryContainer = Color(0xFF00391D),
    tertiary = Color(0xFF3A63D8),
    onTertiary = Color.White,
    error = Color(0xFFB3261E),
    onError = Color.White,
    errorContainer = Color(0xFFF9DEDC),
    onErrorContainer = Color(0xFF410E0B),
    background = Palette.Paper,
    onBackground = Palette.Ink,
    surface = Palette.Paper,
    onSurface = Palette.Ink,
    surfaceVariant = Palette.PaperTrack,
    onSurfaceVariant = Palette.InkSoft,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color.White,
    surfaceContainer = Color.White,
    surfaceContainerHigh = Color(0xFFF7F7FA),
    surfaceContainerHighest = Color(0xFFEDEDF2),
    outline = Color(0xFF8A8A92),
    outlineVariant = Palette.PaperLine,
    inverseSurface = Color(0xFF2E2E33),
    inverseOnSurface = Color(0xFFF2F2F5),
    inversePrimary = Palette.Coral,
)

internal val DarkColors = darkColorScheme(
    primary = Palette.Coral,
    onPrimary = Palette.OnCoral,
    primaryContainer = Color(0xFF4A1020),
    onPrimaryContainer = Color(0xFFFFD9DF),
    secondary = Palette.Mint,
    onSecondary = Color(0xFF00391D),
    secondaryContainer = Color(0xFF0F3B26),
    onSecondaryContainer = Color(0xFFBDF2D5),
    tertiary = Color(0xFF8EA8FF),
    onTertiary = Color(0xFF0B1E6B),
    error = Color(0xFFFF8A80),
    onError = Color(0xFF5E0B07),
    errorContainer = Color(0xFF8C1D18),
    onErrorContainer = Color(0xFFF9DEDC),
    background = Palette.Canvas,
    onBackground = Palette.Text,
    surface = Palette.Canvas,
    onSurface = Palette.Text,
    surfaceVariant = Palette.Track,
    onSurfaceVariant = Palette.TextSoft,
    surfaceContainerLowest = Color(0xFF070708),
    surfaceContainerLow = Color(0xFF141416),
    surfaceContainer = Palette.Card,
    surfaceContainerHigh = Palette.CardRaised,
    surfaceContainerHighest = Palette.CardHigh,
    outline = Color(0xFF77777F),
    outlineVariant = Palette.Line,
    inverseSurface = Palette.Text,
    inverseOnSurface = Color(0xFF1C1C1F),
    inversePrimary = Palette.CoralDeep,
)

/** Meal colours: chart segments and markers only, always shown next to a text label. */
object MealColors {
    val Breakfast = Color(0xFFF5A524)
    val Lunch = Color(0xFF34C77B)
    val Snack = Color(0xFFC77DDB)
    val Dinner = Color(0xFF6E8BFF)

    fun of(meal: Meal): Color = when (meal) {
        Meal.BREAKFAST -> Breakfast
        Meal.LUNCH -> Lunch
        Meal.SNACK -> Snack
        Meal.DINNER -> Dinner
    }
}

/** Macro colours: bars and dots only, always with a label and number. */
object MacroColors {
    val Protein = Color(0xFFFF4D6D)
    val Carbs = Color(0xFFF5A524)
    val Fat = Color(0xFF9B87F5)
    val Fiber = Color(0xFF34C77B)
}

/** Accent colours for single-purpose trackers. Always paired with an icon and a label. */
object AccentColors {
    /** Paani: water progress, reminders and the water chart. */
    val Water = Color(0xFF2F8FE0)

    /** Logging streak. */
    val Streak = Color(0xFFE5703A)
}
