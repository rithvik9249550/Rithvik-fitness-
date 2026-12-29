package com.example.di

import android.content.Context
import com.example.data.health.HealthConnectManager
import com.example.data.local.AppDatabase
import com.example.data.preferences.ThemePreferencesRepository
import com.example.data.remote.CloudSyncRepository
import com.example.data.repository.BetterEverydayRepository

class AppContainer(context: Context) {
    val appContext: Context = context.applicationContext
    val database: AppDatabase by lazy { AppDatabase.getInstance(appContext) }
    val repository: BetterEverydayRepository by lazy { BetterEverydayRepository(database) }
    val themePreferences: ThemePreferencesRepository by lazy { ThemePreferencesRepository(appContext) }
    val cloudSyncRepository: CloudSyncRepository by lazy { CloudSyncRepository(appContext, database) }
    val healthConnectManager: HealthConnectManager by lazy { HealthConnectManager(appContext) }
}
