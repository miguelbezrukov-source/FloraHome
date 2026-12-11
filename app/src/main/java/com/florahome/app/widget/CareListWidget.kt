package com.florahome.app.widget

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.items
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.florahome.app.FloraHomeApp
import com.florahome.app.MainActivity
import com.florahome.app.data.model.CareType
import com.florahome.app.domain.CareCalculator
import com.florahome.app.domain.CareTaskItem
import com.florahome.app.domain.CareUrgency

private val KeyPlantId = ActionParameters.Key<Long>("plant_id")
private val KeyCareType = ActionParameters.Key<String>("care_type")

class MarkCareDoneAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val plantId = parameters[KeyPlantId] ?: return
        val careTypeName = parameters[KeyCareType] ?: return
        val careType = runCatching { CareType.valueOf(careTypeName) }.getOrNull() ?: return
        val app = context.applicationContext as? FloraHomeApp ?: return
        app.repository.performCare(plantId, careType, note = "С виджета")
    }
}

class CareListWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val app = context.applicationContext as? FloraHomeApp
        val tasks: List<CareTaskItem> = if (app != null) {
            app.repository.ensureSeeded()
            val settings = app.repository.getSettings()
            val (rooms, zones, plants) = app.repository.getAllSnapshot()
            CareCalculator.buildCareTasks(
                rooms = rooms,
                zones = zones,
                plants = plants,
                settings = settings,
                includeUpcomingDays = 2
            ).take(10)
        } else {
            emptyList()
        }

        provideContent {
            CareListWidgetContent(context = context, tasks = tasks)
        }
    }
}

@Composable
private fun CareListWidgetContent(context: Context, tasks: List<CareTaskItem>) {
    val openRoundIntent = Intent(context, MainActivity::class.java).apply {
        putExtra(MainActivity.EXTRA_OPEN_TAB, "round")
    }

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(ColorProvider(Color(0xFFF4F7F2)))
            .cornerRadius(20.dp)
            .padding(12.dp)
    ) {
        Row(
            modifier = GlanceModifier
                .fillMaxWidth()
                .clickable(actionStartActivity(openRoundIntent)),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "FloraHome • План ухода",
                style = TextStyle(
                    color = ColorProvider(Color(0xFF1E3A2A)),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                ),
                modifier = GlanceModifier.defaultWeight()
            )
            Text(
                text = "${tasks.size}",
                style = TextStyle(
                    color = ColorProvider(Color(0xFF2D5A3D)),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            )
        }

        Spacer(modifier = GlanceModifier.height(8.dp))

        if (tasks.isEmpty()) {
            Box(
                modifier = GlanceModifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Все растения ухожены ✓",
                    style = TextStyle(
                        color = ColorProvider(Color(0xFF4A6653)),
                        fontSize = 14.sp
                    )
                )
            }
        } else {
            LazyColumn(modifier = GlanceModifier.fillMaxSize()) {
                items(tasks) { task ->
                    val isUrgent = task.schedule.urgency == CareUrgency.OVERDUE || task.schedule.urgency == CareUrgency.DUE_TODAY
                    val badgeBg = if (isUrgent) Color(0xFFDCEEE2) else Color(0xFFEAECE8)
                    val openRoomIntent = Intent(context, MainActivity::class.java).apply {
                        putExtra(MainActivity.EXTRA_ROOM_ID, task.room.id)
                        putExtra(MainActivity.EXTRA_ZONE_ID, task.zone.id)
                    }

                    Row(
                        modifier = GlanceModifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .background(ColorProvider(Color(0xFFFFFFFF)))
                            .cornerRadius(12.dp)
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = GlanceModifier
                                .defaultWeight()
                                .clickable(actionStartActivity(openRoomIntent))
                        ) {
                            Text(
                                text = task.plant.nickname,
                                style = TextStyle(
                                    color = ColorProvider(Color(0xFF1A2B20)),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                maxLines = 1
                            )
                            Text(
                                text = "${task.schedule.careType.titleRu} • ${task.room.name}",
                                style = TextStyle(
                                    color = ColorProvider(Color(0xFF5A6D60)),
                                    fontSize = 11.sp
                                ),
                                maxLines = 1
                            )
                        }

                        Spacer(modifier = GlanceModifier.width(8.dp))

                        Box(
                            modifier = GlanceModifier
                                .background(ColorProvider(badgeBg))
                                .cornerRadius(10.dp)
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                .clickable(
                                    actionRunCallback<MarkCareDoneAction>(
                                        actionParametersOf(
                                            KeyPlantId to task.plant.id,
                                            KeyCareType to task.schedule.careType.name
                                        )
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "✓",
                                style = TextStyle(
                                    color = ColorProvider(Color(0xFF1F5435)),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}

class CareListWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = CareListWidget()
}
