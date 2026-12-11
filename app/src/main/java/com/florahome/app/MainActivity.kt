package com.florahome.app

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.florahome.app.data.model.ThemeMode
import com.florahome.app.domain.CareUrgency
import com.florahome.app.ui.FloraViewModel
import com.florahome.app.ui.components.FloatingGlassNavBar
import com.florahome.app.ui.components.FloraGlassBackground
import com.florahome.app.ui.components.GlassNavTab
import com.florahome.app.ui.screens.CameraHubScreen
import com.florahome.app.ui.screens.CareRoundScreen
import com.florahome.app.ui.screens.CatalogScreen
import com.florahome.app.ui.screens.GardenHomeScreen
import com.florahome.app.ui.screens.PlantDetailScreen
import com.florahome.app.ui.screens.RoomsScreen
import com.florahome.app.ui.screens.SettingsScreen
import com.florahome.app.ui.theme.FloraHomeTheme

enum class RootSection {
    GARDEN,
    ROOM_DETAIL,
    CATALOG,
    CAMERA,
    ROUND,
    SETTINGS
}

class MainActivity : ComponentActivity() {

    private val viewModel: FloraViewModel by viewModels()
    private val deepLinkSection = mutableStateOf<RootSection?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIntentExtras(intent)

        setContent {
            FloraHomeRoot(
                viewModel = viewModel,
                requestedSection = deepLinkSection.value,
                onConsumeRequestedSection = { deepLinkSection.value = null }
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntentExtras(intent)
    }

    private fun handleIntentExtras(intent: Intent?) {
        if (intent == null) return
        val roomId = intent.getLongExtra(EXTRA_ROOM_ID, -1L)
        val zoneId = intent.getLongExtra(EXTRA_ZONE_ID, -1L)
        val openTab = intent.getStringExtra(EXTRA_OPEN_TAB)

        if (roomId > 0L) {
            viewModel.selectRoom(roomId, zoneId.takeIf { it > 0L })
            deepLinkSection.value = RootSection.ROOM_DETAIL
        } else if (openTab == "round") {
            deepLinkSection.value = RootSection.ROUND
        }
    }

    companion object {
        const val EXTRA_ROOM_ID = "extra_room_id"
        const val EXTRA_ZONE_ID = "extra_zone_id"
        const val EXTRA_OPEN_TAB = "extra_open_tab"
    }
}

@Composable
private fun FloraHomeRoot(
    viewModel: FloraViewModel,
    requestedSection: RootSection?,
    onConsumeRequestedSection: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val selectedRoomId by viewModel.selectedRoomId.collectAsState()
    val selectedZoneId by viewModel.selectedZoneId.collectAsState()
    val doubleWaterWarning by viewModel.doubleWaterWarning.collectAsState()
    val recentlyWateredPlantId by viewModel.recentlyWateredPlantId.collectAsState()

    var currentSection by remember { mutableStateOf(RootSection.GARDEN) }
    var detailPlantId by remember { mutableStateOf<Long?>(null) }
    var diagnosePlantId by remember { mutableStateOf<Long?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(requestedSection) {
        if (requestedSection != null) {
            currentSection = requestedSection
            detailPlantId = null
            onConsumeRequestedSection()
        }
    }

    LaunchedEffect(Unit) {
        viewModel.snackbarMessage.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val urgentCount = remember(uiState.careTasks) {
        uiState.careTasks.count {
            it.schedule.urgency == CareUrgency.OVERDUE || it.schedule.urgency == CareUrgency.DUE_TODAY
        }
    }

    val useDark = when (uiState.settings.themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    // Ensure crisp dark status bar icons on light theme (fixes washed-out top bar!)
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !useDark
                WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = !useDark
            }
        }
    }

    val navTabs = listOf(
        GlassNavTab("garden", "Мой сад", Icons.Default.Eco),
        GlassNavTab("camera", "Камера", Icons.Default.CameraAlt),
        GlassNavTab("round", "Обход", Icons.Default.WaterDrop, badgeCount = urgentCount),
        GlassNavTab("settings", "Настройки", Icons.Default.Tune)
    )

    val selectedNavId = when (currentSection) {
        RootSection.GARDEN, RootSection.ROOM_DETAIL, RootSection.CATALOG -> "garden"
        RootSection.CAMERA -> "camera"
        RootSection.ROUND -> "round"
        RootSection.SETTINGS -> "settings"
    }

    FloraHomeTheme(themeMode = uiState.settings.themeMode) {
        FloraGlassBackground {
            if (detailPlantId != null) {
                PlantDetailScreen(
                    plantId = detailPlantId!!,
                    uiState = uiState,
                    viewModel = viewModel,
                    onDiagnosePlant = { pid ->
                        detailPlantId = null
                        diagnosePlantId = pid
                        currentSection = RootSection.CAMERA
                    },
                    onBack = { detailPlantId = null }
                )
            } else {
                Box(modifier = Modifier.fillMaxSize()) {
                    when (currentSection) {
                        RootSection.GARDEN -> GardenHomeScreen(
                            uiState = uiState,
                            viewModel = viewModel,
                            onOpenRoom = { roomId ->
                                viewModel.selectRoom(roomId)
                                currentSection = RootSection.ROOM_DETAIL
                            },
                            onOpenPlantDetail = { detailPlantId = it },
                            onSwitchToTasks = { currentSection = RootSection.ROUND },
                            onOpenCatalog = { currentSection = RootSection.CATALOG }
                        )
                        RootSection.ROOM_DETAIL -> RoomsScreen(
                            uiState = uiState,
                            selectedRoomId = selectedRoomId,
                            selectedZoneId = selectedZoneId,
                            recentlyWateredPlantId = recentlyWateredPlantId,
                            viewModel = viewModel,
                            onBackToGarden = { currentSection = RootSection.GARDEN },
                            onOpenCameraTab = {
                                diagnosePlantId = null
                                currentSection = RootSection.CAMERA
                            },
                            onOpenPlantDetail = { detailPlantId = it }
                        )
                        RootSection.CATALOG -> Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .statusBarsPadding()
                                .padding(bottom = 86.dp)
                        ) {
                            CatalogScreen(
                                uiState = uiState,
                                viewModel = viewModel,
                                onOpenPlantDetail = { detailPlantId = it }
                            )
                        }
                        RootSection.CAMERA -> CameraHubScreen(
                            uiState = uiState,
                            viewModel = viewModel,
                            initialPlantIdForDiagnosis = diagnosePlantId,
                            onDoneAddingPlant = { currentSection = RootSection.GARDEN }
                        )
                        RootSection.ROUND -> Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .statusBarsPadding()
                                .padding(bottom = 86.dp)
                        ) {
                            CareRoundScreen(
                                uiState = uiState,
                                viewModel = viewModel,
                                onOpenPlantDetail = { detailPlantId = it },
                                onOpenVacationSettings = { currentSection = RootSection.SETTINGS }
                            )
                        }
                        RootSection.SETTINGS -> Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .statusBarsPadding()
                                .padding(bottom = 86.dp)
                        ) {
                            SettingsScreen(
                                uiState = uiState,
                                viewModel = viewModel
                            )
                        }
                    }

                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 88.dp)
                    )

