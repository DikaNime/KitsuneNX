package com.example

import android.os.Bundle
import android.view.KeyEvent
import android.view.MotionEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.model.TouchControlsSerializer
import com.example.ui.KitsuneViewModel
import com.example.ui.screens.EmulatorSessionScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SettingsSection
import com.example.ui.screens.TouchEditorScreen
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.KitsuneNXTheme
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SurfaceHighlight
import com.example.ui.theme.TextMuted

private sealed class NavTab(val route: String, val label: String, val icon: ImageVector) {
    data object Library : NavTab("library", "Pustaka", Icons.Filled.SportsEsports)
    data object Settings : NavTab("settings", "Pengaturan", Icons.Filled.Settings)
}

class MainActivity : ComponentActivity() {

    private val viewModel: KitsuneViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            KitsuneNXTheme {
                KitsuneRoot(viewModel = viewModel)
            }
        }
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (viewModel.controllerManager.handleKeyEvent(event)) {
            return true
        }
        return super.dispatchKeyEvent(event)
    }

    override fun dispatchGenericMotionEvent(event: MotionEvent): Boolean {
        if (viewModel.controllerManager.handleMotionEvent(event)) {
            return true
        }
        return super.dispatchGenericMotionEvent(event)
    }
}

@Composable
private fun KitsuneRoot(viewModel: KitsuneViewModel) {
    val games by viewModel.games.collectAsStateWithLifecycle()
    val drivers by viewModel.drivers.collectAsStateWithLifecycle()
    val activeDriver by viewModel.activeDriver.collectAsStateWithLifecycle()
    val touchLayouts by viewModel.touchLayouts.collectAsStateWithLifecycle()
    val activeTouchLayout by viewModel.activeTouchLayout.collectAsStateWithLifecycle()
    val videoConfig by viewModel.videoConfig.collectAsStateWithLifecycle()
    val sessionConfig by viewModel.sessionEffectiveConfig.collectAsStateWithLifecycle()
    val controllerSettings by viewModel.controllerSettings.collectAsStateWithLifecycle()
    val prodKeysStatus by viewModel.prodKeysStatus.collectAsStateWithLifecycle()
    val firmwareStatus by viewModel.firmwareStatus.collectAsStateWithLifecycle()
    val gameFolders by viewModel.gameFolders.collectAsStateWithLifecycle()
    val isScanningGames by viewModel.isScanningGames.collectAsStateWithLifecycle()
    val isImportingSystemFiles by viewModel.isImportingSystemFiles.collectAsStateWithLifecycle()
    val pendingPreflightGame by viewModel.pendingPreflightGame.collectAsStateWithLifecycle()
    val sessionRomInspection by viewModel.sessionRomInspection.collectAsStateWithLifecycle()
    val gpuInfo by viewModel.gpuHardwareInfo.collectAsStateWithLifecycle()

    val connectedGamepads by viewModel.connectedGamepads.collectAsStateWithLifecycle()
    val pairedBt by viewModel.pairedBluetoothDevices.collectAsStateWithLifecycle()
    val discoveredBt by viewModel.discoveredBluetoothDevices.collectAsStateWithLifecycle()
    val isScanningBt by viewModel.isScanningBluetooth.collectAsStateWithLifecycle()
    val btEnabled by viewModel.bluetoothEnabled.collectAsStateWithLifecycle()
    val hasBtPermissions by viewModel.hasBluetoothPermissions.collectAsStateWithLifecycle()
    val liveInputState by viewModel.liveInputState.collectAsStateWithLifecycle()
    val capturingButton by viewModel.capturingButton.collectAsStateWithLifecycle()

    val activeSessionGame by viewModel.activeSessionGame.collectAsStateWithLifecycle()
    val editingTouchLayout by viewModel.editingTouchLayout.collectAsStateWithLifecycle()
    var activeSettingsSection by remember { mutableStateOf<SettingsSection?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(Unit) {
        viewModel.events.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    // Full-screen Touch Layout Editor
    val currentEditingLayout = editingTouchLayout
    if (currentEditingLayout != null) {
        TouchEditorScreen(
            layout = currentEditingLayout,
            onSave = { updatedControls ->
                viewModel.saveTouchLayout(
                    layout = currentEditingLayout,
                    controls = updatedControls,
                    globalOpacity = currentEditingLayout.globalOpacity,
                    globalScale = currentEditingLayout.globalScale,
                    hapticEnabled = currentEditingLayout.hapticEnabled,
                    stickDeadzone = currentEditingLayout.stickDeadzone
                )
            },
            onBack = { viewModel.closeTouchEditor() }
        )
        return
    }

    // Full-screen Emulator Session Viewport
    val currentSessionGame = activeSessionGame
    if (currentSessionGame != null) {
        val effectiveDriver = currentSessionGame.customDriverId?.let { id ->
            drivers.firstOrNull { it.id == id }
        } ?: activeDriver
        val effectiveLayout = currentSessionGame.customLayoutId?.let { id ->
            touchLayouts.firstOrNull { it.id == id }
        } ?: activeTouchLayout

        EmulatorSessionScreen(
            game = currentSessionGame,
            activeDriver = effectiveDriver,
            touchLayout = effectiveLayout,
            videoConfig = sessionConfig,
            prodKeysStatus = prodKeysStatus,
            firmwareStatus = firmwareStatus,
            romInspection = sessionRomInspection,
            connectedGamepads = connectedGamepads,
            autoHideTouchWithGamepad = controllerSettings.autoSwitchToGamepad,
            liveState = liveInputState,
            onVirtualStickMove = { isLeft, x, y ->
                if (isLeft) viewModel.controllerManager.updateVirtualInput(leftStickX = x, leftStickY = y)
                else viewModel.controllerManager.updateVirtualInput(rightStickX = x, rightStickY = y)
            },
            onVirtualButtonChange = { btn, down ->
                viewModel.controllerManager.updateVirtualInput(buttonPressed = btn to down)
            },
            onChangeScale = viewModel::setResolutionScale,
            onToggleDocked = viewModel::setDockedMode,
            onExitSession = viewModel::closeGameSession
        )
        return
    }

    val tabs = remember { listOf(NavTab.Library, NavTab.Settings) }
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDest = backStackEntry?.destination

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = ObsidianBg,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    Column {
                        HorizontalDivider(color = HairlineBorder)
                        NavigationBar(containerColor = ObsidianBg) {
                            tabs.forEach { tab ->
                                val selected = currentDest?.hierarchy?.any { it.route == tab.route } == true
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = {
                                        if (tab == NavTab.Settings && selected) {
                                            activeSettingsSection = null
                                        }
                                        navController.navigate(tab.route) {
                                            popUpTo(navController.graph.findStartDestination().id) {
                                                saveState = true
                                            }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    },
                                    icon = { Icon(tab.icon, contentDescription = tab.label) },
                                    label = { Text(tab.label) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = Color.White,
                                        selectedTextColor = Color.White,
                                        indicatorColor = SurfaceHighlight,
                                        unselectedIconColor = TextMuted,
                                        unselectedTextColor = TextMuted
                                    ),
                                    modifier = Modifier.testTag("nav_${tab.route}")
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(containerColor = ObsidianBg) {
                        tabs.forEach { tab ->
                            val selected = currentDest?.hierarchy?.any { it.route == tab.route } == true
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    if (tab == NavTab.Settings && selected) {
                                        activeSettingsSection = null
                                    }
                                    navController.navigate(tab.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = { Icon(tab.icon, contentDescription = tab.label) },
                                label = { Text(tab.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = Color.White,
                                    selectedTextColor = Color.White,
                                    indicatorColor = SurfaceHighlight,
                                    unselectedIconColor = TextMuted,
                                    unselectedTextColor = TextMuted
                                ),
                                modifier = Modifier.testTag("rail_${tab.route}")
                            )
                        }
                    }
                    VerticalDivider(color = HairlineBorder)
                }

                Box(modifier = Modifier.weight(1f)) {
                    NavHost(
                        navController = navController,
                        startDestination = NavTab.Library.route
                    ) {
                        composable(NavTab.Library.route) {
                            LibraryScreen(
                                games = games,
                                drivers = drivers,
                                activeDriver = activeDriver,
                                touchLayouts = touchLayouts,
                                videoConfig = videoConfig,
                                connectedGamepads = connectedGamepads,
                                prodKeysStatus = prodKeysStatus,
                                firmwareStatus = firmwareStatus,
                                gameFolders = gameFolders,
                                isScanningGames = isScanningGames,
                                pendingPreflightGame = pendingPreflightGame,
                                onLaunchGame = viewModel::launchGame,
                                onToggleFavorite = viewModel::toggleFavorite,
                                onDeleteGame = viewModel::deleteGame,
                                onImportGameUri = viewModel::importGameUri,
                                onScanGameFolder = viewModel::scanGameFolder,
                                onRescanFolders = viewModel::rescanAllFolders,
                                onRemoveGameFolder = viewModel::removeGameFolder,
                                onRefreshCovers = viewModel::refreshAllCovers,
                                onSaveGameOverrides = viewModel::updateGameOverrides,
                                onOpenSystemTab = {
                                    activeSettingsSection = SettingsSection.SYSTEM
                                    navController.navigate(NavTab.Settings.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                onImportProdKeys = viewModel::importProdKeys,
                                onImportFirmwareZip = viewModel::importFirmwareZip,
                                onForceLaunchPending = viewModel::forceLaunchPendingGame,
                                onDismissPreflight = viewModel::dismissPreflightDialog
                            )
                        }
                        composable(NavTab.Settings.route) {
                            SettingsScreen(
                                activeSection = activeSettingsSection,
                                onSelectSection = { activeSettingsSection = it },
                                touchLayouts = touchLayouts,
                                activeTouchLayout = activeTouchLayout,
                                controllerSettings = controllerSettings,
                                connectedGamepads = connectedGamepads,
                                pairedBluetoothDevices = pairedBt,
                                discoveredBluetoothDevices = discoveredBt,
                                isScanningBluetooth = isScanningBt,
                                bluetoothEnabled = btEnabled,
                                hasBluetoothPermissions = hasBtPermissions,
                                requiredBluetoothPermissions = viewModel.controllerManager.requiredBluetoothPermissions(),
                                liveInputState = liveInputState,
                                capturingButton = capturingButton,
                                onSelectTouchLayout = viewModel::setActiveTouchLayout,
                                onOpenTouchEditor = viewModel::openTouchEditor,
                                onCreateTouchLayout = viewModel::createNewTouchLayout,
                                onDeleteTouchLayout = viewModel::deleteTouchLayout,
                                onUpdateLayoutParams = { layout, op, sc, hap, dz ->
                                    viewModel.saveTouchLayout(
                                        layout = layout,
                                        controls = TouchControlsSerializer.fromJson(layout.controlsJson),
                                        globalOpacity = op,
                                        globalScale = sc,
                                        hapticEnabled = hap,
                                        stickDeadzone = dz
                                    )
                                },
                                onPermissionsResult = viewModel::refreshBluetoothState,
                                onStartBluetoothScan = viewModel::startBluetoothScan,
                                onStopBluetoothScan = viewModel::stopBluetoothScan,
                                onSelectPreferredBt = viewModel::selectPreferredBluetoothDevice,
                                onUpdateControllerPrefs = viewModel::updateControllerPrefs,
                                onStartButtonRemap = viewModel::startButtonRemapCapture,
                                onCancelButtonRemap = viewModel::cancelButtonRemapCapture,
                                onResetButtonMappings = viewModel::resetButtonMappings,
                                gpuInfo = gpuInfo,
                                drivers = drivers,
                                activeDriver = activeDriver,
                                videoConfig = videoConfig,
                                onSelectDriver = viewModel::setActiveDriver,
                                onImportDriverZip = viewModel::importGpuDriverZip,
                                onDeleteCustomDriver = viewModel::deleteCustomDriver,
                                onUpdateVideoToggles = { async, disk, nce, hud, vsync, limit ->
                                    viewModel.updateVideoToggles(
                                        asyncShaders = async,
                                        diskShaderCache = disk,
                                        nceEnabled = nce,
                                        showFpsHud = hud,
                                        vsync = vsync,
                                        frameLimitPercent = limit
                                    )
                                },
                                onSelectScale = viewModel::setResolutionScale,
                                onToggleDocked = viewModel::setDockedMode,
                                onSelectFilter = viewModel::setScalingFilter,
                                onFsrSharpnessChange = viewModel::setFsrSharpness,
                                onSelectAspectRatio = viewModel::setAspectRatio,
                                onSelectAntiAliasing = viewModel::setAntiAliasing,
                                onApplyPreset = viewModel::applyPerformancePreset,
                                prodKeysStatus = prodKeysStatus,
                                firmwareStatus = firmwareStatus,
                                isImportingSystemFiles = isImportingSystemFiles,
                                onImportProdKeys = viewModel::importProdKeys,
                                onImportTitleKeys = viewModel::importTitleKeys,
                                onClearKeys = viewModel::clearKeys,
                                onImportFirmwareZip = viewModel::importFirmwareZip,
                                onImportFirmwareFolder = viewModel::importFirmwareFolder,
                                onClearFirmware = viewModel::clearFirmware
                            )
                        }
                    }
                }
            }
        }
    }
}
