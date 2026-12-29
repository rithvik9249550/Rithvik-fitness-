package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface UserProfileDao {
    @Query("SELECT * FROM user_profile WHERE id = 'local_profile' LIMIT 1")
    fun observeProfile(): Flow<UserProfileEntity?>

    @Query("SELECT * FROM user_profile WHERE id = 'local_profile' LIMIT 1")
    suspend fun getProfile(): UserProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(profile: UserProfileEntity)
}

@Dao
interface WorkoutDao {
    @Query("SELECT * FROM workout_split_days ORDER BY sortOrder ASC, dayNumber ASC")
    fun observeSplitDays(): Flow<List<WorkoutSplitDayEntity>>

    @Query("SELECT * FROM workout_split_days ORDER BY sortOrder ASC, dayNumber ASC")
    suspend fun getSplitDaysOnce(): List<WorkoutSplitDayEntity>

    @Query("SELECT COUNT(*) FROM workout_split_days")
    suspend fun countSplitDays(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSplitDays(days: List<WorkoutSplitDayEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSplitDay(day: WorkoutSplitDayEntity)

    @Delete
    suspend fun deleteSplitDay(day: WorkoutSplitDayEntity)

    @Query("SELECT * FROM split_exercise_templates WHERE splitDayId = :splitDayId ORDER BY sortOrder ASC")
    fun observeExercisesForDay(splitDayId: String): Flow<List<SplitExerciseTemplateEntity>>

    @Query("SELECT * FROM split_exercise_templates WHERE splitDayId = :splitDayId ORDER BY sortOrder ASC")
    suspend fun getExercisesForDayOnce(splitDayId: String): List<SplitExerciseTemplateEntity>

    @Query("SELECT * FROM split_exercise_templates ORDER BY splitDayId ASC, sortOrder ASC")
    fun observeAllExerciseTemplates(): Flow<List<SplitExerciseTemplateEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertExerciseTemplates(items: List<SplitExerciseTemplateEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertExerciseTemplate(item: SplitExerciseTemplateEntity)

    @Query("DELETE FROM split_exercise_templates WHERE id = :id")
    suspend fun deleteExerciseTemplate(id: String)

    // Sessions & Sets
    @Query("SELECT * FROM workout_sessions WHERE dateIso = :dateIso LIMIT 1")
    fun observeSessionByDate(dateIso: String): Flow<WorkoutSessionEntity?>

    @Query("SELECT * FROM workout_sessions WHERE dateIso = :dateIso LIMIT 1")
    suspend fun getSessionByDateOnce(dateIso: String): WorkoutSessionEntity?

    @Query("SELECT * FROM workout_sessions ORDER BY dateIso DESC")
    fun observeAllSessions(): Flow<List<WorkoutSessionEntity>>

    @Query("SELECT * FROM workout_sessions WHERE dateIso BETWEEN :startIso AND :endIso ORDER BY dateIso ASC")
    fun observeSessionsBetween(startIso: String, endIso: String): Flow<List<WorkoutSessionEntity>>

    @Query("SELECT * FROM workout_sessions WHERE splitDayId = :splitDayId AND dateIso < :beforeDateIso ORDER BY dateIso DESC LIMIT 1")
    suspend fun getPreviousSessionForDay(splitDayId: String, beforeDateIso: String): WorkoutSessionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSession(session: WorkoutSessionEntity)

    @Query("DELETE FROM workout_sessions WHERE id = :sessionId")
    suspend fun deleteSession(sessionId: String)

    @Query("SELECT * FROM workout_sets WHERE sessionId = :sessionId ORDER BY sortOrder ASC, setNumber ASC")
    fun observeSetsForSession(sessionId: String): Flow<List<WorkoutSetEntity>>

    @Query("SELECT * FROM workout_sets WHERE sessionId = :sessionId ORDER BY sortOrder ASC, setNumber ASC")
    suspend fun getSetsForSessionOnce(sessionId: String): List<WorkoutSetEntity>

    @Query("SELECT * FROM workout_sets WHERE dateIso = :dateIso ORDER BY sortOrder ASC, setNumber ASC")
    fun observeSetsByDate(dateIso: String): Flow<List<WorkoutSetEntity>>

    @Query("SELECT * FROM workout_sets ORDER BY dateIso ASC, setNumber ASC")
    fun observeAllSets(): Flow<List<WorkoutSetEntity>>

    @Query("SELECT * FROM workout_sets WHERE exerciseName = :exerciseName AND completed = 1 ORDER BY dateIso DESC, setNumber ASC")
    suspend fun getCompletedSetsForExercise(exerciseName: String): List<WorkoutSetEntity>

    @Query("SELECT MAX(weightKg) FROM workout_sets WHERE exerciseName = :exerciseName AND completed = 1 AND dateIso < :beforeDateIso")
    suspend fun getBestWeightBefore(exerciseName: String, beforeDateIso: String): Double?

    @Query("SELECT * FROM workout_sets WHERE exerciseName = :exerciseName AND completed = 1 AND dateIso < :beforeDateIso ORDER BY dateIso DESC, setNumber ASC LIMIT 12")
    suspend fun getRecentSetsForExercise(exerciseName: String, beforeDateIso: String): List<WorkoutSetEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSets(sets: List<WorkoutSetEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSet(set: WorkoutSetEntity)

    @Query("DELETE FROM workout_sets WHERE id = :setId")
    suspend fun deleteSetById(setId: String)

    @Query("SELECT * FROM workout_sessions WHERE syncStatus = 'PENDING'")
    suspend fun getPendingSessions(): List<WorkoutSessionEntity>

    @Query("SELECT * FROM workout_sets WHERE syncStatus = 'PENDING'")
    suspend fun getPendingSets(): List<WorkoutSetEntity>

    @Query("UPDATE workout_sessions SET syncStatus = 'SYNCED' WHERE id = :id")
    suspend fun markSessionSynced(id: String)

    @Query("UPDATE workout_sets SET syncStatus = 'SYNCED' WHERE id = :id")
    suspend fun markSetSynced(id: String)
}

@Dao
interface DietDao {
    @Query("SELECT * FROM diet_regimes ORDER BY name ASC")
    fun observeRegimes(): Flow<List<DietRegimeEntity>>

    @Query("SELECT * FROM diet_regimes WHERE id = :id LIMIT 1")
    suspend fun getRegimeById(id: String): DietRegimeEntity?

    @Query("SELECT COUNT(*) FROM diet_regimes")
    suspend fun countRegimes(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRegime(regime: DietRegimeEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRegimes(regimes: List<DietRegimeEntity>)

    @Query("DELETE FROM diet_regimes WHERE id = :id")
    suspend fun deleteRegime(id: String)

    @Query("SELECT * FROM meal_slot_templates WHERE regimeId = :regimeId ORDER BY sortOrder ASC")
    fun observeSlotsForRegime(regimeId: String): Flow<List<MealSlotTemplateEntity>>

    @Query("SELECT * FROM meal_slot_templates WHERE regimeId = :regimeId ORDER BY sortOrder ASC")
    suspend fun getSlotsForRegimeOnce(regimeId: String): List<MealSlotTemplateEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSlot(slot: MealSlotTemplateEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSlots(slots: List<MealSlotTemplateEntity>)

    @Query("DELETE FROM meal_slot_templates WHERE id = :slotId")
    suspend fun deleteSlot(slotId: String)

    @Query("SELECT * FROM meal_slot_foods WHERE slotId = :slotId ORDER BY id ASC")
    fun observeSlotFoods(slotId: String): Flow<List<MealSlotFoodEntity>>

    @Query("SELECT * FROM meal_slot_foods WHERE slotId = :slotId ORDER BY id ASC")
    suspend fun getSlotFoodsOnce(slotId: String): List<MealSlotFoodEntity>

    @Query("SELECT * FROM meal_slot_foods")
    fun observeAllSlotFoods(): Flow<List<MealSlotFoodEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSlotFood(item: MealSlotFoodEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSlotFoods(items: List<MealSlotFoodEntity>)

    @Query("DELETE FROM meal_slot_foods WHERE id = :id")
    suspend fun deleteSlotFood(id: String)

    // Food DB
    @Query("SELECT * FROM food_items ORDER BY favorite DESC, custom DESC, name ASC")
    fun observeAllFoods(): Flow<List<FoodItemEntity>>

    @Query("SELECT * FROM food_items WHERE name LIKE '%' || :query || '%' ORDER BY favorite DESC, name ASC")
    fun searchFoods(query: String): Flow<List<FoodItemEntity>>

    @Query("SELECT COUNT(*) FROM food_items")
    suspend fun countFoods(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFood(food: FoodItemEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFoods(foods: List<FoodItemEntity>)

    @Query("DELETE FROM food_items WHERE id = :id")
    suspend fun deleteFood(id: String)

    @Query("SELECT * FROM food_items WHERE custom = 1 AND syncStatus = 'PENDING'")
    suspend fun getPendingCustomFoods(): List<FoodItemEntity>

    @Query("UPDATE food_items SET syncStatus = 'SYNCED' WHERE id = :id")
    suspend fun markFoodSynced(id: String)

    // Daily Logs
    @Query("SELECT * FROM diet_log_entries WHERE dateIso = :dateIso ORDER BY slotSortOrder ASC, slotName ASC, id ASC")
    fun observeDietLogsByDate(dateIso: String): Flow<List<DietLogEntryEntity>>

    @Query("SELECT * FROM diet_log_entries WHERE dateIso = :dateIso")
    suspend fun getDietLogsByDateOnce(dateIso: String): List<DietLogEntryEntity>

    @Query("SELECT * FROM diet_log_entries WHERE dateIso BETWEEN :startIso AND :endIso ORDER BY dateIso ASC")
    fun observeDietLogsBetween(startIso: String, endIso: String): Flow<List<DietLogEntryEntity>>

    @Query("SELECT * FROM diet_log_entries ORDER BY dateIso DESC")
    fun observeAllDietLogs(): Flow<List<DietLogEntryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDietLog(entry: DietLogEntryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDietLogs(entries: List<DietLogEntryEntity>)

    @Query("DELETE FROM diet_log_entries WHERE id = :id")
    suspend fun deleteDietLog(id: String)

    @Query("SELECT * FROM diet_log_entries WHERE syncStatus = 'PENDING'")
    suspend fun getPendingDietLogs(): List<DietLogEntryEntity>

    @Query("UPDATE diet_log_entries SET syncStatus = 'SYNCED' WHERE id = :id")
    suspend fun markDietLogSynced(id: String)
}

@Dao
interface WellnessAndBodyDao {
    @Query("SELECT * FROM daily_wellness WHERE dateIso = :dateIso LIMIT 1")
    fun observeWellnessByDate(dateIso: String): Flow<DailyWellnessEntity?>

    @Query("SELECT * FROM daily_wellness WHERE dateIso = :dateIso LIMIT 1")
    suspend fun getWellnessByDateOnce(dateIso: String): DailyWellnessEntity?

    @Query("SELECT * FROM daily_wellness ORDER BY dateIso DESC")
    fun observeAllWellness(): Flow<List<DailyWellnessEntity>>

    @Query("SELECT * FROM daily_wellness WHERE dateIso BETWEEN :startIso AND :endIso ORDER BY dateIso ASC")
    fun observeWellnessBetween(startIso: String, endIso: String): Flow<List<DailyWellnessEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWellness(entity: DailyWellnessEntity)

    @Query("SELECT * FROM daily_wellness WHERE syncStatus = 'PENDING'")
    suspend fun getPendingWellness(): List<DailyWellnessEntity>

    @Query("UPDATE daily_wellness SET syncStatus = 'SYNCED' WHERE dateIso = :dateIso")
    suspend fun markWellnessSynced(dateIso: String)

    // Activities
    @Query("SELECT * FROM activity_logs WHERE dateIso = :dateIso ORDER BY updatedAt DESC")
    fun observeActivitiesByDate(dateIso: String): Flow<List<ActivityLogEntity>>

    @Query("SELECT * FROM activity_logs ORDER BY dateIso DESC, updatedAt DESC")
    fun observeAllActivities(): Flow<List<ActivityLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertActivity(log: ActivityLogEntity)

    @Query("DELETE FROM activity_logs WHERE id = :id")
    suspend fun deleteActivity(id: String)

    @Query("SELECT * FROM activity_logs WHERE syncStatus = 'PENDING'")
    suspend fun getPendingActivities(): List<ActivityLogEntity>

    @Query("UPDATE activity_logs SET syncStatus = 'SYNCED' WHERE id = :id")
    suspend fun markActivitySynced(id: String)

    // Measurements
    @Query("SELECT * FROM body_measurements ORDER BY dateIso DESC, updatedAt DESC")
    fun observeAllMeasurements(): Flow<List<BodyMeasurementEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMeasurement(entity: BodyMeasurementEntity)

    @Query("DELETE FROM body_measurements WHERE id = :id")
    suspend fun deleteMeasurement(id: String)

    @Query("SELECT * FROM body_measurements WHERE syncStatus = 'PENDING'")
    suspend fun getPendingMeasurements(): List<BodyMeasurementEntity>

    @Query("UPDATE body_measurements SET syncStatus = 'SYNCED' WHERE id = :id")
    suspend fun markMeasurementSynced(id: String)

    // Progress Photos
    @Query("SELECT * FROM progress_photos ORDER BY dateIso DESC, updatedAt DESC")
    fun observeProgressPhotos(): Flow<List<ProgressPhotoEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPhoto(photo: ProgressPhotoEntity)

    @Query("DELETE FROM progress_photos WHERE id = :id")
    suspend fun deletePhoto(id: String)

    // Sync Queue
    @Query("SELECT * FROM sync_queue ORDER BY createdAt ASC")
    suspend fun getSyncQueue(): List<SyncQueueEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun enqueueSync(item: SyncQueueEntity)

    @Query("DELETE FROM sync_queue WHERE id = :id")
    suspend fun removeSyncItem(id: String)
}
