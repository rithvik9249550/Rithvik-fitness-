package com.example

import android.app.Application
import com.example.data.notifications.NotificationHelper
import com.example.di.AppContainer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class BetterEverydayApp : Application() {
    lateinit var container: AppContainer
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        NotificationHelper.createChannels(this)
        NotificationHelper.scheduleBackgroundWorkers(this)
        appScope.launch {
            container.database.ensureSeeded()
        }
    }
}
