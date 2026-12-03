package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import android.graphics.BitmapFactory
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.ImageSearch
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.FirmwareStatus
import com.example.data.local.GameEntity
import com.example.data.local.GpuDriverEntity
import com.example.data.local.ProdKeysStatus
import com.example.data.local.TouchLayoutEntity
import com.example.data.model.EmulatorVideoConfig
import com.example.data.model.ResolutionScaleOption
import com.example.hardware.ConnectedGamepadInfo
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

private enum class LibraryFilter(val label: String) {
    ALL("Semua"),
    FAVORITES("Favorit"),
    HOMEBREW("Homebrew .NRO"),
    RETAIL("NSP / XCI")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryScreen(
    games: List<GameEntity>,
    drivers: List<GpuDriverEntity>,
    activeDriver: GpuDriverEntity?,
    touchLayouts: List<TouchLayoutEntity>,
    videoConfig: EmulatorVideoConfig,
    connectedGamepads: List<ConnectedGamepadInfo>,
    prodKeysStatus: ProdKeysStatus,
    firmwareStatus: FirmwareStatus,
    gameFolders: List<String>,
    isScanningGames: Boolean,
    pendingPreflightGame: GameEntity?,
    onLaunchGame: (GameEntity) -> Unit,
    onToggleFavorite: (GameEntity) -> Unit,
    onDeleteGame: (GameEntity) -> Unit,
    onImportGameUri: (Uri) -> Unit,
    onScanGameFolder: (Uri) -> Unit,
    onRescanFolders: () -> Unit,
    onRemoveGameFolder: (String) -> Unit,
    onRefreshCovers: () -> Unit,
    onSaveGameOverrides: (Long, Long?, Float?, Boolean?, Long?) -> Unit,
    onOpenSystemTab: () -> Unit,
    onImportProdKeys: (Uri) -> Unit,
    onImportFirmwareZip: (Uri) -> Unit,
    onForceLaunchPending: () -> Unit,
    onDismissPreflight: () -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var activeFilter by remember { mutableStateOf(LibraryFilter.ALL) }
    var configSheetGame by remember { mutableStateOf<GameEntity?>(null) }

    val romPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let(onImportGameUri)
    }
    val folderPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        uri?.let(onScanGameFolder)
    }
    val quickKeysPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let(onImportProdKeys)
    }
    val quickFirmwarePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let(onImportFirmwareZip)
    }

    val filteredGames = remember(games, searchQuery, activeFilter) {
        games.filter { game ->
            val matchesQuery = searchQuery.isBlank() ||
                game.title.contains(searchQuery, ignoreCase = true) ||
                game.titleId.contains(searchQuery, ignoreCase = true)
            val matchesFilter = when (activeFilter) {
                LibraryFilter.ALL -> true
                LibraryFilter.FAVORITES -> game.isFavorite
                LibraryFilter.HOMEBREW -> game.format == "NRO"
                LibraryFilter.RETAIL -> game.format == "NSP" || game.format == "XCI" || game.format == "NCA"
            }
            matchesQuery && matchesFilter
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                HeroConsoleBanner(
                    activeDriver = activeDriver,
                    videoConfig = videoConfig,
                    gamepadCount = connectedGamepads.size,
                    onScanFolderClick = { folderPicker.launch(null) },
                    onImportFileClick = { romPicker.launch(arrayOf("*/*")) }
                )
            }

            if (isScanningGames) {
                item {
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.6f)),
                        colors = CardDefaults.cardColors(containerColor = SlateSurface)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = NeonCyan
                            )
                            Text(
                                "Memindai folder ROM & mengambil cover Switch...",
                                style = MaterialTheme.typography.bodySmall,
                                color = NeonCyan
                            )
                        }
                    }
                }
            }

            if (gameFolders.isNotEmpty()) {
                item {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        item {
                            FilterChip(
                                selected = true,
                                onClick = onRescanFolders,
                                leadingIcon = {
                                    Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                },
                                label = { Text("Pindai Ulang") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = NeonCyan.copy(alpha = 0.18f),
                                    selectedLabelColor = NeonCyan
                                ),
                                modifier = Modifier.testTag("rescan_folders_chip")
                            )
                        }
                        item {
                            FilterChip(
                                selected = false,
                                onClick = onRefreshCovers,
                                leadingIcon = {
                                    Icon(Icons.Filled.ImageSearch, contentDescription = null, modifier = Modifier.size(16.dp))
                                },
                                label = { Text("Ambil Cover") },
                                modifier = Modifier.testTag("refresh_covers_chip")
                            )
                        }
                        items(gameFolders) { folderUriStr ->
                            val folderName = Uri.decode(folderUriStr)
                                .substringAfterLast(':')
                                .substringAfterLast('/')
                                .ifBlank { "Folder Game" }
                            FilterChip(
                                selected = false,
                                onClick = { onRemoveGameFolder(folderUriStr) },
                                leadingIcon = {
                                    Icon(Icons.Filled.FolderOpen, contentDescription = null, modifier = Modifier.size(15.dp))
                                },
                                trailingIcon = {
                                    Icon(Icons.Filled.Close, contentDescription = "Hapus folder", modifier = Modifier.size(14.dp))
                                },
                                label = { Text(folderName) }
                            )
                        }
                    }
                }
            }

            item {
                SystemReadinessStrip(
                    prodKeysStatus = prodKeysStatus,
                    firmwareStatus = firmwareStatus,
                    onClick = onOpenSystemTab
                )
            }

            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Cari judul game atau Title ID...") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = "Cari game") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = SlateSurface,
                        unfocusedContainerColor = SlateSurface,
                        focusedBorderColor = NeonCyan,
                        unfocusedBorderColor = HairlineBorder
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("library_search_input")
                )
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(LibraryFilter.entries) { filter ->
                        val selected = activeFilter == filter
                        FilterChip(
                            selected = selected,
                            onClick = { activeFilter = filter },
                            label = { Text(filter.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = NeonCyan.copy(alpha = 0.2f),
                                selectedLabelColor = NeonCyan,
                                containerColor = SlateSurface,
                                labelColor = TextSecondary
                            ),
                            modifier = Modifier.testTag("filter_${filter.name.lowercase()}")
                        )
                    }
                }
            }

            if (filteredGames.isEmpty()) {
                item {
                    EmptyLibraryCard(
                        hasAnyGames = games.isNotEmpty(),
                        onScanFolderClick = { folderPicker.launch(null) },
                        onAddFileClick = { romPicker.launch(arrayOf("*/*")) }
                    )
                }
            } else {
                items(filteredGames, key = { it.id }) { game ->
                    GameLibraryCard(
                        game = game,
                        drivers = drivers,
                        videoConfig = videoConfig,
                        onLaunch = { onLaunchGame(game) },
                        onToggleFavorite = { onToggleFavorite(game) },
                        onOpenConfig = { configSheetGame = game },
                        onDelete = { onDeleteGame(game) }
                    )
                }
            }
        }

        FloatingActionButton(
            onClick = { folderPicker.launch(null) },
            containerColor = NeonCyan,
            contentColor = ObsidianBg,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag("add_rom_fab")
        ) {
            Icon(Icons.Filled.FolderOpen, contentDescription = "Pindai Folder ROM Switch")
        }
    }

    configSheetGame?.let { targetGame ->
        PerGameConfigSheet(
            game = targetGame,
            drivers = drivers,
            touchLayouts = touchLayouts,
            globalConfig = videoConfig,
            onDismiss = { configSheetGame = null },
            onSave = { driverId, resScale, docked, layoutId ->
                onSaveGameOverrides(targetGame.id, driverId, resScale, docked, layoutId)
                configSheetGame = null
            }
        )
    }

    pendingPreflightGame?.let { target ->
        AlertDialog(
            onDismissRequest = onDismissPreflight,
            containerColor = SlateSurface,
            title = { Text("Sistem Diperlukan untuk ${target.format}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Berkas ${target.title} (${target.format}) memerlukan prod.keys dan Switch Firmware agar dapat didekripsi dengan benar.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    Text(
                        text = "• prod.keys: ${if (prodKeysStatus.isInstalled) "Terpasang (${prodKeysStatus.totalKeysCount} kunci)" else "Belum dipasang"}",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (prodKeysStatus.isInstalled) EmeraldLive else NeonCrimson
                    )
                    Text(
                        text = "• Firmware: ${if (firmwareStatus.isInstalled) "${firmwareStatus.versionLabel} (${firmwareStatus.ncaCount} NCA)" else "Belum dipasang"}",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (firmwareStatus.isInstalled) EmeraldLive else NeonCrimson
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { quickKeysPicker.launch(arrayOf("*/*")) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(if (prodKeysStatus.isInstalled) "Ganti Keys" else "Impor Keys")
                        }
                        OutlinedButton(
                            onClick = { quickFirmwarePicker.launch(arrayOf("*/*")) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(if (firmwareStatus.isInstalled) "Ganti FW" else "Impor FW")
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = onForceLaunchPending,
                    colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = ObsidianBg)
                ) {
                    Text("Jalankan Tetap")
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissPreflight) {
                    Text("Tutup")
                }
            }
        )
    }
}

