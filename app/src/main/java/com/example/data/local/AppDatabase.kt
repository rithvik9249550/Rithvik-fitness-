package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        UserProfileEntity::class,
        WorkoutSplitDayEntity::class,
        SplitExerciseTemplateEntity::class,
        WorkoutSessionEntity::class,
        WorkoutSetEntity::class,
        DietRegimeEntity::class,
        MealSlotTemplateEntity::class,
        MealSlotFoodEntity::class,
        FoodItemEntity::class,
        DietLogEntryEntity::class,
        DailyWellnessEntity::class,
        ActivityLogEntity::class,
        BodyMeasurementEntity::class,
        ProgressPhotoEntity::class,
        SyncQueueEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun userProfileDao(): UserProfileDao
    abstract fun workoutDao(): WorkoutDao
    abstract fun dietDao(): DietDao
    abstract fun wellnessAndBodyDao(): WellnessAndBodyDao

    suspend fun ensureSeeded() {
        if (userProfileDao().getProfile() == null) {
            userProfileDao().upsert(UserProfileEntity())
        }
        if (workoutDao().countSplitDays() == 0) {
            workoutDao().upsertSplitDays(SeedData.defaultSplitDays())
            workoutDao().upsertExerciseTemplates(SeedData.defaultExercises())
        }
        if (dietDao().countFoods() == 0) {
            dietDao().upsertFoods(SeedData.defaultFoods())
        }
        if (dietDao().countRegimes() == 0) {
            dietDao().upsertRegimes(SeedData.defaultRegimes())
            dietDao().upsertSlots(SeedData.defaultMealSlots())
            dietDao().upsertSlotFoods(SeedData.defaultSlotFoods())
        }
    }

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "better_everyday.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
