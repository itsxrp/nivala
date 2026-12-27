package pk.nivala.feature.goal.presentation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import kotlinx.serialization.Serializable
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module
import pk.nivala.feature.goal.presentation.plan.PlanRoot
import pk.nivala.feature.goal.presentation.plan.PlanViewModel

@Serializable
data class GoalSetupRoute(val editing: Boolean = false)

/** The Plan tab: budget, how it was worked out, measured burn, water goal and export. */
@Serializable
data object PlanRoute

fun NavGraphBuilder.goalSetup(onDone: (editing: Boolean) -> Unit, onExit: () -> Unit) {
    composable<GoalSetupRoute> { entry ->
        val editing = entry.arguments?.getBoolean("editing") ?: false
        GoalSetupRoot(onDone = { onDone(editing) }, onExit = onExit)
    }
}

fun NavGraphBuilder.plan(onEditPlan: () -> Unit) {
    composable<PlanRoute> { PlanRoot(onEditPlan = onEditPlan) }
}

val goalPresentationModule = module {
    viewModelOf(::GoalSetupViewModel)
    viewModelOf(::PlanViewModel)
}
