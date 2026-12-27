package pk.nivala.app.widget

import kotlinx.coroutines.flow.first
import pk.nivala.core.domain.body.BodyDataSource
import pk.nivala.core.domain.diary.DiaryDataSource
import pk.nivala.core.domain.food.sum
import pk.nivala.core.domain.nutrition.DailyPlan
import pk.nivala.core.domain.profile.ProfileDataSource
import java.time.LocalDate
import kotlin.math.roundToInt

/** What the home-screen widgets show, read once per refresh. */
data class TodaySnapshot(
    val hasProfile: Boolean,
    val eatenKcal: Int,
    val goalKcal: Int,
    val proteinG: Int,
    val carbsG: Int,
    val fatG: Int,
    val goalProteinG: Int,
    val waterMl: Int,
    val waterGoalMl: Int,
) {
    val leftKcal: Int get() = goalKcal - eatenKcal
    val kcalProgress: Float get() = if (goalKcal > 0) (eatenKcal.toFloat() / goalKcal).coerceIn(0f, 1f) else 0f
    val waterProgress: Float get() = if (waterGoalMl > 0) (waterMl.toFloat() / waterGoalMl).coerceIn(0f, 1f) else 0f

    companion object {
        suspend fun load(diary: DiaryDataSource, body: BodyDataSource, profiles: ProfileDataSource): TodaySnapshot {
            val today = LocalDate.now()
            val profile = profiles.observeProfile().first()
            val eaten = diary.observeDay(today).first().map { it.nutrients }.sum()
            val water = body.observeWaterMl(today).first()
            val targets = profile?.let {
                DailyPlan.targets(it, body.observeWeights().first(), diary.observeDailyIntake(today.minusDays(27), today).first(), today)
            }
            return TodaySnapshot(
                hasProfile = profile != null,
                eatenKcal = eaten.kcal.roundToInt(),
                goalKcal = targets?.kcal ?: 0,
                proteinG = eaten.proteinG.roundToInt(),
                carbsG = eaten.carbsG.roundToInt(),
                fatG = eaten.fatG.roundToInt(),
                goalProteinG = targets?.proteinG ?: 0,
                waterMl = water,
                waterGoalMl = profile?.waterGoalMl ?: 2500,
            )
        }
    }
}
