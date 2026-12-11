package com.florahome.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.DriveFileMove
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FlipToBack
import androidx.compose.material.icons.filled.FlipToFront
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.florahome.app.data.db.CatalogSpeciesEntity
import com.florahome.app.data.db.PlantEntity
import com.florahome.app.data.db.RoomEntity
import com.florahome.app.data.db.ZoneEntity
import com.florahome.app.data.model.CareType
import com.florahome.app.data.model.LightLevel
import com.florahome.app.data.model.SafetyLevel
import com.florahome.app.data.model.ZoneType
import com.florahome.app.domain.CareCalculator
import com.florahome.app.domain.CareUrgency
import com.florahome.app.domain.PhotoStorage
import com.florahome.app.ui.FloraUiState
import com.florahome.app.ui.FloraViewModel
import com.florahome.app.ui.components.GlassCard
import com.florahome.app.ui.components.GlassPillBadge
import com.florahome.app.ui.components.PlantPotIllustration
import com.florahome.app.ui.components.WindowsillStage
import com.florahome.app.ui.theme.SafeGreen
import com.florahome.app.ui.theme.ToxicRed
import com.florahome.app.ui.theme.WaterBlue

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoomsScreen(
    uiState: FloraUiState,
    selectedRoomId: Long?,
    selectedZoneId: Long?,
    recentlyWateredPlantId: Long?,
    viewModel: FloraViewModel,
    onBackToGarden: () -> Unit,
    onOpenCameraTab: () -> Unit,
    onOpenPlantDetail: (Long) -> Unit
) {
    val currentRoom = remember(uiState.rooms, selectedRoomId) {
        uiState.rooms.find { it.id == selectedRoomId } ?: uiState.rooms.firstOrNull()
    }
    val zonesInRoom = remember(uiState.zones, currentRoom) {
        if (currentRoom == null) emptyList() else uiState.zones.filter { it.roomId == currentRoom.id }
    }
    val currentZone = remember(zonesInRoom, selectedZoneId) {
        zonesInRoom.find { it.id == selectedZoneId } ?: zonesInRoom.firstOrNull()
    }

    LaunchedEffect(currentRoom?.id, currentZone?.id) {
        if (currentRoom != null && selectedRoomId != currentRoom.id) {
            viewModel.selectRoom(currentRoom.id, currentZone?.id)
        } else if (currentZone != null && selectedZoneId != currentZone.id) {
            viewModel.selectZone(currentZone.id)
        }
    }

    var selectedPlantId by remember { mutableStateOf<Long?>(null) }
    var sheetPlantId by remember { mutableStateOf<Long?>(null) }
    var onlySafeFilter by remember { mutableStateOf(false) }
    var showRoomDropdown by remember { mutableStateOf(false) }
    var showOverflowMenu by remember { mutableStateOf(false) }

    var showAddRoomDialog by remember { mutableStateOf(false) }
    var editingRoom by remember { mutableStateOf<RoomEntity?>(null) }
    var showAddZoneDialog by remember { mutableStateOf(false) }
    var editingZone by remember { mutableStateOf<ZoneEntity?>(null) }
    var showAddPlantPicker by remember { mutableStateOf(false) }
    var movingPlant by remember { mutableStateOf<PlantEntity?>(null) }

    val zonePlantsAll = remember(uiState.plants, currentZone) {
        if (currentZone == null) emptyList()
        else uiState.plants.filter { it.zoneId == currentZone.id }
    }
    val zonePlants = remember(zonePlantsAll, onlySafeFilter) {
        if (onlySafeFilter) zonePlantsAll.filter { it.safetyLevel == SafetyLevel.SAFE }
        else zonePlantsAll
    }
    val unsafeInCurrentRoom = remember(uiState.plants, zonesInRoom) {
        val zoneIds = zonesInRoom.map { it.id }.toSet()
        uiState.plants.filter { it.zoneId in zoneIds && it.safetyLevel != SafetyLevel.SAFE }
    }
    val selectedPlant = remember(zonePlantsAll, selectedPlantId) {
        zonePlantsAll.find { it.id == selectedPlantId }
    }
    val sheetPlant = remember(zonePlantsAll, sheetPlantId) {
        zonePlantsAll.find { it.id == sheetPlantId }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Clean Glass Top Bar: Back | Centered Room Dropdown | + Add | ⋮ Menu
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(onClick = onBackToGarden) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад в Мой сад")
                }

                Box(contentAlignment = Alignment.Center) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable { showRoomDropdown = true }
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = currentRoom?.name ?: "Комната",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                        )
                        Icon(Icons.Default.ArrowDropDown, contentDescription = "Сменить комнату")
                    }
                    DropdownMenu(
                        expanded = showRoomDropdown,
                        onDismissRequest = { showRoomDropdown = false }
                    ) {
                        uiState.rooms.forEach { room ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = room.name,
                                        fontWeight = if (room.id == currentRoom?.id) FontWeight.Bold else FontWeight.Normal
                                    )
                                },
                                onClick = {
                                    showRoomDropdown = false
                                    selectedPlantId = null
                                    sheetPlantId = null
                                    viewModel.selectRoom(room.id)
                                }
                            )
                        }
                        DropdownMenuItem(
                            text = { Text("+ Новая комната", color = MaterialTheme.colorScheme.primary) },
                            onClick = {
                                showRoomDropdown = false
                                showAddRoomDialog = true
                            }
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (currentZone != null) {
                        IconButton(onClick = { showAddPlantPicker = true }) {
                            Icon(Icons.Default.Add, contentDescription = "Добавить растение")
                        }
                    }
                    Box {
                        IconButton(onClick = { showOverflowMenu = true }) {
                            Icon(Icons.Default.MoreVert, contentDescription = "Настройки комнаты")
                        }
                        DropdownMenu(
                            expanded = showOverflowMenu,
                            onDismissRequest = { showOverflowMenu = false }
                        ) {
                            if (currentRoom != null) {
                                DropdownMenuItem(
                                    text = { Text("Настроить «${currentRoom.name}»") },
                                    onClick = {
                                        showOverflowMenu = false
                                        editingRoom = currentRoom
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Добавить подоконник / зону") },
                                    onClick = {
                                        showOverflowMenu = false
                                        showAddZoneDialog = true
                                    }
                                )
                            }
                            if (currentZone != null) {
                                DropdownMenuItem(
                                    text = { Text("Настроить «${currentZone.name}»") },
                                    onClick = {
                                        showOverflowMenu = false
                                        editingZone = currentZone
                                    }
                                )
                            }
                            DropdownMenuItem(
                                text = { Text(if (onlySafeFilter) "Показать все растения" else "Только безопасные") },
                                onClick = {
                                    showOverflowMenu = false
                                    onlySafeFilter = !onlySafeFilter
                                }
                            )
                        }
                    }
                }
            }
        }

        // Compact child-safety warning ONLY if child room has non-safe plants
        if (currentRoom?.isChildSafetyZone == true && unsafeInCurrentRoom.isNotEmpty()) {
            item {
                Surface(
                    color = ToxicRed.copy(alpha = 0.11f),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Warning, contentDescription = null, tint = ToxicRed, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "В «${currentRoom.name}» есть колючие/ядовитые виды (${unsafeInCurrentRoom.size}) — разместите вне доступа.",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Interactive Virtual Windowsill Stage with integrated bottom glass zone pill!
        if (currentZone != null) {
            item {
                WindowsillStage(
                    zone = currentZone,
                    allZonesInRoom = zonesInRoom,
                    plants = zonePlants,
                    settings = uiState.settings,
                    selectedPlantId = selectedPlantId,
                    recentlyWateredPlantId = recentlyWateredPlantId,
                    onSelectZone = { zId ->
                        selectedPlantId = null
                        sheetPlantId = null
                        viewModel.selectZone(zId)
                    },
                    onAddZone = { showAddZoneDialog = true },
                    onToggleLock = {
                        viewModel.toggleZoneLock(currentZone)
                        if (!currentZone.isLocked) selectedPlantId = null
                    },
                    onSelectPlant = { pid ->
                        if (currentZone.isLocked) {
                            sheetPlantId = pid
                        } else {
                            selectedPlantId = pid
                        }
                    },
                    onTransformPlant = { updated -> viewModel.updatePlant(updated) }
                )
            }

            // Arrangement controls ONLY when unlocked & pot selected
            item {
                AnimatedVisibility(visible = !currentZone.isLocked && selectedPlant != null) {
                    selectedPlant?.let { plant ->
                        ArrangementControlCard(
                            plant = plant,
                            allInZone = zonePlantsAll,
                            onUpdate = { viewModel.updatePlant(it) }
                        )
                    }
                }
            }

            // Unobstructed glass plant list cards
            items(zonePlants, key = { it.id }) { plant ->
                CleanGlassPlantRowCard(
                    plant = plant,
                    settings = uiState.settings,
                    onWater = { viewModel.requestCareAction(plant, CareType.WATER) },
                    onOpenDetail = { onOpenPlantDetail(plant.id) }
                )
            }
        }
    }

    // Bottom Sheet when tapping a plant on a locked windowsill
    if (sheetPlant != null) {
        ModalBottomSheet(onDismissRequest = { sheetPlantId = null }) {
            PlantQuickBottomSheet(
                plant = sheetPlant,
                settings = uiState.settings,
                onWater = {
                    viewModel.requestCareAction(sheetPlant, CareType.WATER)
                    sheetPlantId = null
                },
                onMove = {
                    movingPlant = sheetPlant
                    sheetPlantId = null
                },
                onOpenDetail = {
                    val id = sheetPlant.id
                    sheetPlantId = null
                    onOpenPlantDetail(id)
                }
            )
        }
    }

    if (showAddRoomDialog) {
        RoomEditorDialog(
            title = "Новая комната",
            initialName = "",
            initialChildSafe = false,
            onDismiss = { showAddRoomDialog = false },
            onSave = { name, childSafe ->
                viewModel.addRoom(name, childSafe)
                showAddRoomDialog = false
            }
        )
    }

    editingRoom?.let { room ->
        RoomEditorDialog(
            title = "Настройки комнаты",
            initialName = room.name,
            initialChildSafe = room.isChildSafetyZone,
            showDelete = uiState.rooms.size > 1,
            onDismiss = { editingRoom = null },
            onSave = { name, childSafe ->
                viewModel.updateRoom(room.copy(name = name, isChildSafetyZone = childSafe))
                editingRoom = null
            },
            onDelete = {
                viewModel.deleteRoom(room)
                editingRoom = null
                onBackToGarden()
            }
        )
    }

    if (showAddZoneDialog && currentRoom != null) {
        ZoneEditorDialog(
            title = "Новый подоконник / зона",
            initialName = "",
            initialType = ZoneType.WINDOWSILL,
            initialLight = LightLevel.BRIGHT_INDIRECT,
            onDismiss = { showAddZoneDialog = false },
            onSave = { name, type, light ->
                viewModel.addZone(currentRoom.id, name, type, light)
                showAddZoneDialog = false
            }
        )
    }

    editingZone?.let { zone ->
        ZoneEditorDialog(
            title = "Настройки зоны",
            initialName = zone.name,
            initialType = zone.zoneType,
            initialLight = zone.lightLevel,
            showDelete = zonesInRoom.size > 1,
            onDismiss = { editingZone = null },
            onSave = { name, type, light ->
                viewModel.updateZone(zone.copy(name = name, zoneType = type, lightLevel = light))
                editingZone = null
            },
            onDelete = {
                viewModel.deleteZone(zone)
                editingZone = null
            }
        )
    }

    if (showAddPlantPicker && currentZone != null) {
        QuickAddPlantDialog(
            catalog = uiState.catalog,
            zoneName = "${currentRoom?.name ?: ""} → ${currentZone.name}",
            preferSafe = currentRoom?.isChildSafetyZone == true,
            onDismiss = { showAddPlantPicker = false },
            onScanWithCamera = {
                showAddPlantPicker = false
                onOpenCameraTab()
            },
            onPick = { species, nickname ->
                viewModel.addPlantFromCatalog(species, currentZone.id, nickname)
                showAddPlantPicker = false
            }
        )
    }

    movingPlant?.let { plant ->
        MovePlantDialog(
            plant = plant,
            rooms = uiState.rooms,
            zones = uiState.zones,
            onDismiss = { movingPlant = null },
            onMove = { targetZone, label ->
                viewModel.movePlantToZone(plant, targetZone.id, label)
                selectedPlantId = null
                movingPlant = null
            }
        )
    }
}

@Composable
private fun CleanGlassPlantRowCard(
    plant: PlantEntity,
    settings: com.florahome.app.data.preferences.AppSettings,
    onWater: () -> Unit,
    onOpenDetail: () -> Unit
) {
    val waterInfo = remember(plant, settings) { CareCalculator.computeCareInfo(plant, CareType.WATER, settings) }
    val statusColor = when (waterInfo.urgency) {
        CareUrgency.OVERDUE -> ToxicRed
        CareUrgency.DUE_TODAY -> WaterBlue
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val photoBitmap = remember(plant.photoPath) { PhotoStorage.loadBitmapFromPath(plant.photoPath) }

    GlassCard(
        cornerRadius = 20.dp,
        onClick = onOpenDetail,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(50.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)),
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
                        modifier = Modifier.size(46.dp)
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = plant.nickname,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (plant.activeIssueTitle != null) {
                        GlassPillBadge(
                            text = "Проблема",
                            containerColor = ToxicRed.copy(alpha = 0.14f),
                            contentColor = ToxicRed
                        )
                    }
                }
                Text(
                    text = "Полив: ${CareCalculator.formatDueShortRu(waterInfo)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = statusColor
                )
            }
            Spacer(Modifier.width(8.dp))
            // Unobstructed circular green water button (matches approved mockup!)
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(SafeGreen)
                    .clickable { onWater() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.WaterDrop,
                    contentDescription = "Полить",
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun PlantQuickBottomSheet(
    plant: PlantEntity,
    settings: com.florahome.app.data.preferences.AppSettings,
    onWater: () -> Unit,
    onMove: () -> Unit,
    onOpenDetail: () -> Unit
) {
    val waterInfo = remember(plant, settings) { CareCalculator.computeCareInfo(plant, CareType.WATER, settings) }
    val photoBitmap = remember(plant.photoPath) { PhotoStorage.loadBitmapFromPath(plant.photoPath) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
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
                        modifier = Modifier.size(58.dp)
                    )
                }
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(plant.nickname, style = MaterialTheme.typography.titleLarge)
                Text(plant.speciesName, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    text = "Полив: ${CareCalculator.formatDueShortRu(waterInfo)} • раз в ${waterInfo.effectiveIntervalDays} дн.",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (waterInfo.urgency == CareUrgency.OVERDUE) ToxicRed else WaterBlue
                )
            }
        }

        if (plant.activeIssueTitle != null) {
            Surface(color = ToxicRed.copy(alpha = 0.11f), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Отмечена проблема: ${plant.activeIssueTitle}",
                    style = MaterialTheme.typography.labelLarge,
                    color = ToxicRed,
                    modifier = Modifier.padding(10.dp)
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            Button(onClick = onWater, modifier = Modifier.weight(1f)) {
                Icon(Icons.Default.WaterDrop, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Полить")
            }
            OutlinedButton(onClick = onMove) {
                Icon(Icons.AutoMirrored.Filled.DriveFileMove, contentDescription = null, modifier = Modifier.size(18.dp))
            }
            FilledTonalButton(onClick = onOpenDetail, modifier = Modifier.weight(1f)) {
                Icon(Icons.Default.Info, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Карточка")
            }
        }
    }
}

@Composable
private fun ArrangementControlCard(
    plant: PlantEntity,
    allInZone: List<PlantEntity>,
    onUpdate: (PlantEntity) -> Unit
) {
    GlassCard(cornerRadius = 20.dp, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Расстановка: ${plant.nickname}", style = MaterialTheme.typography.titleMedium)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Размер", style = MaterialTheme.typography.labelLarge, modifier = Modifier.width(68.dp))
                Slider(
                    value = plant.scale,
                    onValueChange = { onUpdate(plant.copy(scale = it)) },
                    valueRange = 0.65f..1.65f,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Поворот", style = MaterialTheme.typography.labelLarge, modifier = Modifier.width(68.dp))
                Slider(
                    value = plant.rotationDeg,
                    onValueChange = { onUpdate(plant.copy(rotationDeg = it)) },
                    valueRange = -45f..45f,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = {
                        val minZ = allInZone.minOfOrNull { it.zIndex } ?: 0f
                        onUpdate(plant.copy(zIndex = minZ - 1f))
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.FlipToBack, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Назад")
                }
                OutlinedButton(
                    onClick = {
                        val maxZ = allInZone.maxOfOrNull { it.zIndex } ?: 0f
                        onUpdate(plant.copy(zIndex = maxZ + 1f))
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.FlipToFront, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Вперёд")
                }
            }
        }
    }
}

@Composable
private fun RoomEditorDialog(
    title: String,
    initialName: String,
    initialChildSafe: Boolean,
    showDelete: Boolean = false,
    onDismiss: () -> Unit,
    onSave: (String, Boolean) -> Unit,
    onDelete: (() -> Unit)? = null
) {
    var name by remember { mutableStateOf(initialName) }
    var childSafe by remember { mutableStateOf(initialChildSafe) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Название комнаты") },
                    placeholder = { Text("Например: Кухня, Лоджия") },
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
                onClick = { if (name.isNotBlank()) onSave(name.trim(), childSafe) },
                enabled = name.isNotBlank()
            ) { Text("Сохранить") }
        },
        dismissButton = {
            Row {
                if (showDelete && onDelete != null) {
                    TextButton(onClick = onDelete) {
                        Icon(Icons.Default.Delete, contentDescription = null, tint = ToxicRed, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Удалить", color = ToxicRed)
                    }
                }
                TextButton(onClick = onDismiss) { Text("Отмена") }
            }
        }
    )
}

