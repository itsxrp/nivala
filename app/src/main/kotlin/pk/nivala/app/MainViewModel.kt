package pk.nivala.app

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module
import pk.nivala.core.domain.food.FoodRepository
import pk.nivala.core.domain.profile.ProfileDataSource

data class MainState(
    val isReady: Boolean = false,
    val hasProfile: Boolean = false,
)

class MainViewModel(
    private val profiles: ProfileDataSource,
    private val foods: FoodRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(MainState())
    val state = _state.asStateFlow()

    init {
        viewModelScope.launch {
            // Load the bundled food catalogue while the splash screen is up.
            foods.ensureCatalogue()
            val profile = profiles.observeProfile().first()
            _state.update { MainState(isReady = true, hasProfile = profile != null) }
        }
    }
}

val appModule = module {
    viewModelOf(::MainViewModel)
}
