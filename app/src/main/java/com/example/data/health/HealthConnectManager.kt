package com.example.data.health

import android.content.Context
import android.os.Build
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.ActiveCaloriesBurnedRecord
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.HeartRateRecord
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.records.WeightRecord
import androidx.health.connect.client.request.AggregateRequest
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

data class HealthConnectSnapshot(
    val available: Boolean,
    val granted: Boolean,
    val steps: Int = 0,
    val activeCalories: Int = 0,
    val sleepHours: Float = 0f,
    val latestWeightKg: Double? = null,
    val avgHeartRate: Int? = null,
    val exerciseMinutes: Int = 0,
    val message: String = ""
)

class HealthConnectManager(private val context: Context) {

    val requiredPermissions: Set<String>
        get() = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            setOf(
                HealthPermission.getReadPermission(StepsRecord::class),
                HealthPermission.getReadPermission(ActiveCaloriesBurnedRecord::class),
                HealthPermission.getReadPermission(SleepSessionRecord::class),
                HealthPermission.getReadPermission(WeightRecord::class),
                HealthPermission.getReadPermission(HeartRateRecord::class),
                HealthPermission.getReadPermission(ExerciseSessionRecord::class)
            )
        } else {
            emptySet()
        }

    fun isAvailable(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
        return HealthConnectClient.getSdkStatus(context) == HealthConnectClient.SDK_AVAILABLE
    }

    suspend fun hasAllPermissions(): Boolean {
        if (!isAvailable()) return false
        return try {
            val client = HealthConnectClient.getOrCreate(context)
            val granted = client.permissionController.getGrantedPermissions()
            granted.containsAll(requiredPermissions)
        } catch (_: Exception) {
            false
        }
    }

    suspend fun readTodaySnapshot(): HealthConnectSnapshot {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            return HealthConnectSnapshot(
                available = false,
                granted = false,
                message = "Health Connect requires Android 8.0 or newer."
            )
        }
        if (!isAvailable()) {
            return HealthConnectSnapshot(
                available = false,
                granted = false,
                message = "Health Connect is not installed or unavailable on this device."
            )
        }
        return try {
            val client = HealthConnectClient.getOrCreate(context)
            val granted = client.permissionController.getGrantedPermissions()
            if (granted.isEmpty()) {
                return HealthConnectSnapshot(
                    available = true,
                    granted = false,
                    message = "Grant Health Connect permissions to sync steps, sleep, heart rate, and weight."
                )
            }

            val zone = ZoneId.systemDefault()
            val startOfDay = LocalDate.now(zone).atStartOfDay(zone).toInstant()
            val now = Instant.now()
            val dayRange = TimeRangeFilter.between(startOfDay, now)

            val agg = client.aggregate(
                AggregateRequest(
                    metrics = setOf(StepsRecord.COUNT_TOTAL, ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL),
                    timeRangeFilter = dayRange
                )
            )
            val steps = (agg[StepsRecord.COUNT_TOTAL] ?: 0L).toInt()
            val activeKcal = (agg[ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL]?.inKilocalories ?: 0.0).toInt()

            val sleepStart = startOfDay.minus(Duration.ofHours(14))
            val sleepRecords = client.readRecords(
                ReadRecordsRequest(SleepSessionRecord::class, TimeRangeFilter.between(sleepStart, now))
            ).records
            val sleepMinutes = sleepRecords.sumOf {
                Duration.between(it.startTime, it.endTime).toMinutes()
            }

            val weightRecords = client.readRecords(
                ReadRecordsRequest(
                    WeightRecord::class,
                    TimeRangeFilter.between(now.minus(Duration.ofDays(30)), now)
                )
            ).records
            val latestWeight = weightRecords.maxByOrNull { it.time }?.weight?.inKilograms

            val hrRecords = client.readRecords(
                ReadRecordsRequest(HeartRateRecord::class, dayRange)
            ).records
            val samples = hrRecords.flatMap { it.samples }
            val avgHr = if (samples.isNotEmpty()) samples.map { it.beatsPerMinute }.average().toInt() else null

            val exerciseRecords = client.readRecords(
                ReadRecordsRequest(ExerciseSessionRecord::class, dayRange)
            ).records
            val exMin = exerciseRecords.sumOf {
                Duration.between(it.startTime, it.endTime).toMinutes()
            }.toInt()

            HealthConnectSnapshot(
                available = true,
                granted = true,
                steps = steps,
                activeCalories = activeKcal,
                sleepHours = sleepMinutes / 60f,
                latestWeightKg = latestWeight,
                avgHeartRate = avgHr,
                exerciseMinutes = exMin,
                message = "Synced with Google Health Connect."
            )
        } catch (e: Exception) {
            HealthConnectSnapshot(
                available = true,
                granted = false,
                message = e.localizedMessage ?: "Unable to read Health Connect data."
            )
        }
    }
}
