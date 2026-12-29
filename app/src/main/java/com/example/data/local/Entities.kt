package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

object SyncStatus {
    const val SYNCED = "SYNCED"
    const val PENDING = "PENDING"
    const val FAILED = "FAILED"
}

@Entity(tableName = "user_profile")
data class UserProfileEntity(
    @PrimaryKey val id: String = "local_profile",
    val userId: String = "",
    val displayName: String = "Athlete",
    val age: Int = 25,
    val heightCm: Float = 175f,
    val currentWeightKg: Float = 75f,
    val targetWeightKg: Float = 78f,
    val activityLevel: String = "ACTIVE",
    val fitnessGoal: String = "LEAN_BULK",
    val weightUnit: String = "KG",
    val targetCalories: Int = 2650,
    val targetProteinG: Int = 170,
    val targetCarbsG: Int = 310,
    val targetFatG: Int = 75,
    val targetFiberG: Int = 32,
    val targetWaterMl: Int = 3200,
    val targetSteps: Int = 10000,
    val activeDietRegimeId: String = "regime_daily",
    val updatedAt: Long = System.currentTimeMillis(),
    val syncStatus: String = SyncStatus.PENDING
)

@Entity(tableName = "workout_split_days")
data class WorkoutSplitDayEntity(
    @PrimaryKey val id: String,
    val userId: String = "",
    val dayNumber: Int,
    val title: String,
    val muscleGroup: String,
    val restDay: Boolean = false,
    val sortOrder: Int = dayNumber,
    val updatedAt: Long = System.currentTimeMillis(),
    val syncStatus: String = SyncStatus.PENDING
)

@Entity(
    tableName = "split_exercise_templates",
    indices = [Index("splitDayId")]
)
data class SplitExerciseTemplateEntity(
    @PrimaryKey val id: String,
    val userId: String = "",
    val splitDayId: String,
    val name: String,
    val muscleGroup: String,
    val defaultSets: Int = 3,
    val targetReps: Int = 10,
    val loadType: String = "WEIGHTED", // WEIGHTED, BODYWEIGHT, ADDED_WEIGHT, ASSISTED, UNILATERAL
    val notes: String = "",
    val sortOrder: Int = 0,
    val updatedAt: Long = System.currentTimeMillis(),
    val syncStatus: String = SyncStatus.PENDING
)

@Entity(
    tableName = "workout_sessions",
    indices = [Index("dateIso"), Index("splitDayId")]
)
data class WorkoutSessionEntity(
    @PrimaryKey val id: String,
    val userId: String = "",
    val dateIso: String, // YYYY-MM-DD
    val splitDayId: String,
    val splitDayName: String,
    val muscleGroup: String,
    val status: String = "IN_PROGRESS", // PLANNED, IN_PROGRESS, COMPLETED, PARTIAL, MISSED, REST
    val startTimeMs: Long = System.currentTimeMillis(),
    val durationSec: Int = 0,
    val completedSets: Int = 0,
    val totalSets: Int = 0,
    val totalVolumeKg: Double = 0.0,
    val activeCalories: Int = 0,
    val notes: String = "",
    val updatedAt: Long = System.currentTimeMillis(),
    val syncStatus: String = SyncStatus.PENDING
)

@Entity(
    tableName = "workout_sets",
    indices = [Index("sessionId"), Index("dateIso"), Index("exerciseName")]
)
data class WorkoutSetEntity(
    @PrimaryKey val id: String,
    val userId: String = "",
    val sessionId: String,
    val dateIso: String,
    val exerciseTemplateId: String,
    val exerciseName: String,
    val muscleGroup: String,
    val loadType: String = "WEIGHTED",
    val setNumber: Int,
    val prevWeightKg: Double = 0.0,
    val prevReps: Int = 0,
    val weightKg: Double = 0.0,
    val reps: Int = 10,
    val targetReps: Int = 10,
    val completed: Boolean = false,
    val prAchieved: Boolean = false,
    val notes: String = "",
    val sortOrder: Int = 0,
    val updatedAt: Long = System.currentTimeMillis(),
    val syncStatus: String = SyncStatus.PENDING
)

@Entity(tableName = "diet_regimes")
data class DietRegimeEntity(
    @PrimaryKey val id: String,
    val userId: String = "",
    val name: String,
    val modeLabel: String, // Lean Bulk, Cut, Maintain, Custom
    val description: String = "",
    val targetCalories: Int = 2600,
    val targetProteinG: Int = 170,
    val targetCarbsG: Int = 300,
    val targetFatG: Int = 72,
    val targetFiberG: Int = 32,
    val updatedAt: Long = System.currentTimeMillis(),
    val syncStatus: String = SyncStatus.PENDING
)

