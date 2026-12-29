package com.example.data.repository

import com.example.data.local.ActivityLogEntity
import com.example.data.local.AppDatabase
import com.example.data.local.BodyMeasurementEntity
import com.example.data.local.DailyWellnessEntity
import com.example.data.local.DietLogEntryEntity
import com.example.data.local.DietRegimeEntity
import com.example.data.local.FoodItemEntity
import com.example.data.local.MealSlotFoodEntity
import com.example.data.local.MealSlotTemplateEntity
import com.example.data.local.ProgressPhotoEntity
import com.example.data.local.SplitExerciseTemplateEntity
import com.example.data.local.SyncStatus
import com.example.data.local.UserProfileEntity
import com.example.data.local.WorkoutSessionEntity
import com.example.data.local.WorkoutSetEntity
import com.example.data.local.WorkoutSplitDayEntity
import com.example.util.DateUtils
import kotlinx.coroutines.flow.Flow
import java.util.UUID
import kotlin.math.roundToInt

data class OverloadSuggestion(
    val exerciseName: String,
    val suggestedWeightKg: Double,
    val reason: String
)

class BetterEverydayRepository(private val db: AppDatabase) {

    private val profileDao = db.userProfileDao()
    private val workoutDao = db.workoutDao()
    private val dietDao = db.dietDao()
    private val wellnessDao = db.wellnessAndBodyDao()

    // --- Profile ---
    fun observeProfile(): Flow<UserProfileEntity?> = profileDao.observeProfile()

    suspend fun saveProfile(profile: UserProfileEntity) {
        profileDao.upsert(profile.copy(updatedAt = System.currentTimeMillis(), syncStatus = SyncStatus.PENDING))
    }

    // --- Split & Exercises ---
    fun observeSplitDays(): Flow<List<WorkoutSplitDayEntity>> = workoutDao.observeSplitDays()
    fun observeAllExerciseTemplates(): Flow<List<SplitExerciseTemplateEntity>> =
        workoutDao.observeAllExerciseTemplates()

    fun observeExercisesForDay(dayId: String): Flow<List<SplitExerciseTemplateEntity>> =
        workoutDao.observeExercisesForDay(dayId)

    suspend fun addSplitDay(title: String, muscleGroup: String, restDay: Boolean) {
        val current = workoutDao.getSplitDaysOnce()
        val nextNum = (current.maxOfOrNull { it.dayNumber } ?: 0) + 1
        workoutDao.upsertSplitDay(
            WorkoutSplitDayEntity(
                id = "day_${UUID.randomUUID().toString().take(8)}",
                dayNumber = nextNum,
                title = title.trim().ifBlank { "Day $nextNum – Custom" },
                muscleGroup = muscleGroup.trim().ifBlank { "Full Body" },
                restDay = restDay,
                sortOrder = nextNum
            )
        )
    }

    suspend fun duplicateSplitDay(source: WorkoutSplitDayEntity) {
        val current = workoutDao.getSplitDaysOnce()
        val nextNum = (current.maxOfOrNull { it.dayNumber } ?: 0) + 1
        val newDayId = "day_${UUID.randomUUID().toString().take(8)}"
        workoutDao.upsertSplitDay(
            source.copy(
                id = newDayId,
                dayNumber = nextNum,
                title = "${source.title} (Copy)",
                sortOrder = nextNum,
                updatedAt = System.currentTimeMillis(),
                syncStatus = SyncStatus.PENDING
            )
        )
        val templateExercises = workoutDao.getExercisesForDayOnce(source.id)
        workoutDao.upsertExerciseTemplates(
            templateExercises.map { ex ->
                ex.copy(
                    id = "ex_${UUID.randomUUID().toString().take(8)}",
                    splitDayId = newDayId,
                    updatedAt = System.currentTimeMillis(),
                    syncStatus = SyncStatus.PENDING
                )
            }
        )
    }

    suspend fun addExerciseToDay(
        dayId: String,
        name: String,
        muscleGroup: String,
        defaultSets: Int,
        targetReps: Int,
        loadType: String
    ) {
        val existing = workoutDao.getExercisesForDayOnce(dayId)
        val maxOrder = existing.maxOfOrNull { it.sortOrder } ?: 0
        workoutDao.upsertExerciseTemplate(
            SplitExerciseTemplateEntity(
                id = "ex_${UUID.randomUUID().toString().take(8)}",
                splitDayId = dayId,
                name = name.trim(),
                muscleGroup = muscleGroup.trim().ifBlank { "General" },
                defaultSets = defaultSets.coerceIn(1, 10),
                targetReps = targetReps.coerceIn(1, 100),
                loadType = loadType,
                sortOrder = maxOrder + 1
            )
        )
    }

