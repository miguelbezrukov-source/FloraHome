package com.florahome.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.florahome.app.data.db.PlantEntity
import com.florahome.app.data.db.ZoneEntity
import com.florahome.app.data.model.CareType
import com.florahome.app.data.model.LightLevel
import com.florahome.app.data.model.SafetyLevel
import com.florahome.app.data.model.ZoneType
import com.florahome.app.data.preferences.AppSettings
import com.florahome.app.domain.CareCalculator
import com.florahome.app.domain.CareUrgency
import com.florahome.app.ui.theme.CautionOrange
import com.florahome.app.ui.theme.FertilizeAmber
import com.florahome.app.ui.theme.PrunePurple
import com.florahome.app.ui.theme.SafeGreen
import com.florahome.app.ui.theme.ToxicRed
import com.florahome.app.ui.theme.WaterBlue
import kotlin.math.roundToInt

@Composable
fun WindowsillStage(
    zone: ZoneEntity,
    allZonesInRoom: List<ZoneEntity>,
    plants: List<PlantEntity>,
    settings: AppSettings,
    selectedPlantId: Long?,
    recentlyWateredPlantId: Long?,
    onSelectZone: (Long) -> Unit,
    onAddZone: () -> Unit,
    onToggleLock: () -> Unit,
    onSelectPlant: (Long?) -> Unit,
    onTransformPlant: (PlantEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background.red < 0.3f
    val borderColor = if (!zone.isLocked) {
        MaterialTheme.colorScheme.primary
    } else {
        if (isDark) Color(0x33FFFFFF) else Color(0xE6FFFFFF)
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(345.dp)
            .clip(RoundedCornerShape(28.dp))
            .border(
                width = if (!zone.isLocked) 2.dp else 1.2.dp,
                color = borderColor,
                shape = RoundedCornerShape(28.dp)
            )
            .clickable { onSelectPlant(null) }
    ) {
        val stageWidthPx = constraints.maxWidth.toFloat()
        val stageHeightPx = constraints.maxHeight.toFloat()
        val density = LocalDensity.current

        ZoneBackdrop(zone = zone, isDark = isDark, modifier = Modifier.fillMaxSize())

        // Top-left: subtle zone info pill
        Surface(
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.84f),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(10.dp)
        ) {
            Text(
                text = "${zone.zoneType.titleRu} • ${zone.lightLevel.titleRu}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
            )
        }

        // Top-right: Lock / Arrange toggle pill
        Surface(
            color = if (zone.isLocked) {
                MaterialTheme.colorScheme.surface.copy(alpha = 0.88f)
            } else {
                MaterialTheme.colorScheme.primary
            },
            shape = RoundedCornerShape(14.dp),
            shadowElevation = 2.dp,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(10.dp)
                .clip(RoundedCornerShape(14.dp))
                .clickable { onToggleLock() }
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = if (zone.isLocked) Icons.Default.Lock else Icons.Default.Check,
                    contentDescription = if (zone.isLocked) "Разблокировать расстановку" else "Зафиксировать зону",
                    tint = if (zone.isLocked) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    text = if (zone.isLocked) "Зафиксировано" else "Готово",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = if (zone.isLocked) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onPrimary
                )
            }
        }

        if (plants.isEmpty()) {
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Default.Eco,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.55f),
                    modifier = Modifier.size(38.dp)
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Здесь пока нет растений",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Нажмите «+», чтобы добавить из каталога или по фото",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        val sortedPlants = remember(plants) { plants.sortedBy { it.zIndex } }
        sortedPlants.forEach { plant ->
            val isSelected = plant.id == selectedPlantId
            val isJustWatered = plant.id == recentlyWateredPlantId

            InteractivePotItem(
                plant = plant,
                settings = settings,
                isLocked = zone.isLocked,
                isSelected = isSelected,
                isJustWatered = isJustWatered,
                stageWidthPx = stageWidthPx,
                stageHeightPx = stageHeightPx,
                potBaseSizePx = with(density) { 108.dp.toPx() },
                onSelect = { onSelectPlant(plant.id) },
                onTransformEnd = { newX, newY, newScale, newRot ->
                    onTransformPlant(
                        plant.copy(
                            posX = newX.coerceIn(0.08f, 0.92f),
                            posY = newY.coerceIn(0.22f, 0.72f),
                            scale = newScale.coerceIn(0.65f, 1.65f),
                            rotationDeg = newRot.coerceIn(-45f, 45f)
                        )
                    )
                }
            )
        }

        // Integrated frosted glass zone switcher pill at the bottom of the stage (replaces clunky chip rows!)
        Surface(
            color = if (isDark) Color(0xCC1A261F) else Color(0xDBFFFFFF),
            shape = RoundedCornerShape(50),
            border = androidx.compose.foundation.BorderStroke(1.dp, if (isDark) Color(0x33FFFFFF) else Color.White),
            shadowElevation = 4.dp,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 12.dp, vertical = 10.dp)
                .zIndex(200f)
        ) {
            LazyRow(
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items(allZonesInRoom, key = { it.id }) { z ->
                    val active = z.id == zone.id
                    Surface(
                        color = if (active) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable { onSelectZone(z.id) }
                    ) {
                        Text(
                            text = z.name,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (active) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
                item {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable { onAddZone() }
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.Add,
                            contentDescription = "Добавить зону",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(2.dp))
                        Text(
                            text = "Зона",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ZoneBackdrop(
    zone: ZoneEntity,
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        val skyTop = when {
            isDark -> Color(0xFF1A272E)
            zone.lightLevel == LightLevel.BRIGHT_SUN -> Color(0xFFD9EEFE)
            zone.lightLevel == LightLevel.BRIGHT_INDIRECT -> Color(0xFFE7F3EC)
            zone.lightLevel == LightLevel.MEDIUM -> Color(0xFFECEFE8)
            else -> Color(0xFFDFE6DE)
        }
        val skyBottom = if (isDark) Color(0xFF212E28) else Color(0xFFFAF8F0)

        drawRect(
            brush = Brush.verticalGradient(listOf(skyTop, skyBottom)),
            size = Size(w, h)
        )

        when (zone.zoneType) {
            ZoneType.WINDOWSILL, ZoneType.BALCONY -> {
                if (!isDark && (zone.lightLevel == LightLevel.BRIGHT_SUN || zone.lightLevel == LightLevel.BRIGHT_INDIRECT)) {
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(Color(0xFFFFF8D6).copy(alpha = 0.42f), Color.Transparent),
                            start = Offset(w * 0.12f, 0f),
                            end = Offset(w * 0.78f, h * 0.76f)
                        ),
                        size = Size(w, h * 0.76f)
                    )
                }
                val frameColor = if (isDark) Color(0xFF314039) else Color(0xFFFFFFFF).copy(alpha = 0.88f)
                val frameBorder = if (isDark) Color(0xFF42544B) else Color(0xFFD7DDD4)
                val paneTop = h * 0.07f
                val sillTop = h * 0.72f

                drawRect(frameColor, Offset(0f, 0f), Size(w * 0.055f, sillTop))
                drawRect(frameColor, Offset(w * 0.945f, 0f), Size(w * 0.055f, sillTop))
                drawRect(frameColor, Offset(0f, 0f), Size(w, paneTop))
                drawRect(frameColor, Offset(w * 0.486f, paneTop), Size(w * 0.028f, sillTop - paneTop))
                drawRect(frameBorder, Offset(w * 0.486f, paneTop), Size(2f, sillTop - paneTop))

                val sillTopColor = if (isDark) Color(0xFF3E352D) else Color(0xFFE9DAC7)
                val sillFrontColor = if (isDark) Color(0xFF2E2721) else Color(0xFFD4C0AC)
                drawRect(sillTopColor, Offset(0f, sillTop), Size(w, h * 0.14f))
                drawRect(sillFrontColor, Offset(0f, sillTop + h * 0.14f), Size(w, h * 0.14f))
                drawLine(
                    color = Color.Black.copy(alpha = 0.08f),
                    start = Offset(0f, sillTop + h * 0.14f),
                    end = Offset(w, sillTop + h * 0.14f),
                    strokeWidth = 3f
                )
            }
            ZoneType.SHELF -> {
                val shelfWood = if (isDark) Color(0xFF4C3A2C) else Color(0xFFCBA985)
                val shelfEdge = if (isDark) Color(0xFF36281E) else Color(0xFFB08C68)
                drawRect(shelfWood, Offset(w * 0.06f, h * 0.42f), Size(w * 0.88f, h * 0.05f))
                drawRect(shelfEdge, Offset(w * 0.06f, h * 0.47f), Size(w * 0.88f, h * 0.025f))
                drawRect(shelfWood, Offset(w * 0.06f, h * 0.78f), Size(w * 0.88f, h * 0.06f))
                drawRect(shelfEdge, Offset(w * 0.06f, h * 0.84f), Size(w * 0.88f, h * 0.03f))
            }
            ZoneType.CABINET -> {
                val cabTop = if (isDark) Color(0xFF383E3A) else Color(0xFFDFD6C9)
                val cabFront = if (isDark) Color(0xFF292E2B) else Color(0xFFC7BBA9)
                drawRect(cabTop, Offset(w * 0.05f, h * 0.70f), Size(w * 0.90f, h * 0.09f))
                drawRect(cabFront, Offset(w * 0.07f, h * 0.79f), Size(w * 0.86f, h * 0.21f))
            }
            ZoneType.FLOOR -> {
                val floorTop = if (isDark) Color(0xFF2F2821) else Color(0xFFD9C3A8)
                val floorBottom = if (isDark) Color(0xFF231D18) else Color(0xFFC4A988)
                drawRect(
                    brush = Brush.verticalGradient(listOf(floorTop, floorBottom), startY = h * 0.72f, endY = h),
                    topLeft = Offset(0f, h * 0.72f),
                    size = Size(w, h * 0.28f)
                )
            }
        }
    }
}

@Composable
private fun InteractivePotItem(
    plant: PlantEntity,
    settings: AppSettings,
    isLocked: Boolean,
    isSelected: Boolean,
    isJustWatered: Boolean,
    stageWidthPx: Float,
    stageHeightPx: Float,
    potBaseSizePx: Float,
    onSelect: () -> Unit,
    onTransformEnd: (posX: Float, posY: Float, scale: Float, rotationDeg: Float) -> Unit
) {
    var localX by remember(plant.id, plant.posX) { mutableFloatStateOf(plant.posX) }
    var localY by remember(plant.id, plant.posY) { mutableFloatStateOf(plant.posY) }
    var localScale by remember(plant.id, plant.scale) { mutableFloatStateOf(plant.scale) }
    var localRot by remember(plant.id, plant.rotationDeg) { mutableFloatStateOf(plant.rotationDeg) }

    val waterInfo = remember(plant, settings) { CareCalculator.computeCareInfo(plant, CareType.WATER, settings) }
    val urgentCare = remember(plant, settings) { CareCalculator.primaryUrgentCare(plant, settings) }
    val isUrgent = urgentCare != null

    val infiniteTransition = rememberInfiniteTransition(label = "potPulse")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.20f,
        targetValue = 0.65f,
        animationSpec = infiniteRepeatable(
            animation = tween(950, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseAlpha"
    )
    val badgeBounceY by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = -5f,
        animationSpec = infiniteRepeatable(
            animation = tween(750, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "badgeBounce"
    )

    val animatedScale by animateFloatAsState(
        targetValue = if (isSelected && !isLocked) localScale * 1.07f else localScale,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "potScale"
    )

    val animatedProgress by animateFloatAsState(
        targetValue = (1f - waterInfo.progress).coerceIn(0f, 1f),
        animationSpec = tween(550),
        label = "waterProgress"
    )

    val centerX = localX * stageWidthPx
    val centerY = localY * stageHeightPx

    val dragModifier = if (!isLocked) {
        Modifier.pointerInput(plant.id, stageWidthPx, stageHeightPx, isLocked) {
            detectTransformGestures { _, pan, zoom, rotation ->
                localX = (localX + pan.x / stageWidthPx).coerceIn(0.08f, 0.92f)
                localY = (localY + pan.y / stageHeightPx).coerceIn(0.24f, 0.84f)
                if (zoom != 1f) {
                    localScale = (localScale * zoom).coerceIn(0.65f, 1.65f)
                }
                if (rotation != 0f) {
                    localRot = (localRot + rotation).coerceIn(-45f, 45f)
                }
                onTransformEnd(localX, localY, localScale, localRot)
            }
        }
    } else {
        Modifier
    }

    Box(
        modifier = Modifier
            .zIndex(if (isSelected) 100f else plant.zIndex)
            .offset {
                IntOffset(
                    x = (centerX - potBaseSizePx / 2f).roundToInt(),
                    y = (centerY - potBaseSizePx / 2f).roundToInt()
                )
            }
            .width(108.dp)
            .graphicsLayer {
                scaleX = animatedScale
                scaleY = animatedScale
                rotationZ = localRot
            }
            .then(dragModifier)
            .clickable { onSelect() },
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(contentAlignment = Alignment.Center) {
                if (isUrgent || (isSelected && !isLocked)) {
                    val glowColor = when {
                        isSelected && !isLocked -> MaterialTheme.colorScheme.primary
                        urgentCare?.careType == CareType.WATER -> WaterBlue
                        urgentCare?.careType == CareType.FERTILIZE -> FertilizeAmber
                        else -> PrunePurple
                    }
                    Box(
                        modifier = Modifier
                            .size(88.dp)
                            .clip(CircleShape)
                            .background(glowColor.copy(alpha = if (isSelected && !isLocked) 0.18f else pulseAlpha * 0.30f))
                            .then(
                                if (isSelected && !isLocked) Modifier.border(2.dp, glowColor, CircleShape)
                                else Modifier
                            )
                    )
                }

                PlantPotIllustration(
                    style = plant.visualStyle,
                    potColorHex = plant.potColorHex,
                    modifier = Modifier.size(88.dp)
                )

                // Urgent care indicator badge (top-right)
                if (urgentCare != null && !isJustWatered) {
                    val badgeColor = when (urgentCare.careType) {
                        CareType.WATER -> WaterBlue
                        CareType.FERTILIZE -> FertilizeAmber
                        CareType.PRUNE -> PrunePurple
                        CareType.MIST -> Color(0xFF2AA198)
                        CareType.REPOT -> Color(0xFF8D6E63)
                    }
                    val badgeIcon = when (urgentCare.careType) {
                        CareType.WATER, CareType.MIST -> Icons.Default.WaterDrop
                        CareType.PRUNE -> Icons.Default.ContentCut
                        else -> Icons.Default.Eco
                    }
                    Surface(
                        color = badgeColor,
                        shape = CircleShape,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .offset(y = badgeBounceY.dp)
                            .size(24.dp)
                            .shadow(3.dp, CircleShape)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = badgeIcon,
                                contentDescription = urgentCare.careType.titleRu,
                                tint = Color.White,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }

                // Safety warning icon only if non-safe (keeps safe plants visually clean!)
                if (plant.safetyLevel != SafetyLevel.SAFE) {
                    val safetyColor = if (plant.safetyLevel == SafetyLevel.TOXIC) ToxicRed else CautionOrange
                    Surface(
                        color = safetyColor.copy(alpha = 0.92f),
                        shape = CircleShape,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .size(19.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Warning,
                                contentDescription = plant.safetyLevel.shortLabel,
                                tint = Color.White,
                                modifier = Modifier.size(11.dp)
                            )
                        }
                    }
                } else if (!isLocked) {
                    Surface(
                        color = SafeGreen.copy(alpha = 0.85f),
                        shape = CircleShape,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .size(18.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Shield,
                                contentDescription = "Безопасно",
                                tint = Color.White,
                                modifier = Modifier.size(10.dp)
                            )
                        }
                    }
                }

                // Watering checkmark animation
                androidx.compose.animation.AnimatedVisibility(
                    visible = isJustWatered,
                    enter = fadeIn() + scaleIn(),
                    exit = fadeOut() + scaleOut()
                ) {
                    Surface(
                        color = SafeGreen.copy(alpha = 0.92f),
                        shape = CircleShape,
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = "Полито",
                                tint = Color.White,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                }
            }

            Surface(
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                shape = RoundedCornerShape(10.dp),
                shadowElevation = 2.dp
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = plant.nickname,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.SemiBold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    LinearProgressIndicator(
                        progress = { animatedProgress },
                        modifier = Modifier
                            .width(62.dp)
                            .height(3.dp)
                            .clip(RoundedCornerShape(2.dp)),
                        color = when (waterInfo.urgency) {
                            CareUrgency.OVERDUE -> ToxicRed
                            CareUrgency.DUE_TODAY -> WaterBlue
                            else -> SafeGreen
                        },
                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                }
            }
        }
    }
}
