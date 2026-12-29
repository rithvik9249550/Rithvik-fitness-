package com.example.data.export

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.example.data.local.AppDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

object DataExportHelper {

    suspend fun exportJson(context: Context, db: AppDatabase): File = withContext(Dispatchers.IO) {
        val sessions = db.workoutDao().observeAllSessions().first()
        val sets = db.workoutDao().observeAllSets().first()
        val dietLogs = db.dietDao().observeAllDietLogs().first()
        val measurements = db.wellnessAndBodyDao().observeAllMeasurements().first()
        val wellness = db.wellnessAndBodyDao().observeAllWellness().first()

        val root = JSONObject().apply {
            put("app", "Better Everyday")
            put("exportedAt", System.currentTimeMillis())
            put("workouts", JSONArray().apply {
                sessions.forEach { s ->
                    put(JSONObject().apply {
                        put("dateIso", s.dateIso)
                        put("splitDayName", s.splitDayName)
                        put("status", s.status)
                        put("durationSec", s.durationSec)
                        put("completedSets", s.completedSets)
                        put("totalSets", s.totalSets)
                        put("totalVolumeKg", s.totalVolumeKg)
                    })
                }
            })
            put("sets", JSONArray().apply {
                sets.forEach { st ->
                    put(JSONObject().apply {
                        put("dateIso", st.dateIso)
                        put("exerciseName", st.exerciseName)
                        put("setNumber", st.setNumber)
                        put("weightKg", st.weightKg)
                        put("reps", st.reps)
                        put("completed", st.completed)
                        put("prAchieved", st.prAchieved)
                    })
                }
            })
            put("dietLogs", JSONArray().apply {
                dietLogs.forEach { d ->
                    put(JSONObject().apply {
                        put("dateIso", d.dateIso)
                        put("slotName", d.slotName)
                        put("foodName", d.foodName)
                        put("quantity", d.quantity)
                        put("unitLabel", d.unitLabel)
                        put("calories", d.calories)
                        put("proteinG", d.proteinG)
                        put("carbsG", d.carbsG)
                        put("fatG", d.fatG)
                        put("eaten", d.eaten)
                    })
                }
            })
            put("measurements", JSONArray().apply {
                measurements.forEach { m ->
                    put(JSONObject().apply {
                        put("dateIso", m.dateIso)
                        put("weightKg", m.weightKg)
                        put("bodyFatPct", m.bodyFatPct)
                        put("chestCm", m.chestCm)
                        put("waistCm", m.waistCm)
                        put("armsCm", m.armsCm)
                    })
                }
            })
            put("wellness", JSONArray().apply {
                wellness.forEach { w ->
                    put(JSONObject().apply {
                        put("dateIso", w.dateIso)
                        put("waterMl", w.waterMl)
                        put("steps", w.steps)
                        put("sleepHours", w.sleepHours)
                    })
                }
            })
        }

        val dir = File(context.filesDir, "exports").apply { mkdirs() }
        val file = File(dir, "better_everyday_export.json")
        file.writeText(root.toString(2))
        file
    }

    suspend fun exportCsv(context: Context, db: AppDatabase): File = withContext(Dispatchers.IO) {
        val sets = db.workoutDao().observeAllSets().first()
        val sb = StringBuilder("date,exercise,set_number,weight_kg,reps,completed,pr\n")
        sets.forEach { st ->
            sb.append("${st.dateIso},\"${st.exerciseName.replace("\"", "\"\"")}\",${st.setNumber},${st.weightKg},${st.reps},${st.completed},${st.prAchieved}\n")
        }
        val dir = File(context.filesDir, "exports").apply { mkdirs() }
        val file = File(dir, "better_everyday_workouts.csv")
        file.writeText(sb.toString())
        file
    }

    fun shareFile(context: Context, file: File, mimeType: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Export Better Everyday Data"))
    }
}
