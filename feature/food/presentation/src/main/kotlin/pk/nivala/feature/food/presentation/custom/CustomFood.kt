package pk.nivala.feature.food.presentation.custom

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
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
import pk.nivala.core.domain.food.Accuracy
import pk.nivala.core.domain.food.Food
import pk.nivala.core.domain.food.FoodRepository
import pk.nivala.core.domain.food.FoodSource
import pk.nivala.core.domain.food.Nutrients
import pk.nivala.core.domain.food.Serving
import pk.nivala.core.domain.util.Result
import pk.nivala.core.presentation.ObserveAsEvents
import pk.nivala.feature.food.presentation.CustomFoodRoute
import pk.nivala.feature.food.presentation.R
import java.util.UUID
import kotlin.math.abs
import kotlin.math.roundToInt

enum class LabelBasis { PER_100G, PER_SERVING }

/** One field that is missing or out of range, shown under the save button. */
enum class CustomFoodProblem { NAME, SERVING_GRAMS, KCAL, MACROS, TOO_DENSE }

data class CustomFoodState(
    val name: String = "",
    val brand: String = "",
    val barcode: String? = null,
    val basis: LabelBasis = LabelBasis.PER_100G,
    val servingName: String = "",
    val servingGrams: String = "",
    val kcal: String = "",
    val protein: String = "",
    val carbs: String = "",
    val fat: String = "",
    val fibre: String = "",
    val sugar: String = "",
    /** kcal the macros add up to, when that is more than 20% away from the label's kcal. */
    val macroKcal: Int? = null,
    val problem: CustomFoodProblem? = null,
    val isSaving: Boolean = false,
)

sealed interface CustomFoodAction {
    data class OnNameChange(val value: String) : CustomFoodAction
    data class OnBrandChange(val value: String) : CustomFoodAction
    data class OnBasisChange(val basis: LabelBasis) : CustomFoodAction
    data class OnServingNameChange(val value: String) : CustomFoodAction
    data class OnServingGramsChange(val value: String) : CustomFoodAction
    data class OnKcalChange(val value: String) : CustomFoodAction
    data class OnProteinChange(val value: String) : CustomFoodAction
    data class OnCarbsChange(val value: String) : CustomFoodAction
    data class OnFatChange(val value: String) : CustomFoodAction
    data class OnFibreChange(val value: String) : CustomFoodAction
    data class OnSugarChange(val value: String) : CustomFoodAction
    data object OnSaveClick : CustomFoodAction
    data object OnBackClick : CustomFoodAction
}

sealed interface CustomFoodEvent {
    data class Saved(val foodId: String, val meal: String?, val date: String?) : CustomFoodEvent
    data object Back : CustomFoodEvent
}

/**
 * A food typed from a pack label. Values are stored per 100 g like every other food, so portions,
 * the oil control and the per-100 g table all work the same way.
 */
