package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DeveloperBoard
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.GpuDriverEntity
import com.example.data.model.EmulatorVideoConfig
import com.example.hardware.DeviceGpuInfo
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.ElevatedAluminum
import com.example.ui.theme.EmeraldLive
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NeonCrimson
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VioletShader

@Composable
fun GpuDriverScreen(
    gpuInfo: DeviceGpuInfo?,
    drivers: List<GpuDriverEntity>,
    videoConfig: EmulatorVideoConfig,
    onSelectDriver: (GpuDriverEntity) -> Unit,
    onImportDriverZip: (Uri) -> Unit,
    onDeleteCustomDriver: (GpuDriverEntity) -> Unit,
    onUpdateVideoToggles: (Boolean?, Boolean?, Boolean?, Boolean?) -> Unit,
    modifier: Modifier = Modifier
) {
    val zipPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let(onImportDriverZip)
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Real Device GPU Inspector Card
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, VioletShader.copy(alpha = 0.55f)),
                colors = CardDefaults.cardColors(containerColor = SlateSurface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.Memory, contentDescription = null, tint = VioletShader)
                        Text("Deteksi Perangkat Keras GPU", style = MaterialTheme.typography.titleMedium)
                    }

                    if (gpuInfo != null) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(ElevatedAluminum)
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            HardwareSpecRow("Perangkat", gpuInfo.deviceModel)
                            HardwareSpecRow("SoC / Chipset", gpuInfo.socName)
                            HardwareSpecRow("Renderer GPU", gpuInfo.glRenderer)
                            HardwareSpecRow("Dukungan API", gpuInfo.vulkanVersionLabel)
                            HardwareSpecRow("RAM Sistem", gpuInfo.totalRamGb)
                        }

                        Surface(
                            color = if (gpuInfo.isAdreno) EmeraldLive.copy(alpha = 0.14f) else AmberWarn.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                text = gpuInfo.recommendation,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (gpuInfo.isAdreno) EmeraldLive else AmberWarn,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    } else {
                        Text("Membaca kapabilitas Vulkan & OpenGL ES perangkat...", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                }
            }
        }

        // Driver Header & Import Button
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Manajer Driver GPU", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "Ganti driver Vulkan (Mesa Turnip / Adreno) untuk kompatibilitas game lebih luas.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = { zipPicker.launch(arrayOf("application/zip", "application/octet-stream", "*/*")) },
                    colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = ObsidianBg),
                    modifier = Modifier.testTag("install_driver_zip_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Pasang .ZIP", fontWeight = FontWeight.Bold)
                }
            }
        }

        // Driver Cards
        items(drivers, key = { it.id }) { driver ->
            Card(
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(
                    width = if (driver.isActive) 1.5.dp else 1.dp,
                    color = if (driver.isActive) NeonCyan else HairlineBorder
                ),
                colors = CardDefaults.cardColors(
                    containerColor = if (driver.isActive) ElevatedAluminum else SlateSurface
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSelectDriver(driver) }
                    .testTag("driver_card_${driver.id}")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = if (driver.isActive) Icons.Filled.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                        contentDescription = if (driver.isActive) "Aktif" else "Pilih driver",
                        tint = if (driver.isActive) EmeraldLive else TextSecondary,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(driver.name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                            Surface(
                                color = if (driver.isBuiltIn) NeonCyan.copy(alpha = 0.14f) else VioletShader.copy(alpha = 0.18f),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = driver.version,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (driver.isBuiltIn) NeonCyan else VioletShader,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                )
                            }
                        }

                        Text(
                            text = "${driver.vendor} • ${driver.vulkanApiVersion}",
                            fontFamily = JetBrainsMonoFontFamily,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                        Text(
                            text = "Target: ${driver.supportedArch}",
                            style = MaterialTheme.typography.labelSmall,
                            color = NeonCyan.copy(alpha = 0.85f)
                        )
                        Text(
                            text = driver.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                    if (!driver.isBuiltIn) {
                        IconButton(onClick = { onDeleteCustomDriver(driver) }) {
                            Icon(Icons.Filled.DeleteOutline, contentDescription = "Hapus Driver", tint = NeonCrimson)
                        }
                    }
                }
            }
        }

        // Shader & NCE Pipeline Settings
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
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.DeveloperBoard, contentDescription = null, tint = NeonCyan)
                        Text("Pipeline Shader & CPU", style = MaterialTheme.typography.titleMedium)
                    }

                    DriverToggleRow(
                        title = "Native Code Execution (NCE)",
                        subtitle = "Eksekusi instruksi ARM64 langsung tanpa JIT untuk performa maksimal",
                        checked = videoConfig.nceEnabled,
                        onCheckedChange = { onUpdateVideoToggles(null, null, it, null) }
                    )
                    DriverToggleRow(
                        title = "Kompilasi Shader Asinkron",
                        subtitle = "Mencegah patah-patah (stutter) saat shader baru dirender",
                        checked = videoConfig.asyncShaders,
                        onCheckedChange = { onUpdateVideoToggles(it, null, null, null) }
                    )
                    DriverToggleRow(
                        title = "Cache Shader Disk",
                        subtitle = "Simpan shader terkompilasi agar loading berikutnya lebih cepat",
                        checked = videoConfig.diskShaderCache,
                        onCheckedChange = { onUpdateVideoToggles(null, it, null, null) }
                    )
                    DriverToggleRow(
                        title = "Tampilkan HUD FPS & Frametime",
                        subtitle = "Pantau performa GPU & suhu waktu nyata saat bermain",
                        checked = videoConfig.showFpsHud,
                        onCheckedChange = { onUpdateVideoToggles(null, null, null, it) }
                    )
                }
            }
        }
    }
}

@Composable
private fun HardwareSpecRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        Text(
            text = value,
            fontFamily = JetBrainsMonoFontFamily,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun DriverToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
