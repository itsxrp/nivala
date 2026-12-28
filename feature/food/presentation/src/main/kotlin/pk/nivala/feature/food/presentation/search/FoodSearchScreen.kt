package pk.nivala.feature.food.presentation.search

import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.Button
import androidx.compose.material3.AlertDialog
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import pk.nivala.core.designsystem.components.FoodTile
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.foundation.clickable
import pk.nivala.core.designsystem.theme.MacroColors
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PostAdd
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AssistChip
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning
import kotlinx.coroutines.launch
import org.koin.compose.viewmodel.koinViewModel
import pk.nivala.core.designsystem.components.AccuracyBadge
import pk.nivala.core.designsystem.theme.NivalaTheme
import pk.nivala.core.designsystem.theme.Space
import pk.nivala.core.designsystem.theme.UrduStyle
import pk.nivala.core.domain.diary.Meal
import pk.nivala.core.domain.food.Accuracy
import pk.nivala.core.presentation.Format
import pk.nivala.core.presentation.ObserveAsEvents
import pk.nivala.feature.food.presentation.FoodRowUi
import pk.nivala.feature.food.presentation.NutrientFlag
import pk.nivala.feature.food.presentation.label
import pk.nivala.feature.food.presentation.R
import pk.nivala.feature.food.presentation.categoryLabel
import pk.nivala.feature.food.presentation.mealLabel

@Composable
fun FoodSearchRoot(
    onOpenDetail: (String, String, String) -> Unit,
    onOpenQuickAdd: (String, String) -> Unit,
    onOpenCustomFood: (String?, String?, String, String) -> Unit,
    onOpenScanLabel: (String, String) -> Unit,
    onBack: () -> Unit,
    onLogged: () -> Unit,
    onOpenPortionGuide: () -> Unit,
    viewModel: FoodSearchViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    ObserveAsEvents(viewModel.events) { event ->
        when (event) {
            is FoodSearchEvent.OpenDetail -> onOpenDetail(event.foodId, event.meal, event.date)
            is FoodSearchEvent.OpenQuickAdd -> onOpenQuickAdd(event.meal, event.date)
            is FoodSearchEvent.OpenCustomFood -> onOpenCustomFood(event.barcode, event.name, event.meal, event.date)
            is FoodSearchEvent.OpenScanLabel -> onOpenScanLabel(event.meal, event.date)
            is FoodSearchEvent.OfferCreate -> scope.launch {
                snackbar.currentSnackbarData?.dismiss()
                val result = snackbar.showSnackbar(
                    message = context.getString(R.string.search_scan_not_found, event.barcode),
                    actionLabel = context.getString(R.string.search_scan_add),
                    duration = SnackbarDuration.Long,
                )
                if (result == SnackbarResult.ActionPerformed) viewModel.onAction(FoodSearchAction.OnCreateFromBarcode(event.barcode))
            }
            FoodSearchEvent.Back -> onBack()
            FoodSearchEvent.OpenPortionGuide -> onOpenPortionGuide()
            FoodSearchEvent.Logged -> onLogged()
            is FoodSearchEvent.ShowMessage -> scope.launch { snackbar.showSnackbar(event.text.asString(context)) }
            FoodSearchEvent.LaunchScanner -> {
                // Google code scanner: no camera permission needed, the image never leaves the phone.
                val options = GmsBarcodeScannerOptions.Builder()
                    .setBarcodeFormats(Barcode.FORMAT_EAN_13, Barcode.FORMAT_EAN_8, Barcode.FORMAT_UPC_A, Barcode.FORMAT_UPC_E)
                    .enableAutoZoom()
                    .build()
                GmsBarcodeScanning.getClient(context, options).startScan()
                    .addOnSuccessListener { code ->
                        code.rawValue?.let { viewModel.onAction(FoodSearchAction.OnBarcodeScanned(it)) }
                    }
                    .addOnFailureListener { viewModel.onAction(FoodSearchAction.OnScanUnavailable) }
            }
        }
    }
    FoodSearchScreen(state = state, onAction = viewModel::onAction, snackbarHostState = snackbar)
}

