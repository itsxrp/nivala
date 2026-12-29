package pk.nivala.feature.today.presentation

import pk.nivala.core.domain.nutrition.EatingWarnings
import androidx.compose.runtime.Stable
import pk.nivala.core.domain.diary.Meal
import pk.nivala.core.domain.food.Accuracy
import pk.nivala.core.domain.diary.DayIntake
import pk.nivala.core.domain.food.Nutrients
import pk.nivala.core.domain.nutrition.EnergyBalance
import pk.nivala.core.domain.nutrition.QualityReport
import pk.nivala.core.domain.nutrition.WeekBalance
import java.time.LocalDate

data class EntryUi(
    val id: Long,
    val name: String,
    val portion: String,
    val kcal: Int,
    val proteinG: Double,
    val carbsG: Double,
    val fatG: Double,
    val accuracy: Accuracy,
    /** "2:36 pm" */
    val time: String = "",
    val emoji: String = "🍽️",
    val grams: Int? = null,
)

/** The fields of the "edit logged food" dialog, kept as typed text. */
data class EntryEditUi(
    val id: Long,
    val name: String,
    val meal: Meal,
    /** Null when the entry was logged without a weight (a serving or quick add). */
    val grams: String?,
    val kcal: String,
    val protein: String,
    val carbs: String,
    val fat: String,
) {
    val isValid: Boolean get() = (kcal.toDoubleOrNull() ?: -1.0) >= 0 && (grams == null || (grams.toDoubleOrNull() ?: 0.0) > 0)
}

/** The "save this meal" dialog: the meal's foods under a name the user picks. */
data class SaveMealUi(val meal: Meal, val name: String, val itemCount: Int, val kcal: Int)

/** One day in the week strip. */
data class DayUi(val date: LocalDate, val hasLog: Boolean, val isFuture: Boolean)

@Stable
data class MealUi(
    val meal: Meal,
    val kcal: Int,
    val entries: List<EntryUi>,
    /** kcal logged for this meal the day before; offered as "same as yesterday" when this one is empty. */
    val previousDayKcal: Int = 0,
    /** A sensible share of the day's budget for this meal (25/35/10/30%). */
    val targetKcal: Int = 0,
    val proteinG: Int = 0,
    val carbsG: Int = 0,
    val fatG: Int = 0,
)

@Stable
data class TodayState(
    val date: LocalDate = LocalDate.now(),
    val isToday: Boolean = true,
    val goalKcal: Int = 0,
    val goalProtein: Int = 0,
    val goalCarbs: Int = 0,
    val goalFat: Int = 0,
    /** 14 g per 1,000 kcal (Institute of Medicine), between 25 and 38 g. */
    val goalFiber: Int = 0,
    /** Estimated daily burn (TDEE) the budget is taken from. */
    val maintenanceKcal: Int = 0,
    /** Monday to Sunday of the week holding [date]. */
    val week: List<DayUi> = emptyList(),
    val showDetails: Boolean = false,
    val isDatePickerOpen: Boolean = false,
    val eaten: Nutrients = Nutrients.ZERO,
    val meals: List<MealUi> = Meal.entries.map { MealUi(it, 0, emptyList()) },
    /** Share of the day's kcal that comes from home-recipe estimates, 0..1. */
    val estimatedShare: Double = 0.0,
    val waterMl: Int = 0,
    val waterGoalMl: Int = 2500,
    val latestWeightKg: Double? = null,
    val weighedToday: Boolean = false,
    val selectedEntry: EntryUi? = null,
    val editingEntry: EntryEditUi? = null,
    val isWeightDialogOpen: Boolean = false,
    val weightInput: String = "",
    val isLoading: Boolean = true,
    val showUrdu: Boolean = false,
    /** Days in a row with food logged, ending today (or yesterday, if today is still empty). */
    val streakDays: Int = 0,
    val remindersOn: Boolean = false,
    val reminderEveryMinutes: Int = 120,
    /** Fibre, added sugar, saturated fat, sodium and water for the day, with the quality score. */
    val quality: QualityReport? = null,
    /** Fried, sweet or salty food too often, today or over the 7 days ending on [date]; worst first. */
    val warnings: List<EatingWarnings.Warning> = emptyList(),
    val warningsOn: Boolean = true,
    /** How close the day is to the calorie budget, 0..100. */
    val calorieScore: Int? = null,
    /** Days logged in the week holding [date], for the weekly energy balance. */
    val weekIntake: List<DayIntake> = emptyList(),
    /** Estimated burn up to now when [date] is today; the whole day's burn otherwise. */
    val burnedKcal: Int = 0,
    val savingMeal: SaveMealUi? = null,
) {
    /** Estimated burn minus the fixed budget: what the plan aims for each day. */
    val plannedDeficitKcal: Int get() = EnergyBalance.plannedDailyDeficit(maintenanceKcal, goalKcal)

    /** Estimated burn minus what was actually eaten this day (so far, if it is today). */
    val actualDeficitKcal: Int get() = EnergyBalance.actualDeficit(burnedKcal, eaten.kcal)

    val weekBalance: WeekBalance? get() =
        if (maintenanceKcal <= 0) null else EnergyBalance.week(maintenanceKcal, goalKcal, weekIntake, date, LocalDate.now(),
            todayBurnKcal = if (isToday) burnedKcal else maintenanceKcal)

    val proteinLeftG: Int get() = (goalProtein - eaten.proteinG).toInt().coerceAtLeast(0)
    val remainingKcal: Int get() = goalKcal - eaten.kcal.toInt()
}

