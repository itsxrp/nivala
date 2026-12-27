package pk.nivala.app.widget

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.delay
import pk.nivala.core.domain.body.BodyDataSource
import pk.nivala.core.domain.diary.DiaryDataSource
import pk.nivala.core.domain.profile.ProfileDataSource
import java.time.LocalDate

/** Redraws the widgets whenever today's diary, water or plan changes while the app process is alive. */
class WidgetUpdater(
    private val context: Context,
    private val diary: DiaryDataSource,
    private val body: BodyDataSource,
    private val profiles: ProfileDataSource,
) {
    @OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
    fun start(scope: CoroutineScope) {
        val today = flow {
            while (true) {
                emit(LocalDate.now())
                delay(60_000)
            }
        }
        today.flatMapLatest { d ->
            combine(diary.observeDay(d), body.observeWaterMl(d), profiles.observeProfile(), body.observeWeights()) { a, b, c, e -> listOf(d, a, b, c, e) }
        }
            .drop(1)
            .debounce(500)
            .onEach { NivalaWidgets.refresh(context) }
            .launchIn(scope)
    }
}
