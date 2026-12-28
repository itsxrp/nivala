package pk.nivala.feature.food.presentation.detail

import pk.nivala.core.presentation.FoodEmoji
import pk.nivala.core.designsystem.components.FoodTile
import androidx.compose.material3.TextButton
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.compose.viewmodel.koinViewModel
import pk.nivala.core.designsystem.components.AccuracyBadge
import pk.nivala.core.designsystem.components.NivalaCard
import pk.nivala.core.designsystem.components.Stepper
import pk.nivala.core.designsystem.theme.MacroColors
import pk.nivala.core.designsystem.theme.NivalaTheme
import pk.nivala.core.designsystem.theme.Space
import pk.nivala.core.designsystem.theme.UrduStyle
import pk.nivala.core.domain.diary.Meal
import pk.nivala.core.domain.food.Accuracy
import pk.nivala.core.domain.food.FatLevel
import pk.nivala.core.domain.food.Food
import pk.nivala.core.domain.food.FoodSource
import pk.nivala.core.domain.food.Nutrients
import pk.nivala.core.domain.food.PortionCalculator
import pk.nivala.core.domain.food.RecipeIngredient
import pk.nivala.core.domain.food.Serving
import pk.nivala.core.presentation.Format
import pk.nivala.core.presentation.ObserveAsEvents
import pk.nivala.feature.food.presentation.R
import pk.nivala.feature.food.presentation.MealChips
import pk.nivala.feature.food.presentation.mealLabel

@Composable
fun FoodDetailRoot(
    onLogged: () -> Unit,
    onBack: () -> Unit,
    onEdit: (foodId: String, meal: String?, date: String?) -> Unit,
    onOpenPortionGuide: () -> Unit,
    viewModel: FoodDetailViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    ObserveAsEvents(viewModel.events) { event ->
        when (event) {
            FoodDetailEvent.Logged -> onLogged()
            FoodDetailEvent.Back -> onBack()
            FoodDetailEvent.OpenPortionGuide -> onOpenPortionGuide()
            is FoodDetailEvent.OpenEditor -> onEdit(event.foodId, event.meal, event.date)
        }
    }
    FoodDetailScreen(state = state, onAction = viewModel::onAction)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FoodDetailScreen(state: FoodDetailState, onAction: (FoodDetailAction) -> Unit) {
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).statusBarsPadding().imePadding()) {
        Row(Modifier.padding(horizontal = Space.xs, vertical = Space.xs), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { onAction(FoodDetailAction.OnBackClick) }) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.food_back))
            }
            Spacer(Modifier.weight(1f))
            if (state.food != null) {
                TextButton(onClick = { onAction(FoodDetailAction.OnEditClick) }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(Space.sm))
                    Text(stringResource(R.string.detail_edit))
                }
            }
        }
        val food = state.food
        if (food == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                if (state.notFound) Text(stringResource(R.string.detail_not_found)) else CircularProgressIndicator()
            }
            return@Column
        }
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Space.gutter),
            verticalArrangement = Arrangement.spacedBy(Space.lg),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
            FoodTile(FoodEmoji.of(food.name, food.category), size = 64.dp)
            Spacer(Modifier.width(Space.lg))
            Column(Modifier.weight(1f)) {
                Text(food.name, style = MaterialTheme.typography.headlineMedium, modifier = Modifier.semantics { heading() })
                if (state.showUrdu && food.urdu != null) Text(food.urdu!!, style = UrduStyle.copy(fontSize = MaterialTheme.typography.titleMedium.fontSize),
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = Space.xs)) {
                    AccuracyBadge(food.accuracy)
                    food.brand?.let {
                        Spacer(Modifier.width(Space.sm))
                        Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            }
            PortionSummary(state.portion, state.grams)
            NivalaCard(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.detail_portion), style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                    TextButton(onClick = { onAction(FoodDetailAction.OnPortionGuideClick) }) {
                        Text(stringResource(R.string.detail_portion_guide))
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
                    food.servings.forEachIndexed { i, serving ->
                        FilterChip(
                            selected = state.servingIndex == i,
                            onClick = { onAction(FoodDetailAction.OnServingSelect(i)) },
                            label = { Text(serving.label) },
                        )
                    }
                }
                if (state.servingIndex >= 0) {
                    Spacer(Modifier.height(Space.md))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(R.string.detail_how_many), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                        Stepper(
                            value = qtyText(state.quantity),
                            onMinus = { onAction(FoodDetailAction.OnQuantityMinus) },
                            onPlus = { onAction(FoodDetailAction.OnQuantityPlus) },
                            minusIcon = Icons.Rounded.Remove,
                            plusIcon = Icons.Rounded.Add,
                            minusLabel = stringResource(R.string.detail_less),
                            plusLabel = stringResource(R.string.detail_more),
                        )
                    }
                }
                Spacer(Modifier.height(Space.md))
                OutlinedTextField(
                    value = state.gramsInput,
                    onValueChange = { onAction(FoodDetailAction.OnGramsChange(it)) },
                    label = { Text(stringResource(R.string.detail_grams)) },
                    suffix = { Text("g") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (food.hasAdjustableFat) {
                NivalaCard(Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.detail_oil), style = MaterialTheme.typography.titleSmall)
                    Text(stringResource(R.string.detail_oil_help), style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(Space.md))
                    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                        FatLevel.entries.forEachIndexed { i, level ->
                            SegmentedButton(
                                selected = state.fatLevel == level,
                                onClick = { onAction(FoodDetailAction.OnFatLevelSelect(level)) },
                                shape = SegmentedButtonDefaults.itemShape(i, FatLevel.entries.size),
                            ) {
                                Text(stringResource(when (level) {
                                    FatLevel.LESS -> R.string.detail_oil_less
                                    FatLevel.NORMAL -> R.string.detail_oil_normal
                                    FatLevel.MORE -> R.string.detail_oil_more
                                }))
                            }
                        }
                    }
                }
            }
            Per100Card(food)
            food.recipe?.takeIf { it.isNotEmpty() }?.let { RecipeCard(it, food.per100g.kcal) { onAction(FoodDetailAction.OnEditClick) } }
            food.ingredientsText?.let { PackIngredientsCard(it) }
            SourceCard(food)
            Spacer(Modifier.height(Space.lg))
        }
        LogBar(state, onAction)
    }
}

