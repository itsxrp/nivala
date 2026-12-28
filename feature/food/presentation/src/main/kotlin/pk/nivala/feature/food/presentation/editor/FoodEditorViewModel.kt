package pk.nivala.feature.food.presentation.editor

import androidx.compose.runtime.Stable
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import pk.nivala.core.domain.food.Accuracy
import pk.nivala.core.domain.food.Food
import pk.nivala.core.domain.food.FoodRepository
import pk.nivala.core.domain.food.FoodSource
import pk.nivala.core.domain.food.Nutrients
import pk.nivala.core.domain.food.RecipeIngredient
import pk.nivala.core.domain.food.Serving
import pk.nivala.core.domain.food.sum
import pk.nivala.core.domain.label.LabelBasis
import pk.nivala.core.domain.label.LabelReader
import pk.nivala.core.domain.label.NutritionLabelParser
import pk.nivala.core.domain.label.ParsedLabel
import pk.nivala.core.domain.util.Result
import pk.nivala.feature.food.presentation.FoodEditorRoute
import java.util.Locale
import java.util.UUID
import kotlin.math.abs
import kotlin.math.roundToInt

/** Which side of the pack a photo shows. GALLERY is a photo picked later: everything is read from it. */
enum class ScanKind { FRONT, NUTRITION, INGREDIENTS, GALLERY }

/** One field that is missing or out of range, shown above the save button. */
enum class EditorProblem { NAME, SERVING_GRAMS, KCAL, MACROS, TOO_DENSE, COOKED_WEIGHT, NO_INGREDIENTS }

sealed interface ScanMessage {
    data class Read(val values: Int, val foundName: Boolean, val foundIngredients: Boolean) : ScanMessage
    data object NothingFound : ScanMessage
    data object Failed : ScanMessage
}

data class ServingRowUi(val label: String = "", val grams: String = "")

data class IngredientRowUi(val key: String, val name: String, val grams: String, val isFatSource: Boolean, val kcalPer100: Int)

data class PickerResultUi(val id: String, val name: String, val kcalPer100: Int)

@Stable
data class PickerUi(val query: String = "", val results: List<PickerResultUi> = emptyList())

@Stable
data class FoodEditorState(
    val isLoading: Boolean = false,
    /** Null for a new food. */
    val editingId: String? = null,
    val canRestore: Boolean = false,
    val name: String = "",
    val brand: String = "",
    val barcode: String? = null,
    val basis: LabelBasis = LabelBasis.PER_100G,
    val servings: List<ServingRowUi> = listOf(ServingRowUi()),
    val kcal: String = "",
    val protein: String = "",
    val carbs: String = "",
    val fat: String = "",
    val fibre: String = "",
    val sugar: String = "",
    val satFat: String = "",
    val sodium: String = "",
    val ingredientsText: String = "",
    /** True when the nutrition is worked out from the ingredient weights below. */
    val recipeMode: Boolean = false,
    val recipe: List<IngredientRowUi> = emptyList(),
    val cookedGrams: String = "",
    val macroKcal: Int? = null,
    val problem: EditorProblem? = null,
    val isSaving: Boolean = false,
    val scanning: ScanKind? = null,
    val scanned: Set<ScanKind> = emptySet(),
    val scanMessage: ScanMessage? = null,
    val picker: PickerUi? = null,
)

