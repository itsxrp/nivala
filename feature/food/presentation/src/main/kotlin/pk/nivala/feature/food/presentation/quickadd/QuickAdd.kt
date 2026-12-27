package pk.nivala.feature.food.presentation.quickadd

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.koin.compose.viewmodel.koinViewModel
import pk.nivala.core.designsystem.theme.NivalaTheme
import pk.nivala.core.designsystem.theme.Space
import pk.nivala.core.domain.diary.DiaryDataSource
import pk.nivala.core.domain.diary.LogEntry
import pk.nivala.core.domain.diary.Meal
import pk.nivala.core.domain.food.Accuracy
import pk.nivala.core.domain.food.Nutrients
import pk.nivala.core.domain.util.Result
import pk.nivala.core.presentation.ObserveAsEvents
import pk.nivala.feature.food.presentation.LogTarget
import pk.nivala.feature.food.presentation.QuickAddRoute
import pk.nivala.feature.food.presentation.R
import pk.nivala.feature.food.presentation.mealLabel
import kotlin.math.abs

data class QuickAddState(
    val name: String = "",
    val kcal: String = "",
    val protein: String = "",
    val carbs: String = "",
    val fat: String = "",
    val meal: Meal = Meal.LUNCH,
    /** Set when the macros and calories disagree by more than 20%. */
    val macroKcal: Int? = null,
    val isSaving: Boolean = false,
) {
    val canSave: Boolean get() = (kcal.toDoubleOrNull() ?: 0.0) in 1.0..5000.0 && !isSaving
}

sealed interface QuickAddAction {
    data class OnNameChange(val value: String) : QuickAddAction
    data class OnKcalChange(val value: String) : QuickAddAction
    data class OnProteinChange(val value: String) : QuickAddAction
    data class OnCarbsChange(val value: String) : QuickAddAction
    data class OnFatChange(val value: String) : QuickAddAction
    data class OnMealSelect(val meal: Meal) : QuickAddAction
    data object OnSaveClick : QuickAddAction
    data object OnBackClick : QuickAddAction
}

sealed interface QuickAddEvent {
    data object Logged : QuickAddEvent
    data object Back : QuickAddEvent
}

class QuickAddViewModel(
    savedStateHandle: SavedStateHandle,
    private val diary: DiaryDataSource,
) : ViewModel() {
    private val route = savedStateHandle.toRoute<QuickAddRoute>()
    private val target = LogTarget.from(route.meal, route.date)

    private val _state = MutableStateFlow(QuickAddState(meal = target.meal))
    val state = _state.asStateFlow()

    private val _events = Channel<QuickAddEvent>()
    val events = _events.receiveAsFlow()

    fun onAction(action: QuickAddAction) {
        when (action) {
            is QuickAddAction.OnNameChange -> _state.update { it.copy(name = action.value.take(60)) }
            is QuickAddAction.OnKcalChange -> edit { copy(kcal = action.value.num()) }
            is QuickAddAction.OnProteinChange -> edit { copy(protein = action.value.num()) }
            is QuickAddAction.OnCarbsChange -> edit { copy(carbs = action.value.num()) }
            is QuickAddAction.OnFatChange -> edit { copy(fat = action.value.num()) }
            is QuickAddAction.OnMealSelect -> _state.update { it.copy(meal = action.meal) }
            QuickAddAction.OnSaveClick -> save()
            QuickAddAction.OnBackClick -> viewModelScope.launch { _events.send(QuickAddEvent.Back) }
        }
    }

    private fun String.num() = filter { it.isDigit() || it == '.' }.take(6)

    private fun edit(block: QuickAddState.() -> QuickAddState) = _state.update {
        val s = it.block()
        val kcal = s.kcal.toDoubleOrNull()
        val p = s.protein.toDoubleOrNull()
        val c = s.carbs.toDoubleOrNull()
        val f = s.fat.toDoubleOrNull()
        val fromMacros = if (p != null && c != null && f != null) p * 4 + c * 4 + f * 9 else null
        s.copy(macroKcal = if (kcal != null && fromMacros != null && kcal > 0 && abs(fromMacros - kcal) / kcal > 0.2) fromMacros.toInt() else null)
    }

    private fun save() {
        val s = _state.value
        if (!s.canSave) return
        _state.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            val result = diary.add(
                LogEntry(
                    date = target.date,
                    meal = s.meal,
                    foodId = null,
                    name = s.name.trim().ifEmpty { "Quick add" },
                    grams = null,
                    portionLabel = "Quick add",
                    nutrients = Nutrients(
                        kcal = s.kcal.toDouble(),
                        proteinG = s.protein.toDoubleOrNull() ?: 0.0,
                        carbsG = s.carbs.toDoubleOrNull() ?: 0.0,
                        fatG = s.fat.toDoubleOrNull() ?: 0.0,
                    ),
                    accuracy = Accuracy.USER,
                    loggedAtMillis = System.currentTimeMillis(),
                ),
            )
            if (result is Result.Success) _events.send(QuickAddEvent.Logged) else _state.update { it.copy(isSaving = false) }
        }
    }
}

