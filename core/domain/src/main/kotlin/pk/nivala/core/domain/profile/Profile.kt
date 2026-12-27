package pk.nivala.core.domain.profile

import kotlinx.coroutines.flow.Flow

enum class Sex { MALE, FEMALE }

enum class ActivityLevel(val multiplier: Double) {
    SEDENTARY(1.2),
    LIGHT(1.375),
    MODERATE(1.55),
    ACTIVE(1.725),
    VERY_ACTIVE(1.9),
}

enum class GoalType { LOSE, MAINTAIN, GAIN }

data class Profile(
    val sex: Sex,
    val age: Int,
    val heightCm: Double,
    val weightKg: Double,
    val activity: ActivityLevel,
    val goal: GoalType,
    /** Planned change per week in kg, always positive. Ignored for [GoalType.MAINTAIN]. */
    val weeklyRateKg: Double,
    val targetWeightKg: Double,
    val bodyFatPercent: Double? = null,
    val waterGoalMl: Int = 2500,
    /** Use the burn measured from the user's own log and weigh-ins once there is enough data. */
    val useMeasuredBurn: Boolean = false,
)

interface ProfileDataSource {
    fun observeProfile(): Flow<Profile?>

    suspend fun save(profile: Profile)
}