sealed interface FoodEditorAction {
    data class OnNameChange(val value: String) : FoodEditorAction
    data class OnBrandChange(val value: String) : FoodEditorAction
    data class OnBasisChange(val basis: LabelBasis) : FoodEditorAction
    data class OnServingLabelChange(val index: Int, val value: String) : FoodEditorAction
    data class OnServingGramsChange(val index: Int, val value: String) : FoodEditorAction
    data object OnAddServing : FoodEditorAction
    data class OnRemoveServing(val index: Int) : FoodEditorAction
    data class OnKcalChange(val value: String) : FoodEditorAction
    data class OnProteinChange(val value: String) : FoodEditorAction
    data class OnCarbsChange(val value: String) : FoodEditorAction
    data class OnFatChange(val value: String) : FoodEditorAction
    data class OnFibreChange(val value: String) : FoodEditorAction
    data class OnSugarChange(val value: String) : FoodEditorAction
    data class OnSatFatChange(val value: String) : FoodEditorAction
    data class OnSodiumChange(val value: String) : FoodEditorAction
    data class OnIngredientsTextChange(val value: String) : FoodEditorAction
    data object OnStartRecipe : FoodEditorAction
    data class OnIngredientGramsChange(val index: Int, val value: String) : FoodEditorAction
    data class OnRemoveIngredient(val index: Int) : FoodEditorAction
    data class OnCookedGramsChange(val value: String) : FoodEditorAction
    data object OnAddIngredientClick : FoodEditorAction
    data class OnPickerQueryChange(val value: String) : FoodEditorAction
    data class OnPickerSelect(val id: String) : FoodEditorAction
    data object OnPickerDismiss : FoodEditorAction
    data class OnScanClick(val kind: ScanKind) : FoodEditorAction
    data class OnPhotoTaken(val kind: ScanKind, val uri: String) : FoodEditorAction
    data object OnCameraUnavailable : FoodEditorAction
    data object OnRestoreClick : FoodEditorAction
    data object OnSaveClick : FoodEditorAction
    data object OnBackClick : FoodEditorAction
}

sealed interface FoodEditorEvent {
    data class Saved(val foodId: String, val meal: String?, val date: String?, val wasEdit: Boolean) : FoodEditorEvent
    data class OpenCamera(val kind: ScanKind) : FoodEditorEvent
    data object Back : FoodEditorEvent
}

/**
 * Creates a food from its pack (typed, or read from photos), or edits any food: its calories,
 * nutrients, servings, the ingredients printed on the pack, and for home dishes the recipe itself.
 * Every food is stored per 100 g, so portions, the oil control and the tables work the same way.
 */
