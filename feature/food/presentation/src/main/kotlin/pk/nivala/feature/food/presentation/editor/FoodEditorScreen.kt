package pk.nivala.feature.food.presentation.editor

import androidx.compose.foundation.background
import android.content.ActivityNotFoundException
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.ListAlt
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.compose.viewmodel.koinViewModel
import pk.nivala.core.designsystem.components.NivalaCard
import pk.nivala.core.designsystem.theme.NivalaTheme
import pk.nivala.core.designsystem.theme.Space
import pk.nivala.core.domain.label.LabelBasis
import pk.nivala.core.presentation.ObserveAsEvents
import pk.nivala.feature.food.presentation.R
import java.io.File

@Composable
fun FoodEditorRoot(
    onSaved: (foodId: String, meal: String?, date: String?, wasEdit: Boolean) -> Unit,
    onBack: () -> Unit,
    viewModel: FoodEditorViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    // Where the camera writes the current photo; saved so it survives the camera app taking over.
    var pendingKind by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingUri by rememberSaveable { mutableStateOf<String?>(null) }

    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        val kind = pendingKind?.let(ScanKind::valueOf)
        val uri = pendingUri
        if (ok && kind != null && uri != null) viewModel.onAction(FoodEditorAction.OnPhotoTaken(kind, uri))
        pendingKind = null
        pendingUri = null
    }
    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) viewModel.onAction(FoodEditorAction.OnPhotoTaken(ScanKind.GALLERY, uri.toString()))
    }

    fun openCamera(kind: ScanKind) {
        if (kind == ScanKind.GALLERY) {
            gallery.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            return
        }
        val dir = File(context.cacheDir, "labels").apply { mkdirs() }
        // Old photos are not needed once read.
        dir.listFiles()?.filter { it.lastModified() < System.currentTimeMillis() - 60 * 60 * 1000 }?.forEach { it.delete() }
        val file = File(dir, "${kind.name.lowercase()}_${System.currentTimeMillis()}.jpg")
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.labels", file)
        pendingKind = kind.name
        pendingUri = uri.toString()
        try {
            camera.launch(uri)
        } catch (e: ActivityNotFoundException) {
            viewModel.onAction(FoodEditorAction.OnCameraUnavailable)
        }
    }

    ObserveAsEvents(viewModel.events) { event ->
        when (event) {
            is FoodEditorEvent.Saved -> onSaved(event.foodId, event.meal, event.date, event.wasEdit)
            is FoodEditorEvent.OpenCamera -> openCamera(event.kind)
            FoodEditorEvent.Back -> onBack()
        }
    }
    FoodEditorScreen(state, viewModel::onAction)
}

@Composable
fun FoodEditorScreen(state: FoodEditorState, onAction: (FoodEditorAction) -> Unit) {
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).statusBarsPadding().navigationBarsPadding().imePadding()) {
        Row(Modifier.padding(Space.xs), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { onAction(FoodEditorAction.OnBackClick) }) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.food_back))
            }
            Text(
                stringResource(if (state.editingId != null) R.string.editor_title_edit else R.string.custom_title),
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.weight(1f).semantics { heading() },
            )
            if (state.canRestore) {
                TextButton(onClick = { onAction(FoodEditorAction.OnRestoreClick) }) { Text(stringResource(R.string.editor_restore)) }
            }
        }
        if (state.isLoading) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            return@Column
        }
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = Space.gutter),
            verticalArrangement = Arrangement.spacedBy(Space.lg),
        ) {
            if (!state.recipeMode) ScanCard(state, onAction)
            BasicsCard(state, onAction)
            if (state.recipeMode) RecipeCard(state, onAction)
            NutritionCard(state, onAction)
            ServingsCard(state, onAction)
            NivalaCard(Modifier.fillMaxWidth()) {
                SectionTitle(stringResource(R.string.editor_pack_ingredients))
                Text(stringResource(R.string.editor_pack_ingredients_help), style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(Space.sm))
                OutlinedTextField(
                    state.ingredientsText, { onAction(FoodEditorAction.OnIngredientsTextChange(it)) },
                    Modifier.fillMaxWidth().heightIn(min = 96.dp),
                    placeholder = { Text(stringResource(R.string.editor_pack_ingredients_hint)) },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                )
            }
            Spacer(Modifier.height(Space.sm))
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
            onClick = { onAction(FoodEditorAction.OnSaveClick) },
            enabled = !state.isSaving && state.scanning == null,
            modifier = Modifier.fillMaxWidth().padding(horizontal = Space.gutter, vertical = Space.md).heightIn(min = 56.dp),
        ) {
            Text(
                stringResource(if (state.editingId != null) R.string.editor_save_changes else R.string.custom_save),
                style = MaterialTheme.typography.titleMedium,
            )
        }
    }
    state.picker?.let { IngredientPicker(it, onAction) }
}