class CustomFoodViewModel(
    savedStateHandle: SavedStateHandle,
    private val foods: FoodRepository,
) : ViewModel() {
    private val route = savedStateHandle.toRoute<CustomFoodRoute>()

    private val _state = MutableStateFlow(CustomFoodState(barcode = route.barcode, name = route.name.orEmpty()))
    val state = _state.asStateFlow()

    private val _events = Channel<CustomFoodEvent>()
    val events = _events.receiveAsFlow()

    fun onAction(action: CustomFoodAction) {
        when (action) {
            is CustomFoodAction.OnNameChange -> edit { copy(name = action.value.take(80)) }
            is CustomFoodAction.OnBrandChange -> edit { copy(brand = action.value.take(40)) }
            is CustomFoodAction.OnBasisChange -> edit { copy(basis = action.basis) }
            is CustomFoodAction.OnServingNameChange -> edit { copy(servingName = action.value.take(30)) }
            is CustomFoodAction.OnServingGramsChange -> edit { copy(servingGrams = action.value.num()) }
            is CustomFoodAction.OnKcalChange -> edit { copy(kcal = action.value.num()) }
            is CustomFoodAction.OnProteinChange -> edit { copy(protein = action.value.num()) }
            is CustomFoodAction.OnCarbsChange -> edit { copy(carbs = action.value.num()) }
            is CustomFoodAction.OnFatChange -> edit { copy(fat = action.value.num()) }
            is CustomFoodAction.OnFibreChange -> edit { copy(fibre = action.value.num()) }
            is CustomFoodAction.OnSugarChange -> edit { copy(sugar = action.value.num()) }
            CustomFoodAction.OnSaveClick -> save()
            CustomFoodAction.OnBackClick -> viewModelScope.launch { _events.send(CustomFoodEvent.Back) }
        }
    }

    private fun String.num() = filter { it.isDigit() || it == '.' }.take(6)

    private fun edit(block: CustomFoodState.() -> CustomFoodState) = _state.update {
        val s = it.block()
        val kcal = s.kcal.toDoubleOrNull()
        val p = s.protein.toDoubleOrNull()
        val c = s.carbs.toDoubleOrNull()
        val f = s.fat.toDoubleOrNull()
        val fromMacros = if (p != null && c != null && f != null) p * 4 + c * 4 + f * 9 else null
        s.copy(
            macroKcal = if (kcal != null && fromMacros != null && kcal > 0 && abs(fromMacros - kcal) / kcal > 0.2) fromMacros.roundToInt() else null,
            problem = null,
        )
    }

    private fun validate(s: CustomFoodState): CustomFoodProblem? {
        if (s.name.isBlank()) return CustomFoodProblem.NAME
        val grams = s.servingGrams.toDoubleOrNull()
        if (s.basis == LabelBasis.PER_SERVING && (grams == null || grams !in 1.0..2000.0)) return CustomFoodProblem.SERVING_GRAMS
        if (s.basis == LabelBasis.PER_100G && s.servingGrams.isNotEmpty() && (grams == null || grams !in 1.0..2000.0)) {
            return CustomFoodProblem.SERVING_GRAMS
        }
        val kcal = s.kcal.toDoubleOrNull() ?: return CustomFoodProblem.KCAL
        val p = s.protein.toDoubleOrNull() ?: return CustomFoodProblem.MACROS
        val c = s.carbs.toDoubleOrNull() ?: return CustomFoodProblem.MACROS
        val f = s.fat.toDoubleOrNull() ?: return CustomFoodProblem.MACROS
        val factor = if (s.basis == LabelBasis.PER_SERVING) 100.0 / grams!! else 1.0
        // Nothing is denser than pure fat: 900 kcal and 100 g of nutrients per 100 g.
        if (kcal * factor > 900 || (p + c + f) * factor > 101) return CustomFoodProblem.TOO_DENSE
        if (kcal <= 0) return CustomFoodProblem.KCAL
        return null
    }

    private fun save() {
        val s = _state.value
        validate(s)?.let { problem -> _state.update { it.copy(problem = problem) }; return }
        _state.update { it.copy(isSaving = true) }
        val grams = s.servingGrams.toDoubleOrNull()
        val factor = if (s.basis == LabelBasis.PER_SERVING) 100.0 / grams!! else 1.0
        val servingLabel = s.servingName.trim().ifEmpty { "1 serving" }
        val servings = buildList {
            if (grams != null) add(Serving("$servingLabel (${grams.clean()} g)", grams))
            add(Serving("100 g", 100.0))
        }
        val food = Food(
            id = "u_" + UUID.randomUUID().toString().take(12),
            name = s.name.trim(),
            urdu = null,
            brand = s.brand.trim().ifEmpty { null },
            barcode = s.barcode,
            category = "custom",
            source = FoodSource.CUSTOM,
            accuracy = Accuracy.USER,
            reference = if (s.barcode != null) "Typed from the pack label (barcode ${s.barcode})" else "Typed from the pack label",
            per100g = Nutrients(
                kcal = s.kcal.toDouble(),
                proteinG = s.protein.toDouble(),
                carbsG = s.carbs.toDouble(),
                fatG = s.fat.toDouble(),
                fiberG = s.fibre.toDoubleOrNull(),
                sugarG = s.sugar.toDoubleOrNull(),
            ) * factor,
            servings = servings,
            recipe = null,
        )
        viewModelScope.launch {
            when (foods.saveCustomFood(food)) {
                is Result.Success -> _events.send(CustomFoodEvent.Saved(food.id, route.meal, route.date))
                is Result.Error -> _state.update { it.copy(isSaving = false) }
            }
        }
    }

    private fun Double.clean() = if (this % 1.0 == 0.0) toInt().toString() else toString()
}

@Composable
fun CustomFoodRoot(
    onSaved: (foodId: String, meal: String?, date: String?) -> Unit,
    onBack: () -> Unit,
    viewModel: CustomFoodViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    ObserveAsEvents(viewModel.events) {
        when (it) {
            is CustomFoodEvent.Saved -> onSaved(it.foodId, it.meal, it.date)
            CustomFoodEvent.Back -> onBack()
        }
    }
    CustomFoodScreen(state, viewModel::onAction)
}

