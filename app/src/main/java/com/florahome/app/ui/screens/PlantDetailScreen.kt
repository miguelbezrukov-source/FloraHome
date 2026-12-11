package com.florahome.app.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Snooze
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.florahome.app.data.model.CareType
import com.florahome.app.data.model.SafetyLevel
import com.florahome.app.domain.CareCalculator
import com.florahome.app.domain.PhotoStorage
import com.florahome.app.ui.FloraUiState
import com.florahome.app.ui.FloraViewModel
import com.florahome.app.ui.components.PlantPotIllustration
import com.florahome.app.ui.theme.CautionOrange
import com.florahome.app.ui.theme.SafeGreen
import com.florahome.app.ui.theme.ToxicRed

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlantDetailScreen(
    plantId: Long,
    uiState: FloraUiState,
    viewModel: FloraViewModel,
    onDiagnosePlant: (Long) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val plant = remember(uiState.plants, plantId) { uiState.plants.find { it.id == plantId } }
    if (plant == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Растение не найдено")
        }
        return
    }

    val zone = remember(uiState.zones, plant.zoneId) { uiState.zones.find { it.id == plant.zoneId } }
    val room = remember(uiState.rooms, zone?.roomId) { uiState.rooms.find { it.id == zone?.roomId } }
    val plantLogs = remember(uiState.careLogs, plant.id) { uiState.careLogs.filter { it.plantId == plant.id }.take(15) }

    var nickname by remember(plant.id) { mutableStateOf(plant.nickname) }
    var waterDays by remember(plant.id) { mutableStateOf(plant.wateringIntervalDays.toString()) }
    var fertDays by remember(plant.id) { mutableStateOf(plant.fertilizingIntervalDays.toString()) }
    var pruneDays by remember(plant.id) { mutableStateOf(plant.pruningIntervalDays.toString()) }
    var mistDays by remember(plant.id) { mutableStateOf(plant.mistingIntervalDays.toString()) }
    var repotDays by remember(plant.id) { mutableStateOf(plant.repottingIntervalDays.toString()) }
    var lightNote by remember(plant.id) { mutableStateOf(plant.lightNote) }
    var soilNote by remember(plant.id) { mutableStateOf(plant.soilNote) }
    var notes by remember(plant.id) { mutableStateOf(plant.notes) }
    var safetyLevel by remember(plant.id) { mutableStateOf(plant.safetyLevel) }
    var photoPath by remember(plant.id, plant.photoPath) { mutableStateOf(plant.photoPath) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }

    val takePhotoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { ok ->
        val uri = pendingCameraUri
        if (ok && uri != null) {
            val saved = PhotoStorage.savePermanentPhoto(context, uri)
            if (saved != null) {
                photoPath = saved
                viewModel.updatePlant(plant.copy(photoPath = saved))
            }
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val (uri, _) = PhotoStorage.createTempCameraUri(context)
            pendingCameraUri = uri
            takePhotoLauncher.launch(uri)
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            val saved = PhotoStorage.savePermanentPhoto(context, uri)
            if (saved != null) {
                photoPath = saved
                viewModel.updatePlant(plant.copy(photoPath = saved))
            }
        }
    }

    val photoBitmap = remember(photoPath) { PhotoStorage.loadBitmapFromPath(photoPath) }
    val schedules = remember(plant, uiState.settings) {
        CareCalculator.allCareInfos(plant, uiState.settings)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(plant.nickname) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад")
                    }
                },
                actions = {
                    IconButton(onClick = { showDeleteConfirm = true }) {
                        Icon(Icons.Default.Delete, contentDescription = "Удалить", tint = ToxicRed)
                    }
                    IconButton(onClick = {
                        viewModel.updatePlant(
                            plant.copy(
                                nickname = nickname.ifBlank { plant.nickname },
                                photoPath = photoPath,
                                wateringIntervalDays = waterDays.toIntOrNull()?.coerceIn(0, 120) ?: plant.wateringIntervalDays,
                                fertilizingIntervalDays = fertDays.toIntOrNull()?.coerceIn(0, 365) ?: 0,
                                pruningIntervalDays = pruneDays.toIntOrNull()?.coerceIn(0, 730) ?: 0,
                                mistingIntervalDays = mistDays.toIntOrNull()?.coerceIn(0, 60) ?: 0,
                                repottingIntervalDays = repotDays.toIntOrNull()?.coerceIn(0, 1460) ?: 0,
                                lightNote = lightNote.trim(),
                                soilNote = soilNote.trim(),
                                notes = notes.trim(),
                                safetyLevel = safetyLevel
                            )
                        )
                        onBack()
                    }) {
                        Icon(Icons.Default.Save, contentDescription = "Сохранить")
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Hero card with real photo option
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        if (photoBitmap != null) {
                            Image(
                                bitmap = photoBitmap.asImageBitmap(),
                                contentDescription = plant.nickname,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(190.dp)
                                    .clip(RoundedCornerShape(16.dp))
                            )
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (photoBitmap == null) {
                                Box(
                                    modifier = Modifier
                                        .size(82.dp)
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant),
                                    contentAlignment = Alignment.Center
                                ) {
                                    PlantPotIllustration(
                                        style = plant.visualStyle,
                                        potColorHex = plant.potColorHex,
                                        modifier = Modifier.size(76.dp)
                                    )
                                }
                                Spacer(Modifier.width(14.dp))
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(plant.speciesName, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "${room?.name ?: ""} → ${zone?.name ?: ""}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "Последний полив: ${CareCalculator.formatTimestampRu(plant.lastWateredAt)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                val safetyColor = when (safetyLevel) {
                                    SafetyLevel.SAFE -> SafeGreen
                                    SafetyLevel.CAUTION_THORNS -> CautionOrange
                                    SafetyLevel.TOXIC -> ToxicRed
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = if (safetyLevel == SafetyLevel.SAFE) Icons.Default.Shield else Icons.Default.Warning,
                                        contentDescription = null,
                                        tint = safetyColor,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(safetyLevel.titleRu, style = MaterialTheme.typography.labelSmall, color = safetyColor)
                                }
                            }
                        }

                        // Photo & leaf diagnosis buttons
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = {
                                    val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
                                    if (granted) {
                                        val (uri, _) = PhotoStorage.createTempCameraUri(context)
                                        pendingCameraUri = uri
                                        takePhotoLauncher.launch(uri)
                                    } else {
                                        cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (photoBitmap == null) "Фото" else "Новое")
                            }
                            OutlinedButton(
                                onClick = { galleryLauncher.launch("image/*") },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Галерея")
                            }
                        }
                        FilledTonalButton(
                            onClick = { onDiagnosePlant(plant.id) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Диагностировать проблему по фото листа")
                        }
                    }
                }
            }

            // Active diagnosed health issue card (if present)
            if (plant.activeIssueTitle != null) {
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = ToxicRed.copy(alpha = 0.10f))
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Отмеченная проблема: ${plant.activeIssueTitle}",
                                style = MaterialTheme.typography.titleMedium,
                                color = ToxicRed
                            )
                            if (!plant.activeIssueAdvice.isNullOrBlank()) {
                                Text(plant.activeIssueAdvice, style = MaterialTheme.typography.bodyMedium)
                            }
                            Button(
                                onClick = { viewModel.clearPlantIssue(plant) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Проблема решена ✓")
                            }
                        }
                    }
                }
            }

            // Botanical reference guide for this plant
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("О растении и уходе", style = MaterialTheme.typography.titleMedium)
                        if (plant.description.isNotBlank()) {
                            Text(plant.description, style = MaterialTheme.typography.bodyMedium)
                        }
                        DetailInfoRow("Сложность", plant.difficulty)
                        DetailInfoRow("Температура", plant.temperatureNote)
                        DetailInfoRow("Влажность", plant.humidityNote)
                        DetailInfoRow("Освещение", plant.lightNote)
                        DetailInfoRow("Грунт", plant.soilNote)
                        if (plant.commonIssues.isNotBlank()) {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text("Подсказка по проблемам", style = MaterialTheme.typography.labelLarge)
                                    Spacer(Modifier.height(2.dp))
                                    Text(plant.commonIssues, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }

            // Quick actions for every active care schedule
            item {
                Text("График ухода", style = MaterialTheme.typography.titleMedium)
            }
            items(schedules, key = { it.careType.name }) { info ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(info.careType.titleRu, style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "${CareCalculator.formatDueShortRu(info)} • интервал ${info.effectiveIntervalDays} дн.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { viewModel.snoozeCare(plant, info.careType, days = 1) }) {
                            Icon(Icons.Default.Snooze, contentDescription = "Отложить на 1 день")
                        }
                        FilledTonalButton(onClick = { viewModel.requestCareAction(plant, info.careType) }) {
                            if (info.careType == CareType.WATER) {
                                Icon(Icons.Default.WaterDrop, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                            }
                            Text(info.careType.actionVerbRu)
                        }
                    }
                }
            }

            // Editable intervals & personal notes
            item {
                Text("Настройка интервалов (дн., 0 = выкл)", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = nickname,
                        onValueChange = { nickname = it },
                        label = { Text("Название горшка") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = waterDays,
                            onValueChange = { waterDays = it.filter(Char::isDigit) },
                            label = { Text("Полив (лето)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = fertDays,
                            onValueChange = { fertDays = it.filter(Char::isDigit) },
                            label = { Text("Подкормка") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = pruneDays,
                            onValueChange = { pruneDays = it.filter(Char::isDigit) },
                            label = { Text("Подрезка") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = mistDays,
                            onValueChange = { mistDays = it.filter(Char::isDigit) },
                            label = { Text("Опрыскивание") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = repotDays,
                            onValueChange = { repotDays = it.filter(Char::isDigit) },
                            label = { Text("Пересадка") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Text("Безопасность", style = MaterialTheme.typography.labelLarge)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(SafetyLevel.entries) { sf ->
                            FilterChip(selected = safetyLevel == sf, onClick = { safetyLevel = sf }, label = { Text(sf.shortLabel) })
                        }
                    }
                    OutlinedTextField(
                        value = lightNote,
                        onValueChange = { lightNote = it },
                        label = { Text("Освещение") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = soilNote,
                        onValueChange = { soilNote = it },
                        label = { Text("Грунт") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Личные заметки") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Plant care history
            item {
                Text("История ухода (${plantLogs.size})", style = MaterialTheme.typography.titleMedium)
            }
            if (plantLogs.isEmpty()) {
                item {
                    Text(
                        text = "Пока нет записей в журнале для этого растения.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                items(plantLogs, key = { it.id }) { log ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = log.careType.titleRu + if (log.note.isNotBlank()) " (${log.note})" else "",
                                style = MaterialTheme.typography.labelLarge
                            )
                            Text(
                                text = CareCalculator.formatTimestampRu(log.performedAt),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Удалить растение?") },
            text = { Text("«${plant.nickname}» будет удалено с подоконника.") },
            confirmButton = {
                Button(onClick = {
                    viewModel.deletePlant(plant)
                    showDeleteConfirm = false
                    onBack()
                }) { Text("Удалить") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Отмена") }
            }
        )
    }
}

@Composable
private fun DetailInfoRow(label: String, value: String) {
    if (value.isBlank()) return
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(104.dp)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f)
        )
    }
}
