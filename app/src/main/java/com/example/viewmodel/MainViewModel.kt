package com.example.viewmodel

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.ActivityLogEntity
import com.example.data.local.BodyMeasurementEntity
import com.example.data.local.DailyWellnessEntity
import com.example.data.local.DietLogEntryEntity
import com.example.data.local.DietRegimeEntity
import com.example.data.local.FoodItemEntity
import com.example.data.local.MealSlotFoodEntity
import com.example.data.local.MealSlotTemplateEntity
import com.example.data.local.ProgressPhotoEntity
import com.example.data.local.SplitExerciseTemplateEntity
import com.example.data.local.UserProfileEntity
import com.example.data.local.WorkoutSessionEntity
import com.example.data.local.WorkoutSetEntity
import com.example.data.local.WorkoutSplitDayEntity
import com.example.data.notifications.NotificationHelper
import com.example.data.preferences.LiquidGlassSettings
import com.example.data.remote.OnlineFoodLookupClient
import com.example.di.AppContainer
import com.example.util.DateUtils
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class RestTimerState(
    val active: Boolean = false,
    val running: Boolean = false,
    val totalSeconds: Int = 90,
    val remainingSeconds: Int = 90
)

data class SyncUiState(
    val syncing: Boolean = false,
    val statusText: String = "Offline-first • Syncs when online",
    val lastSyncedAtMs: Long? = null
)

