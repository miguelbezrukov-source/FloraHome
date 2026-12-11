package com.florahome.app.ui.screens

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.florahome.app.data.db.PlantEntity
import com.florahome.app.data.model.CareType
import com.florahome.app.domain.CareCalculator
import com.florahome.app.domain.CareUrgency
import com.florahome.app.domain.PhotoStorage
import com.florahome.app.ui.FloraUiState
import com.florahome.app.ui.FloraViewModel
import com.florahome.app.ui.components.GlassCard
import com.florahome.app.ui.components.GlassPillBadge
import com.florahome.app.ui.components.PlantPotIllustration
import com.florahome.app.ui.theme.SafeGreen
import com.florahome.app.ui.theme.ToxicRed

@Composable
fun GardenHomeScreen(
    uiState: FloraUiState,
    viewModel: FloraViewModel,
    onOpenRoom: (Long) -> Unit,
    onOpenPlantDetail: (Long) -> Unit,
    onSwitchToTasks: () -> Unit,
    onOpenCatalog: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var showAddRoomDialog by remember { mutableStateOf(false) }

    val zoneToRoom = remember(uiState.zones) { uiState.zones.associate { it.id to it.roomId } }

    // Plants needing attention (diagnosed issue OR due/overdue care), fallback to all plants
    val attentionPlants = remember(uiState.plants, uiState.settings, searchQuery) {
        val base = uiState.plants.filter { p ->
            searchQuery.isBlank() ||
                p.nickname.contains(searchQuery, ignoreCase = true) ||
                p.speciesName.contains(searchQuery, ignoreCase = true)
        }
        val prioritized = base.sortedWith(
            compareByDescending<PlantEntity> { it.activeIssueTitle != null }
                .thenBy { CareCalculator.computeCareInfo(it, CareType.WATER, uiState.settings).daysRemaining }
        )
        prioritized
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Top frosted pill segmented toggle: Задачи | Мой сад
        item {
            GlassCard(cornerRadius = 50.dp, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(50))
                            .clickable { onSwitchToTasks() }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Задачи",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(50),
                        shadowElevation = 2.dp,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Мой сад",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        // Frosted search field
        item {
            GlassCard(cornerRadius = 20.dp, modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    leadingIcon = {
                        Icon(
                            Icons.Default.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    placeholder = { Text("Поиск растений") },
                    singleLine = true,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Section: Требуют внимания / Мои растения (large visual cards)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (searchQuery.isBlank()) "Требуют внимания" else "Результаты поиска",
                    style = MaterialTheme.typography.titleLarge
                )
                Text(
                    text = "${attentionPlants.size}",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                items(attentionPlants.take(10), key = { it.id }) { plant ->
                    FeaturedPlantGlassCard(
                        plant = plant,
                        settings = uiState.settings,
                        onOpen = { onOpenPlantDetail(plant.id) },
                        onQuickWater = { viewModel.requestCareAction(plant, CareType.WATER) }
                    )
                }
            }
        }

        // Section: Комнаты (clean collection rows)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Комнаты", style = MaterialTheme.typography.titleLarge)
                TextButton(onClick = { showAddRoomDialog = true }) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Комната")
                }
            }
        }

        items(uiState.rooms, key = { it.id }) { room ->
            val plantsInRoom = uiState.plants.filter { zoneToRoom[it.zoneId] == room.id }
            val urgentTasksInRoom = uiState.careTasks.count {
                it.room.id == room.id && (it.schedule.urgency == CareUrgency.OVERDUE || it.schedule.urgency == CareUrgency.DUE_TODAY)
            }
            val leadPlant = plantsInRoom.firstOrNull()
            val leadBitmap = remember(leadPlant?.photoPath) { PhotoStorage.loadBitmapFromPath(leadPlant?.photoPath) }

            GlassCard(
                cornerRadius = 22.dp,
                onClick = { onOpenRoom(room.id) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (leadBitmap != null) {
                            Image(
                                bitmap = leadBitmap.asImageBitmap(),
                                contentDescription = room.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else if (leadPlant != null) {
                            PlantPotIllustration(
                                style = leadPlant.visualStyle,
                                potColorHex = leadPlant.potColorHex,
                                modifier = Modifier.size(46.dp)
                            )
                        } else {
                            Icon(Icons.Default.WaterDrop, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        }
                    }

                    Spacer(Modifier.width(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = room.name,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (room.isChildSafetyZone) {
                                Spacer(Modifier.width(6.dp))
                                Icon(
                                    Icons.Default.Shield,
                                    contentDescription = "Детская безопасность",
                                    tint = SafeGreen,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                        Text(
                            text = "${plantsInRoom.size} раст.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (urgentTasksInRoom > 0) {
                        GlassPillBadge(
                            text = "Задач: $urgentTasksInRoom",
                            containerColor = ToxicRed.copy(alpha = 0.13f),
                            contentColor = ToxicRed
                        )
                    } else {
                        GlassPillBadge(
                            text = "Всё хорошо ✓",
                            containerColor = SafeGreen.copy(alpha = 0.14f),
                            contentColor = SafeGreen
                        )
                    }
                }
            }
        }

        // Catalog shortcut glass card
        item {
            GlassCard(
                cornerRadius = 20.dp,
                onClick = onOpenCatalog,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.MenuBook,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Справочник растений", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "${uiState.catalog.size} видов с правилами ухода и безопасностью",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }

    if (showAddRoomDialog) {
        var name by remember { mutableStateOf("") }
        var childSafe by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { showAddRoomDialog = false },
            title = { Text("Новая комната") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Название комнаты") },
                        placeholder = { Text("Кухня, Балкон, Кабинет...") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clickable { childSafe = !childSafe }
                    ) {
                        Checkbox(checked = childSafe, onCheckedChange = { childSafe = it })
                        Text("Контроль безопасности (детская / животные)")
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (name.isNotBlank()) {
                            viewModel.addRoom(name.trim(), childSafe)
                            showAddRoomDialog = false
                        }
                    },
                    enabled = name.isNotBlank()
                ) { Text("Создать") }
            },
            dismissButton = {
                TextButton(onClick = { showAddRoomDialog = false }) { Text("Отмена") }
            }
        )
    }
}

@Composable
private fun FeaturedPlantGlassCard(
    plant: PlantEntity,
    settings: com.florahome.app.data.preferences.AppSettings,
    onOpen: () -> Unit,
    onQuickWater: () -> Unit
) {
    val waterInfo = remember(plant, settings) { CareCalculator.computeCareInfo(plant, CareType.WATER, settings) }
    val pruneInfo = remember(plant, settings) { CareCalculator.computeCareInfo(plant, CareType.PRUNE, settings) }
    val photoBitmap = remember(plant.photoPath) { PhotoStorage.loadBitmapFromPath(plant.photoPath) }
    val needsWater = waterInfo.urgency == CareUrgency.OVERDUE || waterInfo.urgency == CareUrgency.DUE_TODAY
    val needsPrune = pruneInfo.urgency == CareUrgency.OVERDUE || pruneInfo.urgency == CareUrgency.DUE_TODAY

    GlassCard(
        cornerRadius = 24.dp,
        onClick = onOpen,
        modifier = Modifier.width(168.dp)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(152.dp)
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)),
                contentAlignment = Alignment.Center
            ) {
                if (photoBitmap != null) {
                    Image(
                        bitmap = photoBitmap.asImageBitmap(),
                        contentDescription = plant.nickname,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    PlantPotIllustration(
                        style = plant.visualStyle,
                        potColorHex = plant.potColorHex,
                        modifier = Modifier.size(126.dp)
                    )
                }

                // Top-left frosted dark badge if problem diagnosed or overdue
                if (plant.activeIssueTitle != null) {
                    GlassPillBadge(
                        text = "Есть проблема",
                        containerColor = Color(0xBF3A201A),
                        contentColor = Color.White,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(10.dp)
                    )
                } else if (waterInfo.urgency == CareUrgency.OVERDUE) {
                    GlassPillBadge(
                        text = "Пора полить",
                        containerColor = Color(0xBF1E4B32),
                        contentColor = Color.White,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(10.dp)
                    )
                }

                // Bottom-left frosted circular care icons
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (needsWater) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(Color(0xCC2E7D4F))
                                .clickable { onQuickWater() },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.WaterDrop,
                                contentDescription = "Полить",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    if (needsPrune) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(Color(0xCC5A3D31)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.ContentCut,
                                contentDescription = "Подрезка",
                                tint = Color.White,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }
            }

            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                Text(
                    text = plant.nickname,
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = CareCalculator.formatDueShortRu(waterInfo),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (needsWater) ToxicRed else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
    }
}
