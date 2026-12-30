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
import pk.nivala.core.domain.settings.MealReminders
import pk.nivala.core.domain.settings.SettingsDataSource
import pk.nivala.core.domain.settings.WaterReminders

class DataStoreSettingsDataSource(private val store: DataStore<Preferences>) : SettingsDataSource {

    override fun observeSettings(): Flow<AppSettings> = store.data.map { it.toSettings() }.distinctUntilChanged()

    override suspend fun update(change: (AppSettings) -> AppSettings) {
        store.edit { p ->
            val next = change(p.toSettings())
            p[SHOW_URDU] = next.showUrdu
            p[EATING_WARNINGS] = next.eatingWarnings
            p[MEALS_ON] = next.mealReminders.enabled
            p[MEAL_BREAKFAST] = next.mealReminders.breakfastMinute
            p[MEAL_LUNCH] = next.mealReminders.lunchMinute
            p[MEAL_SNACK] = next.mealReminders.snackMinute
            p[MEAL_DINNER] = next.mealReminders.dinnerMinute
            p[WATER_ON] = next.waterReminders.enabled
            p[WATER_EVERY] = next.waterReminders.everyMinutes
            p[WATER_FROM] = next.waterReminders.fromHour
            p[WATER_TO] = next.waterReminders.toHour
        }
    }

    private fun Preferences.toSettings() = AppSettings(
        showUrdu = this[SHOW_URDU] ?: false,
        eatingWarnings = this[EATING_WARNINGS] ?: true,
        mealReminders = MealReminders().let { d ->
            MealReminders(
                enabled = this[MEALS_ON] ?: d.enabled,
                breakfastMinute = this[MEAL_BREAKFAST] ?: d.breakfastMinute,
                lunchMinute = this[MEAL_LUNCH] ?: d.lunchMinute,
                snackMinute = this[MEAL_SNACK] ?: d.snackMinute,
                dinnerMinute = this[MEAL_DINNER] ?: d.dinnerMinute,
            )
        },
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
        val MEALS_ON = booleanPreferencesKey("meal_reminders")
        val MEAL_BREAKFAST = intPreferencesKey("meal_breakfast_min")
        val MEAL_LUNCH = intPreferencesKey("meal_lunch_min")
        val MEAL_SNACK = intPreferencesKey("meal_snack_min")
        val MEAL_DINNER = intPreferencesKey("meal_dinner_min")
        val WATER_ON = booleanPreferencesKey("water_reminders")
        val WATER_EVERY = intPreferencesKey("water_every_min")
        val WATER_FROM = intPreferencesKey("water_from_hour")
        val WATER_TO = intPreferencesKey("water_to_hour")
    }
}
