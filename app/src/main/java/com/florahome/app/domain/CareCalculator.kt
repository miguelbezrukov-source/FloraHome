package com.florahome.app.domain

import com.florahome.app.data.db.PlantEntity
import com.florahome.app.data.db.RoomEntity
import com.florahome.app.data.db.ZoneEntity
import com.florahome.app.data.model.CareType
import com.florahome.app.data.model.SeasonMode
import com.florahome.app.data.preferences.AppSettings
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.concurrent.TimeUnit
import kotlin.math.ceil
import kotlin.math.roundToInt

enum class CareUrgency {
    OVERDUE,
    DUE_TODAY,
    UPCOMING,
    OK,
    DISABLED
}

data class CareScheduleInfo(
    val careType: CareType,
    val effectiveIntervalDays: Int,
    val lastPerformedAt: Long,
    val nextDueAt: Long,
    val daysRemaining: Int,
    val progress: Float, // 0f (just done) -> 1f (due/overdue)
    val urgency: CareUrgency,
    val isSnoozed: Boolean
)

data class CareTaskItem(
    val plant: PlantEntity,
    val room: RoomEntity,
    val zone: ZoneEntity,
    val schedule: CareScheduleInfo
) {
    val locationLabel: String get() = "${room.name} → ${zone.name}"
}

enum class VacationCategory {
    WATER_BEFORE_TRIP,
    NEEDS_HELP_DURING_TRIP,
    SURVIVES_WITHOUT_WATER
}

data class VacationPlantItem(
    val plant: PlantEntity,
    val roomName: String,
    val zoneName: String,
    val category: VacationCategory,
    val effectiveIntervalDays: Int,
    val daysUntilNextWatering: Int,
    val advice: String
)

object CareCalculator {

    private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm")
    private val dateFormatter = DateTimeFormatter.ofPattern("dd.MM, HH:mm")

    fun isWinterActive(settings: AppSettings, nowMillis: Long = System.currentTimeMillis()): Boolean {
        return when (settings.seasonMode) {
            SeasonMode.WINTER -> true
            SeasonMode.SUMMER -> false
            SeasonMode.AUTO -> {
                val month = Instant.ofEpochMilli(nowMillis)
                    .atZone(ZoneId.systemDefault())
                    .monthValue
                month in listOf(10, 11, 12, 1, 2, 3)
            }
        }
    }

    fun effectiveWateringDays(plant: PlantEntity, settings: AppSettings, nowMillis: Long = System.currentTimeMillis()): Int {
        if (plant.wateringIntervalDays <= 0) return 0
        val winter = isWinterActive(settings, nowMillis)
        if (!winter) return plant.wateringIntervalDays
        val mult = ((settings.winterMultiplier + plant.winterWateringMultiplier) / 2f).coerceIn(1.0f, 2.5f)
        return (plant.wateringIntervalDays * mult).roundToInt().coerceAtLeast(plant.wateringIntervalDays)
    }

