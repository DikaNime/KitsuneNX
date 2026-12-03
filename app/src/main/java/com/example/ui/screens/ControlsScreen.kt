package com.example.ui.screens

import android.content.Intent
import android.provider.Settings
import android.view.KeyEvent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.BluetoothConnected
import androidx.compose.material.icons.filled.BluetoothSearching
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SettingsBluetooth
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.ControllerSettings
import com.example.data.local.TouchLayoutEntity
import com.example.data.model.ControlButtonId
import com.example.data.model.TouchControlSpec
import com.example.data.model.TouchControlsSerializer
import com.example.hardware.BluetoothGamepadDevice
import com.example.hardware.ConnectedGamepadInfo
import com.example.hardware.ControllerLiveState
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.ElevatedAluminum
import com.example.ui.theme.EmeraldLive
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NeonCrimson
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary
import kotlin.math.roundToInt

@Composable
fun ControlsScreen(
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
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var newLayoutName by remember { mutableStateOf("") }

    val btPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        onPermissionsResult()
    }

    Column(modifier = modifier.fillMaxSize()) {
        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = SlateSurface,
            contentColor = NeonCyan,
            indicator = { tabPositions ->
                TabRowDefaults.SecondaryIndicator(
                    modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                    color = NeonCyan
                )
            }
        ) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("Kontrol Sentuh") },
                icon = { Icon(Icons.Filled.TouchApp, contentDescription = null) },
                modifier = Modifier.testTag("tab_touch_controls")
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("Bluetooth & Gamepad") },
                icon = { Icon(Icons.Filled.Bluetooth, contentDescription = null) },
                modifier = Modifier.testTag("tab_bluetooth_controls")
            )
        }

        if (selectedTab == 0) {
            TouchControlsTab(
                touchLayouts = touchLayouts,
                activeLayout = activeTouchLayout,
                onSelectLayout = onSelectTouchLayout,
                onOpenEditor = onOpenTouchEditor,
                onCreateClick = { showCreateDialog = true },
                onDeleteLayout = onDeleteTouchLayout,
                onUpdateParams = onUpdateLayoutParams
            )
        } else {
            BluetoothGamepadTab(
                controllerSettings = controllerSettings,
                connectedGamepads = connectedGamepads,
                pairedBluetoothDevices = pairedBluetoothDevices,
                discoveredBluetoothDevices = discoveredBluetoothDevices,
                isScanningBluetooth = isScanningBluetooth,
                bluetoothEnabled = bluetoothEnabled,
                hasBluetoothPermissions = hasBluetoothPermissions,
                liveInputState = liveInputState,
                capturingButton = capturingButton,
                onRequestPermissions = { btPermissionLauncher.launch(requiredBluetoothPermissions) },
                onStartScan = onStartBluetoothScan,
                onStopScan = onStopBluetoothScan,
                onSelectPreferredBt = onSelectPreferredBt,
                onUpdateControllerPrefs = onUpdateControllerPrefs,
                onStartButtonRemap = onStartButtonRemap,
                onCancelButtonRemap = onCancelButtonRemap,
                onResetButtonMappings = onResetButtonMappings
            )
        }
    }

    if (showCreateDialog) {
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            containerColor = SlateSurface,
            title = { Text("Buat Profil Sentuh Baru") },
            text = {
                OutlinedTextField(
                    value = newLayoutName,
                    onValueChange = { newLayoutName = it },
                    label = { Text("Nama Profil (mis. Action Cepat)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val base = activeTouchLayout?.let { TouchControlsSerializer.fromJson(it.controlsJson) }
                            ?: TouchControlsSerializer.defaultHandheldLayout()
                        onCreateTouchLayout(newLayoutName.ifBlank { "Profil Kustom" }, base)
                        newLayoutName = ""
                        showCreateDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = ObsidianBg)
                ) {
                    Text("Buat")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) { Text("Batal") }
            }
        )
    }
}

