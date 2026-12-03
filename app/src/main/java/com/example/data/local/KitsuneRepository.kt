package com.example.data.local

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import com.example.data.model.ControlButtonId
import com.example.data.model.EmulatorVideoConfig
import com.example.data.model.TouchControlSpec
import com.example.data.model.TouchControlsSerializer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.util.Locale
import java.util.zip.ZipInputStream

class KitsuneRepository(
    private val context: Context,
    private val db: KitsuneDatabase,
    private val settingsStore: EmulatorSettingsStore
) {
    private val systemFilesManager = SystemFilesManager(context)
    private val coverAndScanner = SwitchCoverAndScanner(context)

    val gamesFlow: Flow<List<GameEntity>> = db.gameDao().observeAllGames()
    val driversFlow: Flow<List<GpuDriverEntity>> = db.gpuDriverDao().observeAllDrivers()
    val activeDriverFlow: Flow<GpuDriverEntity?> = db.gpuDriverDao().observeActiveDriver()
    val touchLayoutsFlow: Flow<List<TouchLayoutEntity>> = db.touchLayoutDao().observeAllLayouts()
    val activeTouchLayoutFlow: Flow<TouchLayoutEntity?> = db.touchLayoutDao().observeActiveLayout()
    val videoConfigFlow: Flow<EmulatorVideoConfig> = settingsStore.videoConfigFlow
    val controllerSettingsFlow: Flow<ControllerSettings> = settingsStore.controllerSettingsFlow
    val prodKeysStatusFlow: Flow<ProdKeysStatus> = settingsStore.prodKeysStatusFlow
    val firmwareStatusFlow: Flow<FirmwareStatus> = settingsStore.firmwareStatusFlow
    val gameFoldersFlow: Flow<List<String>> = settingsStore.gameFoldersFlow

    suspend fun ensureSeeded() = withContext(Dispatchers.IO) {
        if (db.gameDao().countGames() == 0) {
            KitsuneSeedData.initialGames().forEach { db.gameDao().insertGame(it) }
        }
        if (db.gpuDriverDao().countDrivers() == 0) {
            KitsuneSeedData.initialDrivers().forEach { db.gpuDriverDao().insertDriver(it) }
        }
        if (db.touchLayoutDao().countLayouts() == 0) {
            KitsuneSeedData.initialTouchLayouts().forEach { db.touchLayoutDao().insertLayout(it) }
        }
    }

    suspend fun toggleFavorite(game: GameEntity) {
        db.gameDao().updateGame(game.copy(isFavorite = !game.isFavorite))
    }

    suspend fun updateGameOverrides(
        gameId: Long,
        driverId: Long?,
        resolutionMultiplier: Float?,
        dockedMode: Boolean?,
        layoutId: Long?
    ) {
        val existing = db.gameDao().getGameById(gameId) ?: return
        db.gameDao().updateGame(
            existing.copy(
                customDriverId = driverId,
                customResolutionMultiplier = resolutionMultiplier,
                customDockedMode = dockedMode,
                customLayoutId = layoutId
            )
        )
    }

    suspend fun markGamePlayed(gameId: Long) {
        val existing = db.gameDao().getGameById(gameId) ?: return
        db.gameDao().updateGame(
            existing.copy(
                lastPlayedAt = System.currentTimeMillis(),
                playtimeMinutes = existing.playtimeMinutes + 1
            )
        )
    }

    suspend fun deleteGame(gameId: Long) {
        db.gameDao().deleteGameById(gameId)
    }

    suspend fun importGameFromUri(uri: Uri): Result<GameEntity> = withContext(Dispatchers.IO) {
        runCatching {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            var fileName = "game_image.nsp"
            var fileSize = 0L
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (cursor.moveToFirst()) {
                    if (nameIdx >= 0) fileName = cursor.getString(nameIdx) ?: fileName
                    if (sizeIdx >= 0) fileSize = cursor.getLong(sizeIdx)
                }
            }
            val ext = fileName.substringAfterLast('.', "nsp").uppercase(Locale.ROOT)
            val format = when (ext) {
                "NSP", "XCI", "NRO", "NCA", "NSZ", "XCZ" -> ext
                else -> "NSP"
            }
            val cleanTitle = coverAndScanner.cleanGameTitle(fileName)
            val titleId = coverAndScanner.extractTitleId(fileName, uri)
            val inspection = systemFilesManager.inspectRomContainer(uri, format)
            val coverPath = coverAndScanner.resolveCoverForGame(uri, format, titleId)
            val compatNote = if (format == "NSP" || format == "XCI" || format == "NSZ" || format == "XCZ") {
                if (inspection.isContainerValid) {
                    "${inspection.magicTag} Valid • Membutuhkan prod.keys & Firmware"
                } else {
                    "$format Lokal • ${inspection.detailMessage}"
                }
            } else {
                inspection.detailMessage
            }
            val entity = GameEntity(
                title = cleanTitle,
                titleId = titleId,
                developer = "Berkas Lokal ($format)",
                fileUri = uri.toString(),
                fileName = fileName,
                format = format,
                fileSizeBytes = fileSize,
                coverKey = when (format) {
                    "NRO" -> "retro"
                    "XCI", "XCZ" -> "fantasy"
                    else -> "cyber"
                },
                coverFilePath = coverPath,
                isBuiltInHomebrew = false,
                compatibilityNote = compatNote,
                lastPlayedAt = System.currentTimeMillis()
            )
            val id = db.gameDao().insertGame(entity)
            entity.copy(id = id)
        }
    }

    suspend fun scanAndAddGameFolder(treeUri: Uri): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            settingsStore.addGameFolderUri(treeUri.toString())
            scanSingleFolderInternal(treeUri)
        }
    }

    suspend fun rescanFolders(folderUris: List<String>): Int = withContext(Dispatchers.IO) {
        var totalAdded = 0
        folderUris.forEach { raw ->
            runCatching {
                totalAdded += scanSingleFolderInternal(Uri.parse(raw))
            }
        }
        totalAdded
    }

    suspend fun removeGameFolder(uriString: String) {
        settingsStore.removeGameFolderUri(uriString)
    }

    suspend fun refreshMissingCovers(): Int = withContext(Dispatchers.IO) {
        var updatedCount = 0
        val all = db.gameDao().getAllGamesSnapshot()
        for (game in all) {
            if (game.isBuiltInHomebrew) continue
            val existingOk = game.coverFilePath?.let { java.io.File(it).exists() } == true
            if (!existingOk) {
                val parsedUri = game.fileUri?.let { runCatching { Uri.parse(it) }.getOrNull() }
                val coverPath = coverAndScanner.resolveCoverForGame(parsedUri, game.format, game.titleId)
                if (coverPath != null) {
                    db.gameDao().updateGame(game.copy(coverFilePath = coverPath))
                    updatedCount++
                }
            }
        }
        updatedCount
    }

    private suspend fun scanSingleFolderInternal(treeUri: Uri): Int {
        val found = coverAndScanner.scanFolderForGames(treeUri)
        var added = 0
        for (rom in found) {
            val uriStr = rom.uri.toString()
            val existing = db.gameDao().getGameByFileUri(uriStr)
            if (existing != null) {
                if (existing.coverFilePath == null) {
                    val coverPath = coverAndScanner.resolveCoverForGame(rom.uri, rom.format, rom.titleId)
                    if (coverPath != null) {
                        db.gameDao().updateGame(existing.copy(coverFilePath = coverPath))
                    }
                }
                continue
            }

            val inspection = systemFilesManager.inspectRomContainer(rom.uri, rom.format)
            val coverPath = coverAndScanner.resolveCoverForGame(rom.uri, rom.format, rom.titleId)
            val compatNote = if (rom.format == "NSP" || rom.format == "XCI" || rom.format == "NSZ" || rom.format == "XCZ") {
                if (inspection.isContainerValid) {
                    "${inspection.magicTag} Valid • Membutuhkan prod.keys & Firmware"
                } else {
                    "${rom.format} Lokal • Siap Dikonfigurasi"
                }
            } else {
                inspection.detailMessage
            }

            val entity = GameEntity(
                title = rom.cleanTitle,
                titleId = rom.titleId,
                developer = "Folder Switch (${rom.format})",
                fileUri = uriStr,
                fileName = rom.fileName,
                format = rom.format,
                fileSizeBytes = rom.sizeBytes,
                coverKey = when (rom.format) {
                    "NRO" -> "retro"
                    "XCI", "XCZ" -> "fantasy"
                    else -> "cyber"
                },
                coverFilePath = coverPath,
                isBuiltInHomebrew = false,
                compatibilityNote = compatNote,
                lastPlayedAt = System.currentTimeMillis()
            )
            db.gameDao().insertGame(entity)
            added++
        }
        return added
    }

    suspend fun importProdKeys(uri: Uri): Result<ProdKeysStatus> {
        return systemFilesManager.importProdKeys(uri).onSuccess { status ->
            settingsStore.saveProdKeysStatus(status)
        }
    }

    suspend fun importTitleKeys(uri: Uri, current: ProdKeysStatus): Result<ProdKeysStatus> {
        return systemFilesManager.importTitleKeys(uri, current).onSuccess { status ->
            settingsStore.saveProdKeysStatus(status)
        }
    }

    suspend fun clearKeys() {
        settingsStore.saveProdKeysStatus(systemFilesManager.clearKeys())
    }

    suspend fun importFirmwareZip(uri: Uri): Result<FirmwareStatus> {
        return systemFilesManager.importFirmwareZip(uri).onSuccess { status ->
            settingsStore.saveFirmwareStatus(status)
        }
    }

    suspend fun importFirmwareFolder(treeUri: Uri): Result<FirmwareStatus> {
        return systemFilesManager.importFirmwareFolder(treeUri).onSuccess { status ->
            settingsStore.saveFirmwareStatus(status)
        }
    }

    suspend fun clearFirmware() {
        settingsStore.saveFirmwareStatus(systemFilesManager.clearFirmware())
    }

    suspend fun inspectRomForSession(game: GameEntity): RomInspectionResult? {
        val uriStr = game.fileUri ?: return null
        return runCatching {
            systemFilesManager.inspectRomContainer(Uri.parse(uriStr), game.format)
        }.getOrNull()
    }

    suspend fun setActiveDriver(driverId: Long) {
        db.gpuDriverDao().setActiveDriver(driverId)
    }

    suspend fun deleteCustomDriver(driverId: Long) {
        db.gpuDriverDao().deleteCustomDriver(driverId)
    }

    suspend fun importGpuDriverZip(uri: Uri): Result<GpuDriverEntity> = withContext(Dispatchers.IO) {
        runCatching {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            var fileName = "custom_driver.zip"
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (cursor.moveToFirst() && nameIdx >= 0) {
                    fileName = cursor.getString(nameIdx) ?: fileName
                }
            }

            var parsedName = fileName.substringBeforeLast('.').replace('_', ' ')
            var parsedVersion = "Custom ZIP"
            var parsedVendor = "Komunitas / Pihak Ketiga"
            var parsedDesc = "Paket driver Vulkan kustom (.zip) yang diimpor dari penyimpanan perangkat."
            var parsedVulkan = "Vulkan 1.3"
            var hasMetaJson = false

            context.contentResolver.openInputStream(uri)?.use { input ->
                ZipInputStream(input).use { zis ->
                    var entry = zis.nextEntry
                    while (entry != null) {
                        if (entry.name.endsWith("meta.json", ignoreCase = true)) {
                            hasMetaJson = true
                            val jsonText = zis.readBytes().toString(Charsets.UTF_8)
                            runCatching {
                                val obj = JSONObject(jsonText)
                                parsedName = obj.optString("name", parsedName).ifBlank { parsedName }
                                parsedVersion = obj.optString("driverVersion", parsedVersion).ifBlank { parsedVersion }
                                parsedVendor = obj.optString("author", parsedVendor).ifBlank { parsedVendor }
                                parsedDesc = obj.optString("description", parsedDesc).ifBlank { parsedDesc }
                                val minApi = obj.optInt("minApi", 0)
                                if (minApi > 0) {
                                    parsedVulkan = "Vulkan 1.3 (API $minApi+)"
                                }
                            }
                            break
                        }
                        entry = zis.nextEntry
                    }
                }
            }

            if (!hasMetaJson) {
                parsedDesc = "Paket driver Vulkan diimpor dari $fileName (tanpa meta.json, menggunakan profil Adreno kompatibel)."
            }

            val entity = GpuDriverEntity(
                name = parsedName,
                version = parsedVersion,
                vendor = parsedVendor,
                vulkanApiVersion = parsedVulkan,
                supportedArch = "Adreno / Custom Vulkan",
                description = parsedDesc,
                sourceUri = uri.toString(),
                isBuiltIn = false,
                isActive = false
            )
            val id = db.gpuDriverDao().insertDriver(entity)
            db.gpuDriverDao().setActiveDriver(id)
            entity.copy(id = id, isActive = true)
        }
    }

    suspend fun setActiveTouchLayout(layoutId: Long) {
        db.touchLayoutDao().setActiveLayout(layoutId)
    }

    suspend fun saveTouchLayout(
        layout: TouchLayoutEntity,
        controls: List<TouchControlSpec>
    ) {
        db.touchLayoutDao().updateLayout(
            layout.copy(
                controlsJson = TouchControlsSerializer.toJson(controls),
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun createTouchLayout(name: String, baseControls: List<TouchControlSpec>): Long {
        val newLayout = TouchLayoutEntity(
            name = name,
            description = "Tata letak sentuh kustom buatan pengguna",
            controlsJson = TouchControlsSerializer.toJson(baseControls),
            isActive = false
        )
        val id = db.touchLayoutDao().insertLayout(newLayout)
        db.touchLayoutDao().setActiveLayout(id)
        return id
    }

    suspend fun deleteTouchLayout(id: Long) {
        db.touchLayoutDao().deleteLayout(id)
    }

    suspend fun updateVideoConfig(transform: (EmulatorVideoConfig) -> EmulatorVideoConfig) {
        settingsStore.updateVideoConfig(transform)
    }

    suspend fun setPreferredBluetoothDevice(address: String?, name: String?) {
        settingsStore.setPreferredBluetoothDevice(address, name)
    }

    suspend fun updateControllerPrefs(
        deadzone: Float? = null,
        rumbleEnabled: Boolean? = null,
        autoSwitchToGamepad: Boolean? = null
    ) {
        settingsStore.updateControllerPrefs(deadzone, rumbleEnabled, autoSwitchToGamepad)
    }

    suspend fun updateButtonMapping(button: ControlButtonId, keyCode: Int) {
        settingsStore.updateButtonMapping(button, keyCode)
    }

    suspend fun resetButtonMappings() {
        settingsStore.resetButtonMappings()
    }
}
