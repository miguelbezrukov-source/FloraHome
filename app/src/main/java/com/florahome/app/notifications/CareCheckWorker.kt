package com.florahome.app.notifications

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.florahome.app.FloraHomeApp
import com.florahome.app.domain.CareCalculator
import com.florahome.app.widget.WidgetRefresher
import java.util.concurrent.TimeUnit

class CareCheckWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? FloraHomeApp ?: return Result.success()
        app.repository.ensureSeeded()
        val settings = app.repository.getSettings()

        // Always keep home screen widgets up-to-date
        WidgetRefresher.refreshAll(applicationContext)

        if (!settings.notificationsEnabled) return Result.success()
        // Suppress routine overdue alerts during Vacation Mode
        if (settings.vacationEnabled) return Result.success()

        val (rooms, zones, plants) = app.repository.getAllSnapshot()
        val tasks = CareCalculator.buildCareTasks(
            rooms = rooms,
            zones = zones,
            plants = plants,
            settings = settings,
            includeUpcomingDays = 0
        )
        NotificationHelper.showCareNotifications(
            context = applicationContext,
            tasks = tasks,
            groupNotifications = settings.groupNotifications
        )
        return Result.success()
    }
}

object CareScheduler {
    private const val WORK_NAME = "florahome_care_periodic_check"

    fun schedulePeriodicCheck(context: Context) {
        val request = PeriodicWorkRequestBuilder<CareCheckWorker>(6, TimeUnit.HOURS)
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            request
        )
    }
}
