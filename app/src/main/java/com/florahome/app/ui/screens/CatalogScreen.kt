package com.florahome.app.ui.screens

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.florahome.app.data.db.CatalogSpeciesEntity
import com.florahome.app.data.db.ZoneEntity
import com.florahome.app.data.model.CareType
import com.florahome.app.data.model.PlantCategory
import com.florahome.app.data.model.PlantVisualStyle
import com.florahome.app.data.model.SafetyLevel
import com.florahome.app.domain.CareCalculator
import com.florahome.app.ui.FloraUiState
import com.florahome.app.ui.FloraViewModel
import com.florahome.app.ui.components.PlantPotIllustration
import com.florahome.app.ui.theme.CautionOrange
import com.florahome.app.ui.theme.SafeGreen
import com.florahome.app.ui.theme.ToxicRed

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CatalogScreen(
    uiState: FloraUiState,
    viewModel: FloraViewModel,
    onOpenPlantDetail: (Long) -> Unit
) {
    var modeIndex by remember { mutableIntStateOf(0) }
    var query by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<PlantCategory?>(null) }
    var selectedRoomFilterId by remember { mutableStateOf<Long?>(null) }
    var onlySafe by remember { mutableStateOf(false) }

    var showCreateSpeciesDialog by remember { mutableStateOf(false) }
    var inspectingSpecies by remember { mutableStateOf<CatalogSpeciesEntity?>(null) }
    var addingSpecies by remember { mutableStateOf<CatalogSpeciesEntity?>(null) }

    val zoneMap = remember(uiState.zones) { uiState.zones.associateBy { it.id } }
    val roomMap = remember(uiState.rooms) { uiState.rooms.associateBy { it.id } }

    Scaffold(
        floatingActionButton = {
            if (modeIndex == 0) {
                FloatingActionButton(
                    onClick = { showCreateSpeciesDialog = true },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Создать свой вид")
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Text("Каталог растений", style = MaterialTheme.typography.headlineMedium)
            }

            item {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = modeIndex == 0,
                        onClick = { modeIndex = 0 },
                        shape = SegmentedButtonDefaults.itemShape(0, 2)
                    ) { Text("Справочник (${uiState.catalog.size})") }
                    SegmentedButton(
                        selected = modeIndex == 1,
                        onClick = { modeIndex = 1 },
                        shape = SegmentedButtonDefaults.itemShape(1, 2)
                    ) { Text("Мои растения (${uiState.plants.size})") }
                }
            }

            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    placeholder = { Text("Поиск по названию или виду...") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    item {
                        FilterChip(
                            selected = selectedCategory == null,
                            onClick = { selectedCategory = null },
                            label = { Text("Все виды") }
                        )
                    }
                    items(PlantCategory.entries) { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
                            label = { Text(cat.titleRu) }
                        )
                    }
                }
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    item {
                        FilterChip(
                            selected = onlySafe,
                            onClick = { onlySafe = !onlySafe },
                            label = { Text("Безопасно для детей/животных") },
                            leadingIcon = { Icon(Icons.Default.Shield, contentDescription = null, modifier = Modifier.size(16.dp)) }
                        )
                    }
                    if (modeIndex == 1) {
                        item {
                            FilterChip(
                                selected = selectedRoomFilterId == null,
                                onClick = { selectedRoomFilterId = null },
                                label = { Text("Все комнаты") }
                            )
                        }
                        items(uiState.rooms, key = { it.id }) { room ->
                            FilterChip(
                                selected = selectedRoomFilterId == room.id,
                                onClick = { selectedRoomFilterId = if (selectedRoomFilterId == room.id) null else room.id },
                                label = { Text(room.name) }
                            )
                        }
                    }
                }
            }

            if (modeIndex == 0) {
                val filteredCatalog = uiState.catalog.filter { sp ->
                    val q = query.isBlank() ||
                        sp.name.contains(query, ignoreCase = true) ||
                        sp.latinName.contains(query, ignoreCase = true) ||
                        sp.category.titleRu.contains(query, ignoreCase = true)
                    val c = selectedCategory == null || sp.category == selectedCategory
                    val s = !onlySafe || sp.safetyLevel == SafetyLevel.SAFE
                    q && c && s
                }
                val grouped = filteredCatalog.groupBy { it.category }

                grouped.forEach { (category, list) ->
                    item(key = "cat_${category.name}") {
                        Text(
                            text = category.titleRu,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(top = 6.dp)
                        )
                    }
                    items(list, key = { it.id }) { sp ->
                        CatalogSpeciesCard(
                            species = sp,
                            onOpenInfo = { inspectingSpecies = sp },
                            onAddToRoom = { addingSpecies = sp }
                        )
                    }
                }
            } else {
                val filteredPlants = uiState.plants.filter { p ->
                    val zone = zoneMap[p.zoneId]
                    val q = query.isBlank() ||
                        p.nickname.contains(query, ignoreCase = true) ||
                        p.speciesName.contains(query, ignoreCase = true)
                    val c = selectedCategory == null || p.category == selectedCategory
                    val s = !onlySafe || p.safetyLevel == SafetyLevel.SAFE
                    val r = selectedRoomFilterId == null || zone?.roomId == selectedRoomFilterId
                    q && c && s && r
                }

                items(filteredPlants, key = { it.id }) { plant ->
                    val zone = zoneMap[plant.zoneId]
                    val room = zone?.let { roomMap[it.roomId] }
                    val waterInfo = CareCalculator.computeCareInfo(plant, CareType.WATER, uiState.settings)

                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenPlantDetail(plant.id) }
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            PlantPotIllustration(
                                style = plant.visualStyle,
                                potColorHex = plant.potColorHex,
                                modifier = Modifier.size(48.dp)
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(plant.nickname, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "${room?.name ?: ""} → ${zone?.name ?: ""}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "Полив: ${CareCalculator.formatDueShortRu(waterInfo)} • ${plant.safetyLevel.shortLabel}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(72.dp)) }
        }
    }

    // Species full botanical guide Bottom Sheet
    inspectingSpecies?.let { sp ->
        ModalBottomSheet(onDismissRequest = { inspectingSpecies = null }) {
            SpeciesGuideBottomSheet(
                species = sp,
                onAdd = {
                    inspectingSpecies = null
                    addingSpecies = sp
                }
            )
        }
    }

    addingSpecies?.let { sp ->
        AddSpeciesToZoneDialog(
            species = sp,
            rooms = uiState.rooms,
            zones = uiState.zones,
            onDismiss = { addingSpecies = null },
            onConfirm = { zoneId, nickname ->
                viewModel.addPlantFromCatalog(sp, zoneId, nickname)
                addingSpecies = null
            }
        )
    }

    if (showCreateSpeciesDialog) {
        CreateCustomSpeciesDialog(
            onDismiss = { showCreateSpeciesDialog = false },
            onSave = { sp ->
                viewModel.saveCustomSpecies(sp)
                showCreateSpeciesDialog = false
            }
        )
    }
}

