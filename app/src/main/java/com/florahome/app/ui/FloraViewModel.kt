package com.florahome.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.florahome.app.FloraHomeApp
import com.florahome.app.data.db.CareLogEntity
import com.florahome.app.data.db.CatalogSpeciesEntity
import com.florahome.app.data.db.PlantEntity
import com.florahome.app.data.db.RoomEntity
import com.florahome.app.data.db.ZoneEntity
import com.florahome.app.data.model.CareType
import com.florahome.app.data.model.LightLevel
import com.florahome.app.data.model.ZoneType
import com.florahome.app.data.preferences.AppSettings
import com.florahome.app.domain.CareCalculator
import com.florahome.app.domain.CareTaskItem
import com.florahome.app.domain.VacationPlantItem
import com.florahome.app.notifications.NotificationHelper
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class DoubleWateringWarning(
    val plant: PlantEntity,
    val minutesAgo: Long,
    val lastWateredText: String
)

data class FloraUiState(
    val rooms: List<RoomEntity> = emptyList(),
    val zones: List<ZoneEntity> = emptyList(),
    val plants: List<PlantEntity> = emptyList(),
    val catalog: List<CatalogSpeciesEntity> = emptyList(),
    val careLogs: List<CareLogEntity> = emptyList(),
    val settings: AppSettings = AppSettings(),
    val careTasks: List<CareTaskItem> = emptyList(),
    val vacationChecklist: List<VacationPlantItem> = emptyList(),
    val isWinterActive: Boolean = false
)

class FloraViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as FloraHomeApp
    private val repo = app.repository

    private val _selectedRoomId = MutableStateFlow<Long?>(null)
    val selectedRoomId: StateFlow<Long?> = _selectedRoomId.asStateFlow()

    private val _selectedZoneId = MutableStateFlow<Long?>(null)
    val selectedZoneId: StateFlow<Long?> = _selectedZoneId.asStateFlow()

    private val _doubleWaterWarning = MutableStateFlow<DoubleWateringWarning?>(null)
    val doubleWaterWarning: StateFlow<DoubleWateringWarning?> = _doubleWaterWarning.asStateFlow()

    private val _recentlyWateredPlantId = MutableStateFlow<Long?>(null)
    val recentlyWateredPlantId: StateFlow<Long?> = _recentlyWateredPlantId.asStateFlow()

    private val _snackbarMessage = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val snackbarMessage = _snackbarMessage.asSharedFlow()

    private val baseDataFlow = combine(
        repo.roomsFlow,
        repo.zonesFlow,
        repo.plantsFlow,
        repo.catalogFlow,
        repo.careLogsFlow
    ) { rooms, zones, plants, catalog, logs ->
        FloraUiState(
            rooms = rooms,
            zones = zones,
            plants = plants,
            catalog = catalog,
            careLogs = logs
        )
    }

    val uiState: StateFlow<FloraUiState> = combine(
        baseDataFlow,
        repo.settingsFlow
    ) { base, settings ->
        val tasks = CareCalculator.buildCareTasks(
            rooms = base.rooms,
            zones = base.zones,
            plants = base.plants,
            settings = settings,
            includeUpcomingDays = 1
        )
        val vacationItems = CareCalculator.buildVacationChecklist(
            rooms = base.rooms,
            zones = base.zones,
            plants = base.plants,
            settings = settings
        )
        base.copy(
            settings = settings,
            careTasks = tasks,
            vacationChecklist = vacationItems,
            isWinterActive = CareCalculator.isWinterActive(settings)
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = FloraUiState()
    )

    init {
        viewModelScope.launch {
            repo.ensureSeeded()
        }
    }

    fun selectRoom(roomId: Long, zoneId: Long? = null) {
        _selectedRoomId.value = roomId
        if (zoneId != null) {
            _selectedZoneId.value = zoneId
        } else {
            val firstZone = uiState.value.zones.firstOrNull { it.roomId == roomId }
            _selectedZoneId.value = firstZone?.id
        }
    }

    fun selectZone(zoneId: Long) {
        _selectedZoneId.value = zoneId
    }

    fun addRoom(name: String, isChildSafetyZone: Boolean) {
        if (name.isBlank()) return
        viewModelScope.launch {
            val newId = repo.addRoom(name, isChildSafetyZone)
            _selectedRoomId.value = newId
            _snackbarMessage.tryEmit("Комната «$name» добавлена")
        }
    }

    fun updateRoom(room: RoomEntity) {
        viewModelScope.launch {
            repo.updateRoom(room)
            _snackbarMessage.tryEmit("Комната «${room.name}» обновлена")
        }
    }

    fun deleteRoom(room: RoomEntity) {
        viewModelScope.launch {
            repo.deleteRoom(room)
            if (_selectedRoomId.value == room.id) {
                _selectedRoomId.value = null
                _selectedZoneId.value = null
            }
            _snackbarMessage.tryEmit("Комната «${room.name}» удалена")
        }
    }

    fun addZone(roomId: Long, name: String, type: ZoneType, lightLevel: LightLevel) {
        if (name.isBlank()) return
        viewModelScope.launch {
            val zoneId = repo.addZone(roomId, name, type, lightLevel)
            _selectedZoneId.value = zoneId
            _snackbarMessage.tryEmit("Зона «$name» добавлена")
        }
    }

    fun updateZone(zone: ZoneEntity) {
        viewModelScope.launch {
            repo.updateZone(zone)
        }
    }

    fun deleteZone(zone: ZoneEntity) {
        viewModelScope.launch {
            repo.deleteZone(zone)
            if (_selectedZoneId.value == zone.id) {
                _selectedZoneId.value = null
            }
            _snackbarMessage.tryEmit("Зона «${zone.name}» удалена")
        }
    }

    fun toggleZoneLock(zone: ZoneEntity) {
        viewModelScope.launch {
            val nextLocked = !zone.isLocked
            repo.updateZone(zone.copy(isLocked = nextLocked))
            _snackbarMessage.tryEmit(
                if (nextLocked) "Зона «${zone.name}» зафиксирована"
                else "Режим расстановки: можно двигать горшки"
            )
        }
    }

    fun addPlantFromCatalog(
        species: CatalogSpeciesEntity,
        zoneId: Long,
        nickname: String? = null,
        photoPath: String? = null
    ) {
        viewModelScope.launch {
            repo.addPlantFromSpecies(species, zoneId, nickname, photoPath)
            _snackbarMessage.tryEmit("Растение «${nickname?.takeIf { it.isNotBlank() } ?: species.name}» добавлено")
        }
    }

    fun saveCustomSpecies(species: CatalogSpeciesEntity) {
        viewModelScope.launch {
            repo.saveCatalogSpecies(species.copy(isCustom = true))
            _snackbarMessage.tryEmit("Вид «${species.name}» сохранён в каталог")
        }
    }

    fun updatePlant(plant: PlantEntity) {
        viewModelScope.launch {
            repo.updatePlant(plant)
        }
    }

    fun setPlantIssue(plant: PlantEntity, title: String, advice: String, photoPath: String?) {
        viewModelScope.launch {
            repo.updatePlant(
                plant.copy(
                    activeIssueTitle = title,
                    activeIssueAdvice = advice,
                    activeIssuePhotoPath = photoPath ?: plant.activeIssuePhotoPath
                )
            )
            _snackbarMessage.tryEmit("Проблема отмечена на карточке «${plant.nickname}»")
        }
    }

    fun clearPlantIssue(plant: PlantEntity) {
        viewModelScope.launch {
            repo.updatePlant(
                plant.copy(
                    activeIssueTitle = null,
                    activeIssueAdvice = null,
                    activeIssuePhotoPath = null
                )
            )
            _snackbarMessage.tryEmit("Проблема на «${plant.nickname}» отмечена как решённая ✓")
        }
    }

    fun deletePlant(plant: PlantEntity) {
        viewModelScope.launch {
            repo.deletePlant(plant)
            _snackbarMessage.tryEmit("Растение «${plant.nickname}» удалено")
        }
    }

    fun movePlantToZone(plant: PlantEntity, targetZoneId: Long, targetLabel: String) {
        viewModelScope.launch {
            repo.movePlantToZone(plant.id, targetZoneId)
            _snackbarMessage.tryEmit("«${plant.nickname}» перемещено → $targetLabel")
        }
    }

    fun requestCareAction(plant: PlantEntity, careType: CareType, force: Boolean = false) {
        if (careType == CareType.WATER && !force) {
            val settings = uiState.value.settings
            val minutesAgo = CareCalculator.checkDoubleWateringGuard(plant, settings)
            if (minutesAgo != null) {
                _doubleWaterWarning.value = DoubleWateringWarning(
                    plant = plant,
                    minutesAgo = minutesAgo,
                    lastWateredText = CareCalculator.formatTimestampRu(plant.lastWateredAt)
                )
                return
            }
        }
        viewModelScope.launch {
            repo.performCare(plant.id, careType)
            if (careType == CareType.WATER) {
                _recentlyWateredPlantId.value = plant.id
                launch {
                    delay(1400)
                    if (_recentlyWateredPlantId.value == plant.id) {
                        _recentlyWateredPlantId.value = null
                    }
                }
            }
            _snackbarMessage.tryEmit("${careType.titleRu}: «${plant.nickname}» выполнено ✓")
        }
    }

    fun dismissDoubleWaterWarning() {
        _doubleWaterWarning.value = null
    }

    fun confirmDoubleWatering() {
        val warning = _doubleWaterWarning.value ?: return
        _doubleWaterWarning.value = null
        requestCareAction(warning.plant, CareType.WATER, force = true)
    }

    fun snoozeCare(plant: PlantEntity, careType: CareType, days: Int = 1) {
        viewModelScope.launch {
            repo.snoozeCare(plant.id, careType, days)
            _snackbarMessage.tryEmit("Отложено на $days дн.: «${plant.nickname}»")
        }
    }

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        viewModelScope.launch {
            repo.updateSettings(transform)
        }
    }

    fun triggerTestNotification() {
        val state = uiState.value
        val tasks = CareCalculator.buildCareTasks(
            rooms = state.rooms,
            zones = state.zones,
            plants = state.plants,
            settings = state.settings,
            includeUpcomingDays = 7
        )
        if (tasks.isEmpty()) {
            _snackbarMessage.tryEmit("Нет растений для уведомления")
            return
        }
        NotificationHelper.showCareNotifications(
            context = app,
            tasks = tasks.map {
                // Force show as due today for preview
                it.copy(schedule = it.schedule.copy(urgency = com.florahome.app.domain.CareUrgency.DUE_TODAY))
            },
            groupNotifications = state.settings.groupNotifications
        )
        _snackbarMessage.tryEmit("Тестовое уведомление отправлено")
    }

    suspend fun exportBackupJson(): String = repo.backupManager.exportToJson()

    fun importBackupJson(rawJson: String) {
        viewModelScope.launch {
            val result = repo.backupManager.importFromJson(rawJson)
            result.onSuccess { count ->
                _selectedRoomId.value = null
                _selectedZoneId.value = null
                _snackbarMessage.tryEmit("Резервная копия восстановлена ($count раст.)")
            }.onFailure { err ->
                _snackbarMessage.tryEmit("Ошибка импорта JSON: ${err.localizedMessage ?: "неверный формат"}")
            }
        }
    }
}
