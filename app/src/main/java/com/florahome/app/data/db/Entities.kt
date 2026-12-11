package com.florahome.app.data.db

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.florahome.app.data.model.CareType
import com.florahome.app.data.model.LightLevel
import com.florahome.app.data.model.PlantCategory
import com.florahome.app.data.model.PlantVisualStyle
import com.florahome.app.data.model.SafetyLevel
import com.florahome.app.data.model.ZoneType
import kotlinx.serialization.Serializable

@Serializable
@Entity(tableName = "rooms")
data class RoomEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val iconKey: String = "living",
    val sortOrder: Int = 0,
    val isChildSafetyZone: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Serializable
@Entity(
    tableName = "zones",
    foreignKeys = [
        ForeignKey(
            entity = RoomEntity::class,
            parentColumns = ["id"],
            childColumns = ["roomId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("roomId")]
)
data class ZoneEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val roomId: Long,
    val name: String,
    val zoneType: ZoneType = ZoneType.WINDOWSILL,
    val lightLevel: LightLevel = LightLevel.BRIGHT_INDIRECT,
    val sortOrder: Int = 0,
    val isLocked: Boolean = true
)

@Serializable
@Entity(tableName = "catalog_species")
data class CatalogSpeciesEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val latinName: String = "",
    val category: PlantCategory = PlantCategory.OTHER,
    val defaultWateringDays: Int = 7,
    val winterWateringMultiplier: Float = 1.4f,
    val defaultFertilizingDays: Int = 30,
    val defaultPruningDays: Int = 0,
    val defaultMistingDays: Int = 0,
    val defaultRepottingDays: Int = 365,
    val safetyLevel: SafetyLevel = SafetyLevel.SAFE,
    val safetyNote: String = "Безопасно для детей и домашних животных",
    val difficulty: String = "Новичок",
    val temperatureRange: String = "18–25 °C",
    val humidityLevel: String = "Умеренная (40–55%)",
    val lightDescription: String = "Яркий рассеянный свет",
    val soilDescription: String = "Универсальный рыхлый грунт с дренажом",
    val description: String = "",
    val commonIssues: String = "",
    val careNotes: String = "",
    val visualStyle: PlantVisualStyle = PlantVisualStyle.FICUS,
    val potColorHex: Long = 0xFFC67B5C,
    val isCustom: Boolean = false
)

@Serializable
@Entity(
    tableName = "plants",
    foreignKeys = [
        ForeignKey(
            entity = ZoneEntity::class,
            parentColumns = ["id"],
            childColumns = ["zoneId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("zoneId")]
)
data class PlantEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val zoneId: Long,
    val speciesId: Long? = null,
    val nickname: String,
    val speciesName: String,
    val category: PlantCategory = PlantCategory.OTHER,
    val visualStyle: PlantVisualStyle = PlantVisualStyle.FICUS,
    val potColorHex: Long = 0xFFC67B5C,
    val photoPath: String? = null,
    val safetyLevel: SafetyLevel = SafetyLevel.SAFE,
    val safetyNote: String = "",
    // Care intervals in days (0 = disabled / as needed)
    val wateringIntervalDays: Int = 7,
    val winterWateringMultiplier: Float = 1.4f,
    val fertilizingIntervalDays: Int = 30,
    val pruningIntervalDays: Int = 0,
    val mistingIntervalDays: Int = 0,
    val repottingIntervalDays: Int = 0,
    // Last performed timestamps (epoch millis)
    val lastWateredAt: Long = System.currentTimeMillis(),
    val lastFertilizedAt: Long = System.currentTimeMillis(),
    val lastPrunedAt: Long = System.currentTimeMillis(),
    val lastMistedAt: Long = System.currentTimeMillis(),
    val lastRepottedAt: Long = System.currentTimeMillis(),
    // Snooze timestamps ("Отложить на 1 день")
    val waterSnoozeUntil: Long = 0L,
    val fertilizeSnoozeUntil: Long = 0L,
    val pruneSnoozeUntil: Long = 0L,
    val mistSnoozeUntil: Long = 0L,
    val repotSnoozeUntil: Long = 0L,
    // Reference info & notes
    val difficulty: String = "Новичок",
    val temperatureNote: String = "18–25 °C",
    val humidityNote: String = "Умеренная (40–55%)",
    val lightNote: String = "",
    val soilNote: String = "",
    val description: String = "",
    val commonIssues: String = "",
    val notes: String = "",
    // Active diagnosed health issue (shown as frosted "Есть проблема" badge)
    val activeIssueTitle: String? = null,
    val activeIssueAdvice: String? = null,
    val activeIssuePhotoPath: String? = null,
    // Interactive windowsill layout
    val posX: Float = 0.5f,
    val posY: Float = 0.62f,
    val scale: Float = 1.0f,
    val rotationDeg: Float = 0f,
    val zIndex: Float = 0f,
    val createdAt: Long = System.currentTimeMillis()
)

@Serializable
@Entity(
    tableName = "care_logs",
    indices = [Index("plantId"), Index("performedAt")]
)
data class CareLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val plantId: Long,
    val plantName: String,
    val roomName: String,
    val zoneName: String,
    val careType: CareType,
    val performedAt: Long = System.currentTimeMillis(),
    val note: String = ""
)
