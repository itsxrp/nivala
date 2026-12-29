package pk.nivala.core.domain.settings

import kotlinx.coroutines.flow.Flow

data class WaterReminders(
    val enabled: Boolean = false,
    /** Minutes between reminders. */
    val everyMinutes: Int = 120,
    /** Reminders only between these hours (24 h clock, start inclusive, end exclusive). */
    val fromHour: Int = 9,
    val toHour: Int = 21,
) {
    fun isActiveAt(hour: Int): Boolean = if (fromHour <= toHour) hour in fromHour until toHour else hour >= fromHour || hour < toHour
}

data class AppSettings(
    /** Urdu script next to food and meal names. Off by default. */
    val showUrdu: Boolean = false,
    val waterReminders: WaterReminders = WaterReminders(),
    /** "Watch out" notes on Today when a fried, sweet or salty food comes up too often. On by default. */
    val eatingWarnings: Boolean = true,
)

interface SettingsDataSource {
    fun observeSettings(): Flow<AppSettings>

    suspend fun update(change: (AppSettings) -> AppSettings)
}