@Composable
private fun SectionTitle(text: String) {
    Text(text, style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
}

@Composable
private fun ScanCard(state: FoodEditorState, onAction: (FoodEditorAction) -> Unit) {
    NivalaCard(Modifier.fillMaxWidth(), tint = MaterialTheme.colorScheme.primary) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.PhotoCamera, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(Space.sm))
            SectionTitle(stringResource(R.string.editor_scan_title))
        }
        Spacer(Modifier.height(Space.xs))
        Text(stringResource(R.string.editor_scan_help), style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(Space.md))
        Row(horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
            ScanButton(ScanKind.FRONT, Icons.Rounded.Inventory2, R.string.editor_scan_front, state, onAction, Modifier.weight(1f))
            ScanButton(ScanKind.NUTRITION, Icons.Rounded.TableChart, R.string.editor_scan_nutrition, state, onAction, Modifier.weight(1f))
            ScanButton(ScanKind.INGREDIENTS, Icons.Rounded.ListAlt, R.string.editor_scan_ingredients, state, onAction, Modifier.weight(1f))
        }
        TextButton(
            onClick = { onAction(FoodEditorAction.OnScanClick(ScanKind.GALLERY)) },
            enabled = state.scanning == null,
            modifier = Modifier.heightIn(min = 48.dp),
        ) {
            Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(Space.sm))
            Text(stringResource(R.string.editor_scan_gallery))
        }
        state.scanMessage?.let { msg ->
            Text(
                when (msg) {
                    is ScanMessage.Read -> buildList {
                        if (msg.values > 0) add(pluralStringResource(R.plurals.editor_scan_values, msg.values, msg.values))
                        if (msg.foundName) add(stringResource(R.string.editor_scan_found_name))
                        if (msg.foundIngredients) add(stringResource(R.string.editor_scan_found_ingredients))
                    }.joinToString(" · ") + ". " + stringResource(R.string.editor_scan_check)
                    ScanMessage.NothingFound -> stringResource(R.string.editor_scan_nothing)
                    ScanMessage.Failed -> stringResource(R.string.editor_scan_failed)
                },
                style = MaterialTheme.typography.bodyMedium,
                color = if (msg is ScanMessage.Read) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.error,
            )
        }
    }
}

@Composable
private fun ScanButton(
    kind: ScanKind,
    icon: ImageVector,
    label: Int,
    state: FoodEditorState,
    onAction: (FoodEditorAction) -> Unit,
    modifier: Modifier,
) {
    val busy = state.scanning == kind
    val done = kind in state.scanned
    FilledTonalButton(
        onClick = { onAction(FoodEditorAction.OnScanClick(kind)) },
        enabled = state.scanning == null,
        modifier = modifier.heightIn(min = 72.dp),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = Space.xs, vertical = Space.sm),
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            when {
                busy -> CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
                done -> Icon(Icons.Rounded.CheckCircle, contentDescription = null)
                else -> Icon(icon, contentDescription = null)
            }
            Spacer(Modifier.height(4.dp))
            Text(stringResource(label), style = MaterialTheme.typography.labelMedium, maxLines = 1)
        }
    }
}

@Composable
private fun BasicsCard(state: FoodEditorState, onAction: (FoodEditorAction) -> Unit) {
    NivalaCard(Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(Space.sm)) {
            if (state.editingId == null && state.barcode != null) {
                Text(stringResource(R.string.custom_help_barcode, state.barcode), style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            OutlinedTextField(state.name, { onAction(FoodEditorAction.OnNameChange(it)) }, Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.custom_name)) }, singleLine = true,
                isError = state.problem == EditorProblem.NAME,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words))
            OutlinedTextField(state.brand, { onAction(FoodEditorAction.OnBrandChange(it)) }, Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.custom_brand)) }, singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words))
        }
    }
}