@Composable
private fun ZoneEditorDialog(
    title: String,
    initialName: String,
    initialType: ZoneType,
    initialLight: LightLevel,
    showDelete: Boolean = false,
    onDismiss: () -> Unit,
    onSave: (String, ZoneType, LightLevel) -> Unit,
    onDelete: (() -> Unit)? = null
) {
    var name by remember { mutableStateOf(initialName) }
    var type by remember { mutableStateOf(initialType) }
    var light by remember { mutableStateOf(initialLight) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Название зоны") },
                    placeholder = { Text("Левый подоконник, Шкаф у окна...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Тип зоны", style = MaterialTheme.typography.labelLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(ZoneType.entries) { zt ->
                        FilterChip(selected = type == zt, onClick = { type = zt }, label = { Text(zt.titleRu) })
                    }
                }
                Text("Освещение", style = MaterialTheme.typography.labelLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(LightLevel.entries) { ll ->
                        FilterChip(selected = light == ll, onClick = { light = ll }, label = { Text(ll.titleRu) })
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { if (name.isNotBlank()) onSave(name.trim(), type, light) },
                enabled = name.isNotBlank()
            ) { Text("Сохранить") }
        },
        dismissButton = {
            Row {
                if (showDelete && onDelete != null) {
                    TextButton(onClick = onDelete) { Text("Удалить", color = ToxicRed) }
                }
                TextButton(onClick = onDismiss) { Text("Отмена") }
            }
        }
    )
}

@Composable
private fun QuickAddPlantDialog(
    catalog: List<CatalogSpeciesEntity>,
    zoneName: String,
    preferSafe: Boolean,
    onDismiss: () -> Unit,
    onScanWithCamera: () -> Unit,
    onPick: (CatalogSpeciesEntity, String) -> Unit
) {
    var search by remember { mutableStateOf("") }
    var onlySafe by remember { mutableStateOf(preferSafe) }
    var selectedSpecies by remember { mutableStateOf<CatalogSpeciesEntity?>(null) }
    var customNickname by remember { mutableStateOf("") }

    val filtered = remember(catalog, search, onlySafe) {
        catalog.filter { sp ->
            val matchQuery = search.isBlank() ||
                sp.name.contains(search, ignoreCase = true) ||
                sp.category.titleRu.contains(search, ignoreCase = true)
            val matchSafe = !onlySafe || sp.safetyLevel == SafetyLevel.SAFE
            matchQuery && matchSafe
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Добавить на $zoneName") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalButton(
                    onClick = onScanWithCamera,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Определить растение камерой")
                }
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    label = { Text("Поиск по каталогу") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                FilterChip(
                    selected = onlySafe,
                    onClick = { onlySafe = !onlySafe },
                    label = { Text("Только безопасные") }
                )
                if (selectedSpecies != null) {
                    OutlinedTextField(
                        value = customNickname,
                        onValueChange = { customNickname = it },
                        label = { Text("Своё название") },
                        placeholder = { Text(selectedSpecies!!.name.substringBefore(" (")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                LazyColumn(
                    modifier = Modifier.height(200.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(filtered, key = { it.id }) { sp ->
                        val isPicked = selectedSpecies?.id == sp.id
                        Surface(
                            color = if (isPicked) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedSpecies = sp }
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                PlantPotIllustration(
                                    style = sp.visualStyle,
                                    potColorHex = sp.potColorHex,
                                    modifier = Modifier.size(38.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(sp.name, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        text = "${sp.difficulty} • полив ${sp.defaultWateringDays} дн. • ${sp.safetyLevel.shortLabel}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { selectedSpecies?.let { onPick(it, customNickname) } },
                enabled = selectedSpecies != null
            ) { Text("Добавить") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Отмена") }
        }
    )
}

@Composable
private fun MovePlantDialog(
    plant: PlantEntity,
    rooms: List<RoomEntity>,
    zones: List<ZoneEntity>,
    onDismiss: () -> Unit,
    onMove: (ZoneEntity, String) -> Unit
) {
    val roomMap = remember(rooms) { rooms.associateBy { it.id } }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Переместить «${plant.nickname}»") },
        text = {
            LazyColumn(
                modifier = Modifier.height(260.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(zones, key = { it.id }) { zone ->
                    val room = roomMap[zone.roomId]
                    val isCurrent = zone.id == plant.zoneId
                    val label = "${room?.name ?: ""} → ${zone.name}"
                    val showChildWarning = room?.isChildSafetyZone == true && plant.safetyLevel != SafetyLevel.SAFE

                    Surface(
                        color = if (isCurrent) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = !isCurrent) { onMove(zone, label) }
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = label + if (isCurrent) " (текущее)" else "",
                                style = MaterialTheme.typography.labelLarge
                            )
                            if (showChildWarning) {
                                Text(
                                    text = "⚠ Детская зона: размещайте высоко",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ToxicRed
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Закрыть") }
        }
    )
}
