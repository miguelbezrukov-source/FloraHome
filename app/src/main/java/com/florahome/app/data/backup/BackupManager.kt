package com.florahome.app.data.backup

import com.florahome.app.data.db.CareLogEntity
import com.florahome.app.data.db.CatalogSpeciesEntity
import com.florahome.app.data.db.FloraDatabase
import com.florahome.app.data.db.PlantEntity
import com.florahome.app.data.db.RoomEntity
import com.florahome.app.data.db.ZoneEntity
import com.florahome.app.data.preferences.AppPreferences
import com.florahome.app.data.preferences.AppSettings
import androidx.room.withTransaction
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class FloraBackupPayload(
    val version: Int = 1,
    val exportedAt: Long = System.currentTimeMillis(),
    val settings: AppSettings = AppSettings(),
    val rooms: List<RoomEntity> = emptyList(),
    val zones: List<ZoneEntity> = emptyList(),
    val catalog: List<CatalogSpeciesEntity> = emptyList(),
    val plants: List<PlantEntity> = emptyList(),
    val careLogs: List<CareLogEntity> = emptyList()
)

class BackupManager(
    private val db: FloraDatabase,
    private val preferences: AppPreferences
) {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    suspend fun exportToJson(): String {
        val payload = FloraBackupPayload(
            version = 1,
            exportedAt = System.currentTimeMillis(),
            settings = preferences.getSettings(),
            rooms = db.roomDao().getAll(),
            zones = db.zoneDao().getAll(),
            catalog = db.catalogDao().getAll(),
            plants = db.plantDao().getAll(),
            careLogs = db.careLogDao().getAll()
        )
        return json.encodeToString(payload)
    }

    suspend fun importFromJson(rawJson: String): Result<Int> = runCatching {
        val payload = json.decodeFromString<FloraBackupPayload>(rawJson)
        db.withTransaction {
            db.careLogDao().deleteAll()
            db.plantDao().deleteAll()
            db.zoneDao().deleteAll()
            db.roomDao().deleteAll()
            db.catalogDao().deleteAll()

            if (payload.catalog.isNotEmpty()) db.catalogDao().insertAll(payload.catalog)
            if (payload.rooms.isNotEmpty()) db.roomDao().insertAll(payload.rooms)
            if (payload.zones.isNotEmpty()) db.zoneDao().insertAll(payload.zones)
            if (payload.plants.isNotEmpty()) db.plantDao().insertAll(payload.plants)
            if (payload.careLogs.isNotEmpty()) db.careLogDao().insertAll(payload.careLogs)
        }
        preferences.saveAll(payload.settings)
        payload.plants.size
    }
}
