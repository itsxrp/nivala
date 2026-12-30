package pk.nivala.core.reminders

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import pk.nivala.core.domain.body.BodyDataSource
import pk.nivala.core.domain.diary.DiaryDataSource
import pk.nivala.core.domain.diary.Meal
import pk.nivala.core.domain.profile.ProfileDataSource
import pk.nivala.core.domain.settings.SettingsDataSource
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/** A reminder alarm went off: post it if it still applies, then set the next one. */
class ReminderReceiver : BroadcastReceiver(), KoinComponent {
    private val settings: SettingsDataSource by inject()
    private val body: BodyDataSource by inject()
    private val profiles: ProfileDataSource by inject()
    private val diary: DiaryDataSource by inject()

    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val s = settings.observeSettings().first()
                // A minute ahead, so an alarm that fires a little early does not land on the same slot again.
                val next = LocalDateTime.now().plusMinutes(1)
                val profile = profiles.observeProfile().first()
                when (intent.action) {
                    ReminderAlarms.ACTION_WATER -> {
                        val r = s.waterReminders
                        if (profile != null && r.enabled && r.isActiveAt(LocalTime.now().hour)) {
                            val goal = profile.waterGoalMl
                            val water = body.waterMl(LocalDate.now())
                            if (water < goal) WaterNotifications.show(context, water, goal)
                        }
                        ReminderAlarms.scheduleWater(context, s, next)
                    }
                    ReminderAlarms.ACTION_MEAL -> {
                        val meal = intent.getStringExtra(ReminderAlarms.EXTRA_MEAL)?.let { runCatching { Meal.valueOf(it) }.getOrNull() }
                            ?: return@launch
                        if (profile != null && s.mealReminders.enabled) {
                            val logged = diary.observeDay(LocalDate.now()).first().any { it.meal == meal }
                            if (!logged) MealNotifications.show(context, meal)
                        }
                        ReminderAlarms.scheduleMeal(context, s, meal, next)
                    }
                }
            } finally {
                pending.finish()
            }
        }
    }
}

/** After a reboot, an app update or a clock change, alarms are gone or wrong: set them again. */
class RescheduleReceiver : BroadcastReceiver(), KoinComponent {
    private val settings: SettingsDataSource by inject()

    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                ReminderAlarms.scheduleAll(context, settings.observeSettings().first())
            } finally {
                pending.finish()
            }
        }
    }
}