class FoodEditorViewModel(
    private val savedStateHandle: SavedStateHandle,
    private val foods: FoodRepository,
    private val labelReader: LabelReader,
) : ViewModel() {
    private val route = savedStateHandle.toRoute<FoodEditorRoute>()

    private val _state = MutableStateFlow(
        FoodEditorState(barcode = route.barcode, name = route.name.orEmpty(), editingId = route.foodId, isLoading = route.foodId != null),
    )
    val state = _state.asStateFlow()

    private val _events = Channel<FoodEditorEvent>()
    val events = _events.receiveAsFlow()

    private var original: Food? = null
    private val ingredientNutrients = mutableMapOf<String, Nutrients>()
    private var pickerJob: Job? = null
    private var brands: List<String> = emptyList()

    init {
        route.foodId?.let(::load)
        viewModelScope.launch { brands = foods.knownBrands() }
        if (route.scan && savedStateHandle.get<Boolean>(KEY_AUTO_SCAN) != true) {
            savedStateHandle[KEY_AUTO_SCAN] = true
            viewModelScope.launch { _events.send(FoodEditorEvent.OpenCamera(ScanKind.FRONT)) }
        }
    }

    private fun load(id: String) = viewModelScope.launch {
        val food = foods.getFood(id) ?: run { _state.update { it.copy(isLoading = false, editingId = null) }; return@launch }
        original = food
        val recipe = food.recipe?.map { r ->
            val per100 = resolve(r.key)?.per100g
                ?: Nutrients(kcal = if (r.gramsPer100 > 0) r.kcalPer100 / r.gramsPer100 * 100 else 0.0, 0.0, 0.0, 0.0)
            ingredientNutrients[r.key] = per100
            IngredientRowUi(r.key, r.name, num(r.gramsPer100), r.isFatSource, per100.kcal.roundToInt())
        }.orEmpty()
        val n = food.per100g
        _state.update {
            it.copy(
                isLoading = false,
                canRestore = foods.hasOriginal(food.id),
                name = food.name,
                brand = food.brand.orEmpty(),
                barcode = food.barcode,
                servings = food.servings.filter { s -> s.label != "100 g" }.map { s -> ServingRowUi(s.label, num(s.grams)) }
                    .ifEmpty { listOf(ServingRowUi()) },
                kcal = num(n.kcal), protein = num(n.proteinG), carbs = num(n.carbsG), fat = num(n.fatG),
                fibre = n.fiberG?.let(::num).orEmpty(), sugar = n.sugarG?.let(::num).orEmpty(),
                satFat = n.saturatedFatG?.let(::num).orEmpty(), sodium = n.sodiumMg?.let { mg -> num(mg, 0) }.orEmpty(),
                ingredientsText = food.ingredientsText.orEmpty(),
                recipeMode = recipe.isNotEmpty(),
                recipe = recipe,
                // Recipe weights are stored per 100 g of the cooked dish.
                cookedGrams = if (recipe.isNotEmpty()) "100" else "",
            ).withRecipeTotals()
        }
    }

    private suspend fun resolve(key: String): Food? = foods.getFood(key) ?: foods.getFood("i_$key") ?: foods.getFood("g_$key")

    fun onAction(action: FoodEditorAction) {
        when (action) {
            is FoodEditorAction.OnNameChange -> edit { copy(name = action.value.take(80)) }
            is FoodEditorAction.OnBrandChange -> edit { copy(brand = action.value.take(40)) }
            is FoodEditorAction.OnBasisChange -> edit { copy(basis = action.basis) }
            is FoodEditorAction.OnServingLabelChange -> edit {
                copy(servings = servings.mapIndexed { i, s -> if (i == action.index) s.copy(label = action.value.take(40)) else s })
            }
            is FoodEditorAction.OnServingGramsChange -> edit {
                copy(servings = servings.mapIndexed { i, s -> if (i == action.index) s.copy(grams = action.value.num()) else s })
            }
            FoodEditorAction.OnAddServing -> edit { copy(servings = (servings + ServingRowUi()).take(8)) }
            is FoodEditorAction.OnRemoveServing -> edit {
                copy(servings = servings.filterIndexed { i, _ -> i != action.index }.ifEmpty { listOf(ServingRowUi()) })
            }
            is FoodEditorAction.OnKcalChange -> edit { copy(kcal = action.value.num()) }
            is FoodEditorAction.OnProteinChange -> edit { copy(protein = action.value.num()) }
            is FoodEditorAction.OnCarbsChange -> edit { copy(carbs = action.value.num()) }
            is FoodEditorAction.OnFatChange -> edit { copy(fat = action.value.num()) }
            is FoodEditorAction.OnFibreChange -> edit { copy(fibre = action.value.num()) }
            is FoodEditorAction.OnSugarChange -> edit { copy(sugar = action.value.num()) }
            is FoodEditorAction.OnSatFatChange -> edit { copy(satFat = action.value.num()) }
            is FoodEditorAction.OnSodiumChange -> edit { copy(sodium = action.value.num()) }
            is FoodEditorAction.OnIngredientsTextChange -> edit { copy(ingredientsText = action.value.take(1000)) }
            FoodEditorAction.OnStartRecipe -> edit { copy(recipeMode = true, basis = LabelBasis.PER_100G, picker = PickerUi()) }
            is FoodEditorAction.OnIngredientGramsChange -> edit {
                copy(recipe = recipe.mapIndexed { i, r -> if (i == action.index) r.copy(grams = action.value.num()) else r })
            }
            is FoodEditorAction.OnRemoveIngredient -> edit { copy(recipe = recipe.filterIndexed { i, _ -> i != action.index }) }
            is FoodEditorAction.OnCookedGramsChange -> edit { copy(cookedGrams = action.value.num()) }
            FoodEditorAction.OnAddIngredientClick -> {
                _state.update { it.copy(picker = PickerUi()) }
                search("")
            }
            is FoodEditorAction.OnPickerQueryChange -> {
                _state.update { it.copy(picker = it.picker?.copy(query = action.value.take(40))) }
                search(action.value)
            }
            is FoodEditorAction.OnPickerSelect -> addIngredient(action.id)
            FoodEditorAction.OnPickerDismiss -> _state.update { it.copy(picker = null) }
            is FoodEditorAction.OnScanClick -> viewModelScope.launch { _events.send(FoodEditorEvent.OpenCamera(action.kind)) }
            is FoodEditorAction.OnPhotoTaken -> readPhoto(action.kind, action.uri)
            FoodEditorAction.OnCameraUnavailable -> _state.update { it.copy(scanMessage = ScanMessage.Failed) }
            FoodEditorAction.OnRestoreClick -> restore()
            FoodEditorAction.OnSaveClick -> save()
            FoodEditorAction.OnBackClick -> viewModelScope.launch { _events.send(FoodEditorEvent.Back) }
        }
    }

    private fun String.num() = filter { it.isDigit() || it == '.' }.take(7)

    private fun edit(block: FoodEditorState.() -> FoodEditorState) = _state.update {
        val s = it.block().withRecipeTotals()
        val kcal = s.kcal.toDoubleOrNull()
        val p = s.protein.toDoubleOrNull()
        val c = s.carbs.toDoubleOrNull()
        val f = s.fat.toDoubleOrNull()
        val fromMacros = if (p != null && c != null && f != null) p * 4 + c * 4 + f * 9 else null
        s.copy(
            macroKcal = if (!s.recipeMode && kcal != null && fromMacros != null && kcal > 0 && abs(fromMacros - kcal) / kcal > 0.2) fromMacros.roundToInt() else null,
            problem = null,
        )
    }

    /** In recipe mode the nutrition fields show what the ingredients add up to, per 100 g cooked. */
    private fun FoodEditorState.withRecipeTotals(): FoodEditorState {
        if (!recipeMode) return this
        val per100 = recipePer100(this) ?: return copy(kcal = "", protein = "", carbs = "", fat = "", fibre = "", sugar = "", satFat = "", sodium = "")
        return copy(
            kcal = num(per100.kcal, 0), protein = num(per100.proteinG), carbs = num(per100.carbsG), fat = num(per100.fatG),
            fibre = per100.fiberG?.let(::num).orEmpty(), sugar = per100.sugarG?.let(::num).orEmpty(),
            satFat = per100.saturatedFatG?.let(::num).orEmpty(), sodium = per100.sodiumMg?.let { num(it, 0) }.orEmpty(),
        )
    }

    /** Weight of the finished dish; when not weighed, the raw ingredients' total (no water lost). */
    private fun cookedWeight(s: FoodEditorState): Double? =
        s.cookedGrams.toDoubleOrNull()?.takeIf { it > 0 }
            ?: s.recipe.sumOf { it.grams.toDoubleOrNull() ?: 0.0 }.takeIf { it > 0 }

    private fun recipePer100(s: FoodEditorState): Nutrients? {
        val cooked = cookedWeight(s) ?: return null
        if (s.recipe.isEmpty()) return null
        val total = s.recipe.map { r -> (ingredientNutrients[r.key] ?: Nutrients.ZERO) * ((r.grams.toDoubleOrNull() ?: 0.0) / 100) }.sum()
        return total * (100 / cooked)
    }

    private fun search(query: String) {
        pickerJob?.cancel()
        pickerJob = viewModelScope.launch {
            delay(150)
            val results = foods.search(query, category = null, limit = 30).first()
                .filter { it.recipe == null } // ingredients, not other dishes
                .map { PickerResultUi(it.id, it.name, it.per100g.kcal.roundToInt()) }
            _state.update { it.copy(picker = it.picker?.copy(results = results)) }
        }
    }

    private fun addIngredient(id: String) = viewModelScope.launch {
        val food = foods.getFood(id) ?: return@launch
        ingredientNutrients[food.id] = food.per100g
        val isFat = Regex("oil|ghee|butter|banaspati|makhan", RegexOption.IGNORE_CASE).containsMatchIn(food.name)
        edit {
            copy(
                picker = null,
                recipe = recipe + IngredientRowUi(food.id, food.name, "", isFat, food.per100g.kcal.roundToInt()),
            )
        }
    }

    // ---- photos ----

    private fun readPhoto(kind: ScanKind, uri: String) {
        _state.update { it.copy(scanning = kind, scanMessage = null) }
        viewModelScope.launch {
            when (val read = labelReader.read(uri)) {
                is Result.Error -> _state.update { it.copy(scanning = null, scanMessage = ScanMessage.Failed) }
                is Result.Success -> {
                    val label = NutritionLabelParser.parse(read.data, brands)
                    applyLabel(kind, label)
                }
            }
        }
    }

    private fun applyLabel(kind: ScanKind, p: ParsedLabel) {
        val everything = kind == ScanKind.GALLERY
        val takeName = (kind == ScanKind.FRONT || everything) && p.name != null
        val takeNutrition = p.nutrientCount >= 2 && (kind == ScanKind.NUTRITION || everything || p.nutrientCount >= 3)
        val takeIngredients = p.ingredients != null && (kind == ScanKind.INGREDIENTS || everything || _state.value.ingredientsText.isBlank())
        edit {
            var s = this
            if (takeName && (kind == ScanKind.FRONT || s.name.isBlank())) s = s.copy(name = p.name!!.take(80))
            if ((kind == ScanKind.FRONT || everything) && p.brand != null && s.brand.isBlank()) s = s.copy(brand = p.brand!!)
            if (takeNutrition && !s.recipeMode) {
                s = s.copy(
                    basis = p.basis,
                    kcal = p.kcal?.let { num(it, 0) } ?: s.kcal,
                    protein = p.proteinG?.let(::num) ?: s.protein,
                    carbs = p.carbsG?.let(::num) ?: s.carbs,
                    fat = p.fatG?.let(::num) ?: s.fat,
                    fibre = p.fiberG?.let(::num) ?: s.fibre,
                    sugar = p.sugarG?.let(::num) ?: s.sugar,
                    satFat = p.saturatedFatG?.let(::num) ?: s.satFat,
                    sodium = p.sodiumMg?.let { num(it, 0) } ?: s.sodium,
                )
                p.servingGrams?.let { g ->
                    val first = s.servings.firstOrNull() ?: ServingRowUi()
                    val updated = first.copy(label = first.label.ifBlank { "1 serving" }, grams = num(g))
                    s = s.copy(servings = listOf(updated) + s.servings.drop(1))
                }
            }
            if (takeIngredients) s = s.copy(ingredientsText = p.ingredients!!)
            s.copy(
                scanning = null,
                scanned = s.scanned + kind,
                scanMessage = if (!takeName && !takeNutrition && !takeIngredients) ScanMessage.NothingFound
                else ScanMessage.Read(if (takeNutrition) p.nutrientCount else 0, takeName, takeIngredients),
            )
        }
    }

    // ---- save ----

    private fun validate(s: FoodEditorState): EditorProblem? {
        if (s.name.isBlank()) return EditorProblem.NAME
        val badServing = s.servings.any { row ->
            val g = row.grams.toDoubleOrNull()
            (row.grams.isNotEmpty() || row.label.isNotBlank()) && (g == null || g !in 0.5..5000.0)
        }
        if (badServing) return EditorProblem.SERVING_GRAMS
        val firstGrams = s.servings.firstOrNull()?.grams?.toDoubleOrNull()
        if (!s.recipeMode && s.basis == LabelBasis.PER_SERVING && firstGrams == null) return EditorProblem.SERVING_GRAMS
        if (s.recipeMode) {
            if (s.recipe.none { (it.grams.toDoubleOrNull() ?: 0.0) > 0 }) return EditorProblem.NO_INGREDIENTS
            val cooked = cookedWeight(s) ?: return EditorProblem.COOKED_WEIGHT
            if (cooked !in 1.0..50000.0) return EditorProblem.COOKED_WEIGHT
            val per100 = recipePer100(s) ?: return EditorProblem.COOKED_WEIGHT
            if (per100.kcal > 900) return EditorProblem.COOKED_WEIGHT
            return null
        }
        val kcal = s.kcal.toDoubleOrNull() ?: return EditorProblem.KCAL
        val p = s.protein.toDoubleOrNull() ?: return EditorProblem.MACROS
        val c = s.carbs.toDoubleOrNull() ?: return EditorProblem.MACROS
        val f = s.fat.toDoubleOrNull() ?: return EditorProblem.MACROS
        val factor = if (s.basis == LabelBasis.PER_SERVING) 100.0 / firstGrams!! else 1.0
        // Nothing is denser than pure fat: 900 kcal and 100 g of nutrients per 100 g.
        if (kcal * factor > 900 || (p + c + f) * factor > 101) return EditorProblem.TOO_DENSE
        if (kcal <= 0 && p + c + f > 0) return EditorProblem.KCAL
        return null
    }

    private fun save() {
        val s = _state.value
        validate(s)?.let { problem -> _state.update { it.copy(problem = problem) }; return }
        _state.update { it.copy(isSaving = true) }
        val servings = s.servings.mapNotNull { row ->
            val g = row.grams.toDoubleOrNull() ?: return@mapNotNull null
            Serving(row.label.trim().ifEmpty { "1 serving" }, g)
        } + Serving("100 g", 100.0)
        val per100: Nutrients
        val recipe: List<RecipeIngredient>?
        if (s.recipeMode) {
            val cooked = cookedWeight(s)!!
            per100 = recipePer100(s)!!
            recipe = s.recipe.filter { (it.grams.toDoubleOrNull() ?: 0.0) > 0 }.map { r ->
                val g = r.grams.toDouble()
                RecipeIngredient(
                    key = r.key,
                    name = r.name,
                    gramsPer100 = g / cooked * 100,
                    kcalPer100 = (ingredientNutrients[r.key]?.kcal ?: 0.0) * g / cooked,
                    isFatSource = r.isFatSource,
                )
            }
        } else {
            val factor = if (s.basis == LabelBasis.PER_SERVING) 100.0 / s.servings.first().grams.toDouble() else 1.0
            val label = Nutrients(
                kcal = s.kcal.toDouble(),
                proteinG = s.protein.toDouble(),
                carbsG = s.carbs.toDouble(),
                fatG = s.fat.toDouble(),
                fiberG = s.fibre.toDoubleOrNull(),
                sugarG = s.sugar.toDoubleOrNull(),
                sodiumMg = s.sodium.toDoubleOrNull(),
                saturatedFatG = s.satFat.toDoubleOrNull(),
            ) * factor
            // The label form has no micronutrient fields: an edited food keeps the values of its source.
            val o = original?.per100g
            per100 = if (o == null) label else {
                label.copy(
                    addedSugarG = o.addedSugarG?.let { a -> label.sugarG?.let { minOf(a, it) } ?: a },
                    calciumMg = o.calciumMg, ironMg = o.ironMg, potassiumMg = o.potassiumMg,
                    magnesiumMg = o.magnesiumMg, vitaminDMcg = o.vitaminDMcg, vitaminB12Mcg = o.vitaminB12Mcg,
                    cholesterolMg = o.cholesterolMg,
                )
            }
            recipe = null
        }
        val old = original
        val photos = s.scanned.isNotEmpty()
        val food = Food(
            id = old?.id ?: ("u_" + UUID.randomUUID().toString().take(12)),
            name = s.name.trim(),
            urdu = old?.urdu,
            brand = s.brand.trim().ifEmpty { null },
            barcode = s.barcode,
            category = old?.category ?: if (s.recipeMode) "home_recipe" else "custom",
            source = old?.source ?: FoodSource.CUSTOM,
            accuracy = Accuracy.USER,
            reference = reference(old, photos, s),
            per100g = per100,
            servings = servings,
            recipe = recipe,
            ingredientsText = s.ingredientsText.trim().ifEmpty { null },
            isEdited = old?.isEdited ?: false,
        )
        viewModelScope.launch {
            val result = if (old != null) foods.saveEditedFood(food) else foods.saveCustomFood(food)
            when (result) {
                is Result.Success -> _events.send(FoodEditorEvent.Saved(food.id, route.meal, route.date, wasEdit = old != null))
                is Result.Error -> _state.update { it.copy(isSaving = false) }
            }
        }
    }

    private fun reference(old: Food?, photos: Boolean, s: FoodEditorState): String {
        if (old != null) {
            val base = old.reference.removePrefix(EDITED_PREFIX).substringAfter(BASED_ON, old.reference)
            return "$EDITED_PREFIX$BASED_ON$base"
        }
        val how = when {
            s.recipeMode -> "Your recipe, calculated from lab-tested ingredients"
            photos -> "Read from photos of the pack label and checked by you"
            else -> "Typed from the pack label"
        }
        return if (s.barcode != null) "$how (barcode ${s.barcode})" else how
    }

    private fun restore() {
        val id = original?.id ?: return
        viewModelScope.launch {
            if (foods.restoreOriginal(id) != null) _events.send(FoodEditorEvent.Saved(id, route.meal, route.date, wasEdit = true))
        }
    }

    private companion object {
        const val KEY_AUTO_SCAN = "auto_scan_done"
        const val EDITED_PREFIX = "Edited by you. "
        const val BASED_ON = "Based on: "
    }
}

internal fun num(v: Double, decimals: Int = 1): String {
    val s = String.format(Locale.US, "%.${decimals}f", v)
    return if (decimals > 0) s.trimEnd('0').trimEnd('.') else s
}
