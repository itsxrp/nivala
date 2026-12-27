package pk.nivala.app.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.RestaurantMenu
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import pk.nivala.app.R
import pk.nivala.feature.food.presentation.CustomFoodRoute
import pk.nivala.feature.food.presentation.FoodDetailRoute
import pk.nivala.feature.food.presentation.FoodNavigator
import pk.nivala.feature.food.presentation.FoodSearchRoute
import pk.nivala.feature.food.presentation.QuickAddRoute
import pk.nivala.feature.food.presentation.foodGraph
import pk.nivala.feature.goal.presentation.GoalSetupRoute
import pk.nivala.feature.goal.presentation.PlanRoute
import pk.nivala.feature.goal.presentation.goalSetup
import pk.nivala.feature.goal.presentation.plan
import pk.nivala.feature.progress.presentation.ProgressRoute
import pk.nivala.feature.progress.presentation.progress
import pk.nivala.feature.today.presentation.TodayRoute
import pk.nivala.feature.today.presentation.today
import kotlin.reflect.KClass

private data class Tab(val route: Any, val routeClass: KClass<*>, val icon: ImageVector, val label: Int)

private val tabs = listOf(
    Tab(TodayRoute, TodayRoute::class, Icons.Rounded.Today, R.string.nav_today),
    Tab(FoodSearchRoute(showBack = false), FoodSearchRoute::class, Icons.Rounded.RestaurantMenu, R.string.nav_foods),
    Tab(ProgressRoute, ProgressRoute::class, Icons.Rounded.Insights, R.string.nav_progress),
    Tab(PlanRoute, PlanRoute::class, Icons.Rounded.Tune, R.string.nav_plan),
)

@Composable
fun NivalaApp(startWithOnboarding: Boolean) {
    val nav = rememberNavController()
    val backStack by nav.currentBackStackEntryAsState()
    val destination = backStack?.destination
    // The bar shows on the four top-level screens only, not on onboarding or detail screens.
    val currentTab = tabs.firstOrNull { tab -> destination?.hasRoute(tab.routeClass) == true }
    val isTopLevel = currentTab != null && when (currentTab.routeClass) {
        FoodSearchRoute::class -> backStack?.arguments?.getBoolean("showBack") == false
        else -> true
    }
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0),
        bottomBar = {
            if (isTopLevel) {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainer) {
                    tabs.forEach { tab ->
                        NavigationBarItem(
                            selected = tab == currentTab,
                            onClick = { nav.switchTab(tab.route) },
                            icon = { Icon(tab.icon, contentDescription = null) },
                            label = { Text(stringResource(tab.label)) },
                        )
                    }
                }
            }
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            NavHost(
                navController = nav,
                startDestination = if (startWithOnboarding) GoalSetupRoute(editing = false) else TodayRoute,
            ) {
                goalSetup(
                    onDone = { editing ->
                        if (editing) { if (!nav.popBackStack()) nav.switchTab(PlanRoute) }
                        else nav.navigate(TodayRoute) { popUpTo(0) { inclusive = true } }
                    },
                    onExit = { if (!nav.popBackStack()) nav.switchTab(TodayRoute) },
                )
                plan(onEditPlan = { nav.navigate(GoalSetupRoute(editing = true)) })
                today(onOpenFoodSearch = { meal, date -> nav.navigate(FoodSearchRoute(meal.name, date.toString())) })
                foodGraph(AppFoodNavigator(nav))
                progress()
            }
        }
    }
}

private fun NavHostController.switchTab(route: Any) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

private class AppFoodNavigator(private val nav: NavHostController) : FoodNavigator {
    override fun openDetail(foodId: String, meal: String, date: String) = nav.navigate(FoodDetailRoute(foodId, meal, date))
    override fun openQuickAdd(meal: String, date: String) = nav.navigate(QuickAddRoute(meal, date))
    override fun openCustomFood(barcode: String?, name: String?, meal: String, date: String) =
        nav.navigate(CustomFoodRoute(barcode, name, meal, date))

    override fun customFoodSaved(foodId: String, meal: String?, date: String?) {
        nav.navigate(FoodDetailRoute(foodId, meal, date)) {
            popUpTo<CustomFoodRoute> { inclusive = true }
        }
    }
    override fun back() {
        nav.popBackStack()
    }

    override fun logged() {
        // Back to the diary, which shows the new entry.
        if (!nav.popBackStack(TodayRoute, inclusive = false)) nav.switchTab(TodayRoute)
    }
}
