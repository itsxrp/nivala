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
import pk.nivala.core.domain.profile.ProfileDataSource
import java.time.LocalDate

/** "+1 glass" straight from the notification, without opening the app. */
class AddWaterReceiver : BroadcastReceiver(), KoinComponent {
    private val body: BodyDataSource by inject()
    private val profiles: ProfileDataSource by inject()

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION) return
        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val today = LocalDate.now()
                body.addWater(today, WaterNotifications.GLASS)
                val goal = profiles.observeProfile().first()?.waterGoalMl ?: 2500
                WaterNotifications.show(context, body.waterMl(today), goal, added = true)
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        const val ACTION = "pk.nivala.action.ADD_WATER"
    }
}