@Composable
fun FoodSearchScreen(
    state: FoodSearchState,
    onAction: (FoodSearchAction) -> Unit,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
) {
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            Row(
                Modifier.padding(start = Space.xs, end = Space.sm, top = Space.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (state.showBack) {
                    IconButton(onClick = { onAction(FoodSearchAction.OnBackClick) }) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.food_back))
                    }
                } else {
                    Spacer(Modifier.width(Space.lg))
                }
                Text(
                    stringResource(R.string.search_title),
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.weight(1f).semantics { heading() },
                )
                IconButton(onClick = { onAction(FoodSearchAction.OnScanLabelClick) }) {
                    Icon(Icons.Rounded.PhotoCamera, stringResource(R.string.search_scan_label))
                }
                IconButton(onClick = { onAction(FoodSearchAction.OnScanClick) }) {
                    Icon(Icons.Rounded.QrCodeScanner, stringResource(R.string.search_scan))
                }
            }
            OutlinedTextField(
                value = state.query,
                onValueChange = { onAction(FoodSearchAction.OnQueryChange(it)) },
                placeholder = { Text(stringResource(R.string.search_hint)) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (state.query.isNotEmpty()) {
                        IconButton(onClick = { onAction(FoodSearchAction.OnQueryChange("")) }) {
                            Icon(Icons.Rounded.Close, stringResource(R.string.search_clear))
                        }
                    }
                },
                singleLine = true,
                shape = MaterialTheme.shapes.extraLarge,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                modifier = Modifier.fillMaxWidth().padding(horizontal = Space.gutter),
            )
            if (state.isLookingUp) LinearProgressIndicator(Modifier.fillMaxWidth().padding(top = Space.sm))
            LazyRow(
                contentPadding = PaddingValues(horizontal = Space.gutter, vertical = Space.sm),
                horizontalArrangement = Arrangement.spacedBy(Space.sm),
            ) {
                items(Meal.entries, key = { it.name }) { meal ->
                    FilterChip(
                        selected = state.meal == meal,
                        onClick = { onAction(FoodSearchAction.OnMealSelect(meal)) },
                        label = { Text(stringResource(mealLabel(meal))) },
                    )
                }
            }
            LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = if (state.showBack) Space.xxxl else Space.navClearance)) {
                item(key = "cats") {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = Space.gutter),
                        horizontalArrangement = Arrangement.spacedBy(Space.sm),
                    ) {
                        items(state.categories, key = { it.key }) { cat ->
                            val label = categoryLabel(cat.key)?.let { stringResource(it) } ?: cat.key.replace('_', ' ')
                            FilterChip(
                                selected = state.category == cat.key,
                                onClick = { onAction(FoodSearchAction.OnCategorySelect(cat.key)) },
                                label = { Text("$label ${cat.count}") },
                            )
                        }
                    }
                }
                item(key = "quick") {
                    Row(
                        Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = Space.gutter, vertical = Space.sm),
                        horizontalArrangement = Arrangement.spacedBy(Space.sm),
                    ) {
                        AssistChip(
                            onClick = { onAction(FoodSearchAction.OnScanLabelClick) },
                            label = { Text(stringResource(R.string.search_scan_label), maxLines = 1) },
                            leadingIcon = { Icon(Icons.Rounded.PhotoCamera, contentDescription = null) },
                            modifier = Modifier.heightIn(min = 48.dp),
                        )
                        AssistChip(
                            onClick = { onAction(FoodSearchAction.OnQuickAddClick) },
                            label = { Text(stringResource(R.string.search_quick_add), maxLines = 1) },
                            leadingIcon = { Icon(Icons.Rounded.Bolt, contentDescription = null) },
                            modifier = Modifier.heightIn(min = 48.dp),
                        )
                        AssistChip(
                            onClick = { onAction(FoodSearchAction.OnCreateFoodClick) },
                            label = { Text(stringResource(R.string.search_create), maxLines = 1) },
                            leadingIcon = { Icon(Icons.Rounded.PostAdd, contentDescription = null) },
                            modifier = Modifier.heightIn(min = 48.dp),
                        )
                        AssistChip(
                            onClick = { onAction(FoodSearchAction.OnPortionGuideClick) },
                            label = { Text(stringResource(R.string.search_portion_guide), maxLines = 1) },
                            leadingIcon = { Icon(Icons.Rounded.Straighten, contentDescription = null) },
                            modifier = Modifier.heightIn(min = 48.dp),
                        )
                    }
                }
                if (state.query.isBlank() && state.category == null && state.savedMeals.isNotEmpty()) {
                    item(key = "my-meals") {
                        ListHeader(stringResource(R.string.search_my_meals))
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = Space.gutter),
                            horizontalArrangement = Arrangement.spacedBy(Space.sm),
                        ) {
                            items(state.savedMeals, key = { "m_" + it.id }) { m ->
                                SavedMealCard(m) { onAction(FoodSearchAction.OnSavedMealClick(m.id)) }
                            }
                        }
                    }
                }
                if (state.query.isBlank() && state.category == null && state.recent.isNotEmpty()) {
                    item(key = "recent-h") { ListHeader(stringResource(R.string.search_recent)) }
                    items(state.recent, key = { "r_" + it.id }) { food ->
                        FoodRow(food, state.showUrdu) { onAction(FoodSearchAction.OnFoodClick(food.id)) }
                    }
                    item(key = "all-h") { ListHeader(stringResource(R.string.search_all)) }
                }
                if (!state.isLoading && state.results.isEmpty()) {
                    item(key = "empty") {
                        Column(Modifier.padding(Space.gutter)) {
                            Text(
                                stringResource(R.string.search_empty, state.query),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            TextButton(
                                onClick = { onAction(FoodSearchAction.OnCreateFoodClick) },
                                modifier = Modifier.heightIn(min = 48.dp),
                            ) { Text(stringResource(R.string.search_create_named, state.query.trim())) }
                        }
                    }
                }
                items(state.results, key = { it.id }) { food ->
                    FoodRow(food, state.showUrdu) { onAction(FoodSearchAction.OnFoodClick(food.id)) }
                }
                item(key = "credit") {
                    Text(
                        stringResource(R.string.search_credit),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(Space.gutter),
                    )
                }
            }
        }
        state.openMeal?.let { SavedMealDialog(it, state.meal, onAction) }
        SnackbarHost(snackbarHostState, Modifier.align(Alignment.BottomCenter).padding(start = Space.lg, end = Space.lg, bottom = if (state.showBack) Space.lg else Space.navClearance))
    }
}

