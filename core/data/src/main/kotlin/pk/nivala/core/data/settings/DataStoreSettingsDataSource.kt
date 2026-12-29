package pk.nivala.core.data.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import pk.nivala.core.domain.settings.AppSettings
import pk.nivala.core.domain.settings.SettingsDataSource
import pk.nivala.core.domain.settings.WaterReminders

class DataStoreSettingsDataSource(private val store: DataStore<Preferences>) : SettingsDataSource {

    override fun observeSettings(): Flow<AppSettings> = store.data.map { it.toSettings() }.distinctUntilChanged()

    override suspend fun update(change: (AppSettings) -> AppSettings) {
        store.edit { p ->
            val next = change(p.toSettings())
            p[SHOW_URDU] = next.showUrdu
            p[EATING_WARNINGS] = next.eatingWarnings
            p[WATER_ON] = next.waterReminders.enabled
            p[WATER_EVERY] = next.waterReminders.everyMinutes
            p[WATER_FROM] = next.waterReminders.fromHour
            p[WATER_TO] = next.waterReminders.toHour
        }
    }

    private fun Preferences.toSettings() = AppSettings(
        showUrdu = this[SHOW_URDU] ?: false,
        eatingWarnings = this[EATING_WARNINGS] ?: true,
        waterReminders = WaterReminders(
            enabled = this[WATER_ON] ?: false,
            everyMinutes = this[WATER_EVERY] ?: 120,
            fromHour = this[WATER_FROM] ?: 9,
            toHour = this[WATER_TO] ?: 21,
        ),
    )

    private companion object {
        val SHOW_URDU = booleanPreferencesKey("show_urdu")
        val EATING_WARNINGS = booleanPreferencesKey("eating_warnings")
        val WATER_ON = booleanPreferencesKey("water_reminders")
        val WATER_EVERY = intPreferencesKey("water_every_min")
        val WATER_FROM = intPreferencesKey("water_from_hour")
        val WATER_TO = intPreferencesKey("water_to_hour")
    }
}
