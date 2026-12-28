package pk.nivala.feature.food.presentation.search

import androidx.compose.runtime.Stable
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import pk.nivala.core.domain.diary.DiaryDataSource
import pk.nivala.core.domain.diary.Meal
import pk.nivala.core.domain.diary.SavedMeal
import pk.nivala.core.domain.diary.SavedMealDataSource
import kotlin.math.roundToInt
import pk.nivala.core.domain.food.FoodRepository
import pk.nivala.core.domain.settings.SettingsDataSource
import pk.nivala.core.domain.util.Result
import pk.nivala.core.presentation.UiText
import pk.nivala.core.presentation.toUiText
import pk.nivala.feature.food.presentation.FoodRowUi
import pk.nivala.feature.food.presentation.FoodSearchRoute
import pk.nivala.feature.food.presentation.LogTarget
import pk.nivala.feature.food.presentation.R
import pk.nivala.feature.food.presentation.toFoodRowUi

data class CategoryUi(val key: String, val count: Int)

/** A saved set meal, as the "My meals" row shows it. */
data class SavedMealUi(
    val id: Long,
    val name: String,
    val kcal: Int,
    /** "Chai · Roti × 2 · Omelette" */
    val summary: String,
    val items: List<Pair<String, Int>>,
)

@Stable
data class FoodSearchState(
    val query: String = "",
    val category: String? = null,
    val categories: List<CategoryUi> = emptyList(),
    val results: List<FoodRowUi> = emptyList(),
    val recent: List<FoodRowUi> = emptyList(),
    val meal: Meal = Meal.LUNCH,
    val showBack: Boolean = true,
    val isLookingUp: Boolean = false,
    val isLoading: Boolean = true,
    val showUrdu: Boolean = false,
    val savedMeals: List<SavedMealUi> = emptyList(),
    /** The saved meal whose "log it?" dialog is open. */
    val openMeal: SavedMealUi? = null,
)

sealed interface FoodSearchAction {
    data class OnQueryChange(val query: String) : FoodSearchAction
    data class OnCategorySelect(val category: String?) : FoodSearchAction
    data class OnMealSelect(val meal: Meal) : FoodSearchAction
    data class OnFoodClick(val id: String) : FoodSearchAction
    data object OnScanClick : FoodSearchAction
    data class OnBarcodeScanned(val code: String) : FoodSearchAction
    data object OnScanUnavailable : FoodSearchAction
    data object OnQuickAddClick : FoodSearchAction
    data object OnPortionGuideClick : FoodSearchAction
    data object OnCreateFoodClick : FoodSearchAction
    data object OnScanLabelClick : FoodSearchAction
    data class OnCreateFromBarcode(val barcode: String) : FoodSearchAction
    data object OnBackClick : FoodSearchAction
    data class OnSavedMealClick(val id: Long) : FoodSearchAction
    data object OnLogSavedMeal : FoodSearchAction
    data object OnDeleteSavedMeal : FoodSearchAction
    data object OnSavedMealDismiss : FoodSearchAction
}

sealed interface FoodSearchEvent {
    data class OpenDetail(val foodId: String, val meal: String, val date: String) : FoodSearchEvent
    data class OpenQuickAdd(val meal: String, val date: String) : FoodSearchEvent
    data class OpenCustomFood(val barcode: String?, val name: String?, val meal: String, val date: String) : FoodSearchEvent
    data class OpenScanLabel(val meal: String, val date: String) : FoodSearchEvent
    /** A scanned barcode is in no database: offer to add it from the label. */
    data class OfferCreate(val barcode: String) : FoodSearchEvent
    data object LaunchScanner : FoodSearchEvent
    data class ShowMessage(val text: UiText) : FoodSearchEvent
    data object Back : FoodSearchEvent
    data object OpenPortionGuide : FoodSearchEvent
    data object Logged : FoodSearchEvent
}