@Composable
private fun TouchControlsTab(
    touchLayouts: List<TouchLayoutEntity>,
    activeLayout: TouchLayoutEntity?,
    onSelectLayout: (TouchLayoutEntity) -> Unit,
    onOpenEditor: (TouchLayoutEntity) -> Unit,
    onCreateClick: () -> Unit,
    onDeleteLayout: (TouchLayoutEntity) -> Unit,
    onUpdateParams: (TouchLayoutEntity, Float, Float, Boolean, Float) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (activeLayout != null) {
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.55f)),
                    colors = CardDefaults.cardColors(containerColor = SlateSurface)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "TATA LETAK AKTIF",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = NeonCyan
                                )
                                Text(
                                    text = activeLayout.name,
                                    style = MaterialTheme.typography.titleLarge
                                )
                                Text(
                                    text = activeLayout.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                            Button(
                                onClick = { onOpenEditor(activeLayout) },
                                colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = ObsidianBg),
                                modifier = Modifier.testTag("open_touch_editor_button")
                            ) {
                                Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Ubah Posisi", fontWeight = FontWeight.Bold)
                            }
                        }

                        // Opacity Slider
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Opasitas Tombol Sentuh", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "${(activeLayout.globalOpacity * 100).roundToInt()}%",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    color = NeonCyan
                                )
                            }
                            Slider(
                                value = activeLayout.globalOpacity,
                                onValueChange = {
                                    onUpdateParams(activeLayout, it, activeLayout.globalScale, activeLayout.hapticEnabled, activeLayout.stickDeadzone)
                                },
                                valueRange = 0.25f..1.0f,
                                colors = SliderDefaults.colors(thumbColor = NeonCyan, activeTrackColor = NeonCyan)
                            )
                        }

                        // Global Scale Slider
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Skala Ukuran Global", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "${String.format(java.util.Locale.US, "%.2f", activeLayout.globalScale)}x",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    color = NeonCyan
                                )
                            }
                            Slider(
                                value = activeLayout.globalScale,
                                onValueChange = {
                                    onUpdateParams(activeLayout, activeLayout.globalOpacity, it, activeLayout.hapticEnabled, activeLayout.stickDeadzone)
                                },
                                valueRange = 0.7f..1.4f,
                                colors = SliderDefaults.colors(thumbColor = NeonCyan, activeTrackColor = NeonCyan)
                            )
                        }

                        // Stick Deadzone Slider
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Deadzone Analog Sentuh", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "${(activeLayout.stickDeadzone * 100).roundToInt()}%",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    color = NeonCyan
                                )
                            }
                            Slider(
                                value = activeLayout.stickDeadzone,
                                onValueChange = {
                                    onUpdateParams(activeLayout, activeLayout.globalOpacity, activeLayout.globalScale, activeLayout.hapticEnabled, it)
                                },
                                valueRange = 0.02f..0.30f,
                                colors = SliderDefaults.colors(thumbColor = NeonCyan, activeTrackColor = NeonCyan)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("Umpan Balik Getar Haptik", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "Getaran singkat responsif saat tombol ditekan",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                            Switch(
                                checked = activeLayout.hapticEnabled,
                                onCheckedChange = {
                                    onUpdateParams(activeLayout, activeLayout.globalOpacity, activeLayout.globalScale, it, activeLayout.stickDeadzone)
                                }
                            )
                        }
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Daftar Profil Kontrol Sentuh", style = MaterialTheme.typography.titleMedium)
                OutlinedButton(
                    onClick = onCreateClick,
                    border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.6f)),
                    modifier = Modifier.testTag("create_touch_profile_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Profil Baru")
                }
            }
        }

        items(touchLayouts, key = { it.id }) { layout ->
            Card(
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(
                    1.dp,
                    if (layout.isActive) NeonCyan else HairlineBorder
                ),
                colors = CardDefaults.cardColors(
                    containerColor = if (layout.isActive) ElevatedAluminum else SlateSurface
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSelectLayout(layout) }
                    .testTag("touch_layout_card_${layout.id}")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(layout.name, style = MaterialTheme.typography.titleMedium)
                            if (layout.isActive) {
                                Surface(
                                    color = EmeraldLive.copy(alpha = 0.16f),
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        "AKTIF",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = EmeraldLive,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                        Text(layout.description, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                    Row {
                        IconButton(onClick = { onOpenEditor(layout) }) {
                            Icon(Icons.Filled.Edit, contentDescription = "Edit Tata Letak", tint = NeonCyan)
                        }
                        if (touchLayouts.size > 1 && !layout.isActive) {
                            IconButton(onClick = { onDeleteLayout(layout) }) {
                                Icon(Icons.Filled.DeleteOutline, contentDescription = "Hapus Profil", tint = NeonCrimson)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BluetoothGamepadTab(
    controllerSettings: ControllerSettings,
    connectedGamepads: List<ConnectedGamepadInfo>,
    pairedBluetoothDevices: List<BluetoothGamepadDevice>,
    discoveredBluetoothDevices: List<BluetoothGamepadDevice>,
    isScanningBluetooth: Boolean,
    bluetoothEnabled: Boolean,
    hasBluetoothPermissions: Boolean,
    liveInputState: ControllerLiveState,
    capturingButton: ControlButtonId?,
    onRequestPermissions: () -> Unit,
    onStartScan: () -> Unit,
    onStopScan: () -> Unit,
    onSelectPreferredBt: (BluetoothGamepadDevice) -> Unit,
    onUpdateControllerPrefs: (Float?, Boolean?, Boolean?) -> Unit,
    onStartButtonRemap: (ControlButtonId) -> Unit,
    onCancelButtonRemap: () -> Unit,
    onResetButtonMappings: () -> Unit
) {
    val context = LocalContext.current

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (!hasBluetoothPermissions) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, AmberWarn.copy(alpha = 0.7f)),
                    colors = CardDefaults.cardColors(containerColor = SlateSurface)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Filled.BluetoothSearching, contentDescription = null, tint = AmberWarn)
                            Text("Izin Bluetooth Diperlukan", style = MaterialTheme.typography.titleMedium)
                        }
                        Text(
                            "Berikan izin Bluetooth untuk mendeteksi dan menghubungkan kontroler nirkabel seperti Switch Pro Controller, DualSense, Xbox, atau 8BitDo.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                        Button(
                            onClick = onRequestPermissions,
                            colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = ObsidianBg),
                            modifier = Modifier.testTag("grant_bluetooth_button")
                        ) {
                            Text("Izinkan Akses Bluetooth", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Connected Gamepads (HID / Bluetooth / USB)
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, HairlineBorder),
                colors = CardDefaults.cardColors(containerColor = SlateSurface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Gamepad,
                                contentDescription = null,
                                tint = if (connectedGamepads.isNotEmpty()) EmeraldLive else TextSecondary
                            )
                            Text("Kontroler Terhubung (${connectedGamepads.size})", style = MaterialTheme.typography.titleMedium)
                        }
                        Surface(
                            color = if (bluetoothEnabled) NeonCyan.copy(alpha = 0.16f) else NeonCrimson.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = if (bluetoothEnabled) "BT ON" else "BT OFF",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (bluetoothEnabled) NeonCyan else NeonCrimson,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    if (connectedGamepads.isEmpty()) {
                        Text(
                            "Belum ada gamepad fisik aktif terdeteksi oleh Android InputManager. Hubungkan kontroler pihak ketiga via Bluetooth atau OTG.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    } else {
                        connectedGamepads.forEach { pad ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(ElevatedAluminum)
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(pad.name, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        "${pad.vendorType.label} • VID:${pad.vendorId.toString(16)} PID:${pad.productId.toString(16)}",
                                        fontFamily = JetBrainsMonoFontFamily,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary
                                    )
                                }
                                Icon(Icons.Filled.CheckCircle, contentDescription = "Terhubung", tint = EmeraldLive)
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { if (isScanningBluetooth) onStopScan() else onStartScan() },
                            enabled = hasBluetoothPermissions && bluetoothEnabled,
                            colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = ObsidianBg),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("scan_bluetooth_button")
                        ) {
                            if (isScanningBluetooth) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = ObsidianBg
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("Hentikan Pindai")
                            } else {
                                Icon(Icons.Filled.BluetoothSearching, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Pindai Nirkabel")
                            }
                        }
                        OutlinedButton(
                            onClick = {
                                context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS))
                            },
                            border = BorderStroke(1.dp, HairlineBorder),
                            modifier = Modifier.testTag("open_os_bluetooth_settings")
                        ) {
                            Icon(Icons.Filled.SettingsBluetooth, contentDescription = "Pengaturan Bluetooth Sistem", modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Pairing OS")
                        }
                    }
                }
            }
        }

        // Live Gamepad Analog & Button Tester
        item {
            LiveGamepadTesterCard(liveState = liveInputState)
        }

        // Paired & Discovered Bluetooth Devices
        if (pairedBluetoothDevices.isNotEmpty() || discoveredBluetoothDevices.isNotEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, HairlineBorder),
                    colors = CardDefaults.cardColors(containerColor = SlateSurface)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Perangkat Bluetooth Terpasang & Terdeteksi", style = MaterialTheme.typography.titleMedium)

                        (pairedBluetoothDevices + discoveredBluetoothDevices)
                            .distinctBy { it.address }
                            .forEach { bt ->
                                val isPreferred = controllerSettings.preferredBluetoothAddress == bt.address
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (isPreferred) NeonCyan.copy(alpha = 0.14f) else ElevatedAluminum)
                                        .border(
                                            1.dp,
                                            if (isPreferred) NeonCyan else Color.Transparent,
                                            RoundedCornerShape(12.dp)
                                        )
                                        .clickable { onSelectPreferredBt(bt) }
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = if (bt.isBonded) Icons.Filled.BluetoothConnected else Icons.Filled.Bluetooth,
                                            contentDescription = null,
                                            tint = if (bt.isLikelyController) NeonCyan else TextSecondary
                                        )
                                        Column {
                                            Text(bt.name, style = MaterialTheme.typography.titleSmall)
                                            Text(
                                                "${bt.address} • ${if (bt.isBonded) "Terpasang" else "Tersedia"}",
                                                fontFamily = JetBrainsMonoFontFamily,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = TextSecondary
                                            )
                                        }
                                    }
                                    if (isPreferred) {
                                        Text("UTAMA", style = MaterialTheme.typography.labelSmall, color = NeonCyan)
                                    }
                                }
                            }
                    }
                }
            }
        }

        // Controller Deadzone & Vibration
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, HairlineBorder),
                colors = CardDefaults.cardColors(containerColor = SlateSurface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Kalibrasi Kontroler Nirkabel", style = MaterialTheme.typography.titleMedium)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Deadzone Analog Gamepad", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "${(controllerSettings.deadzone * 100).roundToInt()}%",
                            fontFamily = JetBrainsMonoFontFamily,
                            color = NeonCyan
                        )
                    }
                    Slider(
                        value = controllerSettings.deadzone,
                        onValueChange = { onUpdateControllerPrefs(it, null, null) },
                        valueRange = 0.02f..0.35f,
                        colors = SliderDefaults.colors(thumbColor = NeonCyan, activeTrackColor = NeonCyan)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("HD Rumble / Getar Kontroler", style = MaterialTheme.typography.titleSmall)
                            Text("Teruskan efek getar ke gamepad Bluetooth", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                        Switch(
                            checked = controllerSettings.rumbleEnabled,
                            onCheckedChange = { onUpdateControllerPrefs(null, it, null) }
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Sembunyikan Sentuh Otomatis", style = MaterialTheme.typography.titleSmall)
                            Text("Sembunyikan overlay sentuh saat kontroler BT terhubung", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                        Switch(
                            checked = controllerSettings.autoSwitchToGamepad,
                            onCheckedChange = { onUpdateControllerPrefs(null, null, it) }
                        )
                    }
                }
            }
        }

        // Button Remapping Section
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, HairlineBorder),
                colors = CardDefaults.cardColors(containerColor = SlateSurface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Pemetaan Tombol Kontroler", style = MaterialTheme.typography.titleMedium)
                            Text("Ketuk tombol lalu tekan tombol di gamepad Bluetooth Anda", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                        IconButton(onClick = onResetButtonMappings) {
                            Icon(Icons.Filled.Refresh, contentDescription = "Reset Pemetaan", tint = TextSecondary)
                        }
                    }

                    ControlButtonId.mappableButtons.forEach { btn ->
                        val isCapturing = capturingButton == btn
                        val assignedKeyCode = controllerSettings.buttonMappings[btn] ?: btn.defaultKeyCode
                        val keyName = KeyEvent.keyCodeToString(assignedKeyCode).removePrefix("KEYCODE_")
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isCapturing) AmberWarn.copy(alpha = 0.16f) else ElevatedAluminum)
                                .border(
                                    1.dp,
                                    if (isCapturing) AmberWarn else Color.Transparent,
                                    RoundedCornerShape(12.dp)
                                )
                                .clickable {
                                    if (isCapturing) onCancelButtonRemap() else onStartButtonRemap(btn)
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                                .testTag("remap_${btn.name}"),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(btn.displayLabel, style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = if (isCapturing) "Tekan tombol gamepad..." else keyName,
                                fontFamily = JetBrainsMonoFontFamily,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isCapturing) AmberWarn else NeonCyan
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveGamepadTesterCard(liveState: ControllerLiveState) {
    Card(
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, HairlineBorder),
        colors = CardDefaults.cardColors(containerColor = SlateSurface)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Monitor Input Real-Time", style = MaterialTheme.typography.titleMedium)
                Text(
                    text = liveState.lastKeyName,
                    fontFamily = JetBrainsMonoFontFamily,
                    style = MaterialTheme.typography.labelSmall,
                    color = NeonCyan
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                StickRadarBox(label = "L-STICK", x = liveState.leftStickX, y = liveState.leftStickY, accent = NeonCyan)
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        StatusButtonPill("ZL", ControlButtonId.BTN_ZL in liveState.pressedButtons, NeonCyan)
                        StatusButtonPill("L", ControlButtonId.BTN_L in liveState.pressedButtons, NeonCyan)
                        StatusButtonPill("R", ControlButtonId.BTN_R in liveState.pressedButtons, NeonCrimson)
                        StatusButtonPill("ZR", ControlButtonId.BTN_ZR in liveState.pressedButtons, NeonCrimson)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        StatusButtonPill("Y", ControlButtonId.BTN_Y in liveState.pressedButtons, NeonCrimson)
                        StatusButtonPill("X", ControlButtonId.BTN_X in liveState.pressedButtons, NeonCrimson)
                        StatusButtonPill("B", ControlButtonId.BTN_B in liveState.pressedButtons, NeonCrimson)
                        StatusButtonPill("A", ControlButtonId.BTN_A in liveState.pressedButtons, NeonCrimson)
                    }
                }
                StickRadarBox(label = "R-STICK", x = liveState.rightStickX, y = liveState.rightStickY, accent = NeonCrimson)
            }
        }
    }
}