    suspend fun deleteExerciseTemplate(id: String) = workoutDao.deleteExerciseTemplate(id)

    suspend fun moveExerciseTemplate(dayId: String, fromIndex: Int, toIndex: Int) {
        val list = workoutDao.getExercisesForDayOnce(dayId).toMutableList()
        if (fromIndex !in list.indices || toIndex !in list.indices) return
        val item = list.removeAt(fromIndex)
        list.add(toIndex, item)
        workoutDao.upsertExerciseTemplates(list.mapIndexed { idx, ex -> ex.copy(sortOrder = idx + 1) })
    }

    // --- Sessions & Sets ---
    fun observeSessionByDate(dateIso: String): Flow<WorkoutSessionEntity?> =
        workoutDao.observeSessionByDate(dateIso)

    fun observeSetsByDate(dateIso: String): Flow<List<WorkoutSetEntity>> =
        workoutDao.observeSetsByDate(dateIso)

    fun observeAllSessions(): Flow<List<WorkoutSessionEntity>> = workoutDao.observeAllSessions()
    fun observeAllSets(): Flow<List<WorkoutSetEntity>> = workoutDao.observeAllSets()

    suspend fun startOrGetSessionForDate(dateIso: String, splitDayId: String): WorkoutSessionEntity {
        val existing = workoutDao.getSessionByDateOnce(dateIso)
        if (existing != null && existing.splitDayId == splitDayId) {
            return existing
        }
        val splitDays = workoutDao.getSplitDaysOnce()
        val split = splitDays.firstOrNull { it.id == splitDayId } ?: splitDays.first()
        val sessionId = existing?.id ?: "ws_$dateIso"

        if (split.restDay) {
            val restSession = WorkoutSessionEntity(
                id = sessionId,
                dateIso = dateIso,
                splitDayId = split.id,
                splitDayName = split.title,
                muscleGroup = split.muscleGroup,
                status = "REST",
                totalSets = 0,
                completedSets = 0,
                totalVolumeKg = 0.0
            )
            workoutDao.upsertSession(restSession)
            return restSession
        }

        val templates = workoutDao.getExercisesForDayOnce(split.id)
        val sets = mutableListOf<WorkoutSetEntity>()
        var sort = 1
        for (tpl in templates) {
            val prevSets = workoutDao.getRecentSetsForExercise(tpl.name, dateIso)
                .groupBy { it.dateIso }
                .maxByOrNull { it.key }
                ?.value
                ?.sortedBy { it.setNumber }
                .orEmpty()

            for (setNum in 1..tpl.defaultSets.coerceAtLeast(1)) {
                val prev = prevSets.getOrNull(setNum - 1) ?: prevSets.lastOrNull()
                sets.add(
                    WorkoutSetEntity(
                        id = "set_${dateIso}_${tpl.id}_$setNum",
                        sessionId = sessionId,
                        dateIso = dateIso,
                        exerciseTemplateId = tpl.id,
                        exerciseName = tpl.name,
                        muscleGroup = tpl.muscleGroup,
                        loadType = tpl.loadType,
                        setNumber = setNum,
                        prevWeightKg = prev?.weightKg ?: 0.0,
                        prevReps = prev?.reps ?: 0,
                        weightKg = prev?.weightKg ?: 0.0,
                        reps = prev?.reps ?: tpl.targetReps,
                        targetReps = tpl.targetReps,
                        completed = false,
                        sortOrder = sort++
                    )
                )
            }
        }

        val session = WorkoutSessionEntity(
            id = sessionId,
            dateIso = dateIso,
            splitDayId = split.id,
            splitDayName = split.title,
            muscleGroup = split.muscleGroup,
            status = "IN_PROGRESS",
            startTimeMs = System.currentTimeMillis(),
            totalSets = sets.size,
            completedSets = 0,
            totalVolumeKg = 0.0,
            activeCalories = 0
        )
        workoutDao.upsertSession(session)
        if (existing == null || existing.splitDayId != split.id) {
            // Only replace sets when creating fresh session or switching split for today
            workoutDao.upsertSets(sets)
        }
        return session
    }