@Composable
private fun SpeciesGuideBottomSheet(
    species: CatalogSpeciesEntity,
    onAdd: () -> Unit
) {
    val safetyColor = when (species.safetyLevel) {
        SafetyLevel.SAFE -> SafeGreen
        SafetyLevel.CAUTION_THORNS -> CautionOrange
        SafetyLevel.TOXIC -> ToxicRed
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                PlantPotIllustration(
                    style = species.visualStyle,
                    potColorHex = species.potColorHex,
                    modifier = Modifier.size(64.dp)
                )
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(species.name, style = MaterialTheme.typography.titleLarge)
                if (species.latinName.isNotBlank()) {
                    Text(species.latinName, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text(
                    text = "Сложность: ${species.difficulty} • ${species.category.titleRu}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        if (species.description.isNotBlank()) {
            Text(species.description, style = MaterialTheme.typography.bodyLarge)
        }

        HorizontalDivider()

        GuideRow("Полив", "Каждые ${species.defaultWateringDays} дн. (зимой ×${species.winterWateringMultiplier})")
        GuideRow("Освещение", species.lightDescription)
        GuideRow("Температура", species.temperatureRange)
        GuideRow("Влажность", species.humidityLevel)
        GuideRow("Грунт", species.soilDescription)
        if (species.defaultFertilizingDays > 0) {
            GuideRow("Подкормка", "Раз в ${species.defaultFertilizingDays} дн. в период роста")
        }

        Surface(
            color = safetyColor.copy(alpha = 0.12f),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (species.safetyLevel == SafetyLevel.SAFE) Icons.Default.Shield else Icons.Default.Warning,
                    contentDescription = null,
                    tint = safetyColor,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(10.dp))
                Text(species.safetyNote.ifBlank { species.safetyLevel.titleRu }, style = MaterialTheme.typography.bodyMedium)
            }
        }

        if (species.commonIssues.isNotBlank()) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text("На что обращать внимание", style = MaterialTheme.typography.labelLarge)
                    Spacer(Modifier.height(4.dp))
                    Text(species.commonIssues, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        Button(onClick = onAdd, modifier = Modifier.fillMaxWidth()) {
            Text("Добавить на подоконник")
        }
    }
}

@Composable
private fun GuideRow(label: String, value: String) {
    if (value.isBlank()) return
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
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

@Composable
private fun CatalogSpeciesCard(
    species: CatalogSpeciesEntity,
    onOpenInfo: () -> Unit,
    onAddToRoom: () -> Unit
) {
    val safetyColor = when (species.safetyLevel) {
        SafetyLevel.SAFE -> SafeGreen
        SafetyLevel.CAUTION_THORNS -> CautionOrange
        SafetyLevel.TOXIC -> ToxicRed
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onOpenInfo() }
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                PlantPotIllustration(
                    style = species.visualStyle,
                    potColorHex = species.potColorHex,
                    modifier = Modifier.size(52.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(species.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    text = "${species.difficulty} • полив ${species.defaultWateringDays} дн.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (species.safetyLevel == SafetyLevel.SAFE) Icons.Default.Shield else Icons.Default.Warning,
                        contentDescription = null,
                        tint = safetyColor,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = species.safetyLevel.shortLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = safetyColor
                    )
                }
            }
            FilledTonalButton(
                onClick = onAddToRoom,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text("+ Добавить")
            }
        }
    }
}