@Composable
private fun StickRadarBox(label: String, x: Float, y: Float, accent: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Canvas(modifier = Modifier.size(64.dp)) {
            val r = size.minDimension / 2f
            val c = Offset(size.width / 2f, size.height / 2f)
            drawCircle(ObsidianBg, r, c)
            drawCircle(HairlineBorder, r, c, style = Stroke(2f))
            drawLine(HairlineBorder, Offset(c.x - r, c.y), Offset(c.x + r, c.y), 1f)
            drawLine(HairlineBorder, Offset(c.x, c.y - r), Offset(c.x, c.y + r), 1f)
            val dot = Offset(c.x + x * (r * 0.72f), c.y + y * (r * 0.72f))
            drawCircle(accent, 9f, dot)
        }
        Text(
            text = "$label (${String.format(java.util.Locale.US, "%.1f", x)},${String.format(java.util.Locale.US, "%.1f", y)})",
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = 9.sp,
            color = TextMuted
        )
    }
}

@Composable
private fun StatusButtonPill(label: String, active: Boolean, accent: Color) {
    Box(
        modifier = Modifier
            .size(30.dp)
            .clip(CircleShape)
            .background(if (active) accent else ElevatedAluminum)
            .border(1.dp, if (active) accent else HairlineBorder, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 10.sp,
            color = if (active) ObsidianBg else TextSecondary
        )
    }
}