@Composable
private fun RecipeCard(state: FoodEditorState, onAction: (FoodEditorAction) -> Unit) {
    NivalaCard(Modifier.fillMaxWidth()) {
        SectionTitle(stringResource(R.string.editor_recipe_title))
        Text(stringResource(R.string.editor_recipe_help), style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(Space.sm))
        state.recipe.forEachIndexed { i, row ->
            if (i > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(Modifier.fillMaxWidth().padding(vertical = Space.xs), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(row.name + if (row.isFatSource) " ●" else "", style = MaterialTheme.typography.bodyLarge,
                        maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(stringResource(R.string.editor_recipe_kcal100, row.kcalPer100), style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Spacer(Modifier.width(Space.sm))
                NumberField(row.grams, { onAction(FoodEditorAction.OnIngredientGramsChange(i, it)) }, stringResource(R.string.editor_grams),
                    "g", Modifier.width(110.dp))
                IconButton(onClick = { onAction(FoodEditorAction.OnRemoveIngredient(i)) }) {
                    Icon(Icons.Rounded.Close, stringResource(R.string.editor_remove_named, row.name))
                }
            }
        }
        OutlinedButton(onClick = { onAction(FoodEditorAction.OnAddIngredientClick) }, modifier = Modifier.padding(top = Space.sm).heightIn(min = 48.dp)) {
            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(Space.sm))
            Text(stringResource(R.string.editor_add_ingredient))
        }
        Spacer(Modifier.height(Space.md))
        NumberField(state.cookedGrams, { onAction(FoodEditorAction.OnCookedGramsChange(it)) }, stringResource(R.string.editor_cooked), "g",
            isError = state.problem == EditorProblem.COOKED_WEIGHT,
            placeholder = stringResource(R.string.editor_cooked_hint))
        Text(stringResource(R.string.editor_cooked_help), style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = Space.xs))
    }
}

@Composable
private fun NutritionCard(state: FoodEditorState, onAction: (FoodEditorAction) -> Unit) {
    val editable = !state.recipeMode
    NivalaCard(Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(Space.sm)) {
            SectionTitle(stringResource(if (state.recipeMode) R.string.editor_nutrition_recipe else R.string.editor_nutrition))
            if (editable) {
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    LabelBasis.entries.forEachIndexed { i, basis ->
                        SegmentedButton(
                            selected = state.basis == basis,
                            onClick = { onAction(FoodEditorAction.OnBasisChange(basis)) },
                            shape = SegmentedButtonDefaults.itemShape(i, LabelBasis.entries.size),
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) {
                            Text(stringResource(if (basis == LabelBasis.PER_100G) R.string.custom_per_100 else R.string.custom_per_serving))
                        }
                    }
                }
            }
            NumberField(state.kcal, { onAction(FoodEditorAction.OnKcalChange(it)) }, stringResource(R.string.quick_kcal), "kcal",
                isError = state.problem == EditorProblem.KCAL || state.problem == EditorProblem.TOO_DENSE, enabled = editable)
            val macroError = state.problem == EditorProblem.MACROS || state.problem == EditorProblem.TOO_DENSE
            Row(horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
                NumberField(state.protein, { onAction(FoodEditorAction.OnProteinChange(it)) }, stringResource(R.string.macro_protein), "g", Modifier.weight(1f), macroError, editable)
                NumberField(state.carbs, { onAction(FoodEditorAction.OnCarbsChange(it)) }, stringResource(R.string.macro_carbs), "g", Modifier.weight(1f), macroError, editable)
                NumberField(state.fat, { onAction(FoodEditorAction.OnFatChange(it)) }, stringResource(R.string.macro_fat), "g", Modifier.weight(1f), macroError, editable)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
                NumberField(state.fibre, { onAction(FoodEditorAction.OnFibreChange(it)) }, stringResource(R.string.custom_fibre), "g", Modifier.weight(1f), enabled = editable)
                NumberField(state.sugar, { onAction(FoodEditorAction.OnSugarChange(it)) }, stringResource(R.string.custom_sugar), "g", Modifier.weight(1f), enabled = editable)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
                NumberField(state.satFat, { onAction(FoodEditorAction.OnSatFatChange(it)) }, stringResource(R.string.editor_sat_fat), "g", Modifier.weight(1f), enabled = editable)
                NumberField(state.sodium, { onAction(FoodEditorAction.OnSodiumChange(it)) }, stringResource(R.string.editor_sodium), "mg", Modifier.weight(1f), enabled = editable)
            }
            state.macroKcal?.let {
                Text(stringResource(R.string.quick_mismatch, it), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
            if (editable) {
                TextButton(onClick = { onAction(FoodEditorAction.OnStartRecipe) }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.editor_start_recipe))
                }
            }
        }
    }
}