@Composable
private fun PortionSummary(n: Nutrients, grams: Double) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainer, shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(Space.xl)) {
            Row(verticalAlignment = Alignment.Bottom) {
                Text(Format.kcal(n.kcal), style = MaterialTheme.typography.displayMedium, color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(Space.sm))
                Text(stringResource(R.string.detail_kcal_for, Format.grams(grams)), style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(bottom = 6.dp))
            }
            Spacer(Modifier.height(Space.md))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Macro(stringResource(R.string.macro_protein), n.proteinG, MacroColors.Protein)
                Macro(stringResource(R.string.macro_carbs), n.carbsG, MacroColors.Carbs)
                Macro(stringResource(R.string.macro_fat), n.fatG, MacroColors.Fat)
                n.fiberG?.let { Macro(stringResource(R.string.macro_fiber), it, MacroColors.Fiber) }
            }
        }
    }
}

@Composable
private fun Macro(label: String, grams: Double, color: Color) {
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(8.dp).background(color, CircleShape))
            Spacer(Modifier.width(6.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text("${Format.grams(grams)} g", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
private fun Per100Card(food: Food) {
    val n = food.per100g
    NivalaCard(Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.detail_per100), style = MaterialTheme.typography.titleSmall)
        Spacer(Modifier.height(Space.sm))
        NutrientLine(stringResource(R.string.detail_energy), "${Format.kcal(n.kcal)} kcal")
        NutrientLine(stringResource(R.string.macro_protein), "${Format.grams(n.proteinG)} g")
        NutrientLine(stringResource(R.string.macro_carbs), "${Format.grams(n.carbsG)} g")
        n.sugarG?.let { NutrientLine(stringResource(R.string.detail_sugar), "${Format.grams(it)} g", indent = true) }
        n.addedSugarG?.let { NutrientLine(stringResource(R.string.detail_added_sugar), "${Format.grams(it)} g", indent = true) }
        n.fiberG?.let { NutrientLine(stringResource(R.string.macro_fiber), "${Format.grams(it)} g", indent = true) }
        NutrientLine(stringResource(R.string.macro_fat), "${Format.grams(n.fatG)} g")
        n.saturatedFatG?.let { NutrientLine(stringResource(R.string.detail_sat_fat), "${Format.grams(it)} g", indent = true) }
        n.sodiumMg?.let { NutrientLine(stringResource(R.string.detail_sodium), "${Format.kcal(it)} mg") }
        n.cholesterolMg?.let { NutrientLine(stringResource(R.string.detail_cholesterol), "${Format.kcal(it)} mg") }
        val micros = listOfNotNull(
            n.calciumMg?.let { stringResource(R.string.detail_calcium) to "${Format.kcal(it)} mg" },
            n.ironMg?.let { stringResource(R.string.detail_iron) to "${Format.grams(it)} mg" },
            n.potassiumMg?.let { stringResource(R.string.detail_potassium) to "${Format.kcal(it)} mg" },
            n.magnesiumMg?.let { stringResource(R.string.detail_magnesium) to "${Format.kcal(it)} mg" },
            n.vitaminDMcg?.let { stringResource(R.string.detail_vitamin_d) to "${Format.grams(it)} µg" },
            n.vitaminB12Mcg?.let { stringResource(R.string.detail_vitamin_b12) to "${Format.grams(it)} µg" },
        )
        if (micros.isNotEmpty()) {
            Spacer(Modifier.height(Space.md))
            Text(stringResource(R.string.detail_minerals), style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(Space.xs))
            micros.forEach { (label, value) -> NutrientLine(label, value) }
        }
    }
}

@Composable
private fun NutrientLine(label: String, value: String, indent: Boolean = false) {
    Row(Modifier.fillMaxWidth().heightIn(min = 32.dp).padding(start = if (indent) Space.lg else 0.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f),
            color = if (indent) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface)
        Text(value, style = MaterialTheme.typography.bodyMedium)
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
}

@Composable
private fun PackIngredientsCard(text: String) {
    NivalaCard(Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.detail_pack_ingredients), style = MaterialTheme.typography.titleSmall)
        Spacer(Modifier.height(Space.sm))
        Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun RecipeCard(recipe: List<RecipeIngredient>, totalKcal: Double, onEdit: () -> Unit) {
    NivalaCard(Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.detail_recipe), style = MaterialTheme.typography.titleSmall)
        Text(stringResource(R.string.detail_recipe_help), style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(Space.sm))
        recipe.sortedByDescending { it.kcalPer100 }.forEach { ing ->
            val share = if (totalKcal > 0) (ing.kcalPer100 / totalKcal * 100).toInt() else 0
            NutrientLine(
                label = ing.name + if (ing.isFatSource) " ●" else "",
                value = stringResource(R.string.detail_recipe_line, Format.grams(ing.gramsPer100), share),
            )
        }
        TextButton(onClick = onEdit, modifier = Modifier.heightIn(min = 48.dp)) {
            Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(Space.sm))
            Text(stringResource(R.string.detail_edit_recipe))
        }
    }
}

