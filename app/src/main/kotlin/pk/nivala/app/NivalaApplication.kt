package pk.nivala.app

import android.app.Application
import org.koin.android.ext.koin.androidContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.koin.android.ext.android.get
import org.koin.core.context.startKoin
import pk.nivala.core.reminders.WaterReminderScheduler
import pk.nivala.app.widget.WidgetUpdater
import pk.nivala.core.data.di.coreDataModule
import pk.nivala.feature.food.presentation.foodPresentationModule
import pk.nivala.feature.goal.presentation.goalPresentationModule
import pk.nivala.feature.progress.presentation.progressPresentationModule
import pk.nivala.feature.today.presentation.todayPresentationModule

class NivalaApplication : Application() {
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onCreate() {
        super.onCreate()
        startKoin {
            androidContext(this@NivalaApplication)
            modules(
                coreDataModule,
                appModule,
                goalPresentationModule,
                todayPresentationModule,
                foodPresentationModule,
                progressPresentationModule,
            )
        }
        // Water reminders follow the settings for as long as the process lives; WorkManager keeps them after that.
        get<WaterReminderScheduler>().start(appScope)
        get<WidgetUpdater>().start(appScope)
    }
}
