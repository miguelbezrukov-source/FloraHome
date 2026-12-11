package com.florahome.app.data.repository

import android.content.Context
import com.florahome.app.data.backup.BackupManager
import com.florahome.app.data.db.CareLogEntity
import com.florahome.app.data.db.CatalogSpeciesEntity
import com.florahome.app.data.db.FloraDatabase
import com.florahome.app.data.db.PlantEntity
import com.florahome.app.data.db.RoomEntity
import com.florahome.app.data.db.SeedData
import com.florahome.app.data.db.ZoneEntity
import com.florahome.app.data.model.CareType
import com.florahome.app.data.model.LightLevel
import com.florahome.app.data.model.ZoneType
import com.florahome.app.data.preferences.AppPreferences
import com.florahome.app.data.preferences.AppSettings
import com.florahome.app.widget.WidgetRefresher
import kotlinx.coroutines.flow.Flow
import java.util.concurrent.TimeUnit

class FloraRepository(
    private val context: Context,
    private val db: FloraDatabase,
    private val preferences: AppPreferences
) {
    val backupManager = BackupManager(db, preferences)

    val roomsFlow: Flow<List<RoomEntity>> = db.roomDao().observeAll()
    val zonesFlow: Flow<List<ZoneEntity>> = db.zoneDao().observeAll()
    val plantsFlow: Flow<List<PlantEntity>> = db.plantDao().observeAll()
    val catalogFlow: Flow<List<CatalogSpeciesEntity>> = db.catalogDao().observeAll()
    val careLogsFlow: Flow<List<CareLogEntity>> = db.careLogDao().observeRecent(150)
    val settingsFlow: Flow<AppSettings> = preferences.settingsFlow

    suspend fun ensureSeeded() {
        SeedData.populateIfEmpty(db)
    }

    suspend fun getSettings(): AppSettings = preferences.getSettings()

    suspend fun updateSettings(transform: (AppSettings) -> AppSettings) {
        preferences.update(transform)
        WidgetRefresher.refreshAll(context)
    }

    // Rooms
    suspend fun addRoom(name: String, isChildSafetyZone: Boolean): Long {
        val existing = db.roomDao().getAll()
        val roomId = db.roomDao().insert(
            RoomEntity(
                name = name.trim(),
                iconKey = if (isChildSafetyZone) "kids" else "room",
                sortOrder = existing.size,
                isChildSafetyZone = isChildSafetyZone
            )
        )
        // Create default windowsill zone inside new room
        db.zoneDao().insert(
            ZoneEntity(
                roomId = roomId,
                name = "Основной подоконник",
                zoneType = ZoneType.WINDOWSILL,
                lightLevel = LightLevel.BRIGHT_INDIRECT,
                sortOrder = 0
            )
        )
        WidgetRefresher.refreshAll(context)
        return roomId
    }

    suspend fun updateRoom(room: RoomEntity) {
        db.roomDao().update(room)
        WidgetRefresher.refreshAll(context)
    }

    suspend fun deleteRoom(room: RoomEntity) {
        db.roomDao().delete(room)
        WidgetRefresher.refreshAll(context)
    }

    // Zones
    suspend fun addZone(roomId: Long, name: String, type: ZoneType, lightLevel: LightLevel): Long {
        val count = db.zoneDao().getAll().count { it.roomId == roomId }
        val id = db.zoneDao().insert(
            ZoneEntity(
                roomId = roomId,
                name = name.trim(),
                zoneType = type,
                lightLevel = lightLevel,
                sortOrder = count
            )
        )
        WidgetRefresher.refreshAll(context)
        return id
    }

    suspend fun updateZone(zone: ZoneEntity) {
        db.zoneDao().update(zone)
        WidgetRefresher.refreshAll(context)
    }

    suspend fun deleteZone(zone: ZoneEntity) {
        db.zoneDao().delete(zone)
        WidgetRefresher.refreshAll(context)
    }

    // Catalog
    suspend fun saveCatalogSpecies(species: CatalogSpeciesEntity): Long {
        return db.catalogDao().insert(species)
    }

    suspend fun deleteCatalogSpecies(species: CatalogSpeciesEntity) {
        db.catalogDao().delete(species)
    }

    // Plants
    suspend fun addPlantFromSpecies(
        species: CatalogSpeciesEntity,
        zoneId: Long,
        customNickname: String? = null,
        photoPath: String? = null
    ): Long {
        val plantsInZone = db.plantDao().getAll().filter { it.zoneId == zoneId }
        val nextX = (0.20f + (plantsInZone.size % 4) * 0.20f).coerceIn(0.15f, 0.85f)
        val nextZ = (plantsInZone.maxOfOrNull { it.zIndex } ?: 0f) + 1f
        val now = System.currentTimeMillis()

        val id = db.plantDao().insert(
            PlantEntity(
                zoneId = zoneId,
                speciesId = species.id,
                nickname = customNickname?.takeIf { it.isNotBlank() } ?: species.name.substringBefore(" ("),
                speciesName = species.name,
                category = species.category,
                visualStyle = species.visualStyle,
                potColorHex = species.potColorHex,
                photoPath = photoPath,
                safetyLevel = species.safetyLevel,
                safetyNote = species.safetyNote,
                wateringIntervalDays = species.defaultWateringDays,
                winterWateringMultiplier = species.winterWateringMultiplier,
                fertilizingIntervalDays = species.defaultFertilizingDays,
                pruningIntervalDays = species.defaultPruningDays,
                mistingIntervalDays = species.defaultMistingDays,
                repottingIntervalDays = species.defaultRepottingDays,
                lastWateredAt = now,
                lastFertilizedAt = now,
                lastPrunedAt = now,
                lastMistedAt = now,
                lastRepottedAt = now,
                difficulty = species.difficulty,
                temperatureNote = species.temperatureRange,
                humidityNote = species.humidityLevel,
                lightNote = species.lightDescription,
                soilNote = species.soilDescription,
                description = species.description,
                commonIssues = species.commonIssues,
                notes = species.careNotes,
                posX = nextX,
                posY = 0.62f,
                scale = 1.0f,
                rotationDeg = 0f,
                zIndex = nextZ
            )
        )
        WidgetRefresher.refreshAll(context)
        return id
    }

    suspend fun updatePlant(plant: PlantEntity) {
        db.plantDao().update(plant)
        WidgetRefresher.refreshAll(context)
    }

    suspend fun deletePlant(plant: PlantEntity) {
        db.plantDao().delete(plant)
        WidgetRefresher.refreshAll(context)
    }

    suspend fun movePlantToZone(plantId: Long, targetZoneId: Long) {
        val plant = db.plantDao().getById(plantId) ?: return
        val existingInTarget = db.plantDao().getAll().filter { it.zoneId == targetZoneId }
        val nextX = (0.22f + (existingInTarget.size % 4) * 0.19f).coerceIn(0.15f, 0.85f)
        val nextZ = (existingInTarget.maxOfOrNull { it.zIndex } ?: 0f) + 1f
        db.plantDao().update(
            plant.copy(
                zoneId = targetZoneId,
                posX = nextX,
                posY = 0.62f,
                zIndex = nextZ
            )
        )
        WidgetRefresher.refreshAll(context)
    }

    suspend fun performCare(plantId: Long, careType: CareType, note: String = "") {
        val plant = db.plantDao().getById(plantId) ?: return
        val zone = db.zoneDao().getById(plant.zoneId)
        val room = zone?.let { db.roomDao().getById(it.roomId) }
        val now = System.currentTimeMillis()

        val updated = when (careType) {
            CareType.WATER -> plant.copy(lastWateredAt = now, waterSnoozeUntil = 0L)
            CareType.FERTILIZE -> plant.copy(lastFertilizedAt = now, fertilizeSnoozeUntil = 0L)
            CareType.PRUNE -> plant.copy(lastPrunedAt = now, pruneSnoozeUntil = 0L)
            CareType.MIST -> plant.copy(lastMistedAt = now, mistSnoozeUntil = 0L)
            CareType.REPOT -> plant.copy(lastRepottedAt = now, repotSnoozeUntil = 0L)
        }
        db.plantDao().update(updated)
        db.careLogDao().insert(
            CareLogEntity(
                plantId = plant.id,
                plantName = plant.nickname,
                roomName = room?.name ?: "Комната",
                zoneName = zone?.name ?: "Подоконник",
                careType = careType,
                performedAt = now,
                note = note
            )
        )
        WidgetRefresher.refreshAll(context)
    }

    suspend fun snoozeCare(plantId: Long, careType: CareType, days: Int = 1) {
        val plant = db.plantDao().getById(plantId) ?: return
        val snoozeUntil = System.currentTimeMillis() + TimeUnit.DAYS.toMillis(days.toLong())
        val updated = when (careType) {
            CareType.WATER -> plant.copy(waterSnoozeUntil = snoozeUntil)
            CareType.FERTILIZE -> plant.copy(fertilizeSnoozeUntil = snoozeUntil)
            CareType.PRUNE -> plant.copy(pruneSnoozeUntil = snoozeUntil)
            CareType.MIST -> plant.copy(mistSnoozeUntil = snoozeUntil)
            CareType.REPOT -> plant.copy(repotSnoozeUntil = snoozeUntil)
        }
        db.plantDao().update(updated)
        WidgetRefresher.refreshAll(context)
    }

    suspend fun getAllSnapshot(): Triple<List<RoomEntity>, List<ZoneEntity>, List<PlantEntity>> {
        return Triple(db.roomDao().getAll(), db.zoneDao().getAll(), db.plantDao().getAll())
    }
}
