package pk.nivala.feature.today.presentation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import kotlinx.serialization.Serializable
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module
import pk.nivala.core.domain.diary.Meal
import java.time.LocalDate

@Serializable
data object TodayRoute

fun NavGraphBuilder.today(onOpenFoodSearch: (Meal, LocalDate) -> Unit, onScanLabel: (Meal, LocalDate) -> Unit) {
    composable<TodayRoute> { TodayRoot(onOpenFoodSearch = onOpenFoodSearch, onScanLabel = onScanLabel) }
}

val todayPresentationModule = module {
    viewModelOf(::TodayViewModel)
}
