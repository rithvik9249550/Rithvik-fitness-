package com.example.data.preferences

import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "better_everyday_prefs")

enum class AuroraPreset(
    val displayName: String,
    val colors: List<Long>
) {
    AURORA_NEON(
        "Aurora Neon",
        listOf(0xFF00D4FF, 0xFF00FF9C, 0xFF6A5BFF, 0xFF00A3FF)
    ),
    SUNSET_PRISM(
        "Sunset Prism",
        listOf(0xFFFF5E62, 0xFFFF9966, 0xFFFF3CAC, 0xFFFFB75E)
    ),
    CYBER_VIOLET(
        "Cyber Violet",
        listOf(0xFF7B2FF7, 0xFF00F0FF, 0xFFF107A3, 0xFF3A86FF)
    ),
    SOLAR_FLARE(
        "Solar Flare",
        listOf(0xFFFFB800, 0xFFFF4D00, 0xFFFF006E, 0xFFFFD60A)
    ),
    EMERALD_MIST(
        "Emerald Mist",
        listOf(0xFF00F5A0, 0xFF00D9F5, 0xFF059669, 0xFF34D399)
    ),
    MINIMAL_MONO(
        "Minimal Mono",
        listOf(0xFF64748B, 0xFF94A3B8, 0xFF475569, 0xFFCBD5E1)
    ),
    CUSTOM(
        "Custom",
        listOf(0xFF00D4FF, 0xFF00FF9C, 0xFF7C3AED, 0xFFFF4D8D)
    );

    fun toComposeColors(customColors: List<Long>): List<Color> {
        val raw = if (this == CUSTOM) customColors else colors
        return raw.map { Color(it) }
    }
}

data class LiquidGlassSettings(
    val darkMode: Boolean = true,
    val preset: AuroraPreset = AuroraPreset.AURORA_NEON,
    val customColor1: Long = 0xFF00D4FF,
    val customColor2: Long = 0xFF00FF9C,
    val customColor3: Long = 0xFF7C3AED,
    val customColor4: Long = 0xFFFF4D8D,
    val animationSpeed: Float = 0.55f,
    val glassBlurIntensity: Float = 0.72f,
    val glassOpacity: Float = 0.12f,
    val gyroIntensity: Float = 0.80f,
    val gyroEnabled: Boolean = true,
    val restTimerAutoStart: Boolean = true,
    val defaultRestSeconds: Int = 90,
    val restSoundEnabled: Boolean = true,
    val restVibrationEnabled: Boolean = true,
    val waterCupMl: Int = 250,
    val workoutReminderEnabled: Boolean = true,
    val workoutReminderTime: String = "07:00",
    val mealReminderEnabled: Boolean = true,
    val waterReminderEnabled: Boolean = false,
    val restDayReminderEnabled: Boolean = true
) {
    val activeColors: List<Color>
        get() = preset.toComposeColors(listOf(customColor1, customColor2, customColor3, customColor4))
}

class ThemePreferencesRepository(private val context: Context) {
    private object Keys {
        val DARK_MODE = booleanPreferencesKey("dark_mode")
        val PRESET = stringPreferencesKey("aurora_preset")
        val CUSTOM_C1 = stringPreferencesKey("custom_c1")
        val CUSTOM_C2 = stringPreferencesKey("custom_c2")
        val CUSTOM_C3 = stringPreferencesKey("custom_c3")
        val CUSTOM_C4 = stringPreferencesKey("custom_c4")
        val ANIM_SPEED = floatPreferencesKey("anim_speed")
        val GLASS_BLUR = floatPreferencesKey("glass_blur")
        val GLASS_OPACITY = floatPreferencesKey("glass_opacity")
        val GYRO_INTENSITY = floatPreferencesKey("gyro_intensity")
        val GYRO_ENABLED = booleanPreferencesKey("gyro_enabled")
        val REST_AUTO = booleanPreferencesKey("rest_auto_start")
        val REST_SECONDS = intPreferencesKey("rest_default_seconds")
        val REST_SOUND = booleanPreferencesKey("rest_sound")
        val REST_VIBRATION = booleanPreferencesKey("rest_vibration")
        val WATER_CUP_ML = intPreferencesKey("water_cup_ml")
        val WORKOUT_REM = booleanPreferencesKey("workout_reminder")
        val WORKOUT_TIME = stringPreferencesKey("workout_reminder_time")
        val MEAL_REM = booleanPreferencesKey("meal_reminder")
        val WATER_REM = booleanPreferencesKey("water_reminder")
        val REST_DAY_REM = booleanPreferencesKey("rest_day_reminder")
    }