class MainViewModel(
    private val container: AppContainer,
    private val currentUserId: String
) : ViewModel() {

    private val repo = container.repository
    private val prefs = container.themePreferences
    private val cloud = container.cloudSyncRepository
    private val hc = container.healthConnectManager

    val todayIso: String = DateUtils.todayIso()

    val themeSettings: StateFlow<LiquidGlassSettings> = prefs.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), LiquidGlassSettings())

    val profile: StateFlow<UserProfileEntity?> = repo.observeProfile()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val splitDays: StateFlow<List<WorkoutSplitDayEntity>> = repo.observeSplitDays()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val exerciseTemplates: StateFlow<List<SplitExerciseTemplateEntity>> = repo.observeAllExerciseTemplates()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val todaySession: StateFlow<WorkoutSessionEntity?> = repo.observeSessionByDate(todayIso)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val todaySets: StateFlow<List<WorkoutSetEntity>> = repo.observeSetsByDate(todayIso)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allSessions: StateFlow<List<WorkoutSessionEntity>> = repo.observeAllSessions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allSets: StateFlow<List<WorkoutSetEntity>> = repo.observeAllSets()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val regimes: StateFlow<List<DietRegimeEntity>> = repo.observeRegimes()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allSlotFoods: StateFlow<List<MealSlotFoodEntity>> = repo.observeAllSlotFoods()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val foods: StateFlow<List<FoodItemEntity>> = repo.observeAllFoods()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val todayDietLogs: StateFlow<List<DietLogEntryEntity>> = repo.observeDietLogsByDate(todayIso)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allDietLogs: StateFlow<List<DietLogEntryEntity>> = repo.observeAllDietLogs()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val todayWellness: StateFlow<DailyWellnessEntity?> = repo.observeWellnessByDate(todayIso)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val allWellness: StateFlow<List<DailyWellnessEntity>> = repo.observeAllWellness()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val todayActivities: StateFlow<List<ActivityLogEntity>> = repo.observeActivitiesByDate(todayIso)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val measurements: StateFlow<List<BodyMeasurementEntity>> = repo.observeAllMeasurements()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val progressPhotos: StateFlow<List<ProgressPhotoEntity>> = repo.observeProgressPhotos()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _selectedSplitDayId = MutableStateFlow("day_${DateUtils.dayOfCycle(todayIso)}")
    val selectedSplitDayId: StateFlow<String> = _selectedSplitDayId.asStateFlow()

    private val _restTimer = MutableStateFlow(RestTimerState())
    val restTimer: StateFlow<RestTimerState> = _restTimer.asStateFlow()
    private var restTimerJob: Job? = null

    private val _syncState = MutableStateFlow(SyncUiState())
    val syncState: StateFlow<SyncUiState> = _syncState.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _onlineSearchResults = MutableStateFlow<List<FoodItemEntity>>(emptyList())
    val onlineSearchResults: StateFlow<List<FoodItemEntity>> = _onlineSearchResults.asStateFlow()

    private val _onlineSearching = MutableStateFlow(false)
    val onlineSearching: StateFlow<Boolean> = _onlineSearching.asStateFlow()

    private val _hcStatusMessage = MutableStateFlow("")
    val hcStatusMessage: StateFlow<String> = _hcStatusMessage.asStateFlow()

    init {
        viewModelScope.launch {
            container.database.ensureSeeded()
            val p = container.database.userProfileDao().getProfile()
            val regimeId = p?.activeDietRegimeId ?: "regime_daily"
            repo.ensureDietLogsLoadedForDate(todayIso, regimeId)
            val cycleDay = "day_${DateUtils.dayOfCycle(todayIso)}"
            val existingSession = container.database.workoutDao().getSessionByDateOnce(todayIso)
            _selectedSplitDayId.value = existingSession?.splitDayId ?: cycleDay
        }
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    private fun showToast(msg: String) {
        _toastMessage.value = msg
    }

    fun selectSplitDay(dayId: String) {
        _selectedSplitDayId.value = dayId
    }

    fun startWorkout(dayId: String = _selectedSplitDayId.value) {
        viewModelScope.launch {
            _selectedSplitDayId.value = dayId
            repo.startOrGetSessionForDate(todayIso, dayId)
            showToast("Workout ready — log every set!")
        }
    }

    fun copyPreviousWorkout() {
        viewModelScope.launch {
            repo.copyPreviousWorkoutIntoDate(todayIso, _selectedSplitDayId.value)
            showToast("Copied weights & reps from last session")
        }
    }

    fun updateSet(
        set: WorkoutSetEntity,
        weightKg: Double? = null,
        reps: Int? = null,
        completed: Boolean? = null,
        notes: String? = null
    ) {
        viewModelScope.launch {
            val isNewPr = repo.updateSet(set, weightKg, reps, completed, notes)
            if (isNewPr) {
                showToast("New PR on ${set.exerciseName}! ${weightKg ?: set.weightKg}kg")
            }
            if (completed == true && !set.completed && themeSettings.value.restTimerAutoStart) {
                startRestTimer(themeSettings.value.defaultRestSeconds)
            }
        }
    }

    fun addSet(sessionId: String, templateSet: WorkoutSetEntity) {
        viewModelScope.launch { repo.addSetToExercise(sessionId, todayIso, templateSet) }
    }

    fun deleteSet(set: WorkoutSetEntity) {
        viewModelScope.launch { repo.deleteSet(set) }
    }

    fun addExerciseToActiveSession(name: String, muscleGroup: String, sets: Int, loadType: String) {
        viewModelScope.launch {
            val session = repo.startOrGetSessionForDate(todayIso, _selectedSplitDayId.value)
            repo.addAdHocExerciseToSession(session, name, muscleGroup, sets, loadType)
            showToast("Added $name")
        }
    }

    fun finishTodayWorkout(notes: String = "") {
        viewModelScope.launch {
            val session = todaySession.value ?: return@launch
            repo.finishSession(session.id, notes)
            showToast("Workout saved offline & queued for sync")
            NotificationHelper.triggerImmediateSync(container.appContext)
        }
    }

    fun addSplitDay(title: String, muscleGroup: String, restDay: Boolean) {
        viewModelScope.launch { repo.addSplitDay(title, muscleGroup, restDay) }
    }

    fun duplicateSplitDay(day: WorkoutSplitDayEntity) {
        viewModelScope.launch {
            repo.duplicateSplitDay(day)
            showToast("Split duplicated without affecting history")
        }
    }

    fun addExerciseTemplate(dayId: String, name: String, muscleGroup: String, sets: Int, reps: Int, loadType: String) {
        viewModelScope.launch {
            repo.addExerciseToDay(dayId, name, muscleGroup, sets, reps, loadType)
            showToast("Added $name to template")
        }
    }

    fun deleteExerciseTemplate(id: String) {
        viewModelScope.launch { repo.deleteExerciseTemplate(id) }
    }

    // --- Rest Timer ---
    fun startRestTimer(seconds: Int) {
        restTimerJob?.cancel()
        val s = seconds.coerceIn(10, 600)
        _restTimer.value = RestTimerState(active = true, running = true, totalSeconds = s, remainingSeconds = s)
        restTimerJob = viewModelScope.launch {
            while (_restTimer.value.running && _restTimer.value.remainingSeconds > 0) {
                delay(1000L)
                _restTimer.update { it.copy(remainingSeconds = (it.remainingSeconds - 1).coerceAtLeast(0)) }
            }
            if (_restTimer.value.running && _restTimer.value.remainingSeconds == 0) {
                _restTimer.update { it.copy(running = false) }
                triggerRestAlert()
            }
        }
    }

    fun toggleRestTimerPause() {
        val current = _restTimer.value
        if (!current.active) return
        if (current.running) {
            restTimerJob?.cancel()
            _restTimer.update { it.copy(running = false) }
        } else {
            val rem = if (current.remainingSeconds <= 0) current.totalSeconds else current.remainingSeconds
            startRestTimer(rem)
        }
    }

    fun dismissRestTimer() {
        restTimerJob?.cancel()
        _restTimer.value = RestTimerState()
    }

    private fun triggerRestAlert() {
        val s = themeSettings.value
        if (s.restVibrationEnabled) {
            try {
                val context = container.appContext
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                    vm?.defaultVibrator?.vibrate(VibrationEffect.createOneShot(350, VibrationEffect.DEFAULT_AMPLITUDE))
                } else {
                    @Suppress("DEPRECATION")
                    val v = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                    @Suppress("DEPRECATION")
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        v?.vibrate(VibrationEffect.createOneShot(350, VibrationEffect.DEFAULT_AMPLITUDE))
                    } else v?.vibrate(350)
                }
            } catch (_: Exception) {
            }
        }
        if (s.restSoundEnabled) {
            try {
                val tg = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 85)
                tg.startTone(ToneGenerator.TONE_PROP_BEEP2, 320)
            } catch (_: Exception) {
            }
        }
        showToast("Rest complete — time for your next set!")
    }

    // --- Diet ---
    fun toggleMealEaten(entry: DietLogEntryEntity) {
        viewModelScope.launch { repo.toggleMealEntryEaten(entry) }
    }

    fun markSlotEaten(entries: List<DietLogEntryEntity>, eaten: Boolean) {
        viewModelScope.launch { repo.markSlotEaten(entries, eaten) }
    }

    fun toggleMealSkipped(entry: DietLogEntryEntity) {
        viewModelScope.launch { repo.toggleMealEntrySkipped(entry) }
    }

    fun updateMealQty(entry: DietLogEntryEntity, newQty: Double) {
        viewModelScope.launch { repo.updateMealEntryQuantity(entry, newQty) }
    }

    fun deleteMealEntry(id: String) {
        viewModelScope.launch { repo.deleteMealEntry(id) }
    }

    fun addFoodToToday(slotName: String, food: FoodItemEntity, quantity: Double, isExtra: Boolean = true) {
        viewModelScope.launch {
            repo.addFoodToDateLog(todayIso, slotName, 99, food, quantity, isExtra)
            showToast("Logged ${food.name}")
        }
    }

    fun swapMealFood(entry: DietLogEntryEntity, newFood: FoodItemEntity, qty: Double) {
        viewModelScope.launch {
            repo.swapMealEntryFood(entry, newFood, qty)
            showToast("Swapped to ${newFood.name}")
        }
    }

    fun createCustomFood(
        name: String,
        servingSize: Double,
        servingUnit: String,
        calories: Double,
        protein: Double,
        carbs: Double,
        fat: Double,
        fiber: Double,
        estimated: Boolean
    ) {
        viewModelScope.launch {
            repo.createCustomFood(name, servingSize, servingUnit, calories, protein, carbs, fat, fiber, estimated)
            showToast("Saved custom food: $name")
        }
    }

    fun toggleFoodFavorite(food: FoodItemEntity) {
        viewModelScope.launch { repo.toggleFoodFavorite(food) }
    }

    fun switchRegime(regimeId: String) {
        viewModelScope.launch {
            repo.switchActiveRegime(regimeId, reloadToday = true)
            showToast("Switched diet regime")
        }
    }

    fun createRegime(name: String, mode: String, kcal: Int, p: Int, c: Int, f: Int, fib: Int) {
        viewModelScope.launch {
            val r = repo.saveCustomRegime(name, mode, kcal, p, c, f, fib)
            repo.switchActiveRegime(r.id, reloadToday = false)
            showToast("Created regime: $name")
        }
    }

    fun duplicateRegime(r: DietRegimeEntity) {
        viewModelScope.launch { repo.duplicateRegime(r) }
    }

    fun addMealSlot(regimeId: String, name: String, time: String) {
        viewModelScope.launch { repo.addMealSlotToRegime(regimeId, name, time) }
    }

    fun addFoodToSlotTemplate(slotId: String, food: FoodItemEntity, qty: Double) {
        viewModelScope.launch { repo.addFoodToRegimeSlot(slotId, food, qty) }
    }

    fun deleteSlotFood(id: String) {
        viewModelScope.launch { repo.deleteMealSlotFood(id) }
    }

    fun observeSlotsForRegime(regimeId: String) = repo.observeSlotsForRegime(regimeId)

    fun saveMealCombo(name: String, entries: List<DietLogEntryEntity>) {
        viewModelScope.launch {
            repo.saveComboAsFood(name, entries)
            showToast("Saved combo meal: $name")
        }
    }

    fun searchOnlineFoods(query: String) {
        viewModelScope.launch {
            _onlineSearching.value = true
            val res = OnlineFoodLookupClient.search(query)
            _onlineSearching.value = false
            res.onSuccess { list ->
                _onlineSearchResults.value = list
                if (list.isEmpty()) showToast("No online matches found")
            }.onFailure {
                showToast("Offline — using local food database")
            }
        }
    }

    fun importOnlineFood(food: FoodItemEntity, slotName: String) {
        viewModelScope.launch {
            container.database.dietDao().upsertFood(food)
            repo.addFoodToDateLog(todayIso, slotName, 99, food, food.servingSize, isExtra = true)
            showToast("Added ${food.name}")
        }
    }

    // --- Wellness, Hydration, Activity & Recovery ---
    fun addWater(deltaMl: Int = themeSettings.value.waterCupMl, dateIso: String = todayIso) {
        viewModelScope.launch { repo.addWater(dateIso, deltaMl) }
    }

    fun saveRecovery(
        dateIso: String,
        sleepHours: Float,
        fatigue: Int,
        soreness: Int,
        restingHr: Int,
        hrvMs: Int,
        notes: String
    ) {
        viewModelScope.launch {
            val existing = container.database.wellnessAndBodyDao().getWellnessByDateOnce(dateIso)
                ?: DailyWellnessEntity(dateIso = dateIso)
            repo.updateWellness(
                existing.copy(
                    sleepHours = sleepHours,
                    fatigueRating = fatigue,
                    sorenessRating = soreness,
                    restingHr = restingHr,
                    hrvMs = hrvMs,
                    recoveryNotes = notes
                )
            )
            showToast("Recovery check-in saved")
        }
    }

    fun logActivity(type: String, title: String, durationMin: Int, intensity: String) {
        viewModelScope.launch {
            repo.logManualActivity(todayIso, type, title, durationMin, intensity)
            showToast("Activity logged")
        }
    }

    fun deleteActivity(id: String) {
        viewModelScope.launch { repo.deleteActivity(id) }
    }

    fun syncHealthConnect() {
        viewModelScope.launch {
            val snap = hc.readTodaySnapshot()
            _hcStatusMessage.value = snap.message
            if (snap.granted) {
                repo.mergeHealthConnectData(
                    dateIso = todayIso,
                    hcSteps = snap.steps,
                    hcActiveCalories = snap.activeCalories,
                    hcSleepHours = snap.sleepHours,
                    hcRestingHr = snap.avgHeartRate,
                    hcWeightKg = snap.latestWeightKg
                )
                showToast("Health Connect synced")
            } else {
                showToast(snap.message)
            }
        }
    }

    // --- Measurements & Photos ---
    fun saveMeasurement(m: BodyMeasurementEntity) {
        viewModelScope.launch {
            repo.saveMeasurement(m)
            showToast("Body stats saved")
        }
    }

    fun saveProgressPhoto(localPath: String, tag: String) {
        viewModelScope.launch {
            repo.saveProgressPhoto(todayIso, localPath, tag)
            showToast("Progress photo saved privately")
        }
    }

    fun deleteProgressPhoto(id: String) {
        viewModelScope.launch { repo.deleteProgressPhoto(id) }
    }

    // --- Profile & Cloud Sync ---
    fun saveProfile(profile: UserProfileEntity) {
        viewModelScope.launch {
            repo.saveProfile(profile.copy(userId = currentUserId))
            showToast("Profile & targets updated")
        }
    }

    fun syncNow() {
        viewModelScope.launch {
            _syncState.update { it.copy(syncing = true, statusText = "Syncing with cloud...") }
            val push = cloud.syncPendingToCloud()
            cloud.pullLatestProfile()
            push.onSuccess { summary ->
                val text = if (summary.failedCount == 0) {
                    "Synced ${summary.pushedCount} updates"
                } else {
                    "Synced ${summary.pushedCount} (${summary.failedCount} pending retry)"
                }
                _syncState.value = SyncUiState(
                    syncing = false,
                    statusText = text,
                    lastSyncedAtMs = summary.syncedAtMs
                )
                showToast(text)
            }.onFailure { err ->
                _syncState.value = SyncUiState(
                    syncing = false,
                    statusText = "Offline — saved locally (${err.localizedMessage ?: "retry later"})"
                )
            }
        }
    }

    fun calculateWeeklyStreak(sessions: List<WorkoutSessionEntity>): Int {
        val completedDates = sessions
            .filter { it.status == "COMPLETED" || it.status == "PARTIAL" || it.status == "REST" }
            .map { it.dateIso }
            .toSet()
        var streak = 0
        var cursor = todayIso
        repeat(60) {
            if (completedDates.contains(cursor)) {
                streak++
                cursor = DateUtils.addDays(cursor, -1)
            } else if (cursor == todayIso) {
                cursor = DateUtils.addDays(cursor, -1)
            } else {
                return streak
            }
        }
        return streak
    }

    // Historical day helpers for Calendar bottom sheet
    suspend fun getSessionOnce(dateIso: String) =
        container.database.workoutDao().getSessionByDateOnce(dateIso)

    suspend fun getSetsForDateOnce(dateIso: String) =
        repo.observeSetsByDate(dateIso).first()

    suspend fun getDietLogsForDateOnce(dateIso: String) =
        container.database.dietDao().getDietLogsByDateOnce(dateIso)

    suspend fun getWellnessForDateOnce(dateIso: String) =
        container.database.wellnessAndBodyDao().getWellnessByDateOnce(dateIso)

    fun saveHistoricalSet(set: WorkoutSetEntity, w: Double, r: Int, done: Boolean) {
        viewModelScope.launch { repo.updateSet(set, w, r, done) }
    }
}
