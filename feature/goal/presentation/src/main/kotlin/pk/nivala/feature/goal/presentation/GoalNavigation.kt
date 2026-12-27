package pk.nivala.feature.goal.presentation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import kotlinx.serialization.Serializable
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

@Serializable
data class GoalSetupRoute(val editing: Boolean = false)

fun NavGraphBuilder.goalSetup(onDone: (editing: Boolean) -> Unit, onExit: () -> Unit) {
    composable<GoalSetupRoute> { entry ->
        val editing = entry.arguments?.getBoolean("editing") ?: false
        GoalSetupRoot(onDone = { onDone(editing) }, onExit = onExit)
    }
}

val goalPresentationModule = module {
    viewModelOf(::GoalSetupViewModel)
}
