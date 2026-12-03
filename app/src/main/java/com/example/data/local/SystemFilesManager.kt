package com.example.data.local

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale
import java.util.zip.ZipInputStream

data class ProdKeysStatus(
    val isInstalled: Boolean = false,
    val fileName: String = "",
    val totalKeysCount: Int = 0,
    val hasHeaderKey: Boolean = false,
    val highestMasterKeyRev: Int = -1,
    val estimatedMaxFirmware: String = "-",
    val hasTitleKeys: Boolean = false,
    val titleKeysCount: Int = 0,
    val installedAt: Long = 0L
)

data class FirmwareStatus(
    val isInstalled: Boolean = false,
    val versionLabel: String = "-",
    val ncaCount: Int = 0,
    val totalSizeBytes: Long = 0L,
    val sourceType: String = "",
    val sourceUri: String = "",
    val installedAt: Long = 0L
)

data class RomInspectionResult(
    val magicTag: String,
    val isContainerValid: Boolean,
    val detailMessage: String
)

class SystemFilesManager(private val context: Context) {

    private val keysDir: File get() = File(context.filesDir, "keys").apply { mkdirs() }
    private val firmwareDir: File get() = File(context.filesDir, "firmware").apply { mkdirs() }

    suspend fun importProdKeys(uri: Uri): Result<ProdKeysStatus> = withContext(Dispatchers.IO) {
        runCatching {
            val fileName = queryDisplayName(uri) ?: "prod.keys"
            val rawText = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use {
                it.readText()
            } ?: error("Tidak dapat membaca berkas kunci")

            val parsedKeys = parseKeyEntries(rawText)
            require(parsedKeys.isNotEmpty()) {
                "Format prod.keys tidak valid (tidak ditemukan pasangan key = hex)"
            }

            val hasHeader = parsedKeys.containsKey("header_key") ||
                parsedKeys.containsKey("header_key_source")
            val masterRevs = parsedKeys.keys.mapNotNull { k ->
                if (k.startsWith("master_key_")) {
                    k.removePrefix("master_key_").toIntOrNull(16)
                } else null
            }
            val highestRev = masterRevs.maxOrNull() ?: -1

            require(hasHeader || highestRev >= 0 || parsedKeys.size >= 5) {
                "Berkas bukan prod.keys Switch yang valid (header_key / master_key tidak ditemukan)"
            }

            File(keysDir, "prod.keys").writeText(rawText)

            val existingTitleCount = File(keysDir, "title.keys").takeIf { it.exists() }
                ?.let { parseKeyEntries(it.readText()).size } ?: 0

            ProdKeysStatus(
                isInstalled = true,
                fileName = fileName,
                totalKeysCount = parsedKeys.size,
                hasHeaderKey = hasHeader,
                highestMasterKeyRev = highestRev,
                estimatedMaxFirmware = masterRevToFirmware(highestRev),
                hasTitleKeys = existingTitleCount > 0,
                titleKeysCount = existingTitleCount,
                installedAt = System.currentTimeMillis()
            )
        }
    }

    suspend fun importTitleKeys(uri: Uri, currentProdStatus: ProdKeysStatus): Result<ProdKeysStatus> =
        withContext(Dispatchers.IO) {
            runCatching {
                val rawText = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use {
                    it.readText()
                } ?: error("Tidak dapat membaca berkas title.keys")

                val parsed = parseKeyEntries(rawText)
                require(parsed.isNotEmpty()) {
                    "Format title.keys tidak valid"
                }

                File(keysDir, "title.keys").writeText(rawText)
                currentProdStatus.copy(
                    hasTitleKeys = true,
                    titleKeysCount = parsed.size
                )
            }
        }

    suspend fun clearKeys(): ProdKeysStatus = withContext(Dispatchers.IO) {
        File(keysDir, "prod.keys").delete()
        File(keysDir, "title.keys").delete()
        ProdKeysStatus()
    }