    suspend fun copyPreviousWorkoutIntoDate(dateIso: String, splitDayId: String) {
        val currentSession = startOrGetSessionForDate(dateIso, splitDayId)
        val prevSession = workoutDao.getPreviousSessionForDay(splitDayId, dateIso) ?: return
        val prevSets = workoutDao.getSetsForSessionOnce(prevSession.id)
        if (prevSets.isEmpty()) return

        val currentSets = workoutDao.getSetsForSessionOnce(currentSession.id)
        val updated = if (currentSets.isNotEmpty()) {
            currentSets.map { cur ->
                val match = prevSets.firstOrNull {
                    it.exerciseName == cur.exerciseName && it.setNumber == cur.setNumber
                } ?: prevSets.firstOrNull { it.exerciseName == cur.exerciseName }
                if (match != null) {
                    cur.copy(
                        prevWeightKg = match.weightKg,
                        prevReps = match.reps,
                        weightKg = match.weightKg,
                        reps = match.reps,
                        syncStatus = SyncStatus.PENDING,
                        updatedAt = System.currentTimeMillis()
                    )
                } else cur
            }
        } else {
            prevSets.mapIndexed { i, p ->
                p.copy(
                    id = "set_${dateIso}_cp_$i",
                    sessionId = currentSession.id,
                    dateIso = dateIso,
                    prevWeightKg = p.weightKg,
                    prevReps = p.reps,
                    completed = false,
                    prAchieved = false,
                    syncStatus = SyncStatus.PENDING,
                    updatedAt = System.currentTimeMillis()
                )
            }
        }
        workoutDao.upsertSets(updated)
        recalculateSessionStats(currentSession.id)
    }

    suspend fun updateSet(
        set: WorkoutSetEntity,
        newWeightKg: Double? = null,
        newReps: Int? = null,
        newCompleted: Boolean? = null,
        newNotes: String? = null
    ): Boolean {
        val w = (newWeightKg ?: set.weightKg).coerceIn(0.0, 1000.0)
        val r = (newReps ?: set.reps).coerceIn(0, 500)
        val done = newCompleted ?: set.completed
        val notes = newNotes ?: set.notes

        var isPr = set.prAchieved
        if (done && w > 0.0) {
            val prevBest = workoutDao.getBestWeightBefore(set.exerciseName, set.dateIso) ?: 0.0
            isPr = prevBest > 0.0 && w > prevBest
        } else if (!done) {
            isPr = false
        }

        workoutDao.upsertSet(
            set.copy(
                weightKg = w,
                reps = r,
                completed = done,
                prAchieved = isPr,
                notes = notes,
                updatedAt = System.currentTimeMillis(),
                syncStatus = SyncStatus.PENDING
            )
        )
        recalculateSessionStats(set.sessionId)
        return isPr && !set.prAchieved
    }

    suspend fun addSetToExercise(sessionId: String, dateIso: String, templateSet: WorkoutSetEntity) {
        val existing = workoutDao.getSetsForSessionOnce(sessionId)
            .filter { it.exerciseName == templateSet.exerciseName }
        val nextSetNum = (existing.maxOfOrNull { it.setNumber } ?: 0) + 1
        workoutDao.upsertSet(
            templateSet.copy(
                id = "set_${dateIso}_${UUID.randomUUID().toString().take(8)}",
                setNumber = nextSetNum,
                completed = false,
                prAchieved = false,
                sortOrder = templateSet.sortOrder,
                updatedAt = System.currentTimeMillis(),
                syncStatus = SyncStatus.PENDING
            )
        )
        recalculateSessionStats(sessionId)
    }

    suspend fun addAdHocExerciseToSession(
        session: WorkoutSessionEntity,
        name: String,
        muscleGroup: String,
        setsCount: Int,
        loadType: String
    ) {
        val current = workoutDao.getSetsForSessionOnce(session.id)
        val nextOrder = (current.maxOfOrNull { it.sortOrder } ?: 0) + 1
        val newSets = (1..setsCount.coerceIn(1, 8)).map { num ->
            WorkoutSetEntity(
                id = "set_${session.dateIso}_${UUID.randomUUID().toString().take(8)}",
                sessionId = session.id,
                dateIso = session.dateIso,
                exerciseTemplateId = "custom_${name.lowercase().replace(" ", "_")}",
                exerciseName = name.trim(),
                muscleGroup = muscleGroup.trim().ifBlank { "General" },
                loadType = loadType,
                setNumber = num,
                weightKg = 0.0,
                reps = 10,
                targetReps = 10,
                completed = false,
                sortOrder = nextOrder + num
            )
        }
        workoutDao.upsertSets(newSets)
        recalculateSessionStats(session.id)
    }

