package com.florahome.app.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.florahome.app.FloraHomeApp
import com.florahome.app.data.model.CareType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class CareActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val plantId = intent.getLongExtra(EXTRA_PLANT_ID, -1L)
        val careTypeName = intent.getStringExtra(EXTRA_CARE_TYPE) ?: return
        val notifId = intent.getIntExtra(EXTRA_NOTIFICATION_ID, -1)
        if (plantId <= 0L) return

        val careType = runCatching { CareType.valueOf(careTypeName) }.getOrNull() ?: return
        val app = context.applicationContext as? FloraHomeApp ?: return
        val pendingResult = goAsync()

        CoroutineScope(Dispatchers.IO).launch {
            try {
                when (intent.action) {
                    ACTION_MARK_DONE -> {
                        app.repository.performCare(plantId, careType, note = "Из уведомления")
                    }
                    ACTION_SNOOZE_DAY -> {
                        app.repository.snoozeCare(plantId, careType, days = 1)
                    }
                }
                if (notifId > 0) {
                    NotificationHelper.cancelNotification(context, notifId)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_MARK_DONE = "com.florahome.app.ACTION_MARK_DONE"
        const val ACTION_SNOOZE_DAY = "com.florahome.app.ACTION_SNOOZE_DAY"
        const val EXTRA_PLANT_ID = "extra_plant_id"
        const val EXTRA_CARE_TYPE = "extra_care_type"
        const val EXTRA_NOTIFICATION_ID = "extra_notification_id"
    }
}