    fun computeCareInfo(
        plant: PlantEntity,
        careType: CareType,
        settings: AppSettings,
        nowMillis: Long = System.currentTimeMillis()
    ): CareScheduleInfo {
        val baseInterval = when (careType) {
            CareType.WATER -> effectiveWateringDays(plant, settings, nowMillis)
            CareType.FERTILIZE -> plant.fertilizingIntervalDays
            CareType.PRUNE -> plant.pruningIntervalDays
            CareType.MIST -> plant.mistingIntervalDays
            CareType.REPOT -> plant.repottingIntervalDays
        }

        val lastAt = when (careType) {
            CareType.WATER -> plant.lastWateredAt
            CareType.FERTILIZE -> plant.lastFertilizedAt
            CareType.PRUNE -> plant.lastPrunedAt
            CareType.MIST -> plant.lastMistedAt
            CareType.REPOT -> plant.lastRepottedAt
        }

        val snoozeUntil = when (careType) {
            CareType.WATER -> plant.waterSnoozeUntil
            CareType.FERTILIZE -> plant.fertilizeSnoozeUntil
            CareType.PRUNE -> plant.pruneSnoozeUntil
            CareType.MIST -> plant.mistSnoozeUntil
            CareType.REPOT -> plant.repotSnoozeUntil
        }

        if (baseInterval <= 0) {
            return CareScheduleInfo(
                careType = careType,
                effectiveIntervalDays = 0,
                lastPerformedAt = lastAt,
                nextDueAt = Long.MAX_VALUE,
                daysRemaining = Int.MAX_VALUE,
                progress = 0f,
                urgency = CareUrgency.DISABLED,
                isSnoozed = false
            )
        }

        val intervalMs = TimeUnit.DAYS.toMillis(baseInterval.toLong())
        val rawDueAt = lastAt + intervalMs
        val isSnoozed = snoozeUntil > rawDueAt && snoozeUntil > nowMillis
        val nextDueAt = maxOf(rawDueAt, snoozeUntil)

        val diffMs = nextDueAt - nowMillis
        val daysRemaining = if (diffMs >= 0) {
            (diffMs / TimeUnit.DAYS.toMillis(1)).toInt()
        } else {
            -ceil((-diffMs).toDouble() / TimeUnit.DAYS.toMillis(1)).toInt()
        }

        val elapsed = (nowMillis - lastAt).coerceAtLeast(0L)
        val progress = (elapsed.toFloat() / intervalMs.toFloat()).coerceIn(0f, 1f)

        val urgency = when {
            isSnoozed && daysRemaining > 0 -> CareUrgency.UPCOMING
            diffMs < -TimeUnit.HOURS.toMillis(6) -> CareUrgency.OVERDUE
            daysRemaining <= 0 -> CareUrgency.DUE_TODAY
            daysRemaining == 1 -> CareUrgency.UPCOMING
            else -> CareUrgency.OK
        }

        return CareScheduleInfo(
            careType = careType,
            effectiveIntervalDays = baseInterval,
            lastPerformedAt = lastAt,
            nextDueAt = nextDueAt,
            daysRemaining = daysRemaining,
            progress = progress,
            urgency = urgency,
            isSnoozed = isSnoozed
        )
    }

    fun allCareInfos(plant: PlantEntity, settings: AppSettings, nowMillis: Long = System.currentTimeMillis()): List<CareScheduleInfo> {
        return CareType.entries
            .map { computeCareInfo(plant, it, settings, nowMillis) }
            .filter { it.urgency != CareUrgency.DISABLED }
    }

    fun primaryUrgentCare(plant: PlantEntity, settings: AppSettings, nowMillis: Long = System.currentTimeMillis()): CareScheduleInfo? {
        return allCareInfos(plant, settings, nowMillis)
            .filter { it.urgency == CareUrgency.OVERDUE || it.urgency == CareUrgency.DUE_TODAY }
            .minByOrNull { it.daysRemaining }
    }

    /**
     * Returns minutes elapsed since last watering if within the double-watering guard window, else null.
     */
    fun checkDoubleWateringGuard(
        plant: PlantEntity,
        settings: AppSettings,
        nowMillis: Long = System.currentTimeMillis()
    ): Long? {
        if (settings.doubleWateringGuardHours <= 0) return null
        val elapsedMs = nowMillis - plant.lastWateredAt
        val guardMs = TimeUnit.HOURS.toMillis(settings.doubleWateringGuardHours.toLong())
        return if (elapsedMs in 0 until guardMs) {
            TimeUnit.MILLISECONDS.toMinutes(elapsedMs).coerceAtLeast(1L)
        } else {
            null
        }
    }

