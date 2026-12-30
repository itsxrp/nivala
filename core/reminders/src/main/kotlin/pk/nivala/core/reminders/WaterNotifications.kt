package pk.nivala.core.reminders

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat

/** Builds and posts the water reminder. Nothing is posted without the notification permission. */
internal object WaterNotifications {
    // "water" was the first channel, at default importance: ColorOS showed it without a pop-up.
    private const val OLD_CHANNEL = "water"
    const val CHANNEL = "water_reminders"
    const val ID = 4100
    private const val GLASS_ML = 250

    fun createChannel(context: Context) {
        val channel = NotificationChannel(CHANNEL, context.getString(R.string.water_channel), NotificationManager.IMPORTANCE_HIGH)
            .apply { description = context.getString(R.string.water_channel_desc) }
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.deleteNotificationChannel(OLD_CHANNEL)
        manager.createNotificationChannel(channel)
    }

    fun canPost(context: Context): Boolean =
        (Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED) && NotificationManagerCompat.from(context).areNotificationsEnabled()

    fun show(context: Context, waterMl: Int, goalMl: Int, added: Boolean = false) {
        if (!canPost(context)) return
        val glasses = waterMl / GLASS_ML
        val goal = (goalMl / GLASS_ML).coerceAtLeast(1)
        val open = context.packageManager.getLaunchIntentForPackage(context.packageName)?.let {
            PendingIntent.getActivity(context, 0, it, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        }
        val add = PendingIntent.getBroadcast(
            context, 1,
            Intent(context, AddWaterReceiver::class.java).setAction(AddWaterReceiver.ACTION),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val builder = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_water)
            .setContentTitle(context.getString(R.string.water_title))
            .setContentText(
                if (added) context.getString(R.string.water_added, glasses, goal)
                else context.getString(R.string.water_text, glasses, goal),
            )
            .setProgress(goal, glasses.coerceAtMost(goal), false)
            .setContentIntent(open)
            .setAutoCancel(true)
            .setOnlyAlertOnce(added)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
        if (glasses < goal) builder.addAction(0, context.getString(R.string.water_add), add)
        try {
            NotificationManagerCompat.from(context).notify(ID, builder.build())
        } catch (e: SecurityException) {
            // Permission was revoked between the check and the post; nothing to do.
        }
    }

    const val GLASS = GLASS_ML
}