@Composable
fun QuickAddRoot(onLogged: () -> Unit, onBack: () -> Unit, viewModel: QuickAddViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    ObserveAsEvents(viewModel.events) {
        when (it) {
            QuickAddEvent.Logged -> onLogged()
            QuickAddEvent.Back -> onBack()
        }
    }
    QuickAddScreen(state, viewModel::onAction)
}

@Composable
fun QuickAddScreen(state: QuickAddState, onAction: (QuickAddAction) -> Unit) {
    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding()) {
        Row(Modifier.padding(Space.xs), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { onAction(QuickAddAction.OnBackClick) }) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.food_back))
            }
            Text(stringResource(R.string.quick_title), style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.semantics { heading() })
        }
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = Space.gutter),
            verticalArrangement = Arrangement.spacedBy(Space.md),
        ) {
            Text(stringResource(R.string.quick_help), style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            OutlinedTextField(state.name, { onAction(QuickAddAction.OnNameChange(it)) }, Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.quick_name)) }, singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences))
            NumberField(state.kcal, { onAction(QuickAddAction.OnKcalChange(it)) }, stringResource(R.string.quick_kcal), "kcal")
            Row(horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
                NumberField(state.protein, { onAction(QuickAddAction.OnProteinChange(it)) }, stringResource(R.string.macro_protein), "g", Modifier.weight(1f))
                NumberField(state.carbs, { onAction(QuickAddAction.OnCarbsChange(it)) }, stringResource(R.string.macro_carbs), "g", Modifier.weight(1f))
                NumberField(state.fat, { onAction(QuickAddAction.OnFatChange(it)) }, stringResource(R.string.macro_fat), "g", Modifier.weight(1f))
            }
            state.macroKcal?.let {
                Text(stringResource(R.string.quick_mismatch, it), color = MaterialTheme.colorScheme.secondary,
                    style = MaterialTheme.typography.bodySmall)
            }
            Spacer(Modifier.height(Space.sm))
            Row(horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
                Meal.entries.forEach { meal ->
                    FilterChip(state.meal == meal, { onAction(QuickAddAction.OnMealSelect(meal)) },
                        label = { Text(stringResource(mealLabel(meal)), maxLines = 1) })
                }
            }
        }
        Button(
            onClick = { onAction(QuickAddAction.OnSaveClick) },
            enabled = state.canSave,
            modifier = Modifier.fillMaxWidth().padding(Space.gutter).heightIn(min = 56.dp),
        ) { Text(stringResource(R.string.quick_save), style = MaterialTheme.typography.titleMedium) }
    }
}

@Composable
private fun NumberField(value: String, onChange: (String) -> Unit, label: String, suffix: String, modifier: Modifier = Modifier.fillMaxWidth()) {
    OutlinedTextField(value, onChange, modifier, label = { Text(label) }, suffix = { Text(suffix) }, singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
}

@Preview(showBackground = true)
@Composable
private fun QuickAddPreview() {
    NivalaTheme { QuickAddScreen(QuickAddState(name = "Shaadi khana", kcal = "900", protein = "30", carbs = "90", fat = "45"), {}) }
}
