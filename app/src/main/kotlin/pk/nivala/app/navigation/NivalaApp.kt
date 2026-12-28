package pk.nivala.app.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.runtime.collectAsState
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.Spacer
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.RestaurantMenu
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import pk.nivala.app.R
import pk.nivala.feature.food.presentation.FoodEditorRoute
import pk.nivala.feature.food.presentation.FoodDetailRoute
import pk.nivala.feature.food.presentation.FoodNavigator
import pk.nivala.feature.food.presentation.FoodSearchRoute
import pk.nivala.feature.food.presentation.PortionGuideRoute
import pk.nivala.feature.food.presentation.QuickAddRoute
import pk.nivala.feature.food.presentation.foodGraph
import pk.nivala.feature.goal.presentation.GoalSetupRoute
import pk.nivala.feature.goal.presentation.PlanRoute
import pk.nivala.feature.goal.presentation.SettingsRoute
import pk.nivala.feature.goal.presentation.goalSetup
import pk.nivala.feature.goal.presentation.plan
import pk.nivala.feature.progress.presentation.ProgressRoute
import pk.nivala.feature.progress.presentation.progress
import pk.nivala.feature.today.presentation.TodayRoute
import pk.nivala.feature.today.presentation.today
import kotlin.reflect.KClass

private data class Tab(val route: Any, val routeClass: KClass<*>, val icon: ImageVector, val label: Int)

private val tabs = listOf(
    Tab(TodayRoute, TodayRoute::class, Icons.Rounded.Home, R.string.nav_today),
    Tab(FoodSearchRoute(showBack = false), FoodSearchRoute::class, Icons.Rounded.RestaurantMenu, R.string.nav_foods),
    Tab(ProgressRoute, ProgressRoute::class, Icons.Rounded.BarChart, R.string.nav_progress),
    Tab(PlanRoute, PlanRoute::class, Icons.Rounded.Tune, R.string.nav_plan),
)

@Composable
fun NivalaApp(startWithOnboarding: Boolean, showUrdu: Boolean = false) {
    val nav = rememberNavController()
    val backStack by nav.currentBackStackEntryAsState()
    val destination = backStack?.destination
    // The bar shows on the four top-level screens only, not on onboarding or detail screens.
    val currentTab = tabs.firstOrNull { tab -> destination?.hasRoute(tab.routeClass) == true }
    // While a page slides in or out (including a back swipe) both pages are visible; the bar waits
    // until only top-level pages are on screen, so it never sits on top of a detail page.
    val visible by nav.visibleEntries.collectAsState()
    val isTopLevel = currentTab != null && visible.all { it.isTopLevel() }
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0),
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding).background(MaterialTheme.colorScheme.background)) {
            NavHost(
                navController = nav,
                startDestination = if (startWithOnboarding) GoalSetupRoute(editing = false) else TodayRoute,
                enterTransition = { if (isTabSwitch()) tabIn() else pushIn() },
                exitTransition = { if (isTabSwitch()) tabOut() else pushOut() },
                popEnterTransition = { if (isTabSwitch()) tabIn() else popIn() },
                popExitTransition = { if (isTabSwitch()) tabOut() else popOut() },
                // The default predictive-back look shrinks the page into a card and finishes slowly.
                // Instead the page slides with the finger and the one below follows.
                predictivePopEnterTransition = { if (isTabSwitch()) tabIn() else popIn() },
                predictivePopExitTransition = { if (isTabSwitch()) tabOut() else popOut() },
            ) {
                goalSetup(
                    onDone = { editing ->
                        if (editing) { if (!nav.popBackStack()) nav.switchTab(PlanRoute) }
                        else nav.navigate(TodayRoute) { popUpTo(0) { inclusive = true } }
                    },
                    onExit = { if (!nav.popBackStack()) nav.switchTab(TodayRoute) },
                )
                plan(
                    onEditPlan = { nav.navigate(GoalSetupRoute(editing = true)) },
                    onOpenSettings = { nav.navigate(SettingsRoute) },
                    onBackFromSettings = { nav.popBackStack() },
                )
                today(
                    onOpenFoodSearch = { meal, date -> nav.navigate(FoodSearchRoute(meal.name, date.toString())) },
                    onScanLabel = { meal, date -> nav.navigate(FoodEditorRoute(meal = meal.name, date = date.toString(), scan = true)) },
                )
                foodGraph(AppFoodNavigator(nav))
                progress()
            }
            // Scrolling content never shows through the status bar icons.
            Spacer(
                Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .windowInsetsTopHeight(WindowInsets.statusBars)
                    .background(MaterialTheme.colorScheme.background.copy(alpha = 0.94f)),
            )
            if (isTopLevel) {
                PillNavBar(
                    current = currentTab,
                    showUrdu = showUrdu,
                    onSelect = { nav.switchTab(it.route) },
                    modifier = Modifier.align(Alignment.BottomCenter),
                )
            }
        }
    }
}

