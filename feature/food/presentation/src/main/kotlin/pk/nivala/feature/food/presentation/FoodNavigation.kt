package pk.nivala.feature.food.presentation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import kotlinx.serialization.Serializable
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module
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

interface FoodNavigator {
    fun openDetail(foodId: String, meal: String, date: String)
    fun openQuickAdd(meal: String, date: String)
    fun back()

    /** After logging: return to the diary for that day. */
    fun logged()
}

fun NavGraphBuilder.foodGraph(navigator: FoodNavigator) {
    composable<FoodSearchRoute> {
        FoodSearchRoot(
            onOpenDetail = navigator::openDetail,
            onOpenQuickAdd = navigator::openQuickAdd,
            onBack = navigator::back,
        )
    }
    composable<FoodDetailRoute> {
        FoodDetailRoot(onLogged = navigator::logged, onBack = navigator::back)
    }
    composable<QuickAddRoute> {
        QuickAddRoot(onLogged = navigator::logged, onBack = navigator::back)
    }
}

val foodPresentationModule = module {
    viewModelOf(::FoodSearchViewModel)
    viewModelOf(::FoodDetailViewModel)
    viewModelOf(::QuickAddViewModel)
}
