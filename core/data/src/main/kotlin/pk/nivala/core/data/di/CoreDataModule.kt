package pk.nivala.core.data.di

import androidx.datastore.preferences.preferencesDataStore
import android.content.Context
import androidx.room.Room
import io.ktor.client.engine.okhttp.OkHttp
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module
import pk.nivala.core.data.body.RoomBodyDataSource
import pk.nivala.core.data.diary.RoomDiaryDataSource
import pk.nivala.core.data.diary.RoomSavedMealDataSource
import pk.nivala.core.domain.diary.SavedMealDataSource
import pk.nivala.core.data.food.BundledCatalogue
import pk.nivala.core.data.food.KtorOpenFoodFactsDataSource
import pk.nivala.core.data.food.OfflineFirstFoodRepository
import pk.nivala.core.data.network.HttpClientFactory
import pk.nivala.core.data.profile.DataStoreProfileDataSource
import pk.nivala.core.database.NivalaDatabase
import pk.nivala.core.domain.body.BodyDataSource
import pk.nivala.core.domain.diary.DiaryDataSource
import pk.nivala.core.domain.food.FoodRepository
import pk.nivala.core.domain.profile.ProfileDataSource
import pk.nivala.core.domain.settings.SettingsDataSource
import pk.nivala.core.data.settings.DataStoreSettingsDataSource
import pk.nivala.core.data.label.MlKitLabelReader
import pk.nivala.core.domain.label.LabelReader
import pk.nivala.core.data.update.GitHubAppUpdater
import pk.nivala.core.domain.update.AppUpdater

private val Context.profileStore by preferencesDataStore(name = "profile")
private val Context.settingsStore by preferencesDataStore(name = "settings")

val coreDataModule = module {
    single {
        Room.databaseBuilder(androidContext(), NivalaDatabase::class.java, NivalaDatabase.NAME).build()
    }
    single { get<NivalaDatabase>().foodDao }
    single { get<NivalaDatabase>().diaryDao }
    single { get<NivalaDatabase>().savedMealDao }
    single { HttpClientFactory.create(OkHttp.create()) }

    single { BundledCatalogue(androidContext(), get()) }
    single { KtorOpenFoodFactsDataSource(get()) }
    single<FoodRepository> { OfflineFirstFoodRepository(get(), get(), get()) }
    single<DiaryDataSource> { RoomDiaryDataSource(get()) }
    single<SavedMealDataSource> { RoomSavedMealDataSource(get()) }
    single<BodyDataSource> { RoomBodyDataSource(get()) }
    single<ProfileDataSource> { DataStoreProfileDataSource(androidContext().profileStore) }
    single<SettingsDataSource> { DataStoreSettingsDataSource(androidContext().settingsStore) }
    single<LabelReader> { MlKitLabelReader(androidContext()) }
    single<AppUpdater> { GitHubAppUpdater(androidContext(), get()) }
}