    suspend fun importFirmwareZip(uri: Uri): Result<FirmwareStatus> = withContext(Dispatchers.IO) {
        runCatching {
            val fileName = queryDisplayName(uri) ?: "firmware.zip"
            var ncaCount = 0
            var totalBytes = 0L

            // Clear old copied NCAs before extracting metadata
            firmwareDir.listFiles()?.forEach { it.deleteRecursively() }

            context.contentResolver.openInputStream(uri)?.use { input ->
                ZipInputStream(input).use { zis ->
                    var entry = zis.nextEntry
                    while (entry != null) {
                        if (!entry.isDirectory && entry.name.endsWith(".nca", ignoreCase = true)) {
                            ncaCount++
                            val size = if (entry.size > 0) entry.size else 0L
                            totalBytes += size
                            // Save lightweight marker/header or small cnmt files locally
                            val safeName = entry.name.substringAfterLast('/')
                            if (safeName.isNotBlank() && ncaCount <= 400) {
                                val outFile = File(firmwareDir, safeName)
                                val buffer = ByteArray(8192)
                                outFile.outputStream().use { fos ->
                                    var read = zis.read(buffer)
                                    var copied = 0L
                                    while (read != -1) {
                                        fos.write(buffer, 0, read)
                                        copied += read
                                        read = zis.read(buffer)
                                    }
                                    if (size == 0L) totalBytes += copied
                                }
                            }
                        }
                        entry = zis.nextEntry
                    }
                }
            } ?: error("Gagal membuka arsip firmware .zip")

            require(ncaCount > 0) {
                "Tidak ditemukan berkas sistem .nca di dalam arsip firmware"
            }

            val version = extractVersionFromName(fileName) ?: guessFirmwareVersion(ncaCount)
            FirmwareStatus(
                isInstalled = true,
                versionLabel = version,
                ncaCount = ncaCount,
                totalSizeBytes = totalBytes,
                sourceType = "Arsip ZIP ($fileName)",
                sourceUri = uri.toString(),
                installedAt = System.currentTimeMillis()
            )
        }
    }

    suspend fun importFirmwareFolder(treeUri: Uri): Result<FirmwareStatus> = withContext(Dispatchers.IO) {
        runCatching {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    treeUri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            val docId = DocumentsContract.getTreeDocumentId(treeUri)
            val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, docId)
            var ncaCount = 0
            var totalSize = 0L

            context.contentResolver.query(
                childrenUri,
                arrayOf(
                    DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                    DocumentsContract.Document.COLUMN_SIZE
                ),
                null,
                null,
                null
            )?.use { cursor ->
                val nameCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                val sizeCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_SIZE)
                while (cursor.moveToNext()) {
                    val name = if (nameCol >= 0) cursor.getString(nameCol) ?: "" else ""
                    if (name.endsWith(".nca", ignoreCase = true)) {
                        ncaCount++
                        if (sizeCol >= 0) totalSize += cursor.getLong(sizeCol).coerceAtLeast(0L)
                    }
                }
            }

            require(ncaCount > 0) {
                "Folder terpilih tidak berisi berkas .nca firmware Switch"
            }