@Composable
private fun ServingsCard(state: FoodEditorState, onAction: (FoodEditorAction) -> Unit) {
    NivalaCard(Modifier.fillMaxWidth()) {
        SectionTitle(stringResource(R.string.editor_servings))
        Text(stringResource(R.string.editor_servings_help), style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(Space.sm))
        state.servings.forEachIndexed { i, row ->
            Row(Modifier.padding(vertical = Space.xs), horizontalArrangement = Arrangement.spacedBy(Space.sm), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(row.label, { onAction(FoodEditorAction.OnServingLabelChange(i, it)) }, Modifier.weight(1.4f),
                    label = { Text(stringResource(R.string.custom_serving_name)) }, singleLine = true,
                    placeholder = { Text(stringResource(R.string.custom_serving_hint)) })
                NumberField(row.grams, { onAction(FoodEditorAction.OnServingGramsChange(i, it)) }, stringResource(R.string.editor_grams), "g",
                    Modifier.weight(1f), isError = state.problem == EditorProblem.SERVING_GRAMS)
                if (state.servings.size > 1) {
                    IconButton(onClick = { onAction(FoodEditorAction.OnRemoveServing(i)) }) {
                        Icon(Icons.Rounded.Close, stringResource(R.string.editor_remove_named, row.label.ifBlank { "serving" }))
                    }
                }
            }
        }
        TextButton(onClick = { onAction(FoodEditorAction.OnAddServing) }, modifier = Modifier.heightIn(min = 48.dp)) {
            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(Space.sm))
            Text(stringResource(R.string.editor_add_serving))
        }
    }
}

@Composable
private fun IngredientPicker(picker: PickerUi, onAction: (FoodEditorAction) -> Unit) {
    AlertDialog(
        onDismissRequest = { onAction(FoodEditorAction.OnPickerDismiss) },
        title = { Text(stringResource(R.string.editor_add_ingredient)) },
        text = {
            Column {
                OutlinedTextField(
                    picker.query, { onAction(FoodEditorAction.OnPickerQueryChange(it)) }, Modifier.fillMaxWidth(),
                    placeholder = { Text(stringResource(R.string.editor_picker_hint)) }, singleLine = true,
                )
                Spacer(Modifier.height(Space.sm))
                LazyColumn(Modifier.heightIn(max = 340.dp)) {
                    items(picker.results, key = { it.id }) { r ->
                        Row(
                            Modifier.fillMaxWidth().clickable { onAction(FoodEditorAction.OnPickerSelect(r.id)) }
                                .heightIn(min = 52.dp).padding(vertical = Space.sm),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(r.name, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f), maxLines = 2,
                                overflow = TextOverflow.Ellipsis)
                            Text(stringResource(R.string.editor_recipe_kcal100, r.kcalPer100), style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onAction(FoodEditorAction.OnPickerDismiss) }) { Text(stringResource(R.string.editor_close)) }
        },
    )
}

private fun problemText(problem: EditorProblem) = when (problem) {
    EditorProblem.NAME -> R.string.custom_err_name
    EditorProblem.SERVING_GRAMS -> R.string.custom_err_grams
    EditorProblem.KCAL -> R.string.custom_err_kcal
    EditorProblem.MACROS -> R.string.custom_err_macros
    EditorProblem.TOO_DENSE -> R.string.custom_err_dense
    EditorProblem.COOKED_WEIGHT -> R.string.editor_err_cooked
    EditorProblem.NO_INGREDIENTS -> R.string.editor_err_ingredients
}

@Composable
private fun NumberField(
    value: String,
    onChange: (String) -> Unit,
    label: String,
    suffix: String,
    modifier: Modifier = Modifier.fillMaxWidth(),
    isError: Boolean = false,
    enabled: Boolean = true,
    placeholder: String? = null,
) {
    OutlinedTextField(
        value, onChange, modifier,
        label = { Text(label, maxLines = 1) }, suffix = { Text(suffix) }, singleLine = true,
        isError = isError, enabled = enabled,
        placeholder = placeholder?.let { { Text(it, maxLines = 1) } },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
    )
}

@Preview(showBackground = true, heightDp = 1500)
@Composable
private fun FoodEditorPreview() {
    NivalaTheme(darkTheme = true) {
        FoodEditorScreen(
            FoodEditorState(
                name = "Chocolate chip biscuit", brand = "Peek Freans", basis = LabelBasis.PER_100G,
                servings = listOf(ServingRowUi("1 pack", "38")), kcal = "490", protein = "6.5", carbs = "68", fat = "21",
                scanned = setOf(ScanKind.FRONT, ScanKind.NUTRITION),
                scanMessage = ScanMessage.Read(7, foundName = true, foundIngredients = true),
                ingredientsText = "Wheat flour, sugar, vegetable oil, chocolate chips (12%), salt",
            ),
            {},
        )
    }
}
