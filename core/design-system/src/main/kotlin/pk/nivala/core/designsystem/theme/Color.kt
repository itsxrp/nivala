package pk.nivala.core.designsystem.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import pk.nivala.core.domain.diary.Meal

// "Doodh, Neem, Zafran": milk-white days, neem-green nights, saffron highlights.
internal object Palette {
    val Doodh = Color(0xFFFBF8F3)
    val Ink = Color(0xFF1A1C1B)
    val InkSoft = Color(0xFF5A5F5B)
    val Sand = Color(0xFFF2EDE4)
    val SandLine = Color(0xFFDDD6CA)
    val Neem = Color(0xFF0F6E5A)
    val NeemContainer = Color(0xFFCDEFE3)
    val OnNeemContainer = Color(0xFF00382C)
    val Zafran = Color(0xFFB86E00)
    val ZafranContainer = Color(0xFFFFE2BA)
    val OnZafranContainer = Color(0xFF3F2400)
    val Anaar = Color(0xFFC62F45)
    val AnaarContainer = Color(0xFFFFDADC)

    val Night = Color(0xFF0D1311)
    val NightSurface = Color(0xFF151D1A)
    val NightRaised = Color(0xFF1D2723)
    val NightLine = Color(0xFF2C3833)
    val Moon = Color(0xFFEEF2EF)
    val MoonSoft = Color(0xFFA9B3AE)
    val NeemLight = Color(0xFF5CC9A7)
    val ZafranLight = Color(0xFFF4B04A)
    val AnaarLight = Color(0xFFFF8A95)
}

internal val LightColors = lightColorScheme(
    primary = Palette.Neem,
    onPrimary = Color.White,
    primaryContainer = Palette.NeemContainer,
    onPrimaryContainer = Palette.OnNeemContainer,
    secondary = Palette.Zafran,
    onSecondary = Color.White,
    secondaryContainer = Palette.ZafranContainer,
    onSecondaryContainer = Palette.OnZafranContainer,
    tertiary = Color(0xFF4C5BD4),
    onTertiary = Color.White,
    error = Palette.Anaar,
    onError = Color.White,
    errorContainer = Palette.AnaarContainer,
    onErrorContainer = Color(0xFF410010),
    background = Palette.Doodh,
    onBackground = Palette.Ink,
    surface = Palette.Doodh,
    onSurface = Palette.Ink,
    surfaceVariant = Palette.Sand,
    onSurfaceVariant = Palette.InkSoft,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFFFFDF9),
    surfaceContainer = Color.White,
    surfaceContainerHigh = Palette.Sand,
    surfaceContainerHighest = Color(0xFFEAE3D7),
    outline = Color(0xFF8A8F8A),
    outlineVariant = Palette.SandLine,
    inverseSurface = Color(0xFF2E3130),
    inverseOnSurface = Color(0xFFF0F1EF),
    inversePrimary = Palette.NeemLight,
)

internal val DarkColors = darkColorScheme(
    primary = Palette.NeemLight,
    onPrimary = Color(0xFF00382C),
    primaryContainer = Color(0xFF00513F),
    onPrimaryContainer = Color(0xFFB5F2DC),
    secondary = Palette.ZafranLight,
    onSecondary = Color(0xFF452B00),
    secondaryContainer = Color(0xFF5C3A00),
    onSecondaryContainer = Palette.ZafranContainer,
    tertiary = Color(0xFFBAC3FF),
    onTertiary = Color(0xFF14247E),
    error = Palette.AnaarLight,
    onError = Color(0xFF5E0018),
    errorContainer = Color(0xFF8C1B30),
    onErrorContainer = Palette.AnaarContainer,
    background = Palette.Night,
    onBackground = Palette.Moon,
    surface = Palette.Night,
    onSurface = Palette.Moon,
    surfaceVariant = Palette.NightRaised,
    onSurfaceVariant = Palette.MoonSoft,
    surfaceContainerLowest = Color(0xFF0A0F0D),
    surfaceContainerLow = Color(0xFF121916),
    surfaceContainer = Palette.NightSurface,
    surfaceContainerHigh = Palette.NightRaised,
    surfaceContainerHighest = Color(0xFF26312C),
    outline = Color(0xFF7D8983),
    outlineVariant = Palette.NightLine,
    inverseSurface = Palette.Moon,
    inverseOnSurface = Color(0xFF2B312E),
    inversePrimary = Palette.Neem,
)

/** Meal colours: chart segments and markers only, always shown next to a text label. */
object MealColors {
    val Breakfast = Color(0xFFF2A93B)
    val Lunch = Color(0xFF2E9C7E)
    val Snack = Color(0xFFC77DDB)
    val Dinner = Color(0xFF4C6EF5)

    fun of(meal: Meal): Color = when (meal) {
        Meal.BREAKFAST -> Breakfast
        Meal.LUNCH -> Lunch
        Meal.SNACK -> Snack
        Meal.DINNER -> Dinner
    }
}

/** Macro colours: bars and dots only, always with a label and number. */
object MacroColors {
    val Protein = Color(0xFFD9485F)
    val Carbs = Color(0xFFE9A23B)
    val Fat = Color(0xFF7C6CF2)
    val Fiber = Color(0xFF3FB37F)
}

/** Accent colours for single-purpose trackers. Always paired with an icon and a label. */
object AccentColors {
    /** Paani: water progress, reminders and the water chart. */
    val Water = Color(0xFF2F8FE0)

    /** Logging streak. */
    val Streak = Color(0xFFE5703A)
}
