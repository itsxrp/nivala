package pk.nivala.core.presentation

import java.text.NumberFormat
import java.util.Locale
import kotlin.math.roundToInt

object Format {
    private val grouped = NumberFormat.getIntegerInstance(Locale.US)

    fun kcal(value: Double): String = grouped.format(value.roundToInt())

    fun kcal(value: Int): String = grouped.format(value)

    /** Grams with one decimal under 10 g, whole grams above. */
    fun grams(value: Double): String =
        if (value < 10) String.format(Locale.US, "%.1f", value).removeSuffix(".0") else value.roundToInt().toString()

    fun kg(value: Double): String = String.format(Locale.US, "%.1f", value)

    fun signedKg(value: Double): String = (if (value > 0) "+" else "") + String.format(Locale.US, "%.1f", value)
}