@Composable
private fun AddSpeciesToZoneDialog(
    species: CatalogSpeciesEntity,
    rooms: List<com.florahome.app.data.db.RoomEntity>,
    zones: List<ZoneEntity>,
    onDismiss: () -> Unit,
    onConfirm: (Long, String) -> Unit
) {
    val roomMap = remember(rooms) { rooms.associateBy { it.id } }
    var selectedZoneId by remember { mutableStateOf(zones.firstOrNull()?.id) }
    var nickname by remember { mutableStateOf(species.name.substringBefore(" (")) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Добавить «${species.name}»") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = nickname,
                    onValueChange = { nickname = it },
                    label = { Text("Название растения") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Выберите комнату и подоконник:", style = MaterialTheme.typography.labelLarge)
                LazyColumn(
                    modifier = Modifier.height(190.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(zones, key = { it.id }) { z ->
                        val room = roomMap[z.roomId]
                        val isSelected = z.id == selectedZoneId
                        val warn = room?.isChildSafetyZone == true && species.safetyLevel != SafetyLevel.SAFE
                        Surface(
                            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedZoneId = z.id }
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text("${room?.name ?: ""} → ${z.name}", style = MaterialTheme.typography.labelLarge)
                                if (warn) {
                                    Text(
                                        text = "⚠ Детская комната: разместите вне зоны доступа",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ToxicRed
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
                onClick = { selectedZoneId?.let { onConfirm(it, nickname) } },
                enabled = selectedZoneId != null
            ) { Text("Добавить") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Отмена") }
        }
    )
}

@Composable
private fun CreateCustomSpeciesDialog(
    onDismiss: () -> Unit,
    onSave: (CatalogSpeciesEntity) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(PlantCategory.OTHER) }
    var safety by remember { mutableStateOf(SafetyLevel.SAFE) }
    var waterDays by remember { mutableStateOf("7") }
    var fertDays by remember { mutableStateOf("28") }
    var description by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Своя карточка растения") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Название вида") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Категория", style = MaterialTheme.typography.labelLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(PlantCategory.entries) { cat ->
                        FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat.titleRu) })
                    }
                }
                Text("Безопасность", style = MaterialTheme.typography.labelLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(SafetyLevel.entries) { sf ->
                        FilterChip(selected = safety == sf, onClick = { safety = sf }, label = { Text(sf.shortLabel) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = waterDays,
                        onValueChange = { waterDays = it.filter(Char::isDigit) },
                        label = { Text("Полив (дн.)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = fertDays,
                        onValueChange = { fertDays = it.filter(Char::isDigit) },
                        label = { Text("Подкормка (дн.)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Описание и особенности") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        onSave(
                            CatalogSpeciesEntity(
                                name = name.trim(),
                                category = category,
                                defaultWateringDays = waterDays.toIntOrNull()?.coerceIn(1, 90) ?: 7,
                                defaultFertilizingDays = fertDays.toIntOrNull()?.coerceIn(0, 365) ?: 28,
                                safetyLevel = safety,
                                safetyNote = safety.titleRu,
                                description = description.trim(),
                                careNotes = description.trim(),
                                visualStyle = when (category) {
                                    PlantCategory.ZAMIOCULCAS -> PlantVisualStyle.ZAMIOCULCAS
                                    PlantCategory.SUCCULENTS -> PlantVisualStyle.SUCCULENT
                                    PlantCategory.MONSTERA_AROIDS -> PlantVisualStyle.MONSTERA
                                    PlantCategory.FICUS -> PlantVisualStyle.FICUS
                                    PlantCategory.ORCHIDS -> PlantVisualStyle.ORCHID
                                    PlantCategory.FERNS -> PlantVisualStyle.FERN
                                    PlantCategory.FLOWERING -> PlantVisualStyle.FLOWERING
                                    PlantCategory.OTHER -> PlantVisualStyle.PALM
                                },
                                isCustom = true
                            )
                        )
                    }
                },
                enabled = name.isNotBlank()
            ) { Text("Сохранить") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Отмена") }
        }
    )
}