private fun NavBackStackEntry.isTopLevel(): Boolean {
    val tab = tabs.firstOrNull { destination.hasRoute(it.routeClass) } ?: return false
    return when (tab.routeClass) {
        FoodSearchRoute::class -> arguments?.getBoolean("showBack") == false
        else -> true
    }
}

/** Floating pill-shaped tab bar over the content; the selected tab gets a soft coral capsule. */
@Composable
private fun PillNavBar(current: Tab?, showUrdu: Boolean, onSelect: (Tab) -> Unit, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 10.dp)
            .fillMaxWidth()
            .shadow(16.dp, CircleShape, ambientColor = Color.Black, spotColor = Color.Black)
            .background(scheme.surfaceContainerHigh, CircleShape)
            .border(1.dp, scheme.outlineVariant, CircleShape)
            .padding(6.dp)
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        tabs.forEach { tab ->
            val selected = tab == current
            val bg by animateColorAsState(if (selected) scheme.primary.copy(alpha = 0.16f) else Color.Transparent, tween(200), label = "tab")
            val fg = if (selected) scheme.primary else scheme.onSurfaceVariant
            Column(
                Modifier
                    .weight(1f)
                    .clip(CircleShape)
                    .background(bg)
                    .selectable(selected = selected, role = Role.Tab, onClick = { onSelect(tab) })
                    .heightIn(min = 56.dp)
                    .padding(vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Icon(tab.icon, contentDescription = null, tint = fg, modifier = Modifier.size(24.dp))
                Text(
                    stringResource(if (showUrdu && tab.label == R.string.nav_today) R.string.nav_today_ur else tab.label),
                    style = MaterialTheme.typography.labelMedium,
                    color = fg,
                    maxLines = 1,
                )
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
    override fun openPortionGuide() = nav.navigate(PortionGuideRoute)
    override fun openCustomFood(barcode: String?, name: String?, meal: String, date: String) =
        nav.navigate(FoodEditorRoute(barcode = barcode, name = name, meal = meal, date = date))

    override fun openScanLabel(meal: String, date: String) =
        nav.navigate(FoodEditorRoute(meal = meal, date = date, scan = true))

    override fun openEditor(foodId: String, meal: String?, date: String?) =
        nav.navigate(FoodEditorRoute(foodId = foodId, meal = meal, date = date))

    override fun foodSaved(foodId: String, meal: String?, date: String?, wasEdit: Boolean) {
        // After an edit, the old detail screen is stale: replace it along with the editor.
        val replaceDetail = wasEdit && nav.previousBackStackEntry?.destination?.hasRoute(FoodDetailRoute::class) == true
        nav.navigate(FoodDetailRoute(foodId, meal, date)) {
            if (replaceDetail) popUpTo<FoodDetailRoute> { inclusive = true } else popUpTo<FoodEditorRoute> { inclusive = true }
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

// Motion: a pushed screen slides in from the end edge over the current one, which drifts a quarter
// width behind it. Back is the same movement reversed and faster (about 70% of the push). Every screen
// paints an opaque background and nothing fades, so during a predictive-back gesture the page under
// your finger stays solid and the previous one is revealed beneath it, never mixed with it. Back uses a
// linear curve, so the page tracks the finger 1:1 while the gesture is being dragged.
// Switching tabs only cross-fades, because tabs are siblings, not steps.
private const val ENTER_MS = 260
private const val EXIT_MS = 160
private val emphasizedDecelerate = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)

private fun AnimatedContentTransitionScope<NavBackStackEntry>.isTabSwitch(): Boolean =
    initialState.isTab() && targetState.isTab()

private fun NavBackStackEntry.isTab(): Boolean = tabs.any { tab ->
    destination.hasRoute(tab.routeClass) &&
        (tab.routeClass != FoodSearchRoute::class || arguments?.getBoolean("showBack") == false)
}

private fun tabIn() = fadeIn(tween(220, delayMillis = 60))
private fun tabOut() = fadeOut(tween(120))

private fun AnimatedContentTransitionScope<NavBackStackEntry>.pushIn() =
    slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.Start, tween(ENTER_MS, easing = emphasizedDecelerate))

private fun AnimatedContentTransitionScope<NavBackStackEntry>.pushOut() =
    slideOutOfContainer(AnimatedContentTransitionScope.SlideDirection.Start, tween(ENTER_MS, easing = emphasizedDecelerate)) { it / 4 }

private fun AnimatedContentTransitionScope<NavBackStackEntry>.popIn() =
    slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.End, tween(EXIT_MS, easing = LinearEasing)) { it / 4 }

private fun AnimatedContentTransitionScope<NavBackStackEntry>.popOut() =
    slideOutOfContainer(AnimatedContentTransitionScope.SlideDirection.End, tween(EXIT_MS, easing = LinearEasing))