@Composable
private fun SystemReadinessStrip(
    prodKeysStatus: ProdKeysStatus,
    firmwareStatus: FirmwareStatus,
    onClick: () -> Unit
) {
    val allReady = prodKeysStatus.isInstalled && firmwareStatus.isInstalled
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(
            1.dp,
            if (allReady) EmeraldLive.copy(alpha = 0.55f) else AmberWarn.copy(alpha = 0.55f)
        ),
        colors = CardDefaults.cardColors(containerColor = SlateSurface),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("library_system_readiness_strip")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Key,
                    contentDescription = null,
                    tint = if (prodKeysStatus.isInstalled) EmeraldLive else AmberWarn,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = if (prodKeysStatus.isInstalled) "Keys (${prodKeysStatus.totalKeysCount})" else "Impor prod.keys",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (prodKeysStatus.isInstalled) EmeraldLive else AmberWarn
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.SystemUpdate,
                    contentDescription = null,
                    tint = if (firmwareStatus.isInstalled) EmeraldLive else AmberWarn,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = if (firmwareStatus.isInstalled) "FW ${firmwareStatus.ncaCount} NCA" else "Impor Firmware",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (firmwareStatus.isInstalled) EmeraldLive else AmberWarn
                )
            }
        }
    }
}

@Composable
private fun HeroConsoleBanner(
    activeDriver: GpuDriverEntity?,
    videoConfig: EmulatorVideoConfig,
    gamepadCount: Int,
    onScanFolderClick: () -> Unit,
    onImportFileClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.dp, HairlineBorder),
        colors = CardDefaults.cardColors(containerColor = SlateSurface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Image(
                painter = painterResource(id = R.drawable.img_console_hero),
                contentDescription = "KitsuneNX Console Runtime Banner",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(172.dp)
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                ObsidianBg.copy(alpha = 0.28f),
                                ObsidianBg.copy(alpha = 0.88f),
                                SlateSurface
                            )
                        )
                    )
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = NeonCyan.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.5f))
                    ) {
                        Text(
                            text = "YUZU FORK • NCE ENGINE",
                            style = MaterialTheme.typography.labelSmall,
                            color = NeonCyan,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    Surface(
                        color = if (gamepadCount > 0) EmeraldLive.copy(alpha = 0.16f) else ElevatedAluminum.copy(alpha = 0.85f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.SportsEsports,
                                contentDescription = null,
                                tint = if (gamepadCount > 0) EmeraldLive else TextSecondary,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = if (gamepadCount > 0) "$gamepadCount BT Aktif" else "Sentuh Aktif",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (gamepadCount > 0) EmeraldLive else TextSecondary
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "KitsuneNX Studio",
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White
                )
                Text(
                    text = "Driver: ${activeDriver?.name ?: "System Vulkan"} • ${videoConfig.resolutionScale.resolutionText(videoConfig.dockedMode)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onScanFolderClick,
                        colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = ObsidianBg),
                        modifier = Modifier.testTag("hero_scan_folder_button")
                    ) {
                        Icon(Icons.Filled.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Pindai Folder", fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = onImportFileClick,
                        border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.7f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonCyan),
                        modifier = Modifier.testTag("hero_import_rom_button")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("1 File")
                    }
                }
            }
        }
    }
}