    fun buildCareTasks(
        rooms: List<RoomEntity>,
        zones: List<ZoneEntity>,
        plants: List<PlantEntity>,
        settings: AppSettings,
        includeUpcomingDays: Int = 1,
        nowMillis: Long = System.currentTimeMillis()
    ): List<CareTaskItem> {
        val roomMap = rooms.associateBy { it.id }
        val zoneMap = zones.associateBy { it.id }
        val result = mutableListOf<CareTaskItem>()

        for (plant in plants) {
            val zone = zoneMap[plant.zoneId] ?: continue
            val room = roomMap[zone.roomId] ?: continue
            for (info in allCareInfos(plant, settings, nowMillis)) {
                if (info.daysRemaining <= includeUpcomingDays) {
                    result += CareTaskItem(plant = plant, room = room, zone = zone, schedule = info)
                }
            }
        }

        return result.sortedWith(
            compareBy<CareTaskItem> { it.room.sortOrder }
                .thenBy { it.zone.sortOrder }
                .thenBy { it.schedule.daysRemaining }
                .thenBy { it.schedule.careType.ordinal }
        )
    }

    fun buildVacationChecklist(
        rooms: List<RoomEntity>,
        zones: List<ZoneEntity>,
        plants: List<PlantEntity>,
        settings: AppSettings,
        tripDays: Int = settings.vacationDays,
        nowMillis: Long = System.currentTimeMillis()
    ): List<VacationPlantItem> {
        val roomMap = rooms.associateBy { it.id }
        val zoneMap = zones.associateBy { it.id }

        return plants.mapNotNull { plant ->
            val zone = zoneMap[plant.zoneId] ?: return@mapNotNull null
            val room = roomMap[zone.roomId] ?: return@mapNotNull null
            val waterInfo = computeCareInfo(plant, CareType.WATER, settings, nowMillis)
            val interval = waterInfo.effectiveIntervalDays
            if (interval <= 0) return@mapNotNull null

            val category: VacationCategory
            val advice: String
            when {
                interval < tripDays -> {
                    category = VacationCategory.NEEDS_HELP_DURING_TRIP
                    advice = "Интервал полива $interval дн. меньше поездки ($tripDays дн.). Нужен автополив, фитиль или помощь соседей."
                }
                waterInfo.daysRemaining <= tripDays -> {
                    category = VacationCategory.WATER_BEFORE_TRIP
                    advice = "Обильно полейте перед выходом — после этого спокойно выдержит $interval дн."
                }
                else -> {
                    category = VacationCategory.SURVIVES_WITHOUT_WATER
                    advice = "Переживёт поездку без полива (до следующего полива ${waterInfo.daysRemaining} дн.)."
                }
            }

            VacationPlantItem(
                plant = plant,
                roomName = room.name,
                zoneName = zone.name,
                category = category,
                effectiveIntervalDays = interval,
                daysUntilNextWatering = waterInfo.daysRemaining,
                advice = advice
            )
        }.sortedWith(compareBy<VacationPlantItem> { it.category.ordinal }.thenBy { it.daysUntilNextWatering })
    }

    fun formatTimestampRu(epochMillis: Long, nowMillis: Long = System.currentTimeMillis()): String {
        if (epochMillis <= 0L) return "ещё не отмечено"
        val zone = ZoneId.systemDefault()
        val dt = Instant.ofEpochMilli(epochMillis).atZone(zone)
        val today = Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate()
        val date = dt.toLocalDate()

        return when (date) {
            today -> "сегодня, ${dt.format(timeFormatter)}"
            today.minusDays(1) -> "вчера, ${dt.format(timeFormatter)}"
            else -> dt.format(dateFormatter)
        }
    }

    fun formatDueShortRu(info: CareScheduleInfo): String {
        return when {
            info.urgency == CareUrgency.OVERDUE -> "Просрочено на ${-info.daysRemaining} дн."
            info.urgency == CareUrgency.DUE_TODAY -> "Сегодня"
            info.daysRemaining == 1 -> "Завтра"
            else -> "Через ${info.daysRemaining} дн."
        }
    }
}
