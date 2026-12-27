package pk.nivala.app

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.koin.core.module.dsl.viewModelOf
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module
import pk.nivala.app.update.UpdateViewModel
import pk.nivala.app.widget.WidgetUpdater
import pk.nivala.core.reminders.WaterReminderScheduler
import pk.nivala.core.domain.food.FoodRepository
import pk.nivala.core.domain.profile.ProfileDataSource
import pk.nivala.core.domain.settings.SettingsDataSource

data class MainState(
    val isReady: Boolean = false,
    val hasProfile: Boolean = false,
    val showUrdu: Boolean = false,
)

class MainViewModel(
    private val profiles: ProfileDataSource,
    private val foods: FoodRepository,
    settings: SettingsDataSource,
) : ViewModel() {
    private val _state = MutableStateFlow(MainState())
    val state = _state.asStateFlow()

    init {
        viewModelScope.launch {
            // Load the bundled food catalogue while the splash screen is up.
            foods.ensureCatalogue()
            val profile = profiles.observeProfile().first()
            _state.update { it.copy(isReady = true, hasProfile = profile != null) }
        }
        settings.observeSettings()
            .onEach { s -> _state.update { it.copy(showUrdu = s.showUrdu) } }
            .launchIn(viewModelScope)
    }
}

val appModule = module {
    viewModelOf(::MainViewModel)
    viewModelOf(::UpdateViewModel)
    single { WaterReminderScheduler(androidContext(), get()) }
    single { WidgetUpdater(androidContext(), get(), get(), get()) }
}
