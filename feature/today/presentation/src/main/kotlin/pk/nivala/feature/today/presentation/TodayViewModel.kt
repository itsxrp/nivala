package pk.nivala.feature.today.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import pk.nivala.core.domain.body.BodyDataSource
import pk.nivala.core.domain.body.WeightEntry
import pk.nivala.core.domain.diary.DiaryDataSource
import pk.nivala.core.domain.diary.LogEntry
import pk.nivala.core.domain.diary.Meal
import pk.nivala.core.domain.diary.SavedMeal
import pk.nivala.core.domain.diary.SavedMealDataSource
import pk.nivala.core.domain.food.Accuracy
import pk.nivala.core.domain.food.sum
import pk.nivala.core.domain.nutrition.DailyPlan
import pk.nivala.core.domain.nutrition.NutritionQuality
import pk.nivala.core.domain.nutrition.EnergyBalance
import pk.nivala.core.domain.nutrition.EatingWarnings
import pk.nivala.core.domain.profile.ProfileDataSource
import pk.nivala.core.domain.settings.SettingsDataSource
import pk.nivala.core.presentation.Format
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import pk.nivala.core.presentation.FoodEmoji
import kotlin.math.roundToInt

@OptIn(ExperimentalCoroutinesApi::class)
class TodayViewModel(
    private val diary: DiaryDataSource,
    private val body: BodyDataSource,
    profiles: ProfileDataSource,
    settings: SettingsDataSource,
    private val savedMeals: SavedMealDataSource,
) : ViewModel() {

    private val _state = MutableStateFlow(TodayState())
    val state = _state.asStateFlow()

    private val _events = Channel<TodayEvent>()
    val events = _events.receiveAsFlow()

    private val date = MutableStateFlow(LocalDate.now())
    private var lastDeleted: LogEntry? = null
    private var entries: List<LogEntry> = emptyList()
    private var previousDay: List<LogEntry> = emptyList()

    init {
        val today = LocalDate.now()
        val intake = diary.observeDailyIntake(today.minusDays(27), today)
        date.flatMapLatest { d ->
            val day = combine(diary.observeDay(d), diary.observeDay(d.minusDays(1)), diary.observeRange(d.minusDays(6), d)) { log, previous, week ->
                Triple(log, previous, week)
            }
            combine(day, body.observeWaterMl(d), body.observeWeights(), profiles.observeProfile(), intake) { (log, previous, week), water, weights, profile, days ->
                entries = log
                previousDay = previous
                val targets = profile?.let { DailyPlan.targets(it, weights, days) }
                val total = log.map { it.nutrients }.sum()
                val estimatedKcal = log.filter { it.accuracy == Accuracy.ESTIMATED }.sumOf { it.nutrients.kcal }
                val latest = weights.maxByOrNull { it.date }
                _state.update {
                    it.copy(
                        date = d,
                        isToday = d == LocalDate.now(),
                        goalKcal = targets?.kcal ?: 0,
                        goalProtein = targets?.proteinG ?: 0,
                        goalCarbs = targets?.carbsG ?: 0,
                        goalFat = targets?.fatG ?: 0,
                        goalFiber = targets?.let { t -> NutritionQuality.fibreGoalG(t.kcal) } ?: 0,
                        maintenanceKcal = targets?.tdee ?: 0,
                        burnedKcal = targets?.let { t ->
                            if (d == LocalDate.now()) EnergyBalance.burnedSoFar(t.tdee, LocalTime.now()) else t.tdee
                        } ?: 0,
                        eaten = total,
                        meals = Meal.entries.map { meal ->
                            val items = log.filter { e -> e.meal == meal }
                            MealUi(
                                meal = meal,
                                kcal = items.sumOf { e -> e.nutrients.kcal }.roundToInt(),
                                entries = items.map { e -> e.toUi() },
                                previousDayKcal = previous.filter { e -> e.meal == meal }.sumOf { e -> e.nutrients.kcal }.roundToInt(),
                                targetKcal = ((targets?.kcal ?: 0) * mealShare(meal) / 10).roundToInt() * 10,
                                proteinG = items.sumOf { e -> e.nutrients.proteinG }.roundToInt(),
                                carbsG = items.sumOf { e -> e.nutrients.carbsG }.roundToInt(),
                                fatG = items.sumOf { e -> e.nutrients.fatG }.roundToInt(),
                            )
                        },
                        estimatedShare = if (total.kcal > 0) estimatedKcal / total.kcal else 0.0,
                        waterMl = water,
                        waterGoalMl = profile?.waterGoalMl ?: 2500,
                        latestWeightKg = latest?.kg,
                        weighedToday = weights.any { w -> w.date == LocalDate.now() },
                        isLoading = false,
                        quality = targets?.let { t ->
                            NutritionQuality.assess(
                                foods = log.map { e -> e.nutrients },
                                budgetKcal = t.kcal,
                                waterMl = water,
                                waterGoalMl = profile?.waterGoalMl ?: 2500,
                                weightKg = profile?.let { p -> DailyPlan.currentWeightKg(p, weights) },
                            )
                        },
                        warnings = EatingWarnings.of(week, d, targets?.kcal ?: 0),
                        calorieScore = targets?.let { t -> NutritionQuality.calorieScore(total.kcal, t.kcal, dayIsOver = d < LocalDate.now()) },
                        streakDays = streak(days.filter { day -> day.entries > 0 }.map { day -> day.date }.toSet(), today),
                    )
                }
            }
        }.launchIn(viewModelScope)
        date.map { it.with(DayOfWeek.MONDAY) }
            .distinctUntilChanged()
            .flatMapLatest { monday -> diary.observeDailyIntake(monday, monday.plusDays(6)).map { days -> monday to days } }
            .onEach { (monday, days) ->
                val logged = days.filter { it.entries > 0 }.map { it.date }.toSet()
                val now = LocalDate.now()
                _state.update {
                    it.copy(
                        week = (0L..6L).map { i -> monday.plusDays(i) }.map { d -> DayUi(d, d in logged, d > now) },
                        weekIntake = days,
                    )
                }
            }
            .launchIn(viewModelScope)
        settings.observeSettings()
            .onEach { s ->
                _state.update {
                    it.copy(
                        showUrdu = s.showUrdu,
                        warningsOn = s.eatingWarnings,
                        remindersOn = s.waterReminders.enabled,
                        reminderEveryMinutes = s.waterReminders.everyMinutes,
                    )
                }
            }
            .launchIn(viewModelScope)
    }

    fun onAction(action: TodayAction) {
        when (action) {
            TodayAction.OnPreviousDay -> date.update { it.minusDays(1) }
            TodayAction.OnNextDay -> date.update { d -> if (d < LocalDate.now()) d.plusDays(1) else d }
            TodayAction.OnJumpToToday -> date.value = LocalDate.now()
            is TodayAction.OnDateSelect -> {
                if (action.date <= LocalDate.now()) date.value = action.date
                _state.update { it.copy(isDatePickerOpen = false) }
            }
            TodayAction.OnCalendarClick -> _state.update { it.copy(isDatePickerOpen = true) }
            TodayAction.OnCalendarDismiss -> _state.update { it.copy(isDatePickerOpen = false) }
            TodayAction.OnToggleDetails -> _state.update { it.copy(showDetails = !it.showDetails) }
            TodayAction.OnFabAddClick -> viewModelScope.launch {
                _events.send(TodayEvent.OpenFoodSearch(suggestedMeal(), date.value))
            }
            TodayAction.OnFabScanClick -> viewModelScope.launch {
                _events.send(TodayEvent.OpenScanLabel(suggestedMeal(), date.value))
            }
            is TodayAction.OnAddFoodClick -> viewModelScope.launch {
                _events.send(TodayEvent.OpenFoodSearch(action.meal, date.value))
            }
            is TodayAction.OnRepeatPreviousDay -> repeatPreviousDay(action.meal)
            is TodayAction.OnEntryClick -> _state.update { it.copy(selectedEntry = action.entry) }
            TodayAction.OnEntryDismiss -> _state.update { it.copy(selectedEntry = null) }
            is TodayAction.OnEditEntryClick -> startEdit(action.id)
            is TodayAction.OnEditMealChange -> edit { it.copy(meal = action.meal) }
            is TodayAction.OnEditGramsChange -> changeGrams(action.value)
            is TodayAction.OnEditKcalChange -> edit { it.copy(kcal = decimal(action.value)) }
            is TodayAction.OnEditProteinChange -> edit { it.copy(protein = decimal(action.value)) }
            is TodayAction.OnEditCarbsChange -> edit { it.copy(carbs = decimal(action.value)) }
            is TodayAction.OnEditFatChange -> edit { it.copy(fat = decimal(action.value)) }
            TodayAction.OnSaveEntryEdit -> saveEdit()
            TodayAction.OnEditDismiss -> _state.update { it.copy(editingEntry = null) }
            is TodayAction.OnDeleteEntry -> delete(action.id)
            TodayAction.OnUndoDelete -> undo()
            is TodayAction.OnWaterChange -> viewModelScope.launch { body.addWater(date.value, action.deltaMl) }
            TodayAction.OnWeighInClick -> _state.update {
                it.copy(isWeightDialogOpen = true, weightInput = it.latestWeightKg?.let(Format::kg).orEmpty())
            }
            is TodayAction.OnWeightInputChange -> _state.update {
                it.copy(weightInput = action.value.filter { c -> c.isDigit() || c == '.' }.take(5))
            }
            TodayAction.OnSaveWeight -> saveWeight()
            TodayAction.OnWeightDismiss -> _state.update { it.copy(isWeightDialogOpen = false) }
            is TodayAction.OnSaveMealClick -> {
                val items = entries.filter { it.meal == action.meal }
                if (items.isNotEmpty()) _state.update {
                    it.copy(savingMeal = SaveMealUi(action.meal, defaultMealName(action.meal), items.size, items.sumOf { e -> e.nutrients.kcal }.roundToInt()))
                }
            }
            is TodayAction.OnSaveMealNameChange -> _state.update { s -> s.copy(savingMeal = s.savingMeal?.copy(name = action.name.take(40))) }
            TodayAction.OnSaveMealConfirm -> saveMeal()
            TodayAction.OnSaveMealDismiss -> _state.update { it.copy(savingMeal = null) }
        }
    }

    private fun startEdit(id: Long) {
        val e = entries.firstOrNull { it.id == id } ?: return
        _state.update {
            it.copy(
                selectedEntry = null,
                editingEntry = EntryEditUi(
                    id = e.id,
                    name = e.name,
                    meal = e.meal,
                    grams = e.grams?.let(::plain),
                    kcal = plain(e.nutrients.kcal),
                    protein = plain(e.nutrients.proteinG),
                    carbs = plain(e.nutrients.carbsG),
                    fat = plain(e.nutrients.fatG),
                ),
            )
        }
    }

    private fun edit(change: (EntryEditUi) -> EntryEditUi) =
        _state.update { s -> s.copy(editingEntry = s.editingEntry?.let(change)) }

    /** A new weight scales every number from what was logged, so the food stays the same food. */
    private fun changeGrams(value: String) {
        val text = decimal(value)
        edit { form ->
            val original = entries.firstOrNull { it.id == form.id }
            val oldGrams = original?.grams
            val newGrams = text.toDoubleOrNull()
            if (original == null || oldGrams == null || oldGrams <= 0 || newGrams == null || newGrams <= 0) {
                form.copy(grams = text)
            } else {
                val n = original.nutrients * (newGrams / oldGrams)
                form.copy(grams = text, kcal = plain(n.kcal), protein = plain(n.proteinG), carbs = plain(n.carbsG), fat = plain(n.fatG))
            }
        }
    }

    private fun saveEdit() {
        val form = _state.value.editingEntry ?: return
        if (!form.isValid) return
        val original = entries.firstOrNull { it.id == form.id } ?: return
        val grams = form.grams?.toDoubleOrNull()
        val kcal = form.kcal.toDouble()
        val protein = form.protein.toDoubleOrNull() ?: 0.0
        val carbs = form.carbs.toDoubleOrNull() ?: 0.0
        val fat = form.fat.toDoubleOrNull() ?: 0.0
        // Fibre, sugar and sodium follow the weight; they are not edited by hand.
        val oldGrams = original.grams
        val factor = if (grams != null && oldGrams != null && oldGrams > 0) grams / oldGrams else 1.0
        val scaled = original.nutrients * factor
        val nutrients = scaled.copy(kcal = kcal, proteinG = protein, carbsG = carbs, fatG = fat)
        val portion = if (grams != null && oldGrams != null && grams != oldGrams) "${plain(grams)} g" else original.portionLabel
        val updated = original.copy(meal = form.meal, grams = grams ?: original.grams, portionLabel = portion, nutrients = nutrients)
        _state.update { it.copy(editingEntry = null) }
        viewModelScope.launch {
            diary.update(updated)
            _events.send(TodayEvent.ShowEdited(original.name))
        }
    }

    private fun decimal(value: String): String {
        val cleaned = value.replace(',', '.').filter { it.isDigit() || it == '.' }
        val dot = cleaned.indexOf('.')
        return (if (dot < 0) cleaned else cleaned.substring(0, dot + 1) + cleaned.substring(dot + 1).replace(".", "")).take(7)
    }

    private fun plain(v: Double): String {
        val r = (v * 10).roundToInt() / 10.0
        return if (r % 1.0 == 0.0) r.toInt().toString() else r.toString()
    }

    private fun delete(id: Long) {
        val entry = entries.firstOrNull { it.id == id } ?: return
        _state.update { it.copy(selectedEntry = null) }
        viewModelScope.launch {
            diary.delete(id)
            lastDeleted = entry
            _events.send(TodayEvent.ShowUndo(entry.name))
        }
    }

    /** Copies the meal from the day before, with the nutrients it was logged with. */
    private fun repeatPreviousDay(meal: Meal) {
        val items = previousDay.filter { it.meal == meal }
        if (items.isEmpty()) return
        val now = System.currentTimeMillis()
        val day = date.value
        viewModelScope.launch {
            items.forEachIndexed { i, e -> diary.add(e.copy(id = 0, date = day, loggedAtMillis = now + i)) }
            _events.send(TodayEvent.ShowCopied(items.size))
        }
    }

    private fun undo() {
        val entry = lastDeleted ?: return
        lastDeleted = null
        viewModelScope.launch { diary.add(entry.copy(id = 0)) }
    }

    private fun saveWeight() {
        val kg = _state.value.weightInput.toDoubleOrNull()?.takeIf { it in 30.0..300.0 } ?: return
        _state.update { it.copy(isWeightDialogOpen = false) }
        viewModelScope.launch { body.setWeight(WeightEntry(LocalDate.now(), kg)) }
    }

    private fun defaultMealName(meal: Meal): String = when (meal) {
        Meal.BREAKFAST -> "My breakfast"
        Meal.LUNCH -> "My lunch"
        Meal.SNACK -> "My evening snack"
        Meal.DINNER -> "My dinner"
    }

    private fun saveMeal() {
        val form = _state.value.savingMeal ?: return
        val name = form.name.trim().ifEmpty { defaultMealName(form.meal) }
        val items = entries.filter { it.meal == form.meal }
        _state.update { it.copy(savingMeal = null) }
        if (items.isEmpty()) return
        viewModelScope.launch {
            savedMeals.save(SavedMeal.from(name, items, System.currentTimeMillis()))
            _events.send(TodayEvent.ShowMealSaved(name))
        }
    }

    /** The meal for "log now": by the clock, and by what is already logged today. */
    private fun suggestedMeal(): Meal =
        Meal.forTime(LocalTime.now(), if (date.value == LocalDate.now()) entries.map { it.meal }.toSet() else emptySet())

    private fun mealShare(meal: Meal): Double = when (meal) {
        Meal.BREAKFAST -> 0.25
        Meal.LUNCH -> 0.35
        Meal.SNACK -> 0.10
        Meal.DINNER -> 0.30
    }

    private fun streak(logged: Set<LocalDate>, today: LocalDate): Int {
        var day = if (today in logged) today else today.minusDays(1)
        var n = 0
        while (day in logged) {
            n++
            day = day.minusDays(1)
        }
        return n
    }

    private fun LogEntry.toUi() = EntryUi(
        id = id,
        name = name,
        portion = portionLabel,
        kcal = nutrients.kcal.roundToInt(),
        proteinG = nutrients.proteinG,
        carbsG = nutrients.carbsG,
        fatG = nutrients.fatG,
        accuracy = accuracy,
        time = Instant.ofEpochMilli(loggedAtMillis).atZone(ZoneId.systemDefault()).toLocalTime()
            .format(DateTimeFormatter.ofPattern("h:mm a", Locale.US)).lowercase(Locale.US),
        emoji = FoodEmoji.of(name),
        grams = grams?.roundToInt(),
    )
}