sealed interface TodayAction {
    data object OnPreviousDay : TodayAction
    data object OnNextDay : TodayAction
    data object OnJumpToToday : TodayAction
    data class OnDateSelect(val date: LocalDate) : TodayAction
    data object OnCalendarClick : TodayAction
    data object OnCalendarDismiss : TodayAction
    data object OnToggleDetails : TodayAction
    data object OnFabAddClick : TodayAction
    data object OnFabScanClick : TodayAction
    data class OnAddFoodClick(val meal: Meal) : TodayAction
    data class OnRepeatPreviousDay(val meal: Meal) : TodayAction
    data class OnEntryClick(val entry: EntryUi) : TodayAction
    data object OnEntryDismiss : TodayAction
    data class OnEditEntryClick(val id: Long) : TodayAction
    data class OnEditMealChange(val meal: Meal) : TodayAction
    data class OnEditGramsChange(val value: String) : TodayAction
    data class OnEditKcalChange(val value: String) : TodayAction
    data class OnEditProteinChange(val value: String) : TodayAction
    data class OnEditCarbsChange(val value: String) : TodayAction
    data class OnEditFatChange(val value: String) : TodayAction
    data object OnSaveEntryEdit : TodayAction
    data object OnEditDismiss : TodayAction
    data class OnDeleteEntry(val id: Long) : TodayAction
    data object OnUndoDelete : TodayAction
    data class OnWaterChange(val deltaMl: Int) : TodayAction
    data object OnWeighInClick : TodayAction
    data class OnWeightInputChange(val value: String) : TodayAction
    data object OnSaveWeight : TodayAction
    data object OnWeightDismiss : TodayAction
    data class OnSaveMealClick(val meal: Meal) : TodayAction
    data class OnSaveMealNameChange(val name: String) : TodayAction
    data object OnSaveMealConfirm : TodayAction
    data object OnSaveMealDismiss : TodayAction
}

sealed interface TodayEvent {
    data class OpenFoodSearch(val meal: Meal, val date: LocalDate) : TodayEvent
    data class OpenScanLabel(val meal: Meal, val date: LocalDate) : TodayEvent
    data class ShowUndo(val name: String) : TodayEvent
    data class ShowCopied(val count: Int) : TodayEvent
    data class ShowEdited(val name: String) : TodayEvent
    data class ShowMealSaved(val name: String) : TodayEvent
}