                    FloatingGlassNavBar(
                        tabs = navTabs,
                        selectedId = selectedNavId,
                        onSelect = { id ->
                            when (id) {
                                "garden" -> currentSection = RootSection.GARDEN
                                "camera" -> {
                                    diagnosePlantId = null
                                    currentSection = RootSection.CAMERA
                                }
                                "round" -> currentSection = RootSection.ROUND
                                "settings" -> currentSection = RootSection.SETTINGS
                            }
                        },
                        modifier = Modifier.align(Alignment.BottomCenter)
                    )
                }
            }

            // Global Double-Watering Protection Dialog
            doubleWaterWarning?.let { warn ->
                AlertDialog(
                    onDismissRequest = { viewModel.dismissDoubleWaterWarning() },
                    icon = { Icon(Icons.Default.Eco, contentDescription = null) },
                    title = { Text("Защита от двойного полива") },
                    text = {
                        Text(
                            "Растение «${warn.plant.nickname}» уже поливали совсем недавно:\n" +
                                "Последний полив: ${warn.lastWateredText} (${warn.minutesAgo} мин. назад).\n\n" +
                                "Возможно, его уже полил другой член семьи. Всё равно отметить повторный полив?"
                        )
                    },
                    confirmButton = {
                        Button(onClick = { viewModel.confirmDoubleWatering() }) {
                            Text("Да, полить повторно")
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { viewModel.dismissDoubleWaterWarning() }) {
                            Text("Отмена")
                        }
                    }
                )
            }
        }
    }
}