@Composable
fun CustomFoodScreen(state: CustomFoodState, onAction: (CustomFoodAction) -> Unit) {
    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding()) {
        Row(Modifier.padding(Space.xs), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { onAction(CustomFoodAction.OnBackClick) }) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.food_back))
            }
            Text(stringResource(R.string.custom_title), style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.semantics { heading() })
        }
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = Space.gutter),
            verticalArrangement = Arrangement.spacedBy(Space.md),
        ) {
            Text(
                if (state.barcode != null) stringResource(R.string.custom_help_barcode, state.barcode) else stringResource(R.string.custom_help),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedTextField(state.name, { onAction(CustomFoodAction.OnNameChange(it)) }, Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.custom_name)) }, singleLine = true,
                isError = state.problem == CustomFoodProblem.NAME,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words))
            OutlinedTextField(state.brand, { onAction(CustomFoodAction.OnBrandChange(it)) }, Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.custom_brand)) }, singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words))

            Text(stringResource(R.string.custom_basis), style = MaterialTheme.typography.titleSmall)
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                LabelBasis.entries.forEachIndexed { i, basis ->
                    SegmentedButton(
                        selected = state.basis == basis,
                        onClick = { onAction(CustomFoodAction.OnBasisChange(basis)) },
                        shape = SegmentedButtonDefaults.itemShape(i, LabelBasis.entries.size),
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Text(stringResource(if (basis == LabelBasis.PER_100G) R.string.custom_per_100 else R.string.custom_per_serving))
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
                OutlinedTextField(state.servingName, { onAction(CustomFoodAction.OnServingNameChange(it)) }, Modifier.weight(1.4f),
                    label = { Text(stringResource(R.string.custom_serving_name)) }, singleLine = true,
                    placeholder = { Text(stringResource(R.string.custom_serving_hint)) })
                NumberField(state.servingGrams, { onAction(CustomFoodAction.OnServingGramsChange(it)) },
                    stringResource(if (state.basis == LabelBasis.PER_SERVING) R.string.custom_serving_g else R.string.custom_serving_g_optional),
                    "g", Modifier.weight(1f), isError = state.problem == CustomFoodProblem.SERVING_GRAMS)
            }

            Text(
                stringResource(if (state.basis == LabelBasis.PER_100G) R.string.custom_values_100 else R.string.custom_values_serving),
                style = MaterialTheme.typography.titleSmall,
            )
            NumberField(state.kcal, { onAction(CustomFoodAction.OnKcalChange(it)) }, stringResource(R.string.quick_kcal), "kcal",
                isError = state.problem == CustomFoodProblem.KCAL || state.problem == CustomFoodProblem.TOO_DENSE)
            val macroError = state.problem == CustomFoodProblem.MACROS || state.problem == CustomFoodProblem.TOO_DENSE
            Row(horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
                NumberField(state.protein, { onAction(CustomFoodAction.OnProteinChange(it)) }, stringResource(R.string.macro_protein), "g", Modifier.weight(1f), macroError)
                NumberField(state.carbs, { onAction(CustomFoodAction.OnCarbsChange(it)) }, stringResource(R.string.macro_carbs), "g", Modifier.weight(1f), macroError)
                NumberField(state.fat, { onAction(CustomFoodAction.OnFatChange(it)) }, stringResource(R.string.macro_fat), "g", Modifier.weight(1f), macroError)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
                NumberField(state.fibre, { onAction(CustomFoodAction.OnFibreChange(it)) }, stringResource(R.string.custom_fibre), "g", Modifier.weight(1f))
                NumberField(state.sugar, { onAction(CustomFoodAction.OnSugarChange(it)) }, stringResource(R.string.custom_sugar), "g", Modifier.weight(1f))
            }
            state.macroKcal?.let {
                Text(stringResource(R.string.quick_mismatch, it), color = MaterialTheme.colorScheme.secondary,
                    style = MaterialTheme.typography.bodySmall)
            }
        }
        state.problem?.let {
            Text(
                stringResource(problemText(it)),
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(horizontal = Space.gutter, vertical = Space.xs),
            )
        }
        Button(
            onClick = { onAction(CustomFoodAction.OnSaveClick) },
            enabled = !state.isSaving,
            modifier = Modifier.fillMaxWidth().padding(Space.gutter).heightIn(min = 56.dp),
        ) { Text(stringResource(R.string.custom_save), style = MaterialTheme.typography.titleMedium) }
    }
}

private fun problemText(problem: CustomFoodProblem) = when (problem) {
    CustomFoodProblem.NAME -> R.string.custom_err_name
    CustomFoodProblem.SERVING_GRAMS -> R.string.custom_err_grams
    CustomFoodProblem.KCAL -> R.string.custom_err_kcal
    CustomFoodProblem.MACROS -> R.string.custom_err_macros
    CustomFoodProblem.TOO_DENSE -> R.string.custom_err_dense
}

@Composable
private fun NumberField(
    value: String,
    onChange: (String) -> Unit,
    label: String,
    suffix: String,
    modifier: Modifier = Modifier.fillMaxWidth(),
    isError: Boolean = false,
) {
    OutlinedTextField(value, onChange, modifier, label = { Text(label, maxLines = 1) }, suffix = { Text(suffix) }, singleLine = true,
        isError = isError, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
}

@Preview(showBackground = true, heightDp = 900)
@Composable
private fun CustomFoodPreview() {
    NivalaTheme {
        CustomFoodScreen(
            CustomFoodState(name = "Chocolate cream biscuit", basis = LabelBasis.PER_SERVING,
                servingName = "1 pack", servingGrams = "30", kcal = "150", protein = "2", carbs = "20", fat = "7"),
            {},
        )
    }
}