@Composable
private fun SourceCard(food: Food) {
    val explain = when (food.accuracy) {
        Accuracy.LAB -> R.string.detail_src_lab
        Accuracy.LABEL -> R.string.detail_src_label
        Accuracy.ESTIMATED -> R.string.detail_src_estimated
        Accuracy.USER -> R.string.detail_src_user
    }
    Column(verticalArrangement = Arrangement.spacedBy(Space.xs)) {
        Text(stringResource(R.string.detail_source), style = MaterialTheme.typography.titleSmall)
        Text(stringResource(explain), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(food.reference, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun LogBar(state: FoodDetailState, onAction: (FoodDetailAction) -> Unit) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainer, tonalElevation = 2.dp) {
        Column(Modifier.navigationBarsPadding().padding(horizontal = Space.gutter, vertical = Space.md)) {
            MealChips(state.meal) { onAction(FoodDetailAction.OnMealSelect(it)) }
            Button(
                onClick = { onAction(FoodDetailAction.OnLogClick) },
                enabled = state.grams > 0 && !state.isSaving,
                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
            ) {
                Text(
                    stringResource(R.string.detail_log, stringResource(mealLabel(state.meal)), Format.kcal(state.portion.kcal)),
                    style = MaterialTheme.typography.titleMedium,
                )
            }
        }
    }
}

@Preview(showBackground = true, heightDp = 1500)
@Composable
private fun FoodDetailPreview() {
    val food = Food(
        id = "d_chicken_karahi", name = "Chicken Karahi", urdu = "چکن کڑاہی", brand = null, barcode = null, category = "salan",
        source = FoodSource.RECIPE, accuracy = Accuracy.ESTIMATED, reference = "Home recipe modelled from USDA ingredients",
        per100g = Nutrients(194.5, 14.2, 4.1, 13.6, 0.9, 1.9, 320.0, 2.1),
        servings = listOf(Serving("1 katori (200 g)", 200.0), Serving("1 plate (300 g)", 300.0), Serving("100 g", 100.0)),
        recipe = listOf(
            RecipeIngredient("chicken", "Chicken, broiler, meat and skin, raw", 55.0, 118.0, false),
            RecipeIngredient("oil", "Vegetable oil", 7.0, 62.0, true),
            RecipeIngredient("tomato", "Tomatoes, red, ripe, raw", 25.0, 4.5, false),
        ),
    )
    NivalaTheme {
        FoodDetailScreen(
            state = FoodDetailState(food = food, grams = 200.0, portion = PortionCalculator.nutrientsFor(food, 200.0), meal = Meal.DINNER),
            onAction = {},
        )
    }
}
