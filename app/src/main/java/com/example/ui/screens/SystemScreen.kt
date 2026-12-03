package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.FirmwareStatus
import com.example.data.local.ProdKeysStatus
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

@Composable
fun SystemScreen(
    prodKeysStatus: ProdKeysStatus,
    firmwareStatus: FirmwareStatus,
    isImporting: Boolean,
    onImportProdKeys: (Uri) -> Unit,
    onImportTitleKeys: (Uri) -> Unit,
    onClearKeys: () -> Unit,
    onImportFirmwareZip: (Uri) -> Unit,
    onImportFirmwareFolder: (Uri) -> Unit,
    onClearFirmware: () -> Unit,
    modifier: Modifier = Modifier
) {
    val prodKeysPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let(onImportProdKeys)
    }
    val titleKeysPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let(onImportTitleKeys)
    }
    val firmwareZipPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let(onImportFirmwareZip)
    }
    val firmwareFolderPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        uri?.let(onImportFirmwareFolder)
    }

    val isNspXciReady = prodKeysStatus.isInstalled && firmwareStatus.isInstalled

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Readiness Overview Card
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(
                    1.dp,
                    if (isNspXciReady) EmeraldLive.copy(alpha = 0.65f) else AmberWarn.copy(alpha = 0.65f)
                ),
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
                                imageVector = if (isNspXciReady) Icons.Filled.CheckCircle else Icons.Filled.WarningAmber,
                                contentDescription = null,
                                tint = if (isNspXciReady) EmeraldLive else AmberWarn
                            )
                            Text(
                                text = if (isNspXciReady) "Siap Menjalankan NSP & XCI" else "Lengkapi Sistem untuk NSP / XCI",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                        if (isImporting) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = NeonCyan)
                        }
                    }

                    Text(
                        text = "Berkas game komersial (.nsp / .xci) membutuhkan pasangan kunci dekripsi (prod.keys) dan berkas sistem Switch Firmware (.nca) dari konsol Anda.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatusChip(
                            label = if (prodKeysStatus.isInstalled) "prod.keys Aktif" else "prod.keys Kosong",
                            ok = prodKeysStatus.isInstalled,
                            modifier = Modifier.weight(1f)
                        )
                        StatusChip(
                            label = if (firmwareStatus.isInstalled) "Firmware Aktif" else "Firmware Kosong",
                            ok = firmwareStatus.isInstalled,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // prod.keys & title.keys Importer Card
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, if (prodKeysStatus.isInstalled) NeonCyan.copy(alpha = 0.6f) else HairlineBorder),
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
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.Key, contentDescription = null, tint = NeonCyan)
                            Text("Kunci Dekripsi (prod.keys)", style = MaterialTheme.typography.titleMedium)
                        }
                        if (prodKeysStatus.isInstalled) {
                            IconButton(onClick = onClearKeys, modifier = Modifier.testTag("clear_keys_button")) {
                                Icon(Icons.Filled.DeleteOutline, contentDescription = "Hapus Kunci", tint = NeonCrimson)
                            }
                        }
                    }

                    if (prodKeysStatus.isInstalled) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(ElevatedAluminum)
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            KeyDetailRow("Berkas", prodKeysStatus.fileName)
                            KeyDetailRow("Total Kunci Valid", "${prodKeysStatus.totalKeysCount} entri")
                            KeyDetailRow("Header Key", if (prodKeysStatus.hasHeaderKey) "Terverifikasi" else "Tidak ada")
                            KeyDetailRow(
                                "Master Key Tertinggi",
                                if (prodKeysStatus.highestMasterKeyRev >= 0) {
                                    "Rev 0x${prodKeysStatus.highestMasterKeyRev.toString(16).uppercase()} (${prodKeysStatus.estimatedMaxFirmware})"
                                } else "-"
                            )
                            KeyDetailRow(
                                "title.keys (Opsional)",
                                if (prodKeysStatus.hasTitleKeys) "${prodKeysStatus.titleKeysCount} kunci judul" else "Belum dipasang"
                            )
                        }
                    } else {
                        Text(
                            "Belum ada prod.keys terpasang. Pilih berkas prod.keys dari penyimpanan perangkat untuk mendekripsi kontainer PFS0/NCA pada NSP dan XCI.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { prodKeysPicker.launch(arrayOf("*/*")) },
                            enabled = !isImporting,
                            colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = ObsidianBg),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("import_prod_keys_button")
                        ) {
                            Icon(Icons.Filled.Key, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                if (prodKeysStatus.isInstalled) "Ganti prod.keys" else "Impor prod.keys",
                                fontWeight = FontWeight.Bold
                            )
                        }
                        OutlinedButton(
                            onClick = { titleKeysPicker.launch(arrayOf("*/*")) },
                            enabled = !isImporting && prodKeysStatus.isInstalled,
                            border = BorderStroke(1.dp, HairlineBorder),
                            modifier = Modifier.testTag("import_title_keys_button")
                        ) {
                            Text("title.keys")
                        }
                    }
                }
            }
        }

        // Switch Firmware Importer Card
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, if (firmwareStatus.isInstalled) NeonCyan.copy(alpha = 0.6f) else HairlineBorder),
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
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.SystemUpdate, contentDescription = null, tint = NeonCyan)
                            Text("Firmware Sistem Switch", style = MaterialTheme.typography.titleMedium)
                        }
                        if (firmwareStatus.isInstalled) {
                            IconButton(onClick = onClearFirmware, modifier = Modifier.testTag("clear_firmware_button")) {
                                Icon(Icons.Filled.DeleteOutline, contentDescription = "Hapus Firmware", tint = NeonCrimson)
                            }
                        }
                    }

                    if (firmwareStatus.isInstalled) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(ElevatedAluminum)
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            KeyDetailRow("Versi Terdeteksi", firmwareStatus.versionLabel)
                            KeyDetailRow("Jumlah Berkas NCA", "${firmwareStatus.ncaCount} berkas")
                            KeyDetailRow("Sumber", firmwareStatus.sourceType)
                            KeyDetailRow("Total Ukuran", formatFirmwareSize(firmwareStatus.totalSizeBytes))
                        }
                    } else {
                        Text(
                            "Belum ada Firmware Switch terpasang. Impor paket Firmware berformat .ZIP atau pilih folder berisi kumpulan berkas .nca.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { firmwareZipPicker.launch(arrayOf("application/zip", "application/octet-stream", "*/*")) },
                            enabled = !isImporting,
                            colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = ObsidianBg),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("import_firmware_zip_button")
                        ) {
                            Icon(Icons.Filled.Archive, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Impor .ZIP", fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = { firmwareFolderPicker.launch(null) },
                            enabled = !isImporting,
                            border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.6f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonCyan),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("import_firmware_folder_button")
                        ) {
                            Icon(Icons.Filled.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Pilih Folder")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusChip(label: String, ok: Boolean, modifier: Modifier = Modifier) {
    Surface(
        color = if (ok) EmeraldLive.copy(alpha = 0.16f) else NeonCrimson.copy(alpha = 0.14f),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, if (ok) EmeraldLive.copy(alpha = 0.5f) else NeonCrimson.copy(alpha = 0.45f)),
        modifier = modifier
    ) {
        Text(
            text = label,
            fontFamily = JetBrainsMonoFontFamily,
            style = MaterialTheme.typography.labelSmall,
            color = if (ok) EmeraldLive else NeonCrimson,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
        )
    }
}

@Composable
private fun KeyDetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        Text(
            text = value,
            fontFamily = JetBrainsMonoFontFamily,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

private fun formatFirmwareSize(bytes: Long): String {
    if (bytes <= 0L) return "Terverifikasi"
    val mb = bytes / (1024.0 * 1024.0)
    return String.format(java.util.Locale.US, "%.1f MB", mb)
}
