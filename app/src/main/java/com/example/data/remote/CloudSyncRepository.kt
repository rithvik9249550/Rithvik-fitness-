package com.example.data.remote

import android.content.Context
import com.example.R
import com.example.data.local.AppDatabase
import com.example.data.local.SyncStatus
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await

data class SyncSummary(
    val pushedCount: Int,
    val failedCount: Int,
    val syncedAtMs: Long = System.currentTimeMillis()
)

class CloudSyncRepository(
    private val db: FirebaseFirestore,
    private val localDb: AppDatabase
) {
    constructor(context: Context, localDb: AppDatabase) : this(
        db = FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        ),
        localDb = localDb
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Sign in with Google to sync with cloud.")
    }

    private suspend fun upsertDoc(
        path: String,
        payload: Map<String, Any?>
    ): Result<Unit> {
        val docRef = db.document(path)
        return try {
            val clean = payload.filterValues { it != null }
            val existing = docRef.get().await()
            if (existing.exists()) {
                val updateMap = clean.toMutableMap().apply {
                    remove("userId")
                    remove("createdAt")
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.update(updateMap).await()
            } else {
                val createMap = clean.toMutableMap().apply {
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.set(createMap, SetOptions.merge()).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun syncPendingToCloud(): Result<SyncSummary> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }

        var pushed = 0
        var failed = 0

        try {
            // 1. User Profile
            localDb.userProfileDao().getProfile()?.let { p ->
                if (p.syncStatus == SyncStatus.PENDING) {
                    val allowedActivity = setOf("SEDENTARY", "LIGHT", "MODERATE", "ACTIVE", "ATHLETE")
                    val allowedGoal = setOf("CUT", "MAINTAIN", "LEAN_BULK", "BULK")
                    val res = upsertDoc(
                        "users/$uid",
                        mapOf(
                            "userId" to uid,
                            "displayName" to p.displayName.take(80).ifBlank { "Athlete" },
                            "age" to p.age.coerceIn(10, 120),
                            "heightCm" to p.heightCm.toDouble().coerceIn(50.0, 280.0),
                            "currentWeightKg" to p.currentWeightKg.toDouble().coerceIn(20.0, 400.0),
                            "targetWeightKg" to p.targetWeightKg.toDouble().coerceIn(20.0, 400.0),
                            "activityLevel" to p.activityLevel.takeIf { it in allowedActivity },
                            "fitnessGoal" to p.fitnessGoal.takeIf { it in allowedGoal },
                            "weightUnit" to if (p.weightUnit == "LB") "LB" else "KG",
                            "targetCalories" to p.targetCalories.coerceIn(500, 12000),
                            "targetProteinG" to p.targetProteinG.coerceIn(0, 800),
                            "targetCarbsG" to p.targetCarbsG.coerceIn(0, 1500),
                            "targetFatG" to p.targetFatG.coerceIn(0, 500),
                            "targetFiberG" to p.targetFiberG.coerceIn(0, 200),
                            "targetWaterMl" to p.targetWaterMl.coerceIn(250, 15000),
                            "targetSteps" to p.targetSteps.coerceIn(500, 100000),
                            "activeDietRegimeId" to p.activeDietRegimeId.take(128)
                        )
                    )
                    if (res.isSuccess) {
                        localDb.userProfileDao().upsert(p.copy(userId = uid, syncStatus = SyncStatus.SYNCED))
                        pushed++
                    } else failed++
                }
            }

            // 2. Workouts
            val workoutDao = localDb.workoutDao()
            workoutDao.getPendingSessions().forEach { s ->
                val res = upsertDoc(
                    "users/$uid/workouts/${sanitizeId(s.id)}",
                    mapOf(
                        "userId" to uid,
                        "dateIso" to s.dateIso,
                        "splitDayId" to s.splitDayId.take(128),
                        "splitDayName" to s.splitDayName.take(100).ifBlank { "Workout" },
                        "muscleGroup" to s.muscleGroup.take(100),
                        "status" to s.status,
                        "durationSec" to s.durationSec.coerceIn(0, 86400),
                        "completedSets" to s.completedSets.coerceIn(0, 500),
                        "totalSets" to s.totalSets.coerceIn(0, 500),
                        "totalVolumeKg" to s.totalVolumeKg.coerceIn(0.0, 1000000.0),
                        "activeCalories" to s.activeCalories.coerceIn(0, 10000),
                        "notes" to s.notes.take(1000)
                    )
                )
                if (res.isSuccess) { workoutDao.markSessionSynced(s.id); pushed++ } else failed++
            }

            // 3. Workout Sets
            workoutDao.getPendingSets().forEach { st ->
                val res = upsertDoc(
                    "users/$uid/workoutSets/${sanitizeId(st.id)}",
                    mapOf(
                        "userId" to uid,
                        "sessionId" to st.sessionId.take(128),
                        "dateIso" to st.dateIso,
                        "exerciseName" to st.exerciseName.take(120).ifBlank { "Exercise" },
                        "muscleGroup" to st.muscleGroup.take(80),
                        "loadType" to st.loadType,
                        "setNumber" to st.setNumber.coerceIn(1, 100),
                        "weightKg" to st.weightKg.coerceIn(0.0, 2000.0),
                        "reps" to st.reps.coerceIn(0, 1000),
                        "completed" to st.completed,
                        "prAchieved" to st.prAchieved
                    )
                )
                if (res.isSuccess) { workoutDao.markSetSynced(st.id); pushed++ } else failed++
            }

            // 4. Diet Logs
            val dietDao = localDb.dietDao()
            dietDao.getPendingDietLogs().forEach { d ->
                val res = upsertDoc(
                    "users/$uid/dietLogs/${sanitizeId(d.id)}",
                    mapOf(
                        "userId" to uid,
                        "dateIso" to d.dateIso,
                        "slotName" to d.slotName.take(80).ifBlank { "Meal" },
                        "foodName" to d.foodName.take(120).ifBlank { "Food" },
                        "quantity" to d.quantity.coerceIn(0.0, 10000.0),
                        "unitLabel" to d.unitLabel.take(40),
                        "calories" to d.calories.coerceIn(0.0, 15000.0),
                        "proteinG" to d.proteinG.coerceIn(0.0, 1000.0),
                        "carbsG" to d.carbsG.coerceIn(0.0, 2000.0),
                        "fatG" to d.fatG.coerceIn(0.0, 1000.0),
                        "fiberG" to d.fiberG.coerceIn(0.0, 500.0),
                        "eaten" to d.eaten,
                        "skipped" to d.skipped,
                        "estimated" to d.estimated
                    )
                )
                if (res.isSuccess) { dietDao.markDietLogSynced(d.id); pushed++ } else failed++
            }

            // 5. Custom Foods
            dietDao.getPendingCustomFoods().forEach { f ->
                val res = upsertDoc(
                    "users/$uid/customFoods/${sanitizeId(f.id)}",
                    mapOf(
                        "userId" to uid,
                        "name" to f.name.take(120).ifBlank { "Custom Food" },
                        "servingSize" to f.servingSize.coerceIn(0.1, 10000.0),
                        "servingUnit" to f.servingUnit.take(40).ifBlank { "g" },
                        "calories" to f.calories.coerceIn(0.0, 10000.0),
                        "proteinG" to f.proteinG.coerceIn(0.0, 1000.0),
                        "carbsG" to f.carbsG.coerceIn(0.0, 1000.0),
                        "fatG" to f.fatG.coerceIn(0.0, 1000.0),
                        "fiberG" to f.fiberG.coerceIn(0.0, 500.0),
                        "estimated" to f.estimated,
                        "favorite" to f.favorite
                    )
                )
                if (res.isSuccess) { dietDao.markFoodSynced(f.id); pushed++ } else failed++
            }

            // 6. Daily Wellness
            val wellnessDao = localDb.wellnessAndBodyDao()
            wellnessDao.getPendingWellness().forEach { w ->
                val res = upsertDoc(
                    "users/$uid/wellness/${sanitizeId(w.dateIso)}",
                    mapOf(
                        "userId" to uid,
                        "dateIso" to w.dateIso,
                        "waterMl" to w.waterMl.coerceIn(0, 30000),
                        "steps" to w.steps.coerceIn(0, 250000),
                        "activeMinutes" to w.activeMinutes.coerceIn(0, 1440),
                        "activeCalories" to w.activeCalories.coerceIn(0, 20000),
                        "sleepHours" to w.sleepHours.toDouble().coerceIn(0.0, 24.0),
                        "fatigueRating" to w.fatigueRating.coerceIn(0, 10),
                        "sorenessRating" to w.sorenessRating.coerceIn(0, 10),
                        "restingHr" to w.restingHr.coerceIn(0, 250),
                        "hrvMs" to w.hrvMs.coerceIn(0, 400),
                        "recoveryNotes" to w.recoveryNotes.take(1000)
                    )
                )
                if (res.isSuccess) { wellnessDao.markWellnessSynced(w.dateIso); pushed++ } else failed++
            }

            // 7. Body Measurements
            wellnessDao.getPendingMeasurements().forEach { m ->
                val res = upsertDoc(
                    "users/$uid/measurements/${sanitizeId(m.id)}",
                    mapOf(
                        "userId" to uid,
                        "dateIso" to m.dateIso,
                        "weightKg" to m.weightKg.coerceIn(20.0, 400.0),
                        "bodyFatPct" to m.bodyFatPct?.coerceIn(0.0, 80.0),
                        "chestCm" to m.chestCm?.coerceIn(0.0, 300.0),
                        "waistCm" to m.waistCm?.coerceIn(0.0, 300.0),
                        "armsCm" to m.armsCm?.coerceIn(0.0, 120.0),
                        "forearmsCm" to m.forearmsCm?.coerceIn(0.0, 100.0),
                        "shouldersCm" to m.shouldersCm?.coerceIn(0.0, 300.0),
                        "thighsCm" to m.thighsCm?.coerceIn(0.0, 180.0),
                        "calvesCm" to m.calvesCm?.coerceIn(0.0, 120.0),
                        "notes" to m.notes.take(500)
                    )
                )
                if (res.isSuccess) { wellnessDao.markMeasurementSynced(m.id); pushed++ } else failed++
            }

            // 8. Activity Logs
            wellnessDao.getPendingActivities().forEach { a ->
                val res = upsertDoc(
                    "users/$uid/activities/${sanitizeId(a.id)}",
                    mapOf(
                        "userId" to uid,
                        "dateIso" to a.dateIso,
                        "activityType" to a.activityType.take(60).ifBlank { "CARDIO" },
                        "title" to a.title.take(120),
                        "durationMin" to a.durationMin.coerceIn(1, 1440),
                        "caloriesBurned" to a.caloriesBurned.coerceIn(0, 15000),
                        "intensity" to if (a.intensity in setOf("LOW", "MODERATE", "HIGH")) a.intensity else "MODERATE",
                        "source" to if (a.source in setOf("MANUAL", "HEALTH_CONNECT", "WORKOUT")) a.source else "MANUAL"
                    )
                )
                if (res.isSuccess) { wellnessDao.markActivitySynced(a.id); pushed++ } else failed++
            }

            return Result.success(SyncSummary(pushedCount = pushed, failedCount = failed))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/$uid")
            return Result.failure(e)
        }
    }

    suspend fun pullLatestProfile(): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val path = "users/$uid"
        return try {
            val snap = db.document(path).get().await()
            if (snap.exists()) {
                val data = snap.getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: emptyMap()
                val existing = localDb.userProfileDao().getProfile() ?: com.example.data.local.UserProfileEntity()
                localDb.userProfileDao().upsert(
                    existing.copy(
                        userId = uid,
                        displayName = (data["displayName"] as? String) ?: existing.displayName,
                        age = (data["age"] as? Number)?.toInt() ?: existing.age,
                        heightCm = (data["heightCm"] as? Number)?.toFloat() ?: existing.heightCm,
                        currentWeightKg = (data["currentWeightKg"] as? Number)?.toFloat() ?: existing.currentWeightKg,
                        targetWeightKg = (data["targetWeightKg"] as? Number)?.toFloat() ?: existing.targetWeightKg,
                        weightUnit = (data["weightUnit"] as? String) ?: existing.weightUnit,
                        targetCalories = (data["targetCalories"] as? Number)?.toInt() ?: existing.targetCalories,
                        targetProteinG = (data["targetProteinG"] as? Number)?.toInt() ?: existing.targetProteinG,
                        targetCarbsG = (data["targetCarbsG"] as? Number)?.toInt() ?: existing.targetCarbsG,
                        targetFatG = (data["targetFatG"] as? Number)?.toInt() ?: existing.targetFatG,
                        targetFiberG = (data["targetFiberG"] as? Number)?.toInt() ?: existing.targetFiberG,
                        targetWaterMl = (data["targetWaterMl"] as? Number)?.toInt() ?: existing.targetWaterMl,
                        targetSteps = (data["targetSteps"] as? Number)?.toInt() ?: existing.targetSteps,
                        syncStatus = SyncStatus.SYNCED
                    )
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    private fun sanitizeId(raw: String): String {
        return raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(120).ifBlank { "doc" }
    }
}
