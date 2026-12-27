package pk.nivala.feature.goal.presentation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import kotlinx.serialization.Serializable
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module
import pk.nivala.feature.goal.presentation.plan.PlanRoot
import pk.nivala.feature.goal.presentation.plan.SettingsRoot
import pk.nivala.feature.goal.presentation.plan.PlanViewModel

@Serializable
data class GoalSetupRoute(val editing: Boolean = false)

/** The Plan tab: budget, how it was worked out, measured burn, water goal and export. */
@Serializable
data object PlanRoute

/** Preferences, your data, updates and About. */
@Serializable
data object SettingsRoute

fun NavGraphBuilder.goalSetup(onDone: (editing: Boolean) -> Unit, onExit: () -> Unit) {
    composable<GoalSetupRoute> { entry ->
        val editing = entry.arguments?.getBoolean("editing") ?: false
        GoalSetupRoot(onDone = { onDone(editing) }, onExit = onExit)
    }
}

fun NavGraphBuilder.plan(onEditPlan: () -> Unit, onOpenSettings: () -> Unit, onBackFromSettings: () -> Unit) {
    composable<PlanRoute> { PlanRoot(onEditPlan = onEditPlan, onOpenSettings = onOpenSettings) }
    composable<SettingsRoute> { SettingsRoot(onBack = onBackFromSettings) }
}

val goalPresentationModule = module {
    viewModelOf(::GoalSetupViewModel)
    viewModelOf(::PlanViewModel)
}
