package com.florahome.app.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.florahome.app.MainActivity
import com.florahome.app.R
import com.florahome.app.data.model.CareType
import com.florahome.app.domain.CareTaskItem
import com.florahome.app.domain.CareUrgency

object NotificationHelper {
    const val CHANNEL_DIGEST = "florahome_digest"
    const val CHANNEL_OVERDUE = "florahome_overdue"
    private const val GROUP_KEY_CARE = "com.florahome.app.CARE_GROUP"
    private const val SUMMARY_ID = 9000

    fun createChannels(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val digestChannel = NotificationChannel(
            CHANNEL_DIGEST,
            "Утренняя сводка ухода",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Ежедневные напоминания о поливе, подкормке и уходе за растениями"
        }
        val overdueChannel = NotificationChannel(
            CHANNEL_OVERDUE,
            "Срочный уход и просрочка",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Уведомления о растениях, которым срочно требуется полив или уход"
        }
        manager.createNotificationChannel(digestChannel)
        manager.createNotificationChannel(overdueChannel)
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun showCareNotifications(
        context: Context,
        tasks: List<CareTaskItem>,
        groupNotifications: Boolean
    ) {
        if (!hasNotificationPermission(context)) return
        createChannels(context)

        val urgent = tasks.filter {
            it.schedule.urgency == CareUrgency.OVERDUE || it.schedule.urgency == CareUrgency.DUE_TODAY
        }
        if (urgent.isEmpty()) return

        val nm = NotificationManagerCompat.from(context)

        // Show up to 5 individual actionable notifications
        urgent.take(5).forEach { task ->
            val notifId = notificationIdFor(task.plant.id, task.schedule.careType)
            val openIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(MainActivity.EXTRA_ROOM_ID, task.room.id)
                putExtra(MainActivity.EXTRA_ZONE_ID, task.zone.id)
            }
            val openPending = PendingIntent.getActivity(
                context,
                notifId,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val doneIntent = Intent(context, CareActionReceiver::class.java).apply {
                action = CareActionReceiver.ACTION_MARK_DONE
                putExtra(CareActionReceiver.EXTRA_PLANT_ID, task.plant.id)
                putExtra(CareActionReceiver.EXTRA_CARE_TYPE, task.schedule.careType.name)
                putExtra(CareActionReceiver.EXTRA_NOTIFICATION_ID, notifId)
            }
            val donePending = PendingIntent.getBroadcast(
                context,
                notifId * 10 + 1,
                doneIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val snoozeIntent = Intent(context, CareActionReceiver::class.java).apply {
                action = CareActionReceiver.ACTION_SNOOZE_DAY
                putExtra(CareActionReceiver.EXTRA_PLANT_ID, task.plant.id)
                putExtra(CareActionReceiver.EXTRA_CARE_TYPE, task.schedule.careType.name)
                putExtra(CareActionReceiver.EXTRA_NOTIFICATION_ID, notifId)
            }
            val snoozePending = PendingIntent.getBroadcast(
                context,
                notifId * 10 + 2,
                snoozeIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val isOverdue = task.schedule.urgency == CareUrgency.OVERDUE
            val channelId = if (isOverdue) CHANNEL_OVERDUE else CHANNEL_DIGEST
            val actionLabel = if (task.schedule.careType == CareType.WATER) "Полить сейчас" else "Выполнено"
            val title = "${task.schedule.careType.titleRu}: ${task.plant.nickname}"
            val text = if (isOverdue) {
                "${task.locationLabel} • просрочено на ${-task.schedule.daysRemaining} дн."
            } else {
                "${task.locationLabel} • пора сегодня"
            }

            val builder = NotificationCompat.Builder(context, channelId)
                .setSmallIcon(R.drawable.ic_notification_leaf)
                .setContentTitle(title)
                .setContentText(text)
                .setContentIntent(openPending)
                .setAutoCancel(true)
                .setPriority(if (isOverdue) NotificationCompat.PRIORITY_HIGH else NotificationCompat.PRIORITY_DEFAULT)
                .addAction(0, actionLabel, donePending)
                .addAction(0, "Отложить на 1 день", snoozePending)

            if (groupNotifications) {
                builder.setGroup(GROUP_KEY_CARE)
            }

            try {
                nm.notify(notifId, builder.build())
            } catch (_: SecurityException) {
            }
        }

        if (groupNotifications && urgent.size > 1) {
            val waterCount = urgent.count { it.schedule.careType == CareType.WATER }
            val summaryTitle = if (waterCount > 0) {
                "Сегодня нужно полить $waterCount раст."
            } else {
                "Сегодня запланировано задач ухода: ${urgent.size}"
            }
            val inboxStyle = NotificationCompat.InboxStyle()
            urgent.take(6).forEach {
                inboxStyle.addLine("${it.plant.nickname} (${it.locationLabel}) — ${it.schedule.careType.titleRu}")
            }

            val openRoundIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(MainActivity.EXTRA_OPEN_TAB, "round")
            }
            val openRoundPending = PendingIntent.getActivity(
                context,
                SUMMARY_ID,
                openRoundIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val summary = NotificationCompat.Builder(context, CHANNEL_DIGEST)
                .setSmallIcon(R.drawable.ic_notification_leaf)
                .setContentTitle(summaryTitle)
                .setContentText("Всего действий к выполнению: ${urgent.size}")
                .setStyle(inboxStyle)
                .setGroup(GROUP_KEY_CARE)
                .setGroupSummary(true)
                .setContentIntent(openRoundPending)
                .setAutoCancel(true)
                .build()

            try {
                nm.notify(SUMMARY_ID, summary)
            } catch (_: SecurityException) {
            }
        }
    }

    fun cancelNotification(context: Context, notificationId: Int) {
        NotificationManagerCompat.from(context).cancel(notificationId)
    }

    fun notificationIdFor(plantId: Long, careType: CareType): Int {
        return (plantId.toInt() * 10) + careType.ordinal + 100
    }
}
