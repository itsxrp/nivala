package pk.nivala.app

import android.app.Application
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin
import pk.nivala.core.data.di.coreDataModule
import pk.nivala.feature.food.presentation.foodPresentationModule
import pk.nivala.feature.goal.presentation.goalPresentationModule
import pk.nivala.feature.progress.presentation.progressPresentationModule
import pk.nivala.feature.today.presentation.todayPresentationModule

class NivalaApplication : Application() {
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
    }
}
