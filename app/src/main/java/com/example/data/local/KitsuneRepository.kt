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
    val gamesFlow: Flow<List<GameEntity>> = db.gameDao().observeAllGames()
    val driversFlow: Flow<List<GpuDriverEntity>> = db.gpuDriverDao().observeAllDrivers()
    val activeDriverFlow: Flow<GpuDriverEntity?> = db.gpuDriverDao().observeActiveDriver()
    val touchLayoutsFlow: Flow<List<TouchLayoutEntity>> = db.touchLayoutDao().observeAllLayouts()
    val activeTouchLayoutFlow: Flow<TouchLayoutEntity?> = db.touchLayoutDao().observeActiveLayout()
    val videoConfigFlow: Flow<EmulatorVideoConfig> = settingsStore.videoConfigFlow
    val controllerSettingsFlow: Flow<ControllerSettings> = settingsStore.controllerSettingsFlow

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
                "NSP", "XCI", "NRO", "NCA" -> ext
                else -> "NSP"
            }
            val cleanTitle = fileName.substringBeforeLast('.')
                .replace('_', ' ')
                .replace('-', ' ')
                .ifBlank { "Imported Title" }
            val entity = GameEntity(
                title = cleanTitle,
                titleId = "0100" + cleanTitle.hashCode().toUInt().toString(16).uppercase(Locale.ROOT).padStart(12, '0').take(12),
                developer = "Berkas Lokal ($format)",
                fileUri = uri.toString(),
                fileName = fileName,
                format = format,
                fileSizeBytes = fileSize,
                coverKey = when (format) {
                    "NRO" -> "retro"
                    "XCI" -> "fantasy"
                    else -> "cyber"
                },
                isBuiltInHomebrew = false,
                compatibilityNote = "Siap Dikonfigurasi • $format",
                lastPlayedAt = System.currentTimeMillis()
            )
            val id = db.gameDao().insertGame(entity)
            entity.copy(id = id)
        }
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