    suspend fun deleteSet(set: WorkoutSetEntity) {
        workoutDao.deleteSetById(set.id)
        recalculateSessionStats(set.sessionId)
    }

    suspend fun markSessionMissed(dateIso: String, splitDay: WorkoutSplitDayEntity) {
        workoutDao.upsertSession(
            WorkoutSessionEntity(
                id = "ws_$dateIso",
                dateIso = dateIso,
                splitDayId = splitDay.id,
                splitDayName = splitDay.title,
                muscleGroup = splitDay.muscleGroup,
                status = "MISSED",
                updatedAt = System.currentTimeMillis(),
                syncStatus = SyncStatus.PENDING
            )
        )
    }

    suspend fun finishSession(sessionId: String, notes: String = "") {
        val current = workoutDao.getAllSessionsOnceFallback(sessionId) ?: return
        val sets = workoutDao.getSetsForSessionOnce(sessionId)
        val done = sets.count { it.completed }
        val elapsedSec = ((System.currentTimeMillis() - current.startTimeMs) / 1000L).toInt().coerceIn(60, 14400)
        val status = when {
            sets.isNotEmpty() && done == sets.size -> "COMPLETED"
            done > 0 -> "PARTIAL"
            else -> current.status
        }
        val volume = sets.filter { it.completed }.sumOf {
            val effectiveW = if (it.weightKg > 0.0) it.weightKg else 0.0
            effectiveW * it.reps
        }
        val activeKcal = ((done * 11) + (elapsedSec / 60) * 3.5).roundToInt().coerceAtLeast(if (done > 0) 40 else 0)
        workoutDao.upsertSession(
            current.copy(
                status = status,
                durationSec = elapsedSec,
                completedSets = done,
                totalSets = sets.size,
                totalVolumeKg = volume,
                activeCalories = activeKcal,
                notes = notes.ifBlank { current.notes },
                updatedAt = System.currentTimeMillis(),
                syncStatus = SyncStatus.PENDING
            )
        )
    }

    private suspend fun WorkoutDaoHelperFallback(sessionId: String): WorkoutSessionEntity? {
        return workoutDao.getSetsForSessionOnce(sessionId).firstOrNull()?.let {
            workoutDao.getSessionByDateOnce(it.dateIso)
        }
    }

    private suspend fun com.example.data.local.WorkoutDao.getAllSessionsOnceFallback(sessionId: String): WorkoutSessionEntity? {
        return if (sessionId.startsWith("ws_")) {
            getSessionByDateOnce(sessionId.removePrefix("ws_"))
        } else {
            WorkoutDaoHelperFallback(sessionId)
        }
    }

    private suspend fun recalculateSessionStats(sessionId: String) {
        val sets = workoutDao.getSetsForSessionOnce(sessionId)
        val dateIso = sets.firstOrNull()?.dateIso ?: sessionId.removePrefix("ws_")
        val session = workoutDao.getSessionByDateOnce(dateIso) ?: return
        val done = sets.count { it.completed }
        val volume = sets.filter { it.completed }.sumOf { it.weightKg * it.reps }
        val status = when {
            session.status == "REST" -> "REST"
            sets.isNotEmpty() && done == sets.size -> "COMPLETED"
            done > 0 -> "PARTIAL"
            else -> "IN_PROGRESS"
        }
        val activeKcal = (done * 12).coerceAtMost(950)
        workoutDao.upsertSession(
            session.copy(
                status = status,
                completedSets = done,
                totalSets = sets.size,
                totalVolumeKg = volume,
                activeCalories = maxOf(session.activeCalories, activeKcal),
                updatedAt = System.currentTimeMillis(),
                syncStatus = SyncStatus.PENDING
            )
        )
    }

    fun computeOverloadSuggestions(sets: List<WorkoutSetEntity>): List<OverloadSuggestion> {
        return sets.groupBy { it.exerciseName }
            .mapNotNull { (name, group) ->
                val doneSets = group.filter { it.completed }
                if (doneSets.isEmpty() || doneSets.size < group.size) return@mapNotNull null
                val allHitTarget = doneSets.all { it.reps >= it.targetReps && it.weightKg > 0.0 }
                if (!allHitTarget) return@mapNotNull null
                val topWeight = doneSets.maxOf { it.weightKg }
                val inc = if (topWeight >= 60.0) 5.0 else 2.5
                OverloadSuggestion(
                    exerciseName = name,
                    suggestedWeightKg = topWeight + inc,
                    reason = "Hit target reps across all ${doneSets.size} sets — try +${inc}kg next session."
                )
            }
    }