@Composable
private fun GameLibraryCard(
    game: GameEntity,
    drivers: List<GpuDriverEntity>,
    videoConfig: EmulatorVideoConfig,
    onLaunch: () -> Unit,
    onToggleFavorite: () -> Unit,
    onOpenConfig: () -> Unit,
    onDelete: () -> Unit
) {
    val coverRes = when (game.coverKey) {
        "fantasy" -> R.drawable.img_cover_fantasy
        "retro" -> R.drawable.img_cover_retro
        else -> R.drawable.img_cover_cyber
    }
    val customDriver = drivers.firstOrNull { it.id == game.customDriverId }
    val effScale = game.customResolutionMultiplier?.let { ResolutionScaleOption.fromMultiplier(it) }
        ?: videoConfig.resolutionScale
    val effDocked = game.customDockedMode ?: videoConfig.dockedMode

    Card(
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, HairlineBorder),
        colors = CardDefaults.cardColors(containerColor = SlateSurface),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("game_card_${game.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(width = 92.dp, height = 104.dp)
                    .clip(RoundedCornerShape(12.dp))
            ) {
                val customCoverBitmap by produceState<ImageBitmap?>(initialValue = null, key1 = game.coverFilePath) {
                    val path = game.coverFilePath
                    value = if (path != null) {
                        withContext(Dispatchers.IO) {
                            runCatching {
                                BitmapFactory.decodeFile(path)?.asImageBitmap()
                            }.getOrNull()
                        }
                    } else null
                }

                if (customCoverBitmap != null) {
                    Image(
                        bitmap = customCoverBitmap!!,
                        contentDescription = game.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Image(
                        painter = painterResource(id = coverRes),
                        contentDescription = game.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Surface(
                    color = ObsidianBg.copy(alpha = 0.85f),
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp)
                ) {
                    Text(
                        text = game.format,
                        style = MaterialTheme.typography.labelSmall,
                        color = NeonCyan,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Text(
                        text = game.title,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = onToggleFavorite,
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("favorite_game_${game.id}")
                    ) {
                        Icon(
                            imageVector = if (game.isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                            contentDescription = "Favorit",
                            tint = if (game.isFavorite) NeonCrimson else TextMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Text(
                    text = "${game.titleId} • ${formatSize(game.fileSizeBytes)}",
                    fontFamily = JetBrainsMonoFontFamily,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )

                Text(
                    text = game.compatibilityNote,
                    style = MaterialTheme.typography.bodySmall,
                    color = EmeraldLive
                )

                Text(
                    text = "${effScale.label} (${effScale.resolutionText(effDocked)}) • ${customDriver?.name ?: "Driver Global"}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = onLaunch,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NeonCyan,
                            contentColor = ObsidianBg
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                        modifier = Modifier
                            .height(38.dp)
                            .testTag("launch_game_${game.id}")
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Mainkan", fontWeight = FontWeight.Bold)
                    }

                    IconButton(
                        onClick = onOpenConfig,
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("config_game_${game.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Tune,
                            contentDescription = "Pengaturan Game",
                            tint = TextSecondary
                        )
                    }

                    if (!game.isBuiltInHomebrew) {
                        IconButton(
                            onClick = onDelete,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DeleteOutline,
                                contentDescription = "Hapus ROM",
                                tint = NeonCrimson.copy(alpha = 0.85f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyLibraryCard(
    hasAnyGames: Boolean,
    onScanFolderClick: () -> Unit,
    onAddFileClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, HairlineBorder),
        colors = CardDefaults.cardColors(containerColor = SlateSurface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.Memory,
                contentDescription = null,
                tint = NeonCyan,
                modifier = Modifier.size(44.dp)
            )
            Text(
                text = if (hasAnyGames) "Tidak ada game yang cocok" else "Pustaka Game Masih Kosong",
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                text = if (hasAnyGames) {
                    "Ubah kata kunci pencarian atau filter kategori di atas."
                } else {
                    "Pindai folder penyimpanan game Switch (.NSP, .XCI, .NRO) untuk memuat daftar game beserta cover-nya secara otomatis."
                },
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onScanFolderClick,
                    colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = ObsidianBg)
                ) {
                    Icon(Icons.Filled.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Pindai Folder", fontWeight = FontWeight.Bold)
                }
                OutlinedButton(onClick = onAddFileClick) {
                    Text("1 File")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PerGameConfigSheet(
    game: GameEntity,
    drivers: List<GpuDriverEntity>,
    touchLayouts: List<TouchLayoutEntity>,
    globalConfig: EmulatorVideoConfig,
    onDismiss: () -> Unit,
    onSave: (Long?, Float?, Boolean?, Long?) -> Unit
) {
    var selectedDriverId by remember(game) { mutableStateOf(game.customDriverId) }
    var selectedRes by remember(game) { mutableStateOf(game.customResolutionMultiplier) }
    var selectedDocked by remember(game) { mutableStateOf(game.customDockedMode) }
    var selectedLayoutId by remember(game) { mutableStateOf(game.customLayoutId) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = SlateSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Profil Khusus: ${game.title}",
                style = MaterialTheme.typography.titleLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Text("Driver GPU Khusus Game", style = MaterialTheme.typography.titleSmall, color = NeonCyan)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = selectedDriverId == null,
                        onClick = { selectedDriverId = null },
                        label = { Text("Ikuti Global") }
                    )
                }
                items(drivers) { driver ->
                    FilterChip(
                        selected = selectedDriverId == driver.id,
                        onClick = { selectedDriverId = driver.id },
                        label = { Text(driver.name) }
                    )
                }
            }

            Text("Skala Resolusi Khusus", style = MaterialTheme.typography.titleSmall, color = NeonCyan)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = selectedRes == null,
                        onClick = { selectedRes = null },
                        label = { Text("Global (${globalConfig.resolutionScale.label})") }
                    )
                }
                items(ResolutionScaleOption.entries) { opt ->
                    FilterChip(
                        selected = selectedRes == opt.multiplier,
                        onClick = { selectedRes = opt.multiplier },
                        label = { Text(opt.label) }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Mode Docked (1080p Base)", style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = if (selectedDocked == null) "Mengikuti pengaturan global" else if (selectedDocked == true) "Aktif (1080p)" else "Handheld (720p)",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
                Switch(
                    checked = selectedDocked ?: globalConfig.dockedMode,
                    onCheckedChange = { selectedDocked = it }
                )
            }

            Text("Tata Letak Sentuh", style = MaterialTheme.typography.titleSmall, color = NeonCyan)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = selectedLayoutId == null,
                        onClick = { selectedLayoutId = null },
                        label = { Text("Ikuti Aktif") }
                    )
                }
                items(touchLayouts) { layout ->
                    FilterChip(
                        selected = selectedLayoutId == layout.id,
                        onClick = { selectedLayoutId = layout.id },
                        label = { Text(layout.name) }
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, bottom = 20.dp),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onDismiss) {
                    Text("Batal")
                }
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = { onSave(selectedDriverId, selectedRes, selectedDocked, selectedLayoutId) },
                    colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = ObsidianBg)
                ) {
                    Text("Simpan Profil", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

private fun formatSize(bytes: Long): String {
    if (bytes <= 0L) return "Berkas Eksternal"
    val mb = bytes / (1024.0 * 1024.0)
    return if (mb >= 1024.0) {
        String.format(java.util.Locale.US, "%.2f GB", mb / 1024.0)
    } else {
        String.format(java.util.Locale.US, "%.1f MB", mb)
    }
}