@Composable
private fun SavedMealCard(meal: SavedMealUi, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = Modifier.width(200.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        shape = MaterialTheme.shapes.large,
    ) {
        Column(Modifier.padding(Space.md)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Bookmark, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(Space.xs))
                Text(meal.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            }
            Spacer(Modifier.height(Space.xs))
            Text(meal.summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.heightIn(min = 32.dp))
            Spacer(Modifier.height(Space.xs))
            Text(stringResource(R.string.search_meal_kcal, Format.kcal(meal.kcal)), style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun SavedMealDialog(meal: SavedMealUi, target: Meal, onAction: (FoodSearchAction) -> Unit) {
    AlertDialog(
        onDismissRequest = { onAction(FoodSearchAction.OnSavedMealDismiss) },
        title = { Text(meal.name) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(Space.xs)) {
                meal.items.forEach { (label, kcal) ->
                    Row {
                        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                        Text(stringResource(R.string.search_meal_kcal, Format.kcal(kcal)), style = MaterialTheme.typography.bodyMedium)
                    }
                }
                HorizontalDivider(Modifier.padding(vertical = Space.xs))
                Row {
                    Text(stringResource(R.string.search_meal_total), style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                    Text(stringResource(R.string.search_meal_kcal, Format.kcal(meal.kcal)), style = MaterialTheme.typography.titleSmall)
                }
                TextButton(onClick = { onAction(FoodSearchAction.OnDeleteSavedMeal) }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.search_meal_delete), color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            Button(onClick = { onAction(FoodSearchAction.OnLogSavedMeal) }) {
                Text(stringResource(R.string.search_meal_log, stringResource(mealLabel(target))))
            }
        },
        dismissButton = { TextButton(onClick = { onAction(FoodSearchAction.OnSavedMealDismiss) }) { Text(stringResource(R.string.search_meal_cancel)) } },
    )
}

@Composable
private fun ListHeader(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = Space.gutter, end = Space.gutter, top = Space.lg, bottom = Space.xs),
    )
}

@Composable
private fun FlagChip(flag: NutrientFlag, modifier: Modifier = Modifier) {
    val color = flagColor(flag)
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(8.dp).background(color, CircleShape))
        Spacer(Modifier.width(6.dp))
        Text(stringResource(flag.label()), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

internal fun flagColor(flag: NutrientFlag): Color = when (flag) {
    NutrientFlag.HIGH_PROTEIN -> MacroColors.Protein
    NutrientFlag.HIGH_SUGAR -> MacroColors.Carbs
    NutrientFlag.HIGH_FAT -> MacroColors.Fat
    NutrientFlag.HIGH_SALT -> Color(0xFF8A8F98)
    NutrientFlag.LOW_CALORIE -> MacroColors.Fiber
}

@Composable
private fun FoodRow(food: FoodRowUi, showUrdu: Boolean, onClick: () -> Unit) {
    Column {
        Row(
            Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .heightIn(min = 64.dp)
                .padding(horizontal = Space.gutter, vertical = Space.md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FoodTile(food.emoji)
            Spacer(Modifier.width(Space.md))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(food.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false))
                    if (showUrdu && food.urdu != null) {
                        Spacer(Modifier.width(Space.sm))
                        Text(food.urdu, style = UrduStyle, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AccuracyBadge(food.accuracy)
                    Spacer(Modifier.width(Space.sm))
                    Text(food.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                food.flag?.let { flag -> FlagChip(flag, Modifier.padding(top = Space.xs)) }
            }
            Spacer(Modifier.width(Space.md))
            Column(horizontalAlignment = Alignment.End) {
                Text(Format.kcal(food.kcal), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                Text("kcal", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        HorizontalDivider(Modifier.padding(start = Space.gutter + 52.dp + Space.md), color = MaterialTheme.colorScheme.outlineVariant)
    }
}

@Preview(showBackground = true, heightDp = 800)
@Composable
private fun FoodSearchPreview() {
    NivalaTheme {
        FoodSearchScreen(
            state = FoodSearchState(
                query = "roti",
                categories = listOf(CategoryUi("roti_chawal", 13), CategoryUi("salan", 14), CategoryUi("biscuits", 49)),
                results = listOf(
                    FoodRowUi("d_roti", "Roti / Chapati (homemade, dry)", "روٹی", "1 roti (medium) · 55 g", 136, Accuracy.ESTIMATED),
                    FoodRowUi("d_paratha", "Paratha", "پراٹھا", "1 paratha · 95 g", 335, Accuracy.ESTIMATED),
                    FoodRowUi("p_1", "Rio Chocolate", null, "Peek Freans · 1 serving (28 g)", 139, Accuracy.LABEL),
                ),
                isLoading = false,
            ),
            onAction = {},
        )
    }
}