    // --- Diet Regime & Daily Logs ---
    fun observeRegimes(): Flow<List<DietRegimeEntity>> = dietDao.observeRegimes()
    fun observeSlotsForRegime(regimeId: String): Flow<List<MealSlotTemplateEntity>> =
        dietDao.observeSlotsForRegime(regimeId)
    fun observeAllSlotFoods(): Flow<List<MealSlotFoodEntity>> = dietDao.observeAllSlotFoods()
    fun observeAllFoods(): Flow<List<FoodItemEntity>> = dietDao.observeAllFoods()
    fun observeDietLogsByDate(dateIso: String): Flow<List<DietLogEntryEntity>> =
        dietDao.observeDietLogsByDate(dateIso)
    fun observeAllDietLogs(): Flow<List<DietLogEntryEntity>> = dietDao.observeAllDietLogs()

    suspend fun ensureDietLogsLoadedForDate(dateIso: String, regimeId: String) {
        val existing = dietDao.getDietLogsByDateOnce(dateIso)
        if (existing.isNotEmpty()) return
        materializeRegimeIntoDate(dateIso, regimeId)
    }

    suspend fun switchActiveRegime(newRegimeId: String, reloadToday: Boolean = false) {
        val profile = profileDao.getProfile() ?: UserProfileEntity()
        val regime = dietDao.getRegimeById(newRegimeId) ?: return
        profileDao.upsert(
            profile.copy(
                activeDietRegimeId = newRegimeId,
                targetCalories = regime.targetCalories,
                targetProteinG = regime.targetProteinG,
                targetCarbsG = regime.targetCarbsG,
                targetFatG = regime.targetFatG,
                targetFiberG = regime.targetFiberG,
                updatedAt = System.currentTimeMillis(),
                syncStatus = SyncStatus.PENDING
            )
        )
        if (reloadToday) {
            val today = DateUtils.todayIso()
            val todayLogs = dietDao.getDietLogsByDateOnce(today)
            // Keep eaten/extra historical entries intact; replace only uneaten planned entries
            todayLogs.filter { !it.eaten && !it.extra }.forEach { dietDao.deleteDietLog(it.id) }
            materializeRegimeIntoDate(today, newRegimeId)
        }
    }

    private suspend fun materializeRegimeIntoDate(dateIso: String, regimeId: String) {
        val slots = dietDao.getSlotsForRegimeOnce(regimeId)
        val entries = mutableListOf<DietLogEntryEntity>()
        for (slot in slots) {
            val foods = dietDao.getSlotFoodsOnce(slot.id)
            for (f in foods) {
                entries.add(
                    DietLogEntryEntity(
                        id = "dl_${dateIso}_${slot.id}_${f.id}_${UUID.randomUUID().toString().take(4)}",
                        dateIso = dateIso,
                        regimeId = regimeId,
                        slotId = slot.id,
                        slotName = slot.name,
                        slotSortOrder = slot.sortOrder,
                        foodId = f.foodId,
                        foodName = f.foodName,
                        quantity = f.quantity,
                        unitLabel = f.unitLabel,
                        calories = f.caloriesPerUnit * f.quantity,
                        proteinG = f.proteinPerUnit * f.quantity,
                        carbsG = f.carbsPerUnit * f.quantity,
                        fatG = f.fatPerUnit * f.quantity,
                        fiberG = f.fiberPerUnit * f.quantity,
                        eaten = false,
                        skipped = false,
                        extra = false,
                        estimated = f.estimated
                    )
                )
            }
        }
        if (entries.isNotEmpty()) dietDao.upsertDietLogs(entries)
    }

    suspend fun toggleMealEntryEaten(entry: DietLogEntryEntity) {
        dietDao.upsertDietLog(
            entry.copy(
                eaten = !entry.eaten,
                skipped = false,
                updatedAt = System.currentTimeMillis(),
                syncStatus = SyncStatus.PENDING
            )
        )
    }

    suspend fun markSlotEaten(entries: List<DietLogEntryEntity>, eaten: Boolean) {
        dietDao.upsertDietLogs(
            entries.map {
                it.copy(
                    eaten = eaten,
                    skipped = false,
                    updatedAt = System.currentTimeMillis(),
                    syncStatus = SyncStatus.PENDING
                )
            }
        )
    }

