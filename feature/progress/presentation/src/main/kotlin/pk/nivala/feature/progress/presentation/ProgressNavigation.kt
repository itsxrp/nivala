package pk.nivala.feature.progress.presentation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import kotlinx.serialization.Serializable
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

@Serializable
data object ProgressRoute

fun NavGraphBuilder.progress() {
    composable<ProgressRoute> { ProgressRoot() }
}

val progressPresentationModule = module {
    viewModelOf(::ProgressViewModel)
}