            val folderLabel = docId.substringAfterLast(':').substringAfterLast('/').ifBlank { "Folder Firmware" }
            val version = extractVersionFromName(folderLabel) ?: guessFirmwareVersion(ncaCount)
            FirmwareStatus(
                isInstalled = true,
                versionLabel = version,
                ncaCount = ncaCount,
                totalSizeBytes = totalSize,
                sourceType = "Folder ($folderLabel)",
                sourceUri = treeUri.toString(),
                installedAt = System.currentTimeMillis()
            )
        }
    }

    suspend fun clearFirmware(): FirmwareStatus = withContext(Dispatchers.IO) {
        firmwareDir.listFiles()?.forEach { it.deleteRecursively() }
        FirmwareStatus()
    }

    suspend fun inspectRomContainer(uri: Uri, expectedFormat: String): RomInspectionResult =
        withContext(Dispatchers.IO) {
            runCatching {
                val buffer = ByteArray(512)
                val readCount = context.contentResolver.openInputStream(uri)?.use { stream ->
                    stream.read(buffer)
                } ?: 0

                if (readCount >= 4 && buffer[0] == 'P'.code.toByte() && buffer[1] == 'F'.code.toByte() &&
                    buffer[2] == 'S'.code.toByte() && buffer[3] == '0'.code.toByte()
                ) {
                    val fileCount = ((buffer[4].toInt() and 0xFF)) or
                        ((buffer[5].toInt() and 0xFF) shl 8) or
                        ((buffer[6].toInt() and 0xFF) shl 16) or
                        ((buffer[7].toInt() and 0xFF) shl 24)
                    return@runCatching RomInspectionResult(
                        magicTag = "PFS0",
                        isContainerValid = true,
                        detailMessage = "Kontainer NSP valid (PFS0 • $fileCount entri)"
                    )
                }

                if (readCount >= 0x104 && buffer[0x100] == 'H'.code.toByte() && buffer[0x101] == 'E'.code.toByte() &&
                    buffer[0x102] == 'A'.code.toByte() && buffer[0x103] == 'D'.code.toByte()
                ) {
                    return@runCatching RomInspectionResult(
                        magicTag = "HEAD",
                        isContainerValid = true,
                        detailMessage = "Kontainer Kartrid XCI valid (HEAD)"
                    )
                }

                if (readCount >= 0x14 && buffer[0x10] == 'N'.code.toByte() && buffer[0x11] == 'R'.code.toByte() &&
                    buffer[0x12] == 'O'.code.toByte() && buffer[0x13] == '0'.code.toByte()
                ) {
                    return@runCatching RomInspectionResult(
                        magicTag = "NRO0",
                        isContainerValid = true,
                        detailMessage = "Binary Homebrew NRO0 valid"
                    )
                }

                RomInspectionResult(
                    magicTag = expectedFormat,
                    isContainerValid = false,
                    detailMessage = "Header berkas tidak dikenali sebagai PFS0/XCI standar"
                )
            }.getOrElse {
                RomInspectionResult(
                    magicTag = expectedFormat,
                    isContainerValid = false,
                    detailMessage = "Tidak dapat mengakses berkas ROM (izin URI kedaluwarsa)"
                )
            }
        }

    private fun parseKeyEntries(text: String): Map<String, String> {
        val result = linkedMapOf<String, String>()
        text.lineSequence().forEach { line ->
            val trimmed = line.trim()
            if (trimmed.isEmpty() || trimmed.startsWith("#") || trimmed.startsWith(";")) return@forEach
            val eq = trimmed.indexOf('=')
            if (eq > 0) {
                val key = trimmed.substring(0, eq).trim().lowercase(Locale.ROOT)
                val value = trimmed.substring(eq + 1).trim()
                if (key.isNotEmpty() && value.length >= 16 && value.all { it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F' }) {
                    result[key] = value
                }
            }
        }
        return result
    }

    private fun masterRevToFirmware(rev: Int): String = when {
        rev >= 0x12 -> "19.0.0+"
        rev == 0x11 -> "18.0.0 – 18.1.0"
        rev == 0x10 -> "17.0.0+"
        rev == 0x0F -> "16.0.0 – 16.1.0"
        rev == 0x0E -> "15.0.0 – 15.0.1"
        rev == 0x0D -> "14.0.0 – 14.1.2"
        rev >= 0x0A -> "11.0.0 – 13.2.1"
        rev >= 0x00 -> "1.0.0 – 10.2.0"
        else -> "Tidak diketahui"
    }

    private fun extractVersionFromName(name: String): String? {
        val regex = Regex("""(\d{1,2}\.\d{1,2}\.\d{1,2})""")
        return regex.find(name)?.groupValues?.getOrNull(1)
    }

    private fun guessFirmwareVersion(ncaCount: Int): String {
        return when {
            ncaCount >= 220 -> "18.x / 19.x (Terdeteksi $ncaCount NCA)"
            ncaCount >= 180 -> "16.x / 17.x (Terdeteksi $ncaCount NCA)"
            else -> "Terpasang ($ncaCount NCA)"
        }
    }

    private fun queryDisplayName(uri: Uri): String? {
        return context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (cursor.moveToFirst() && idx >= 0) cursor.getString(idx) else null
        }
    }
}