    suspend fun toggleMealEntrySkipped(entry: DietLogEntryEntity) {
        dietDao.upsertDietLog(
            entry.copy(
                skipped = !entry.skipped,
                eaten = false,
                updatedAt = System.currentTimeMillis(),
                syncStatus = SyncStatus.PENDING
            )
        )
    }

    suspend fun updateMealEntryQuantity(entry: DietLogEntryEntity, newQty: Double) {
        if (newQty <= 0.0 || entry.quantity <= 0.0) return
        val factor = newQty / entry.quantity
        dietDao.upsertDietLog(
            entry.copy(
                quantity = newQty,
                calories = entry.calories * factor,
                proteinG = entry.proteinG * factor,
                carbsG = entry.carbsG * factor,
                fatG = entry.fatG * factor,
                fiberG = entry.fiberG * factor,
                updatedAt = System.currentTimeMillis(),
                syncStatus = SyncStatus.PENDING
            )
        )
    }

    suspend fun addFoodToDateLog(
        dateIso: String,
        slotName: String,
        slotSortOrder: Int,
        food: FoodItemEntity,
        quantity: Double,
        isExtra: Boolean = true
    ) {
        val scale = if (food.servingSize > 0.0) quantity / food.servingSize else 1.0
        dietDao.upsertDietLog(
            DietLogEntryEntity(
                id = "dl_${dateIso}_${UUID.randomUUID().toString().take(8)}",
                dateIso = dateIso,
                slotName = slotName,
                slotSortOrder = slotSortOrder,
                foodId = food.id,
                foodName = food.name,
                quantity = quantity,
                unitLabel = food.servingUnit,
                calories = food.calories * scale,
                proteinG = food.proteinG * scale,
                carbsG = food.carbsG * scale,
                fatG = food.fatG * scale,
                fiberG = food.fiberG * scale,
                eaten = true,
                skipped = false,
                extra = isExtra,
                estimated = food.estimated
            )
        )
    }

    suspend fun swapMealEntryFood(entry: DietLogEntryEntity, newFood: FoodItemEntity, quantity: Double) {
        val scale = if (newFood.servingSize > 0.0) quantity / newFood.servingSize else 1.0
        dietDao.upsertDietLog(
            entry.copy(
                foodId = newFood.id,
                foodName = newFood.name,
                quantity = quantity,
                unitLabel = newFood.servingUnit,
                calories = newFood.calories * scale,
                proteinG = newFood.proteinG * scale,
                carbsG = newFood.carbsG * scale,
                fatG = newFood.fatG * scale,
                fiberG = newFood.fiberG * scale,
                estimated = newFood.estimated,
                updatedAt = System.currentTimeMillis(),
                syncStatus = SyncStatus.PENDING
            )
        )
    }

    suspend fun deleteMealEntry(id: String) = dietDao.deleteDietLog(id)

    suspend fun createCustomFood(
        name: String,
        servingSize: Double,
        servingUnit: String,
        calories: Double,
        proteinG: Double,
        carbsG: Double,
        fatG: Double,
        fiberG: Double,
        estimated: Boolean
    ): FoodItemEntity {
        val food = FoodItemEntity(
            id = "cf_${UUID.randomUUID().toString().take(8)}",
            name = name.trim(),
            category = "Custom",
            servingSize = servingSize.coerceAtLeast(1.0),
            servingUnit = servingUnit.trim().ifBlank { "g" },
            calories = calories.coerceAtLeast(0.0),
            proteinG = proteinG.coerceAtLeast(0.0),
            carbsG = carbsG.coerceAtLeast(0.0),
            fatG = fatG.coerceAtLeast(0.0),
            fiberG = fiberG.coerceAtLeast(0.0),
            custom = true,
            estimated = estimated,
            favorite = true,
            syncStatus = SyncStatus.PENDING
        )
        dietDao.upsertFood(food)
        return food
    }

    suspend fun toggleFoodFavorite(food: FoodItemEntity) {
        dietDao.upsertFood(food.copy(favorite = !food.favorite, updatedAt = System.currentTimeMillis()))
    }