@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
class FoodSearchViewModel(
    savedStateHandle: SavedStateHandle,
    private val foods: FoodRepository,
    private val diary: DiaryDataSource,
    settings: SettingsDataSource,
    private val savedMealSource: SavedMealDataSource,
) : ViewModel() {

    private var savedMeals: List<SavedMeal> = emptyList()

    private val route = savedStateHandle.toRoute<FoodSearchRoute>()
    private var target = LogTarget.from(route.meal, route.date)

    private val _state = MutableStateFlow(FoodSearchState(meal = target.meal, showBack = route.showBack))
    val state = _state.asStateFlow()

    private val _events = Channel<FoodSearchEvent>()
    val events = _events.receiveAsFlow()

    private val query = MutableStateFlow("")
    private val category = MutableStateFlow<String?>(null)

    init {
        viewModelScope.launch {
            foods.ensureCatalogue()
            foods.categories().onEach { list ->
                _state.update { s -> s.copy(categories = list.map { CategoryUi(it.category, it.count) }) }
            }.launchIn(this)
        }
        combine(query.debounce(120), category) { q, c -> q to c }
            .flatMapLatest { (q, c) -> foods.search(q, c) }
            .onEach { list -> _state.update { it.copy(results = list.map { f -> f.toFoodRowUi() }, isLoading = false) } }
            .launchIn(viewModelScope)
        settings.observeSettings()
            .onEach { s -> _state.update { it.copy(showUrdu = s.showUrdu) } }
            .launchIn(viewModelScope)
        savedMealSource.observeAll()
            .onEach { list ->
                savedMeals = list
                _state.update { it.copy(savedMeals = list.map { m -> m.toUi() }) }
            }
            .launchIn(viewModelScope)
        diary.observeRecentFoodIds(8)
            .map { ids -> ids.mapNotNull { foods.getFood(it) } }
            .onEach { list -> _state.update { it.copy(recent = list.map { f -> f.toFoodRowUi() }) } }
            .launchIn(viewModelScope)
    }

    fun onAction(action: FoodSearchAction) {
        when (action) {
            is FoodSearchAction.OnQueryChange -> {
                query.value = action.query
                _state.update { it.copy(query = action.query) }
            }
            is FoodSearchAction.OnCategorySelect -> {
                val next = if (category.value == action.category) null else action.category
                category.value = next
                _state.update { it.copy(category = next) }
            }
            is FoodSearchAction.OnMealSelect -> {
                target = target.copy(meal = action.meal)
                _state.update { it.copy(meal = action.meal) }
            }
            is FoodSearchAction.OnFoodClick -> send(FoodSearchEvent.OpenDetail(action.id, target.meal.name, target.date.toString()))
            FoodSearchAction.OnScanClick -> send(FoodSearchEvent.LaunchScanner)
            is FoodSearchAction.OnBarcodeScanned -> lookup(action.code)
            FoodSearchAction.OnScanUnavailable -> send(FoodSearchEvent.ShowMessage(UiText.StringResource(R.string.search_scan_unavailable)))
            FoodSearchAction.OnQuickAddClick -> send(FoodSearchEvent.OpenQuickAdd(target.meal.name, target.date.toString()))
            FoodSearchAction.OnCreateFoodClick -> send(FoodSearchEvent.OpenCustomFood(
                barcode = null,
                name = _state.value.query.trim().takeIf { it.isNotEmpty() }?.replaceFirstChar(Char::uppercase),
                meal = target.meal.name,
                date = target.date.toString(),
            ))
            is FoodSearchAction.OnCreateFromBarcode ->
                send(FoodSearchEvent.OpenCustomFood(action.barcode, null, target.meal.name, target.date.toString()))
            FoodSearchAction.OnScanLabelClick -> send(FoodSearchEvent.OpenScanLabel(target.meal.name, target.date.toString()))
            FoodSearchAction.OnBackClick -> send(FoodSearchEvent.Back)
            FoodSearchAction.OnPortionGuideClick -> send(FoodSearchEvent.OpenPortionGuide)
            is FoodSearchAction.OnSavedMealClick -> _state.update { s -> s.copy(openMeal = s.savedMeals.firstOrNull { it.id == action.id }) }
            FoodSearchAction.OnSavedMealDismiss -> _state.update { it.copy(openMeal = null) }
            FoodSearchAction.OnDeleteSavedMeal -> {
                val id = _state.value.openMeal?.id ?: return
                _state.update { it.copy(openMeal = null) }
                viewModelScope.launch { savedMealSource.delete(id) }
            }
            FoodSearchAction.OnLogSavedMeal -> {
                val meal = savedMeals.firstOrNull { it.id == _state.value.openMeal?.id } ?: return
                _state.update { it.copy(openMeal = null) }
                viewModelScope.launch {
                    meal.toEntries(target.date, target.meal, System.currentTimeMillis()).forEach { diary.add(it) }
                    _events.send(FoodSearchEvent.Logged)
                }
            }
        }
    }

    private fun lookup(code: String) {
        val barcode = code.filter(Char::isDigit)
        if (barcode.length < 8) {
            send(FoodSearchEvent.ShowMessage(UiText.StringResource(R.string.search_scan_bad)))
            return
        }
        _state.update { it.copy(isLookingUp = true) }
        viewModelScope.launch {
            when (val result = foods.findByBarcode(barcode)) {
                is Result.Success -> _events.send(FoodSearchEvent.OpenDetail(result.data.id, target.meal.name, target.date.toString()))
                is Result.Error -> _events.send(
                    if (result.error == pk.nivala.core.domain.util.DataError.Network.NOT_FOUND) FoodSearchEvent.OfferCreate(barcode)
                    else FoodSearchEvent.ShowMessage(result.error.toUiText())
                )
            }
            _state.update { it.copy(isLookingUp = false) }
        }
    }

    private fun SavedMeal.toUi(): SavedMealUi {
        val grouped = items.groupBy { it.name }.map { (name, list) -> name to list.size }
        return SavedMealUi(
            id = id,
            name = name,
            kcal = nutrients.kcal.roundToInt(),
            summary = grouped.joinToString(" · ") { (n, c) -> if (c > 1) "$n × $c" else n },
            items = items.map { it.name + " · " + it.portionLabel to it.nutrients.kcal.roundToInt() },
        )
    }

    private fun send(event: FoodSearchEvent) {
        viewModelScope.launch { _events.send(event) }
    }
}
