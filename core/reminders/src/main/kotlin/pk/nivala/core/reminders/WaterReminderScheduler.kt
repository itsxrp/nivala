package pk.nivala.core.reminders

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import pk.nivala.core.domain.settings.SettingsDataSource
import java.util.concurrent.TimeUnit

/** Keeps the periodic water reminder in step with the user's settings. */
class WaterReminderScheduler(
    private val context: Context,
    private val settings: SettingsDataSource,
) {
    fun start(scope: CoroutineScope) {
        WaterNotifications.createChannel(context)
        settings.observeSettings()
            .map { it.waterReminders }
            .distinctUntilChanged()
            .onEach { r ->
                val work = WorkManager.getInstance(context)
                if (r.enabled) {
                    val request = PeriodicWorkRequestBuilder<WaterReminderWorker>(
                        r.everyMinutes.toLong().coerceAtLeast(15), TimeUnit.MINUTES,
                    ).setInitialDelay(r.everyMinutes.toLong(), TimeUnit.MINUTES).build()
                    work.enqueueUniquePeriodicWork(WORK, ExistingPeriodicWorkPolicy.UPDATE, request)
                } else {
                    work.cancelUniqueWork(WORK)
                }
            }
            .launchIn(scope)
    }

    private companion object {
        const val WORK = "water-reminder"
    }
}
