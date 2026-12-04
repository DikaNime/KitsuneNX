package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.ControllerSettings
import com.example.data.local.FirmwareStatus
import com.example.data.local.GpuDriverEntity
import com.example.data.local.ProdKeysStatus
import com.example.data.local.TouchLayoutEntity
import com.example.data.model.ControlButtonId
import com.example.data.model.EmulatorVideoConfig
import com.example.data.model.ResolutionScaleOption
import com.example.data.model.ScalingFilter
import com.example.data.model.TouchControlSpec
import com.example.data.model.AspectRatioMode
import com.example.data.model.AntiAliasingMode
import com.example.data.model.TouchControlsSerializer
import com.example.hardware.BluetoothGamepadDevice
import com.example.hardware.ConnectedGamepadInfo
import com.example.hardware.ControllerLiveState
import com.example.hardware.DeviceGpuInfo
import com.example.ui.theme.ElevatedAluminum
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.TextSecondary

enum class SettingsSection(val title: String) {
    CONTROLS("Kontrol & Gamepad"),
    GPU_DRIVER("Driver GPU & Performa"),
    RESOLUTION("Resolusi & Tampilan"),
    SYSTEM("Sistem (Keys & Firmware)")
}

@Composable
fun SettingsScreen(
    activeSection: SettingsSection?,
    onSelectSection: (SettingsSection?) -> Unit,
    touchLayouts: List<TouchLayoutEntity>,
    activeTouchLayout: TouchLayoutEntity?,
    controllerSettings: ControllerSettings,
    connectedGamepads: List<ConnectedGamepadInfo>,
    pairedBluetoothDevices: List<BluetoothGamepadDevice>,
    discoveredBluetoothDevices: List<BluetoothGamepadDevice>,
    isScanningBluetooth: Boolean,
    bluetoothEnabled: Boolean,
    hasBluetoothPermissions: Boolean,
    requiredBluetoothPermissions: Array<String>,
    liveInputState: ControllerLiveState,
    capturingButton: ControlButtonId?,
    onSelectTouchLayout: (TouchLayoutEntity) -> Unit,
    onOpenTouchEditor: (TouchLayoutEntity) -> Unit,
    onCreateTouchLayout: (String, List<TouchControlSpec>) -> Unit,
    onDeleteTouchLayout: (TouchLayoutEntity) -> Unit,
    onUpdateLayoutParams: (TouchLayoutEntity, Float, Float, Boolean, Float) -> Unit,
    onPermissionsResult: () -> Unit,
    onStartBluetoothScan: () -> Unit,
    onStopBluetoothScan: () -> Unit,
    onSelectPreferredBt: (BluetoothGamepadDevice) -> Unit,
    onUpdateControllerPrefs: (Float?, Boolean?, Boolean?) -> Unit,
    onStartButtonRemap: (ControlButtonId) -> Unit,
    onCancelButtonRemap: () -> Unit,
    onResetButtonMappings: () -> Unit,
    gpuInfo: DeviceGpuInfo?,
    drivers: List<GpuDriverEntity>,
    activeDriver: GpuDriverEntity?,
    videoConfig: EmulatorVideoConfig,
    onSelectDriver: (GpuDriverEntity) -> Unit,
    onImportDriverZip: (Uri) -> Unit,
    onDeleteCustomDriver: (GpuDriverEntity) -> Unit,
    onUpdateVideoToggles: (Boolean?, Boolean?, Boolean?, Boolean?, Boolean?, Int?) -> Unit,
    onSelectScale: (ResolutionScaleOption) -> Unit,
    onToggleDocked: (Boolean) -> Unit,
    onSelectFilter: (ScalingFilter) -> Unit,
    onFsrSharpnessChange: (Int) -> Unit,
    onSelectAspectRatio: (AspectRatioMode) -> Unit,
    onSelectAntiAliasing: (AntiAliasingMode) -> Unit,
    onApplyPreset: (String) -> Unit,
    prodKeysStatus: ProdKeysStatus,
    firmwareStatus: FirmwareStatus,
    isImportingSystemFiles: Boolean,
    onImportProdKeys: (Uri) -> Unit,
    onImportTitleKeys: (Uri) -> Unit,
    onClearKeys: () -> Unit,
    onImportFirmwareZip: (Uri) -> Unit,
    onImportFirmwareFolder: (Uri) -> Unit,
    onClearFirmware: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (activeSection != null) {
        BackHandler {
            onSelectSection(null)
        }
        Column(modifier = modifier.fillMaxSize()) {
            Surface(color = ObsidianBg) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(
                        onClick = { onSelectSection(null) },
                        modifier = Modifier.testTag("settings_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Kembali ke Pengaturan",
                            tint = Color.White
                        )
                    }
                    Text(
                        text = activeSection.title,
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White
                    )
                }
            }
            HorizontalDivider(color = HairlineBorder)

            Box(modifier = Modifier.weight(1f)) {
                when (activeSection) {
                    SettingsSection.CONTROLS -> {
                        ControlsScreen(
                            touchLayouts = touchLayouts,
                            activeTouchLayout = activeTouchLayout,
                            controllerSettings = controllerSettings,
                            connectedGamepads = connectedGamepads,
                            pairedBluetoothDevices = pairedBluetoothDevices,
                            discoveredBluetoothDevices = discoveredBluetoothDevices,
                            isScanningBluetooth = isScanningBluetooth,
                            bluetoothEnabled = bluetoothEnabled,
                            hasBluetoothPermissions = hasBluetoothPermissions,
                            requiredBluetoothPermissions = requiredBluetoothPermissions,
                            liveInputState = liveInputState,
                            capturingButton = capturingButton,
                            onSelectTouchLayout = onSelectTouchLayout,
                            onOpenTouchEditor = onOpenTouchEditor,
                            onCreateTouchLayout = onCreateTouchLayout,
                            onDeleteTouchLayout = onDeleteTouchLayout,
                            onUpdateLayoutParams = onUpdateLayoutParams,
                            onPermissionsResult = onPermissionsResult,
                            onStartBluetoothScan = onStartBluetoothScan,
                            onStopBluetoothScan = onStopBluetoothScan,
                            onSelectPreferredBt = onSelectPreferredBt,
                            onUpdateControllerPrefs = onUpdateControllerPrefs,
                            onStartButtonRemap = onStartButtonRemap,
                            onCancelButtonRemap = onCancelButtonRemap,
                            onResetButtonMappings = onResetButtonMappings
                        )
                    }
                    SettingsSection.GPU_DRIVER -> {
                        GpuDriverScreen(
                            gpuInfo = gpuInfo,
                            drivers = drivers,
                            videoConfig = videoConfig,
                            onSelectDriver = onSelectDriver,
                            onImportDriverZip = onImportDriverZip,
                            onDeleteCustomDriver = onDeleteCustomDriver,
                            onUpdateVideoToggles = { async, disk, nce, hud ->
                                onUpdateVideoToggles(async, disk, nce, hud, null, null)
                            }
                        )
                    }
                    SettingsSection.RESOLUTION -> {
                        ResolutionScreen(
                            videoConfig = videoConfig,
                            onSelectScale = onSelectScale,
                            onToggleDocked = onToggleDocked,
                            onSelectFilter = onSelectFilter,
                            onFsrSharpnessChange = onFsrSharpnessChange,
                            onSelectAspectRatio = onSelectAspectRatio,
                            onSelectAntiAliasing = onSelectAntiAliasing,
                            onUpdateVsyncAndLimit = { vsync, limit ->
                                onUpdateVideoToggles(null, null, null, null, vsync, limit)
                            },
                            onApplyPreset = onApplyPreset
                        )
                    }
                    SettingsSection.SYSTEM -> {
                        SystemScreen(
                            prodKeysStatus = prodKeysStatus,
                            firmwareStatus = firmwareStatus,
                            isImporting = isImportingSystemFiles,
                            onImportProdKeys = onImportProdKeys,
                            onImportTitleKeys = onImportTitleKeys,
                            onClearKeys = onClearKeys,
                            onImportFirmwareZip = onImportFirmwareZip,
                            onImportFirmwareFolder = onImportFirmwareFolder,
                            onClearFirmware = onClearFirmware
                        )
                    }
                }
            }
        }
        return
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(
                modifier = Modifier.padding(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "Pengaturan",
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White
                )
                Text(
                    text = "Kontrol, driver GPU, resolusi, dan file sistem.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
        }

        item {
            SettingsMenuRow(
                icon = Icons.Filled.Gamepad,
                title = "Kontrol & Gamepad",
                subtitle = "${activeTouchLayout?.name ?: "Handheld"} • ${connectedGamepads.size} kontroler terhubung",
                onClick = { onSelectSection(SettingsSection.CONTROLS) },
                modifier = Modifier.testTag("settings_item_controls")
            )
        }

        item {
            SettingsMenuRow(
                icon = Icons.Filled.Memory,
                title = "Driver GPU & Performa",
                subtitle = "${activeDriver?.name ?: "System Vulkan"} • NCE ${if (videoConfig.nceEnabled) "Aktif" else "Mati"}",
                onClick = { onSelectSection(SettingsSection.GPU_DRIVER) },
                modifier = Modifier.testTag("settings_item_driver")
            )
        }

        item {
            SettingsMenuRow(
                icon = Icons.Filled.AspectRatio,
                title = "Resolusi & Tampilan",
                subtitle = "${videoConfig.resolutionScale.resolutionText(videoConfig.dockedMode)} • ${if (videoConfig.dockedMode) "Docked" else "Handheld"}",
                onClick = { onSelectSection(SettingsSection.RESOLUTION) },
                modifier = Modifier.testTag("settings_item_resolution")
            )
        }

        item {
            val keysSummary = if (prodKeysStatus.isInstalled) "Keys OK" else "Keys Kosong"
            val fwSummary = if (firmwareStatus.isInstalled) "FW ${firmwareStatus.versionLabel}" else "FW Kosong"
            SettingsMenuRow(
                icon = Icons.Filled.Key,
                title = "Sistem (Keys & Firmware)",
                subtitle = "$keysSummary • $fwSummary",
                onClick = { onSelectSection(SettingsSection.SYSTEM) },
                modifier = Modifier.testTag("settings_item_system")
            )
        }
    }
}

@Composable
private fun SettingsMenuRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, HairlineBorder),
        colors = CardDefaults.cardColors(containerColor = SlateSurface),
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Surface(
                color = ElevatedAluminum,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, HairlineBorder)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier
                        .padding(10.dp)
                        .size(22.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = TextSecondary
            )
        }
    }
}
