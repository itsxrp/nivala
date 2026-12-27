package pk.nivala.core.data.profile

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import pk.nivala.core.domain.profile.ActivityLevel
import pk.nivala.core.domain.profile.GoalType
import pk.nivala.core.domain.profile.Profile
import pk.nivala.core.domain.profile.ProfileDataSource
import pk.nivala.core.domain.profile.Sex

class DataStoreProfileDataSource(private val store: DataStore<Preferences>) : ProfileDataSource {

    override fun observeProfile(): Flow<Profile?> = store.data.map { p ->
        val sex = p[SEX]?.let { runCatching { Sex.valueOf(it) }.getOrNull() } ?: return@map null
        Profile(
            sex = sex,
            age = p[AGE] ?: return@map null,
            heightCm = p[HEIGHT] ?: return@map null,
            weightKg = p[WEIGHT] ?: return@map null,
            activity = p[ACTIVITY]?.let { runCatching { ActivityLevel.valueOf(it) }.getOrNull() } ?: ActivityLevel.LIGHT,
            goal = p[GOAL]?.let { runCatching { GoalType.valueOf(it) }.getOrNull() } ?: GoalType.LOSE,
            weeklyRateKg = p[RATE] ?: 0.5,
            targetWeightKg = p[TARGET] ?: p[WEIGHT]!!,
            bodyFatPercent = p[BODY_FAT],
            waterGoalMl = p[WATER] ?: 2500,
            useMeasuredBurn = p[MEASURED] ?: false,
        )
    }

    override suspend fun save(profile: Profile) {
        store.edit { p ->
            p[SEX] = profile.sex.name
            p[AGE] = profile.age
            p[HEIGHT] = profile.heightCm
            p[WEIGHT] = profile.weightKg
            p[ACTIVITY] = profile.activity.name
            p[GOAL] = profile.goal.name
            p[RATE] = profile.weeklyRateKg
            p[TARGET] = profile.targetWeightKg
            p[WATER] = profile.waterGoalMl
            p[MEASURED] = profile.useMeasuredBurn
            if (profile.bodyFatPercent != null) p[BODY_FAT] = profile.bodyFatPercent!! else p.remove(BODY_FAT)
        }
    }

    private companion object {
        val SEX = stringPreferencesKey("sex")
        val AGE = intPreferencesKey("age")
        val HEIGHT = doublePreferencesKey("height_cm")
        val WEIGHT = doublePreferencesKey("weight_kg")
        val ACTIVITY = stringPreferencesKey("activity")
        val GOAL = stringPreferencesKey("goal")
        val RATE = doublePreferencesKey("weekly_rate_kg")
        val TARGET = doublePreferencesKey("target_weight_kg")
        val BODY_FAT = doublePreferencesKey("body_fat_percent")
        val WATER = intPreferencesKey("water_goal_ml")
        val MEASURED = booleanPreferencesKey("use_measured_burn")
    }
}