    val settingsFlow: Flow<LiquidGlassSettings> = context.dataStore.data.map { p ->
        val presetName = p[Keys.PRESET] ?: AuroraPreset.AURORA_NEON.name
        val preset = AuroraPreset.entries.firstOrNull { it.name == presetName } ?: AuroraPreset.AURORA_NEON
        LiquidGlassSettings(
            darkMode = p[Keys.DARK_MODE] ?: true,
            preset = preset,
            customColor1 = p[Keys.CUSTOM_C1]?.toLongOrNull(16) ?: 0xFF00D4FF,
            customColor2 = p[Keys.CUSTOM_C2]?.toLongOrNull(16) ?: 0xFF00FF9C,
            customColor3 = p[Keys.CUSTOM_C3]?.toLongOrNull(16) ?: 0xFF7C3AED,
            customColor4 = p[Keys.CUSTOM_C4]?.toLongOrNull(16) ?: 0xFFFF4D8D,
            animationSpeed = (p[Keys.ANIM_SPEED] ?: 0.55f).coerceIn(0f, 1.5f),
            glassBlurIntensity = (p[Keys.GLASS_BLUR] ?: 0.72f).coerceIn(0f, 1f),
            glassOpacity = (p[Keys.GLASS_OPACITY] ?: 0.12f).coerceIn(0.06f, 0.28f),
            gyroIntensity = (p[Keys.GYRO_INTENSITY] ?: 0.80f).coerceIn(0f, 1f),
            gyroEnabled = p[Keys.GYRO_ENABLED] ?: true,
            restTimerAutoStart = p[Keys.REST_AUTO] ?: true,
            defaultRestSeconds = (p[Keys.REST_SECONDS] ?: 90).coerceIn(15, 600),
            restSoundEnabled = p[Keys.REST_SOUND] ?: true,
            restVibrationEnabled = p[Keys.REST_VIBRATION] ?: true,
            waterCupMl = (p[Keys.WATER_CUP_ML] ?: 250).coerceIn(100, 1000),
            workoutReminderEnabled = p[Keys.WORKOUT_REM] ?: true,
            workoutReminderTime = p[Keys.WORKOUT_TIME] ?: "07:00",
            mealReminderEnabled = p[Keys.MEAL_REM] ?: true,
            waterReminderEnabled = p[Keys.WATER_REM] ?: false,
            restDayReminderEnabled = p[Keys.REST_DAY_REM] ?: true
        )
    }

    suspend fun updateDarkMode(enabled: Boolean) = context.dataStore.edit { it[Keys.DARK_MODE] = enabled }
    suspend fun updatePreset(preset: AuroraPreset) = context.dataStore.edit { it[Keys.PRESET] = preset.name }
    suspend fun updateCustomColor(index: Int, argb: Long) = context.dataStore.edit {
        val hex = argb.toString(16)
        when (index) {
            0 -> it[Keys.CUSTOM_C1] = hex
            1 -> it[Keys.CUSTOM_C2] = hex
            2 -> it[Keys.CUSTOM_C3] = hex
            else -> it[Keys.CUSTOM_C4] = hex
        }
        it[Keys.PRESET] = AuroraPreset.CUSTOM.name
    }
    suspend fun updateAnimationSpeed(v: Float) = context.dataStore.edit { it[Keys.ANIM_SPEED] = v }
    suspend fun updateGlassBlur(v: Float) = context.dataStore.edit { it[Keys.GLASS_BLUR] = v }
    suspend fun updateGlassOpacity(v: Float) = context.dataStore.edit { it[Keys.GLASS_OPACITY] = v }
    suspend fun updateGyroIntensity(v: Float) = context.dataStore.edit { it[Keys.GYRO_INTENSITY] = v }
    suspend fun updateGyroEnabled(enabled: Boolean) = context.dataStore.edit { it[Keys.GYRO_ENABLED] = enabled }
    suspend fun updateRestAutoStart(enabled: Boolean) = context.dataStore.edit { it[Keys.REST_AUTO] = enabled }
    suspend fun updateDefaultRestSeconds(sec: Int) = context.dataStore.edit { it[Keys.REST_SECONDS] = sec }
    suspend fun updateRestSound(enabled: Boolean) = context.dataStore.edit { it[Keys.REST_SOUND] = enabled }
    suspend fun updateRestVibration(enabled: Boolean) = context.dataStore.edit { it[Keys.REST_VIBRATION] = enabled }
    suspend fun updateWaterCupMl(ml: Int) = context.dataStore.edit { it[Keys.WATER_CUP_ML] = ml }
    suspend fun updateReminders(
        workout: Boolean,
        workoutTime: String,
        meal: Boolean,
        water: Boolean,
        restDay: Boolean
    ) = context.dataStore.edit {
        it[Keys.WORKOUT_REM] = workout
        it[Keys.WORKOUT_TIME] = workoutTime
        it[Keys.MEAL_REM] = meal
        it[Keys.WATER_REM] = water
        it[Keys.REST_DAY_REM] = restDay
    }
}
