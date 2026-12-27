package pk.nivala.feature.food.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import pk.nivala.core.designsystem.theme.Space
import pk.nivala.core.domain.diary.Meal

/** Scrollable meal picker that opens scrolled to the chosen meal, so it is never off-screen. */
@Composable
internal fun MealChips(selected: Meal, modifier: Modifier = Modifier, onSelect: (Meal) -> Unit) {
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = (selected.ordinal - 1).coerceAtLeast(0))
    LazyRow(modifier, state = listState, horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
        items(Meal.entries, key = { it.name }) { meal ->
            FilterChip(
                selected = selected == meal,
                onClick = { onSelect(meal) },
                label = { Text(stringResource(mealLabel(meal)), maxLines = 1) },
                modifier = Modifier.heightIn(min = 48.dp),
            )
        }
    }
}
