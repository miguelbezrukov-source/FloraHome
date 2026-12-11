package com.florahome.app.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.FlightTakeoff
import androidx.compose.material.icons.filled.Snooze
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.florahome.app.data.model.CareType
import com.florahome.app.domain.CareCalculator
import com.florahome.app.domain.CareTaskItem
import com.florahome.app.domain.CareUrgency
import com.florahome.app.ui.FloraUiState
import com.florahome.app.ui.FloraViewModel
import com.florahome.app.ui.components.PlantPotIllustration
import com.florahome.app.ui.theme.CautionOrange
import com.florahome.app.ui.theme.FertilizeAmber
import com.florahome.app.ui.theme.PrunePurple
import com.florahome.app.ui.theme.SafeGreen
import com.florahome.app.ui.theme.ToxicRed
import com.florahome.app.ui.theme.WaterBlue

@Composable
fun CareRoundScreen(
    uiState: FloraUiState,
    viewModel: FloraViewModel,
    onOpenPlantDetail: (Long) -> Unit,
    onOpenVacationSettings: () -> Unit
) {
    var selectedCareFilter by remember { mutableStateOf<CareType?>(null) }
    var onlyUrgent by remember { mutableStateOf(false) }

    val filteredTasks = remember(uiState.careTasks, selectedCareFilter, onlyUrgent) {
        uiState.careTasks.filter { task ->
            val matchType = selectedCareFilter == null || task.schedule.careType == selectedCareFilter
            val matchUrgent = !onlyUrgent ||
                task.schedule.urgency == CareUrgency.OVERDUE ||
                task.schedule.urgency == CareUrgency.DUE_TODAY
            matchType && matchUrgent
        }
    }

    val groupedByRoom = remember(filteredTasks) {
        filteredTasks.groupBy { it.room }
    }

    val urgentCount = remember(uiState.careTasks) {
        uiState.careTasks.count {
            it.schedule.urgency == CareUrgency.OVERDUE || it.schedule.urgency == CareUrgency.DUE_TODAY
        }
    }

    val totalPlants = uiState.plants.size.coerceAtLeast(1)
    val healthyRatio by animateFloatAsState(
        targetValue = ((totalPlants - urgentCount).coerceAtLeast(0).toFloat() / totalPlants.toFloat()).coerceIn(0f, 1f),
        animationSpec = tween(500),
        label = "roundProgress"
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column {
                Text(
                    text = "Обход с лейкой",
                    style = MaterialTheme.typography.headlineMedium
                )
                Text(
                    text = "Очередь ухода по комнатам: ${uiState.rooms.joinToString(" → ") { it.name }}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Progress summary card
        item {
            ElevatedCard(
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (urgentCount == 0) "На сегодня всё выполнено!"
                            else "Срочных действий на сегодня: $urgentCount",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Icon(
                            imageVector = if (urgentCount == 0) Icons.Default.CheckCircle else Icons.Default.WaterDrop,
                            contentDescription = null,
                            tint = if (urgentCount == 0) SafeGreen else WaterBlue
                        )
                    }
                    LinearProgressIndicator(
                        progress = { healthyRatio },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = if (urgentCount == 0) SafeGreen else MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = if (uiState.isWinterActive) "Активен зимний коэффициент полива (×${String.format("%.1f", uiState.settings.winterMultiplier)})"
                        else "Активен летний режим полива (×1.0)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Vacation banner
        if (uiState.settings.vacationEnabled) {
            item {
                Surface(
                    color = CautionOrange.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenVacationSettings() }
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.FlightTakeoff, contentDescription = null, tint = CautionOrange)
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Режим отпуска (${uiState.settings.vacationDays} дн.)",
                                style = MaterialTheme.typography.labelLarge
                            )
                            Text(
                                text = "Уведомления приостановлены. Нажмите, чтобы открыть чек-лист подготовки.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Filters
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = selectedCareFilter == null && !onlyUrgent,
                        onClick = {
                            selectedCareFilter = null
                            onlyUrgent = false
                        },
                        label = { Text("Все (${uiState.careTasks.size})") }
                    )
                }
                item {
                    FilterChip(
                        selected = onlyUrgent,
                        onClick = { onlyUrgent = !onlyUrgent },
                        label = { Text("На сегодня / просрочка") }
                    )
                }
                items(CareType.entries) { type ->
                    FilterChip(
                        selected = selectedCareFilter == type,
                        onClick = { selectedCareFilter = if (selectedCareFilter == type) null else type },
                        label = { Text(type.titleRu) }
                    )
                }
            }
        }

        if (groupedByRoom.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = SafeGreen,
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "Все растения довольны!",
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = "На сегодня и завтра задач по выбранным фильтрам нет.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(10.dp))
                        TextButton(onClick = onOpenVacationSettings) {
                            Text("Планируете поездку? Настроить режим отпуска →")
                        }
                    }
                }
            }
        } else {
            groupedByRoom.forEach { (room, tasksInRoom) ->
                item(key = "room_header_${room.id}") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = room.name,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "${tasksInRoom.size} шт.",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                items(tasksInRoom, key = { "${it.plant.id}_${it.schedule.careType.name}" }) { task ->
                    CareTaskCard(
                        task = task,
                        onDone = { viewModel.requestCareAction(task.plant, task.schedule.careType) },
                        onSnooze = { viewModel.snoozeCare(task.plant, task.schedule.careType, days = 1) },
                        onOpenDetail = { onOpenPlantDetail(task.plant.id) }
                    )
                }
            }
        }

        item { Spacer(Modifier.height(24.dp)) }
    }
}

@Composable
private fun CareTaskCard(
    task: CareTaskItem,
    onDone: () -> Unit,
    onSnooze: () -> Unit,
    onOpenDetail: () -> Unit
) {
    val accentColor = when (task.schedule.careType) {
        CareType.WATER -> WaterBlue
        CareType.FERTILIZE -> FertilizeAmber
        CareType.PRUNE -> PrunePurple
        CareType.MIST -> Color(0xFF2AA198)
        CareType.REPOT -> Color(0xFF8D6E63)
    }
    val careIcon = when (task.schedule.careType) {
        CareType.WATER, CareType.MIST -> Icons.Default.WaterDrop
        CareType.PRUNE -> Icons.Default.ContentCut
        else -> Icons.Default.Eco
    }
    val urgencyColor = when (task.schedule.urgency) {
        CareUrgency.OVERDUE -> ToxicRed
        CareUrgency.DUE_TODAY -> accentColor
        else -> SafeGreen
    }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onOpenDetail() }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(accentColor.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                PlantPotIllustration(
                    style = task.plant.visualStyle,
                    potColorHex = task.plant.potColorHex,
                    modifier = Modifier.size(48.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = task.plant.nickname,
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = "${task.zone.name} • ${task.schedule.careType.titleRu}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(careIcon, contentDescription = null, tint = urgencyColor, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = CareCalculator.formatDueShortRu(task.schedule),
                        style = MaterialTheme.typography.labelLarge,
                        color = urgencyColor
                    )
                }
            }
            IconButton(onClick = onSnooze) {
                Icon(
                    imageVector = Icons.Default.Snooze,
                    contentDescription = "Отложить на 1 день",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Button(
                onClick = onDone,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Text(
                    text = if (task.schedule.careType == CareType.WATER) "Полить" else "Готово",
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}