@Entity(
    tableName = "meal_slot_templates",
    indices = [Index("regimeId")]
)
data class MealSlotTemplateEntity(
    @PrimaryKey val id: String,
    val userId: String = "",
    val regimeId: String,
    val name: String,
    val reminderTime: String = "", // HH:mm optional
    val sortOrder: Int = 0,
    val updatedAt: Long = System.currentTimeMillis(),
    val syncStatus: String = SyncStatus.PENDING
)

@Entity(
    tableName = "meal_slot_foods",
    indices = [Index("slotId"), Index("foodId")]
)
data class MealSlotFoodEntity(
    @PrimaryKey val id: String,
    val userId: String = "",
    val slotId: String,
    val foodId: String,
    val foodName: String,
    val quantity: Double,
    val unitLabel: String,
    val caloriesPerUnit: Double,
    val proteinPerUnit: Double,
    val carbsPerUnit: Double,
    val fatPerUnit: Double,
    val fiberPerUnit: Double,
    val estimated: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis(),
    val syncStatus: String = SyncStatus.PENDING
)

@Entity(tableName = "food_items")
data class FoodItemEntity(
    @PrimaryKey val id: String,
    val userId: String = "",
    val name: String,
    val category: String = "General",
    val servingSize: Double = 100.0,
    val servingUnit: String = "g",
    val calories: Double,
    val proteinG: Double,
    val carbsG: Double,
    val fatG: Double,
    val fiberG: Double,
    val custom: Boolean = false,
    val estimated: Boolean = false,
    val favorite: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis(),
    val syncStatus: String = SyncStatus.SYNCED
)

@Entity(
    tableName = "diet_log_entries",
    indices = [Index("dateIso"), Index("regimeId")]
)
data class DietLogEntryEntity(
    @PrimaryKey val id: String,
    val userId: String = "",
    val dateIso: String,
    val regimeId: String = "",
    val slotId: String = "",
    val slotName: String,
    val slotSortOrder: Int = 0,
    val foodId: String = "",
    val foodName: String,
    val quantity: Double,
    val unitLabel: String,
    val calories: Double,
    val proteinG: Double,
    val carbsG: Double,
    val fatG: Double,
    val fiberG: Double,
    val eaten: Boolean = false,
    val skipped: Boolean = false,
    val extra: Boolean = false,
    val estimated: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis(),
    val syncStatus: String = SyncStatus.PENDING
)

@Entity(tableName = "daily_wellness")
data class DailyWellnessEntity(
    @PrimaryKey val dateIso: String,
    val userId: String = "",
    val waterMl: Int = 0,
    val steps: Int = 0,
    val activeMinutes: Int = 0,
    val activeCalories: Int = 0,
    val healthConnectSteps: Int = 0,
    val healthConnectCalories: Int = 0,
    val sleepHours: Float = 0f,
    val fatigueRating: Int = 3,
    val sorenessRating: Int = 2,
    val restingHr: Int = 0,
    val hrvMs: Int = 0,
    val recoveryNotes: String = "",
    val updatedAt: Long = System.currentTimeMillis(),
    val syncStatus: String = SyncStatus.PENDING
)

@Entity(
    tableName = "activity_logs",
    indices = [Index("dateIso")]
)
data class ActivityLogEntity(
    @PrimaryKey val id: String,
    val userId: String = "",
    val dateIso: String,
    val activityType: String,
    val title: String,
    val durationMin: Int,
    val caloriesBurned: Int,
    val intensity: String = "MODERATE",
    val source: String = "MANUAL", // MANUAL, HEALTH_CONNECT, WORKOUT
    val updatedAt: Long = System.currentTimeMillis(),
    val syncStatus: String = SyncStatus.PENDING
)

@Entity(
    tableName = "body_measurements",
    indices = [Index("dateIso")]
)
data class BodyMeasurementEntity(
    @PrimaryKey val id: String,
    val userId: String = "",
    val dateIso: String,
    val weightKg: Double,
    val bodyFatPct: Double? = null,
    val chestCm: Double? = null,
    val waistCm: Double? = null,
    val armsCm: Double? = null,
    val forearmsCm: Double? = null,
    val shouldersCm: Double? = null,
    val thighsCm: Double? = null,
    val calvesCm: Double? = null,
    val notes: String = "",
    val updatedAt: Long = System.currentTimeMillis(),
    val syncStatus: String = SyncStatus.PENDING
)

@Entity(
    tableName = "progress_photos",
    indices = [Index("dateIso")]
)
data class ProgressPhotoEntity(
    @PrimaryKey val id: String,
    val userId: String = "",
    val dateIso: String,
    val localPath: String,
    val tag: String = "Front",
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "sync_queue")
data class SyncQueueEntity(
    @PrimaryKey val id: String,
    val collection: String,
    val docId: String,
    val operation: String, // UPSERT, DELETE
    val createdAt: Long = System.currentTimeMillis(),
    val retryCount: Int = 0
)
