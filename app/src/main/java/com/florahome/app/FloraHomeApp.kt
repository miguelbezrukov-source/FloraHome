package com.florahome.app

import android.app.Application
import com.florahome.app.data.db.FloraDatabase
import com.florahome.app.data.preferences.AppPreferences
import com.florahome.app.data.repository.FloraRepository
import com.florahome.app.notifications.CareScheduler
import com.florahome.app.notifications.NotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class FloraHomeApp : Application() {

    lateinit var database: FloraDatabase
        private set
    lateinit var preferences: AppPreferences
        private set
    lateinit var repository: FloraRepository
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        database = FloraDatabase.getInstance(this)
        preferences = AppPreferences(this)
        repository = FloraRepository(this, database, preferences)

        NotificationHelper.createChannels(this)
        CareScheduler.schedulePeriodicCheck(this)

        appScope.launch {
            repository.ensureSeeded()
        }
    }
}
