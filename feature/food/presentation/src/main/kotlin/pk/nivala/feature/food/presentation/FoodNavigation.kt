package pk.nivala.feature.food.presentation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import kotlinx.serialization.Serializable
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module
import pk.nivala.feature.food.presentation.editor.FoodEditorRoot
import pk.nivala.feature.food.presentation.guide.PortionGuideScreen
import pk.nivala.feature.food.presentation.editor.FoodEditorViewModel
import pk.nivala.feature.food.presentation.detail.FoodDetailRoot
import pk.nivala.feature.food.presentation.detail.FoodDetailViewModel
import pk.nivala.feature.food.presentation.quickadd.QuickAddRoot
import pk.nivala.feature.food.presentation.quickadd.QuickAddViewModel
import pk.nivala.feature.food.presentation.search.FoodSearchRoot
import pk.nivala.feature.food.presentation.search.FoodSearchViewModel

/** [meal] is a Meal name or null for "pick by time of day"; [date] is ISO yyyy-MM-dd or null for today. */
@Serializable
data class FoodSearchRoute(val meal: String? = null, val date: String? = null, val showBack: Boolean = true)

@Serializable
data class FoodDetailRoute(val foodId: String, val meal: String? = null, val date: String? = null)

@Serializable
data class QuickAddRoute(val meal: String? = null, val date: String? = null)

/**
 * Create a food from its pack, or edit one. [foodId] set: edit that food. [barcode] is set when a
 * scan found nothing. [scan] opens the camera straight away to photograph the pack.
 */
@Serializable
data class FoodEditorRoute(
    val barcode: String? = null,
    val name: String? = null,
    val meal: String? = null,
    val date: String? = null,
    val foodId: String? = null,
    val scan: Boolean = false,
)

/** What a roti, katori or spoon means in grams. */
@Serializable
data object PortionGuideRoute

interface FoodNavigator {
    fun openDetail(foodId: String, meal: String, date: String)
    fun openQuickAdd(meal: String, date: String)
    fun openCustomFood(barcode: String?, name: String?, meal: String, date: String)
    fun openScanLabel(meal: String, date: String)
    fun openEditor(foodId: String, meal: String?, date: String?)
    fun openPortionGuide()

    /** A food was saved: show it, ready to log, in place of the editor (and of the old detail, after an edit). */
    fun foodSaved(foodId: String, meal: String?, date: String?, wasEdit: Boolean)
    fun back()

    /** After logging: return to the diary for that day. */
    fun logged()
}

fun NavGraphBuilder.foodGraph(navigator: FoodNavigator) {
    composable<FoodSearchRoute> {
        FoodSearchRoot(
            onOpenDetail = navigator::openDetail,
            onOpenQuickAdd = navigator::openQuickAdd,
            onOpenCustomFood = navigator::openCustomFood,
            onOpenScanLabel = navigator::openScanLabel,
            onBack = navigator::back,
            onLogged = navigator::logged,
            onOpenPortionGuide = navigator::openPortionGuide,
        )
    }
    composable<FoodDetailRoute> {
        FoodDetailRoot(onLogged = navigator::logged, onBack = navigator::back, onEdit = navigator::openEditor, onOpenPortionGuide = navigator::openPortionGuide)
    }
    composable<QuickAddRoute> {
        QuickAddRoot(onLogged = navigator::logged, onBack = navigator::back)
    }
    composable<PortionGuideRoute> {
        PortionGuideScreen(onBack = navigator::back)
    }
    composable<FoodEditorRoute> {
        FoodEditorRoot(onSaved = navigator::foodSaved, onBack = navigator::back)
    }
}

val foodPresentationModule = module {
    viewModelOf(::FoodSearchViewModel)
    viewModelOf(::FoodDetailViewModel)
    viewModelOf(::QuickAddViewModel)
    viewModelOf(::FoodEditorViewModel)
}