    suspend fun saveCustomRegime(
        name: String,
        modeLabel: String,
        calories: Int,
        proteinG: Int,
        carbsG: Int,
        fatG: Int,
        fiberG: Int
    ): DietRegimeEntity {
        val regime = DietRegimeEntity(
            id = "regime_${UUID.randomUUID().toString().take(8)}",
            name = name.trim(),
            modeLabel = modeLabel,
            targetCalories = calories,
            targetProteinG = proteinG,
            targetCarbsG = carbsG,
            targetFatG = fatG,
            targetFiberG = fiberG
        )
        dietDao.upsertRegime(regime)
        val defaultSlots = listOf("Breakfast", "Lunch", "Evening Snacks", "Dinner")
        dietDao.upsertSlots(defaultSlots.mapIndexed { idx, sName ->
            MealSlotTemplateEntity(
                id = "slot_${regime.id}_$idx",
                regimeId = regime.id,
                name = sName,
                sortOrder = idx + 1
            )
        })
        return regime
    }

    suspend fun duplicateRegime(source: DietRegimeEntity) {
        val newId = "regime_${UUID.randomUUID().toString().take(8)}"
        dietDao.upsertRegime(source.copy(id = newId, name = "${source.name} (Copy)"))
        val oldSlots = dietDao.getSlotsForRegimeOnce(source.id)
        for (slot in oldSlots) {
            val newSlotId = "slot_${UUID.randomUUID().toString().take(8)}"
            dietDao.upsertSlot(slot.copy(id = newSlotId, regimeId = newId))
            val foods = dietDao.getSlotFoodsOnce(slot.id)
            dietDao.upsertSlotFoods(foods.map {
                it.copy(id = "msf_${UUID.randomUUID().toString().take(8)}", slotId = newSlotId)
            })
        }
    }

    suspend fun addMealSlotToRegime(regimeId: String, name: String, reminderTime: String) {
        val existing = dietDao.getSlotsForRegimeOnce(regimeId)
        dietDao.upsertSlot(
            MealSlotTemplateEntity(
                id = "slot_${UUID.randomUUID().toString().take(8)}",
                regimeId = regimeId,
                name = name.trim(),
                reminderTime = reminderTime.trim(),
                sortOrder = (existing.maxOfOrNull { it.sortOrder } ?: 0) + 1
            )
        )
    }

    suspend fun addFoodToRegimeSlot(slotId: String, food: FoodItemEntity, quantity: Double) {
        val unitScale = if (food.servingSize > 0.0) 1.0 / food.servingSize else 1.0
        dietDao.upsertSlotFood(
            MealSlotFoodEntity(
                id = "msf_${UUID.randomUUID().toString().take(8)}",
                slotId = slotId,
                foodId = food.id,
                foodName = food.name,
                quantity = quantity,
                unitLabel = food.servingUnit,
                caloriesPerUnit = food.calories * unitScale,
                proteinPerUnit = food.proteinG * unitScale,
                carbsPerUnit = food.carbsG * unitScale,
                fatPerUnit = food.fatG * unitScale,
                fiberPerUnit = food.fiberG * unitScale,
                estimated = food.estimated
            )
        )
    }

    suspend fun deleteMealSlotFood(id: String) = dietDao.deleteSlotFood(id)

    suspend fun saveComboAsFood(name: String, entries: List<DietLogEntryEntity>) {
        if (entries.isEmpty()) return
        createCustomFood(
            name = name,
            servingSize = 1.0,
            servingUnit = "combo",
            calories = entries.sumOf { it.calories },
            proteinG = entries.sumOf { it.proteinG },
            carbsG = entries.sumOf { it.carbsG },
            fatG = entries.sumOf { it.fatG },
            fiberG = entries.sumOf { it.fiberG },
            estimated = entries.any { it.estimated }
        )
    }

    // --- Wellness, Hydration, Activity & Recovery ---
    fun observeWellnessByDate(dateIso: String): Flow<DailyWellnessEntity?> =
        wellnessDao.observeWellnessByDate(dateIso)
    fun observeAllWellness(): Flow<List<DailyWellnessEntity>> = wellnessDao.observeAllWellness()
    fun observeActivitiesByDate(dateIso: String): Flow<List<ActivityLogEntity>> =
        wellnessDao.observeActivitiesByDate(dateIso)
    fun observeAllActivities(): Flow<List<ActivityLogEntity>> = wellnessDao.observeAllActivities()

    suspend fun addWater(dateIso: String, deltaMl: Int) {
        val cur = wellnessDao.getWellnessByDateOnce(dateIso) ?: DailyWellnessEntity(dateIso = dateIso)
        wellnessDao.upsertWellness(
            cur.copy(
                waterMl = (cur.waterMl + deltaMl).coerceIn(0, 20000),
                updatedAt = System.currentTimeMillis(),
                syncStatus = SyncStatus.PENDING
            )
        )
    }

