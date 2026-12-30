package pk.nivala.core.reminders

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import pk.nivala.core.domain.diary.Meal
import pk.nivala.core.domain.settings.AppSettings
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * Sets one alarm for the next water reminder and one per meal. Alarms survive the app being closed
 * (unlike a periodic job, which ColorOS and other skins hold back), and fire in Doze too.
 * The times are fixed clock slots, so setting them again changes nothing: safe on every app start.
 * Exact when the phone allows it ("Alarms & reminders" access), otherwise within a 10-minute window.
 */
internal object ReminderAlarms {
    const val ACTION_WATER = "pk.nivala.action.WATER_REMINDER"
    const val ACTION_MEAL = "pk.nivala.action.MEAL_REMINDER"
    const val EXTRA_MEAL = "meal"
    private const val WINDOW_MS = 10 * 60 * 1000L

    fun scheduleAll(context: Context, settings: AppSettings, now: LocalDateTime = LocalDateTime.now()) {
        scheduleWater(context, settings, now)
        Meal.entries.forEach { scheduleMeal(context, settings, it, now) }
    }

    fun scheduleWater(context: Context, settings: AppSettings, now: LocalDateTime = LocalDateTime.now()) {
        val r = settings.waterReminders
        set(context, waterIntent(context), if (r.enabled) r.nextAfter(now) else null)
    }

    fun scheduleMeal(context: Context, settings: AppSettings, meal: Meal, now: LocalDateTime = LocalDateTime.now()) {
        val m = settings.mealReminders
        set(context, mealIntent(context, meal), if (m.enabled) m.nextAfter(meal, now) else null)
    }

    private fun set(context: Context, intent: PendingIntent, at: LocalDateTime?) {
        val alarms = context.getSystemService(AlarmManager::class.java)
        alarms.cancel(intent)
        if (at == null) return
        val millis = at.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        if (Build.VERSION.SDK_INT < 31 || alarms.canScheduleExactAlarms()) {
            alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, millis, intent)
        } else {
            // Without "Alarms & reminders" access: within 10 minutes. Plain inexact alarms may come an hour late.
            alarms.setWindow(AlarmManager.RTC_WAKEUP, millis, WINDOW_MS, intent)
        }
    }

    private fun waterIntent(context: Context) = PendingIntent.getBroadcast(
        context, 10,
        Intent(context, ReminderReceiver::class.java).setAction(ACTION_WATER),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    private fun mealIntent(context: Context, meal: Meal) = PendingIntent.getBroadcast(
        context, 20 + meal.ordinal,
        Intent(context, ReminderReceiver::class.java).setAction(ACTION_MEAL).putExtra(EXTRA_MEAL, meal.name),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )
}
