package pk.nivala.core.reminders

import android.content.Context
import androidx.work.WorkManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import pk.nivala.core.domain.settings.SettingsDataSource

/** Keeps the water and meal reminder alarms in step with the settings while the app runs. */
class ReminderScheduler(
    private val context: Context,
    private val settings: SettingsDataSource,
) {
    fun start(scope: CoroutineScope) {
        WaterNotifications.createChannel(context)
        MealNotifications.createChannel(context)
        // Versions up to 1.2 used a periodic job that kept being pushed back; alarms replace it.
        WorkManager.getInstance(context).cancelUniqueWork("water-reminder")
        settings.observeSettings()
            .distinctUntilChangedBy { it.waterReminders to it.mealReminders }
            .onEach { ReminderAlarms.scheduleAll(context, it) }
            .launchIn(scope)
    }
}
