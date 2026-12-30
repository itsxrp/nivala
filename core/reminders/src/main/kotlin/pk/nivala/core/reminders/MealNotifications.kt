package pk.nivala.core.reminders

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import pk.nivala.core.domain.diary.Meal

/** "Logged your lunch?" when nothing is logged for that meal yet. */
internal object MealNotifications {
    private const val CHANNEL = "meal_reminders"
    private const val ID = 4200

    fun createChannel(context: Context) {
        val channel = NotificationChannel(CHANNEL, context.getString(R.string.meal_channel), NotificationManager.IMPORTANCE_HIGH)
            .apply { description = context.getString(R.string.meal_channel_desc) }
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    fun show(context: Context, meal: Meal) {
        if (!WaterNotifications.canPost(context)) return
        val name = context.getString(
            when (meal) {
                Meal.BREAKFAST -> R.string.meal_breakfast
                Meal.LUNCH -> R.string.meal_lunch
                Meal.SNACK -> R.string.meal_snack
                Meal.DINNER -> R.string.meal_dinner
            },
        )
        val open = context.packageManager.getLaunchIntentForPackage(context.packageName)?.let {
            PendingIntent.getActivity(context, 30 + meal.ordinal, it, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        }
        val n = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_meal)
            .setContentTitle(context.getString(R.string.meal_title, name))
            .setContentText(context.getString(R.string.meal_text, name))
            .setContentIntent(open)
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(ID + meal.ordinal, n)
        } catch (e: SecurityException) {
            // Permission was revoked between the check and the post; nothing to do.
        }
    }
}