    suspend fun updateWellness(entity: DailyWellnessEntity) {
        wellnessDao.upsertWellness(entity.copy(updatedAt = System.currentTimeMillis(), syncStatus = SyncStatus.PENDING))
    }

    suspend fun mergeHealthConnectData(
        dateIso: String,
        hcSteps: Int,
        hcActiveCalories: Int,
        hcSleepHours: Float,
        hcRestingHr: Int?,
        hcWeightKg: Double?
    ) {
        val cur = wellnessDao.getWellnessByDateOnce(dateIso) ?: DailyWellnessEntity(dateIso = dateIso)
        wellnessDao.upsertWellness(
            cur.copy(
                steps = maxOf(cur.steps, hcSteps),
                healthConnectSteps = hcSteps,
                healthConnectCalories = hcActiveCalories,
                sleepHours = if (hcSleepHours > 0f) hcSleepHours else cur.sleepHours,
                restingHr = hcRestingHr ?: cur.restingHr,
                updatedAt = System.currentTimeMillis(),
                syncStatus = SyncStatus.PENDING
            )
        )
        if (hcWeightKg != null && hcWeightKg > 20.0) {
            val profile = profileDao.getProfile()
            if (profile != null) {
                profileDao.upsert(
                    profile.copy(
                        currentWeightKg = hcWeightKg.toFloat(),
                        updatedAt = System.currentTimeMillis(),
                        syncStatus = SyncStatus.PENDING
                    )
                )
            }
        }
    }

    suspend fun logManualActivity(
        dateIso: String,
        activityType: String,
        title: String,
        durationMin: Int,
        intensity: String
    ) {
        val met = when (activityType) {
            "RUNNING" -> when (intensity) { "HIGH" -> 11.0; "LOW" -> 7.0; else -> 9.0 }
            "CYCLING" -> when (intensity) { "HIGH" -> 10.0; "LOW" -> 5.0; else -> 7.5 }
            "WALKING" -> when (intensity) { "HIGH" -> 5.0; "LOW" -> 2.8; else -> 3.8 }
            else -> when (intensity) { "HIGH" -> 8.5; "LOW" -> 4.0; else -> 6.0 }
        }
        val weightKg = profileDao.getProfile()?.currentWeightKg ?: 75f
        val kcal = ((met * weightKg * durationMin) / 60.0).roundToInt().coerceAtLeast(10)
        wellnessDao.upsertActivity(
            ActivityLogEntity(
                id = "act_${UUID.randomUUID().toString().take(8)}",
                dateIso = dateIso,
                activityType = activityType,
                title = title.trim().ifBlank { activityType.lowercase().replaceFirstChar { it.uppercase() } },
                durationMin = durationMin.coerceIn(1, 720),
                caloriesBurned = kcal,
                intensity = intensity,
                source = "MANUAL"
            )
        )
    }

    suspend fun deleteActivity(id: String) = wellnessDao.deleteActivity(id)

    // --- Body Measurements & Photos ---
    fun observeAllMeasurements(): Flow<List<BodyMeasurementEntity>> = wellnessDao.observeAllMeasurements()
    fun observeProgressPhotos(): Flow<List<ProgressPhotoEntity>> = wellnessDao.observeProgressPhotos()

    suspend fun saveMeasurement(m: BodyMeasurementEntity) {
        wellnessDao.upsertMeasurement(
            m.copy(
                id = m.id.ifBlank { "bm_${UUID.randomUUID().toString().take(8)}" },
                updatedAt = System.currentTimeMillis(),
                syncStatus = SyncStatus.PENDING
            )
        )
        profileDao.getProfile()?.let { p ->
            profileDao.upsert(
                p.copy(
                    currentWeightKg = m.weightKg.toFloat(),
                    updatedAt = System.currentTimeMillis(),
                    syncStatus = SyncStatus.PENDING
                )
            )
        }
    }

    suspend fun saveProgressPhoto(dateIso: String, localPath: String, tag: String) {
        wellnessDao.upsertPhoto(
            ProgressPhotoEntity(
                id = "ph_${UUID.randomUUID().toString().take(8)}",
                dateIso = dateIso,
                localPath = localPath,
                tag = tag
            )
        )
    }

    suspend fun deleteProgressPhoto(id: String) = wellnessDao.deletePhoto(id)
}
