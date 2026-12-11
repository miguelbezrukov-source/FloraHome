package com.florahome.app.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.FlightTakeoff
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.florahome.app.data.model.CareType
import com.florahome.app.data.model.SeasonMode
import com.florahome.app.data.model.ThemeMode
import com.florahome.app.domain.CareCalculator
import com.florahome.app.domain.VacationCategory
import com.florahome.app.ui.FloraUiState
import com.florahome.app.ui.FloraViewModel
import com.florahome.app.ui.theme.CautionOrange
import com.florahome.app.ui.theme.SafeGreen
import com.florahome.app.ui.theme.ToxicRed
import com.florahome.app.ui.theme.WaterBlue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    uiState: FloraUiState,
    viewModel: FloraViewModel
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val settings = uiState.settings

    // Notification permission launcher (Android 13+)
    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) viewModel.triggerTestNotification()
    }

    // Export JSON via SAF
    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val json = viewModel.exportBackupJson()
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                    }
                }
            }
        }
    }

    // Import JSON via SAF
    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val raw = withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                }
                if (!raw.isNullOrBlank()) {
                    viewModel.importBackupJson(raw)
                }
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("Сценарии и настройки", style = MaterialTheme.typography.headlineMedium)
        }

        // 1. Season Multiplier
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.WbSunny, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text("Сезонный коэффициент (Зима / Лето)", style = MaterialTheme.typography.titleMedium)
                    }
                    Text(
                        text = if (uiState.isWinterActive) "Сейчас активен зимний режим: интервалы полива автоматически увеличены."
                        else "Сейчас активен летний режим: базовые интервалы полива.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(SeasonMode.entries) { mode ->
                            FilterChip(
                                selected = settings.seasonMode == mode,
                                onClick = { viewModel.updateSettings { it.copy(seasonMode = mode) } },
                                label = { Text(mode.titleRu) }
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Зимний множитель: ×${String.format("%.1f", settings.winterMultiplier)}",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                    Slider(
                        value = settings.winterMultiplier,
                        onValueChange = { v -> viewModel.updateSettings { it.copy(winterMultiplier = (v * 10f).roundToInt() / 10f) } },
                        valueRange = 1.1f..2.0f
                    )
                }
            }
        }

        // 2. Vacation Mode + Smart Pre-departure Checklist
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.FlightTakeoff, contentDescription = null, tint = CautionOrange)
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text("Режим «Отпуск»", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "Приостановка тревожных уведомлений и чек-лист перед выездом",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = settings.vacationEnabled,
                            onCheckedChange = { enabled ->
                                viewModel.updateSettings {
                                    it.copy(
                                        vacationEnabled = enabled,
                                        vacationStartMillis = if (enabled) System.currentTimeMillis() else 0L
                                    )
                                }
                            }
                        )
                    }

                    Text("Длительность поездки: ${settings.vacationDays} дн.", style = MaterialTheme.typography.labelLarge)
                    Slider(
                        value = settings.vacationDays.toFloat(),
                        onValueChange = { days -> viewModel.updateSettings { it.copy(vacationDays = days.roundToInt()) } },
                        valueRange = 2f..30f
                    )

                    Text("Чек-лист подготовки к отъезду:", style = MaterialTheme.typography.labelLarge)
                    uiState.vacationChecklist.forEach { item ->
                        val badgeColor = when (item.category) {
                            VacationCategory.WATER_BEFORE_TRIP -> WaterBlue
                            VacationCategory.NEEDS_HELP_DURING_TRIP -> ToxicRed
                            VacationCategory.SURVIVES_WITHOUT_WATER -> SafeGreen
                        }
                        val badgeTitle = when (item.category) {
                            VacationCategory.WATER_BEFORE_TRIP -> "Полить перед выходом"
                            VacationCategory.NEEDS_HELP_DURING_TRIP -> "Нужен автополив / помощь"
                            VacationCategory.SURVIVES_WITHOUT_WATER -> "Переживёт без полива"
                        }
                        Surface(
                            color = badgeColor.copy(alpha = 0.10f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${item.plant.nickname} (${item.roomName})", style = MaterialTheme.typography.labelLarge)
                                    Text(badgeTitle, style = MaterialTheme.typography.labelSmall, color = badgeColor)
                                    Text(item.advice, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                if (item.category == VacationCategory.WATER_BEFORE_TRIP) {
                                    OutlinedButton(
                                        onClick = { viewModel.requestCareAction(item.plant, CareType.WATER) },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                    ) { Text("Полить") }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. Double-Watering Guard
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Shield, contentDescription = null, tint = SafeGreen)
                        Spacer(Modifier.width(8.dp))
                        Text("Защита от двойного полива", style = MaterialTheme.typography.titleMedium)
                    }
                    Text(
                        text = "Предупреждать, если растение уже поливали недавно (защита, если поливают разные члены семьи):",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(listOf(0, 2, 3, 6)) { hours ->
                            FilterChip(
                                selected = settings.doubleWateringGuardHours == hours,
                                onClick = { viewModel.updateSettings { it.copy(doubleWateringGuardHours = hours) } },
                                label = { Text(if (hours == 0) "Выкл" else "$hours ч.") }
                            )
                        }
                    }
                }
            }
        }

        // 4. Notifications
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Notifications, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text("Уведомления и быстрые действия", style = MaterialTheme.typography.titleMedium)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Локальные push-уведомления", style = MaterialTheme.typography.bodyLarge)
                        Switch(
                            checked = settings.notificationsEnabled,
                            onCheckedChange = { enabled -> viewModel.updateSettings { it.copy(notificationsEnabled = enabled) } }
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Группировать в утреннюю сводку", style = MaterialTheme.typography.bodyLarge)
                        Switch(
                            checked = settings.groupNotifications,
                            onCheckedChange = { grouped -> viewModel.updateSettings { it.copy(groupNotifications = grouped) } }
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                viewModel.triggerTestNotification()
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Проверить уведомление с кнопками действий")
                    }
                }
            }
        }

        // 4b. Camera Plant Recognition & Health Diagnosis (Online + Offline)
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.CameraAlt, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text("Камера и ИИ-диагностика (онлайн + офлайн)", style = MaterialTheme.typography.titleMedium)
                    }
                    Text(
                        text = "Без ключей работает офлайн-подбор и локальная диагностика листьев. Для максимальной онлайн-точности добавьте бесплатные ключи:",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = settings.plantNetApiKey,
                        onValueChange = { key -> viewModel.updateSettings { it.copy(plantNetApiKey = key.trim()) } },
                        label = { Text("Pl@ntNet API-ключ (определение вида)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = settings.geminiApiKey,
                        onValueChange = { key -> viewModel.updateSettings { it.copy(geminiApiKey = key.trim()) } },
                        label = { Text("Gemini API-ключ (диагностика проблем по фото)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // 5. Theme & JSON Backup
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Оформление и резервное копирование", style = MaterialTheme.typography.titleMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(ThemeMode.entries) { tm ->
                            FilterChip(
                                selected = settings.themeMode == tm,
                                onClick = { viewModel.updateSettings { it.copy(themeMode = tm) } },
                                label = { Text(tm.titleRu) }
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = { exportLauncher.launch("florahome_backup.json") },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Экспорт JSON")
                        }
                        OutlinedButton(
                            onClick = { importLauncher.launch(arrayOf("application/json", "*/*")) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Импорт JSON")
                        }
                    }
                }
            }
        }

        // 6. Recent Care Log
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.History, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text("Журнал ухода (${uiState.careLogs.size})", style = MaterialTheme.typography.titleMedium)
                    }
                    if (uiState.careLogs.isEmpty()) {
                        Text(
                            text = "История действий появится после первого полива или подкормки.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        uiState.careLogs.take(10).forEach { log ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${log.plantName} — ${log.careType.titleRu}", style = MaterialTheme.typography.labelLarge)
                                    Text("${log.roomName} → ${log.zoneName}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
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

        item { Spacer(Modifier.height(24.dp)) }
    }
}
