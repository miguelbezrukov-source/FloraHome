package com.florahome.app.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.florahome.app.data.db.CatalogSpeciesEntity
import com.florahome.app.domain.LeafSymptom
import com.florahome.app.domain.PhotoStorage
import com.florahome.app.domain.PlantDiagnosisResult
import com.florahome.app.domain.PlantHealthDiagnoser
import com.florahome.app.domain.PlantRecognitionResult
import com.florahome.app.domain.PlantRecognizer
import com.florahome.app.ui.FloraUiState
import com.florahome.app.ui.FloraViewModel
import com.florahome.app.ui.components.GlassCard
import com.florahome.app.ui.components.GlassPillBadge
import com.florahome.app.ui.theme.CautionOrange
import com.florahome.app.ui.theme.SafeGreen
import kotlinx.coroutines.launch

@Composable
fun CameraHubScreen(
    uiState: FloraUiState,
    viewModel: FloraViewModel,
    initialPlantIdForDiagnosis: Long? = null,
    onDoneAddingPlant: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    // 0 = Диагностика проблемы, 1 = Определить вид
    var mode by remember(initialPlantIdForDiagnosis) {
        mutableIntStateOf(if (initialPlantIdForDiagnosis != null) 0 else 0)
    }

    var selectedPlantId by remember(initialPlantIdForDiagnosis, uiState.plants) {
        mutableStateOf(initialPlantIdForDiagnosis ?: uiState.plants.firstOrNull()?.id)
    }
    var selectedSymptom by remember { mutableStateOf(LeafSymptom.AUTO) }
    var isProcessing by remember { mutableStateOf(false) }

    var diagnosisResult by remember { mutableStateOf<PlantDiagnosisResult?>(null) }
    var recognitionResult by remember { mutableStateOf<PlantRecognitionResult?>(null) }
    var selectedCandidateIdx by remember { mutableIntStateOf(0) }
    var selectedTargetZoneId by remember(uiState.zones) { mutableStateOf(uiState.zones.firstOrNull()?.id) }
    var customNickname by remember { mutableStateOf("") }

    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }

    fun processImageUri(uri: Uri) {
        isProcessing = true
        scope.launch {
            if (mode == 0) {
                val targetPlant = uiState.plants.find { it.id == selectedPlantId }
                diagnosisResult = PlantHealthDiagnoser.diagnose(
                    context = context,
                    imageUri = uri,
                    plantName = targetPlant?.nickname,
                    symptomHint = selectedSymptom,
                    geminiApiKey = uiState.settings.geminiApiKey
                )
            } else {
                val res = PlantRecognizer.recognize(
                    context = context,
                    imageUri = uri,
                    catalog = uiState.catalog,
                    plantNetApiKey = uiState.settings.plantNetApiKey
                )
                recognitionResult = res
                selectedCandidateIdx = 0
                customNickname = res.candidates.firstOrNull()?.detectedName?.substringBefore(" (") ?: ""
            }
            isProcessing = false
        }
    }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { ok ->
        val uri = pendingCameraUri
        if (ok && uri != null) processImageUri(uri)
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val (uri, _) = PhotoStorage.createTempCameraUri(context)
            pendingCameraUri = uri
            takePictureLauncher.launch(uri)
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) processImageUri(uri)
    }

    fun openCamera() {
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            val (uri, _) = PhotoStorage.createTempCameraUri(context)
            pendingCameraUri = uri
            takePictureLauncher.launch(uri)
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    val roomMap = remember(uiState.rooms) { uiState.rooms.associateBy { it.id } }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = if (mode == 0) "Диагностика по фото" else "Определение растения",
                style = MaterialTheme.typography.headlineMedium
            )
        }

        // Frosted glass mode switcher
        item {
            GlassCard(cornerRadius = 50.dp, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp)
                ) {
                    listOf("Диагностика" to Icons.Default.LocalHospital, "Определить вид" to Icons.Default.Search)
                        .forEachIndexed { idx, (label, icon) ->
                            val active = mode == idx
                            Surface(
                                color = if (active) MaterialTheme.colorScheme.surface else Color.Transparent,
                                shape = RoundedCornerShape(50),
                                shadowElevation = if (active) 2.dp else 0.dp,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(50))
                                    .clickable { mode = idx }
                            ) {
                                Row(
                                    modifier = Modifier.padding(vertical = 10.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                        )
                                    )
                                }
                            }
                        }
                }
            }
        }

        // Mode 0: Plant selector & symptom chips
        if (mode == 0) {
            if (uiState.plants.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Какое растение проверяем?", style = MaterialTheme.typography.labelLarge)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(uiState.plants, key = { it.id }) { p ->
                                FilterChip(
                                    selected = selectedPlantId == p.id,
                                    onClick = { selectedPlantId = p.id },
                                    label = { Text(p.nickname) }
                                )
                            }
                        }
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Уточнить симптом (необязательно)", style = MaterialTheme.typography.labelLarge)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(LeafSymptom.entries) { sym ->
                            FilterChip(
                                selected = selectedSymptom == sym,
                                onClick = { selectedSymptom = sym },
                                label = { Text(sym.titleRu) }
                            )
                        }
                    }
                }
            }
        }

        // Capture / Gallery Action Card
        item {
            GlassCard(cornerRadius = 24.dp, modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (isProcessing) {
                        CircularProgressIndicator()
                        Text("Анализируем снимок...", style = MaterialTheme.typography.bodyMedium)
                    } else {
                        Text(
                            text = if (mode == 0) "Сфотографируйте проблемный лист крупным планом при хорошем свете"
                            else "Сфотографируйте растение целиком — определим вид и подберём уход",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(onClick = { openCamera() }, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Камера")
                            }
                            OutlinedButton(onClick = { galleryLauncher.launch("image/*") }, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Галерея")
                            }
                        }
                    }
                }
            }
        }

        // Diagnosis Result Showcase (matches Screen 3 of approved mockup!)
        if (mode == 0 && diagnosisResult != null) {
            val res = diagnosisResult!!
            val bmp = PhotoStorage.loadBitmapFromPath(res.photoPath)

            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(26.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    if (bmp != null) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "Фото листа",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(270.dp)
                        )
                        // Subtle scanning corner reticle
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(270.dp)
                        ) {
                            val pad = 42.dp.toPx()
                            val len = 28.dp.toPx()
                            val stroke = 3.dp.toPx()
                            val col = Color.White.copy(alpha = 0.82f)
                            // Top-left
                            drawLine(col, Offset(pad, pad), Offset(pad + len, pad), stroke, StrokeCap.Round)
                            drawLine(col, Offset(pad, pad), Offset(pad, pad + len), stroke, StrokeCap.Round)
                            // Top-right
                            drawLine(col, Offset(size.width - pad, pad), Offset(size.width - pad - len, pad), stroke, StrokeCap.Round)
                            drawLine(col, Offset(size.width - pad, pad), Offset(size.width - pad, pad + len), stroke, StrokeCap.Round)
                            // Bottom-left
                            drawLine(col, Offset(pad, size.height - pad), Offset(pad + len, size.height - pad), stroke, StrokeCap.Round)
                            drawLine(col, Offset(pad, size.height - pad), Offset(pad, size.height - pad - len), stroke, StrokeCap.Round)
                            // Bottom-right
                            drawLine(col, Offset(size.width - pad, size.height - pad), Offset(size.width - pad - len, size.height - pad), stroke, StrokeCap.Round)
                            drawLine(col, Offset(size.width - pad, size.height - pad), Offset(size.width - pad, size.height - pad - len), stroke, StrokeCap.Round)
                        }
                    }
                }
            }

            item {
                GlassCard(cornerRadius = 24.dp, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            GlassPillBadge(
                                text = res.issueTitle,
                                containerColor = if (res.isHealthy) SafeGreen.copy(alpha = 0.16f) else CautionOrange.copy(alpha = 0.18f),
                                contentColor = if (res.isHealthy) SafeGreen else CautionOrange,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "${res.confidencePercent}%",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Text(
                            text = res.summary,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        res.steps.forEachIndexed { idx, step ->
                            Text(
                                text = "${idx + 1}. $step",
                                style = MaterialTheme.typography.bodyLarge
                            )
                        }

                        val targetPlant = uiState.plants.find { it.id == selectedPlantId }
                        if (!res.isHealthy && targetPlant != null) {
                            Button(
                                onClick = {
                                    viewModel.setPlantIssue(
                                        plant = targetPlant,
                                        title = res.issueTitle,
                                        advice = res.steps.joinToString("\n• ", prefix = "• "),
                                        photoPath = res.photoPath.takeIf { it.isNotBlank() }
                                    )
                                },
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Отметить проблему на карточке «${targetPlant.nickname}»")
                            }
                        } else if (res.isHealthy) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = SafeGreen, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Растение выглядит здоровым", color = SafeGreen, style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }
        }

        // Species Identification Result Showcase
        if (mode == 1 && recognitionResult != null) {
            val res = recognitionResult!!
            val bmp = PhotoStorage.loadBitmapFromPath(res.photoPath)

            item {
                GlassCard(cornerRadius = 24.dp, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (bmp != null) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(170.dp)
                                    .clip(RoundedCornerShape(16.dp))
                            )
                        }
                        Text(res.statusNote, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

                        res.candidates.forEachIndexed { idx, cand ->
                            val picked = idx == selectedCandidateIdx
                            Surface(
                                color = if (picked) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                shape = RoundedCornerShape(14.dp),
                                border = if (picked) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        selectedCandidateIdx = idx
                                        customNickname = cand.detectedName.substringBefore(" (")
                                    }
                            ) {
                                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(cand.detectedName, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text("${cand.source.labelRu} • ${cand.reason}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Text("${cand.confidencePercent}%", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }

                        OutlinedTextField(
                            value = customNickname,
                            onValueChange = { customNickname = it },
                            label = { Text("Название горшка") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Text("Куда поставить:", style = MaterialTheme.typography.labelLarge)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(uiState.zones, key = { it.id }) { z ->
                                val roomName = roomMap[z.roomId]?.name ?: ""
                                FilterChip(
                                    selected = selectedTargetZoneId == z.id,
                                    onClick = { selectedTargetZoneId = z.id },
                                    label = { Text("$roomName → ${z.name}") }
                                )
                            }
                        }

                        val pickedCand = res.candidates.getOrNull(selectedCandidateIdx)
                        Button(
                            onClick = {
                                val zoneId = selectedTargetZoneId ?: return@Button
                                val sp = pickedCand?.species ?: CatalogSpeciesEntity(
                                    name = pickedCand?.detectedName ?: customNickname.ifBlank { "Комнатное растение" },
                                    latinName = pickedCand?.latinName ?: "",
                                    description = "Добавлено по фото с камеры"
                                )
                                viewModel.addPlantFromCatalog(
                                    species = sp,
                                    zoneId = zoneId,
                                    nickname = customNickname,
                                    photoPath = res.photoPath.takeIf { it.isNotBlank() }
                                )
                                recognitionResult = null
                                onDoneAddingPlant()
                            },
                            enabled = pickedCand != null && selectedTargetZoneId != null,
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Добавить растение с фото")
                        }
                    }
                }
            }
        }
    }
}
