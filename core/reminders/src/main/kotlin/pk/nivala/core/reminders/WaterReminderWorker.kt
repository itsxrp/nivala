package pk.nivala.core.reminders

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import kotlinx.coroutines.flow.first
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import pk.nivala.core.domain.body.BodyDataSource
import pk.nivala.core.domain.profile.ProfileDataSource
import pk.nivala.core.domain.settings.SettingsDataSource
import java.time.LocalDate
import java.time.LocalTime

/** Runs every few hours; reminds only inside the chosen hours and only while today's goal is not met. */
class WaterReminderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params), KoinComponent {
    private val settings: SettingsDataSource by inject()
    private val body: BodyDataSource by inject()
    private val profiles: ProfileDataSource by inject()

    override suspend fun doWork(): Result {
        val reminders = settings.observeSettings().first().waterReminders
        if (!reminders.enabled || !reminders.isActiveAt(LocalTime.now().hour)) return Result.success()
        val goal = profiles.observeProfile().first()?.waterGoalMl ?: 2500
        val water = body.waterMl(LocalDate.now())
        if (water < goal) WaterNotifications.show(applicationContext, water, goal)
        return Result.success()
    }
}
