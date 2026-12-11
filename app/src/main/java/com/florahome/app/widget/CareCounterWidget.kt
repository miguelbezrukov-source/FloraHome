package com.florahome.app.widget

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.florahome.app.FloraHomeApp
import com.florahome.app.MainActivity
import com.florahome.app.data.model.CareType
import com.florahome.app.domain.CareCalculator
import com.florahome.app.domain.CareUrgency

private data class CounterWidgetState(
    val waterDueCount: Int,
    val totalDueCount: Int,
    val topRoomId: Long?,
    val topRoomName: String?
)

class CareCounterWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val app = context.applicationContext as? FloraHomeApp
        val state = if (app != null) {
            app.repository.ensureSeeded()
            val settings = app.repository.getSettings()
            val (rooms, zones, plants) = app.repository.getAllSnapshot()
            val tasks = CareCalculator.buildCareTasks(
                rooms = rooms,
                zones = zones,
                plants = plants,
                settings = settings,
                includeUpcomingDays = 0
            ).filter { it.schedule.urgency == CareUrgency.OVERDUE || it.schedule.urgency == CareUrgency.DUE_TODAY }

            val waterTasks = tasks.filter { it.schedule.careType == CareType.WATER }
            val topRoom = (waterTasks.firstOrNull() ?: tasks.firstOrNull())?.room
            CounterWidgetState(
                waterDueCount = waterTasks.size,
                totalDueCount = tasks.size,
                topRoomId = topRoom?.id,
                topRoomName = topRoom?.name
            )
        } else {
            CounterWidgetState(0, 0, null, null)
        }

        provideContent {
            CareCounterWidgetContent(context = context, state = state)
        }
    }
}

@Composable
private fun CareCounterWidgetContent(context: Context, state: CounterWidgetState) {
    val targetIntent = Intent(context, MainActivity::class.java).apply {
        if (state.topRoomId != null) {
            putExtra(MainActivity.EXTRA_ROOM_ID, state.topRoomId)
        } else {
            putExtra(MainActivity.EXTRA_OPEN_TAB, "round")
        }
    }

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(ColorProvider(Color(0xFF2D5A3D)))
            .cornerRadius(22.dp)
            .padding(14.dp)
            .clickable(actionStartActivity(targetIntent)),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "К поливу сегодня",
            style = TextStyle(
                color = ColorProvider(Color(0xFFCDE5D4)),
                fontSize = 12.sp
            )
        )
        Spacer(modifier = GlanceModifier.height(4.dp))
        Text(
            text = if (state.waterDueCount > 0) "${state.waterDueCount}" else "✓",
            style = TextStyle(
                color = ColorProvider(Color(0xFFFFFFFF)),
                fontSize = 34.sp,
                fontWeight = FontWeight.Bold
            )
        )
        Spacer(modifier = GlanceModifier.height(6.dp))
        Row(modifier = GlanceModifier.fillMaxWidth()) {
            Text(
                text = when {
                    state.topRoomName != null -> "Открыть: ${state.topRoomName} →"
                    state.totalDueCount > 0 -> "Других задач: ${state.totalDueCount}"
                    else -> "Всё полито"
                },
                style = TextStyle(
                    color = ColorProvider(Color(0xFFE7F3EB)),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium
                ),
                maxLines = 1
            )
        }
    }
}

class CareCounterWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = CareCounterWidget()
}
