package pk.nivala.feature.food.presentation.detail

import androidx.compose.runtime.Stable
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import pk.nivala.core.domain.diary.DiaryDataSource
import pk.nivala.core.domain.diary.LogEntry
import pk.nivala.core.domain.diary.Meal
import pk.nivala.core.domain.food.FatLevel
import pk.nivala.core.domain.food.Food
import pk.nivala.core.domain.food.Nutrients
import pk.nivala.core.domain.food.PortionCalculator
import pk.nivala.core.domain.food.FoodRepository
import pk.nivala.core.domain.settings.SettingsDataSource
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import pk.nivala.core.domain.util.Result
import pk.nivala.core.presentation.Format
import pk.nivala.feature.food.presentation.FoodDetailRoute
import pk.nivala.feature.food.presentation.LogTarget
import java.util.Locale

@Stable
data class FoodDetailState(
    val food: Food? = null,
    /** Index into food.servings, or -1 when the user typed grams. */
    val servingIndex: Int = 0,
    val quantity: Double = 1.0,
    val gramsInput: String = "",
    val fatLevel: FatLevel = FatLevel.NORMAL,
    val meal: Meal = Meal.LUNCH,
    val grams: Double = 0.0,
    val portion: Nutrients = Nutrients.ZERO,
    val isSaving: Boolean = false,
    val notFound: Boolean = false,
    val showUrdu: Boolean = false,
)

sealed interface FoodDetailAction {
    data class OnServingSelect(val index: Int) : FoodDetailAction
    data object OnQuantityMinus : FoodDetailAction
    data object OnQuantityPlus : FoodDetailAction
    data class OnGramsChange(val value: String) : FoodDetailAction
    data class OnFatLevelSelect(val level: FatLevel) : FoodDetailAction
    data class OnMealSelect(val meal: Meal) : FoodDetailAction
    data object OnLogClick : FoodDetailAction
    data object OnBackClick : FoodDetailAction
    data object OnEditClick : FoodDetailAction
    data object OnPortionGuideClick : FoodDetailAction
}

sealed interface FoodDetailEvent {
    data object Logged : FoodDetailEvent
    data object Back : FoodDetailEvent
    data object OpenPortionGuide : FoodDetailEvent
    data class OpenEditor(val foodId: String, val meal: String, val date: String) : FoodDetailEvent
}

class FoodDetailViewModel(
    private val savedStateHandle: SavedStateHandle,
    private val foods: FoodRepository,
    private val diary: DiaryDataSource,
    settings: SettingsDataSource,
) : ViewModel() {

    private val route = savedStateHandle.toRoute<FoodDetailRoute>()
    private val target = LogTarget.from(route.meal, route.date)

    private val _state = MutableStateFlow(FoodDetailState(meal = target.meal))
    val state = _state.asStateFlow()

    private val _events = Channel<FoodDetailEvent>()
    val events = _events.receiveAsFlow()

    init {
        settings.observeSettings()
            .onEach { s -> _state.update { it.copy(showUrdu = s.showUrdu) } }
            .launchIn(viewModelScope)
        viewModelScope.launch {
            val food = foods.getFood(route.foodId)
            if (food == null) {
                _state.update { it.copy(notFound = true) }
                return@launch
            }
            _state.update {
                it.copy(
                    food = food,
                    servingIndex = savedStateHandle[KEY_SERVING] ?: 0,
                    quantity = savedStateHandle[KEY_QTY] ?: 1.0,
                    gramsInput = savedStateHandle[KEY_GRAMS] ?: "",
                ).recompute()
            }
        }
    }

    fun onAction(action: FoodDetailAction) {
        when (action) {
            is FoodDetailAction.OnServingSelect -> {
                savedStateHandle[KEY_SERVING] = action.index
                edit { copy(servingIndex = action.index, gramsInput = "") }
            }
            FoodDetailAction.OnQuantityMinus -> edit { copy(quantity = stepDown(quantity)) }
            FoodDetailAction.OnQuantityPlus -> edit { copy(quantity = (quantity + 0.5).coerceAtMost(20.0)) }
            is FoodDetailAction.OnGramsChange -> {
                val v = action.value.filter { it.isDigit() || it == '.' }.take(6)
                savedStateHandle[KEY_GRAMS] = v
                edit { copy(gramsInput = v, servingIndex = -1, quantity = 1.0) }
            }
            is FoodDetailAction.OnFatLevelSelect -> edit { copy(fatLevel = action.level) }
            is FoodDetailAction.OnMealSelect -> _state.update { it.copy(meal = action.meal) }
            FoodDetailAction.OnLogClick -> log()
            FoodDetailAction.OnBackClick -> viewModelScope.launch { _events.send(FoodDetailEvent.Back) }
            FoodDetailAction.OnPortionGuideClick -> viewModelScope.launch { _events.send(FoodDetailEvent.OpenPortionGuide) }
            FoodDetailAction.OnEditClick -> _state.value.food?.let { food ->
                viewModelScope.launch { _events.send(FoodDetailEvent.OpenEditor(food.id, _state.value.meal.name, target.date.toString())) }
            }
        }
    }

    private fun stepDown(q: Double) = if (q <= 0.5) 0.25 else q - 0.5

    private fun edit(block: FoodDetailState.() -> FoodDetailState) {
        _state.update { it.block().recompute() }
        savedStateHandle[KEY_QTY] = _state.value.quantity
    }

    private fun FoodDetailState.recompute(): FoodDetailState {
        val food = food ?: return this
        val grams = if (servingIndex < 0) gramsInput.toDoubleOrNull() ?: 0.0
        else (food.servings.getOrNull(servingIndex)?.grams ?: 100.0) * quantity
        return copy(grams = grams, portion = PortionCalculator.nutrientsFor(food, grams, fatLevel))
    }

    private fun log() {
        val s = _state.value
        val food = s.food ?: return
        if (s.grams <= 0 || s.isSaving) return
        _state.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            val result = diary.add(
                LogEntry(
                    date = target.date,
                    meal = s.meal,
                    foodId = food.id,
                    name = food.name,
                    grams = s.grams,
                    portionLabel = portionLabel(s, food),
                    fatLevel = if (food.hasAdjustableFat) s.fatLevel else FatLevel.NORMAL,
                    nutrients = s.portion,
                    accuracy = food.accuracy,
                    loggedAtMillis = System.currentTimeMillis(),
                ),
            )
            if (result is Result.Success) _events.send(FoodDetailEvent.Logged)
            else _state.update { it.copy(isSaving = false) }
        }
    }

    private fun portionLabel(s: FoodDetailState, food: Food): String {
        val grams = "${Format.grams(s.grams)} g"
        val base = if (s.servingIndex < 0) grams else {
            val serving = food.servings.getOrNull(s.servingIndex)?.label ?: grams
            val qty = if (s.quantity == 1.0) "" else qtyText(s.quantity) + " × "
            if (serving.contains("g)") || serving == "100 g") "$qty$serving" else "$qty$serving · $grams"
        }
        val oil = when {
            !food.hasAdjustableFat || s.fatLevel == FatLevel.NORMAL -> ""
            s.fatLevel == FatLevel.LESS -> " · less oil"
            else -> " · extra oil"
        }
        return base + oil
    }

    private companion object {
        const val KEY_SERVING = "serving"
        const val KEY_QTY = "qty"
        const val KEY_GRAMS = "grams"
    }
}

internal fun qtyText(q: Double): String = when (q) {
    0.25 -> "¼"
    0.5 -> "½"
    else -> if (q % 1.0 == 0.0) q.toInt().toString() else String.format(Locale.US, "%.1f", q)
}
