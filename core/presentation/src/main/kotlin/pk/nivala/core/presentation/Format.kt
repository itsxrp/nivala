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

    /** 1250 ml -> "1.25", 2500 -> "2.5", 2000 -> "2". */
    fun litres(ml: Int): String = String.format(Locale.US, "%.2f", ml / 1000.0).trimEnd('0').trimEnd('.')

    /** 90 -> "1½ h", 120 -> "2 h", 45 -> "45 min". */
    fun interval(minutes: Int): String = when {
        minutes < 60 -> "$minutes min"
        minutes % 60 == 0 -> "${minutes / 60} h"
        minutes % 60 == 30 -> "${minutes / 60}½ h"
        else -> "${minutes / 60} h ${minutes % 60} min"
    }
}
