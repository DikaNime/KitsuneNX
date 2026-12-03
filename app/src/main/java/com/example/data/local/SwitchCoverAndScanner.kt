package com.example.data.local

import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.DocumentsContract
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

data class ScannedRomFile(
    val uri: Uri,
    val fileName: String,
    val format: String,
    val sizeBytes: Long,
    val titleId: String,
    val cleanTitle: String
)

class SwitchCoverAndScanner(private val context: Context) {

    private val coversDir: File get() = File(context.filesDir, "covers").apply { mkdirs() }
    private val supportedExts = setOf("nsp", "xci", "nro", "nca", "nsz", "xcz")

    suspend fun scanFolderForGames(treeUri: Uri): List<ScannedRomFile> = withContext(Dispatchers.IO) {
        runCatching {
            context.contentResolver.takePersistableUriPermission(
                treeUri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        }
        val rootDocId = DocumentsContract.getTreeDocumentId(treeUri)
        val results = mutableListOf<ScannedRomFile>()
        scanDirectoryRecursive(treeUri, rootDocId, depth = 0, out = results)
        results
    }

    private fun scanDirectoryRecursive(
        treeUri: Uri,
        documentId: String,
        depth: Int,
        out: MutableList<ScannedRomFile>
    ) {
        if (depth > 3) return
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, documentId)
        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE,
            DocumentsContract.Document.COLUMN_SIZE
        )
        runCatching {
            context.contentResolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
                val idCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                val nameCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                val mimeCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
                val sizeCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_SIZE)

                while (cursor.moveToNext()) {
                    val childId = if (idCol >= 0) cursor.getString(idCol) ?: continue else continue
                    val name = if (nameCol >= 0) cursor.getString(nameCol) ?: "" else ""
                    val mime = if (mimeCol >= 0) cursor.getString(mimeCol) ?: "" else ""
                    val size = if (sizeCol >= 0) cursor.getLong(sizeCol).coerceAtLeast(0L) else 0L

                    if (mime == DocumentsContract.Document.MIME_TYPE_DIR) {
                        scanDirectoryRecursive(treeUri, childId, depth + 1, out)
                    } else {
                        val ext = name.substringAfterLast('.', "").lowercase(Locale.ROOT)
                        if (ext in supportedExts) {
                            val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, childId)
                            val titleId = extractTitleId(name, docUri)
                            val cleanTitle = cleanGameTitle(name)
                            out.add(
                                ScannedRomFile(
                                    uri = docUri,
                                    fileName = name,
                                    format = ext.uppercase(Locale.ROOT),
                                    sizeBytes = size,
                                    titleId = titleId,
                                    cleanTitle = cleanTitle
                                )
                            )
                        }
                    }
                }
            }
        }
    }

    fun extractTitleId(fileName: String, uri: Uri?): String {
        val regex = Regex("""(0100[0-9A-Fa-f]{12})""")
        val fromName = regex.find(fileName)?.groupValues?.getOrNull(1)?.uppercase(Locale.ROOT)
        if (fromName != null) return fromName

        // Try reading PFS0 string table header for .nsp files to spot cnmt/title IDs
        if (uri != null) {
            runCatching {
                val buf = ByteArray(4096)
                val read = context.contentResolver.openInputStream(uri)?.use { it.read(buf) } ?: 0
                if (read > 32) {
                    val ascii = String(buf, 0, read, Charsets.ISO_8859_1)
                    val fromHeader = regex.find(ascii)?.groupValues?.getOrNull(1)?.uppercase(Locale.ROOT)
                    if (fromHeader != null) return fromHeader
                }
            }
        }

        val fallbackBase = cleanGameTitle(fileName).hashCode().toUInt().toString(16)
            .uppercase(Locale.ROOT)
            .padStart(12, '0')
            .take(12)
        return "0100$fallbackBase"
    }

    fun cleanGameTitle(fileName: String): String {
        var title = fileName.substringBeforeLast('.')
        title = title.replace(Regex("""\[[^\]]*]"""), " ")
        title = title.replace(Regex("""\([^)]*\)"""), " ")
        title = title.replace('_', ' ').replace(Regex("""\s+"""), " ").trim()
        return title.ifBlank { fileName.substringBeforeLast('.') }
    }

    suspend fun resolveCoverForGame(
        fileUri: Uri?,
        format: String,
        titleId: String
    ): String? = withContext(Dispatchers.IO) {
        val cacheKey = "${titleId.uppercase(Locale.ROOT)}.jpg"
        val cachedFile = File(coversDir, cacheKey)
        if (cachedFile.exists() && cachedFile.length() > 1024L) {
            return@withContext cachedFile.absolutePath
        }

        // 1. Try extracting embedded cover icon from .NRO ASET section
        if (fileUri != null && format.equals("NRO", ignoreCase = true)) {
            extractNroAsetIcon(fileUri, cachedFile)?.let { return@withContext it }
        }

        // 2. Try scanning initial container bytes for embedded Switch JPEG icon
        if (fileUri != null && (format.equals("NSP", ignoreCase = true) || format.equals("XCI", ignoreCase = true))) {
            extractEmbeddedJpegFromContainer(fileUri, cachedFile)?.let { return@withContext it }
        }

        // 3. Fetch official Switch cover / icon via Title ID (eShop / TitleDB CDN)
        if (isRealSwitchTitleId(titleId)) {
            fetchOnlineSwitchCover(titleId, cachedFile)?.let { return@withContext it }
        }

        null
    }

    private fun extractNroAsetIcon(uri: Uri, outFile: File): String? {
        return runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val header = ByteArray(0x20)
                if (readFully(stream, header) < 0x20) return null
                // NRO0 magic at 0x10
                if (header[0x10] != 'N'.code.toByte() || header[0x11] != 'R'.code.toByte() ||
                    header[0x12] != 'O'.code.toByte() || header[0x13] != '0'.code.toByte()
                ) return null

                val nroSize = readUInt32LE(header, 0x18)
                if (nroSize <= 0x20 || nroSize > 64_000_000L) return null

                val toSkip = nroSize - 0x20L
                if (!skipExact(stream, toSkip)) return null

                val aset = ByteArray(0x18)
                if (readFully(stream, aset) < 0x18) return null
                if (aset[0] != 'A'.code.toByte() || aset[1] != 'S'.code.toByte() ||
                    aset[2] != 'E'.code.toByte() || aset[3] != 'T'.code.toByte()
                ) return null

                val iconOffset = readUInt64LE(aset, 0x08)
                val iconSize = readUInt64LE(aset, 0x10)
                if (iconSize < 512L || iconSize > 2_000_000L || iconOffset < 0x18L) return null

                if (!skipExact(stream, iconOffset - 0x18L)) return null
                val imgBytes = ByteArray(iconSize.toInt())
                if (readFully(stream, imgBytes) < iconSize.toInt()) return null

                if (isValidBitmap(imgBytes)) {
                    outFile.writeBytes(imgBytes)
                    outFile.absolutePath
                } else null
            }
        }.getOrNull()
    }

    private fun extractEmbeddedJpegFromContainer(uri: Uri, outFile: File): String? {
        return runCatching {
            val probeSize = 512 * 1024
            val buf = ByteArray(probeSize)
            val read = context.contentResolver.openInputStream(uri)?.use { stream ->
                readUpTo(stream, buf)
            } ?: 0
            if (read < 4096) return null

            var i = 0
            while (i < read - 4) {
                if (buf[i] == 0xFF.toByte() && buf[i + 1] == 0xD8.toByte() && buf[i + 2] == 0xFF.toByte()) {
                    var end = i + 3
                    while (end < read - 1) {
                        if (buf[end] == 0xFF.toByte() && buf[end + 1] == 0xD9.toByte()) {
                            val len = (end + 2) - i
                            if (len in 4096..300_000) {
                                val candidate = buf.copyOfRange(i, end + 2)
                                if (isValidBitmap(candidate)) {
                                    outFile.writeBytes(candidate)
                                    return outFile.absolutePath
                                }
                            }
                            break
                        }
                        end++
                    }
                }
                i++
            }
            null
        }.getOrNull()
    }

    private fun fetchOnlineSwitchCover(titleId: String, outFile: File): String? {
        val upperId = titleId.uppercase(Locale.ROOT)
        val urls = listOf(
            "https://tinfoil.media/ti/$upperId/256/256",
            "https://raw.githubusercontent.com/blawar/titledb/master/titles/$upperId/icon.jpg",
            "https://raw.githubusercontent.com/blawar/titledb/master/titles/$upperId/banner.jpg"
        )
        for (urlStr in urls) {
            val saved = runCatching {
                val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 5000
                    readTimeout = 6000
                    instanceFollowRedirects = true
                    setRequestProperty("User-Agent", "KitsuneNX-Android/1.0")
                }
                try {
                    if (conn.responseCode in 200..299) {
                        val bytes = conn.inputStream.use { it.readBytes() }
                        if (bytes.size > 1024 && isValidBitmap(bytes)) {
                            outFile.writeBytes(bytes)
                            outFile.absolutePath
                        } else null
                    } else null
                } finally {
                    conn.disconnect()
                }
            }.getOrNull()
            if (saved != null) return saved
        }
        return null
    }

    private fun isRealSwitchTitleId(titleId: String): Boolean {
        return Regex("""^0100[0-9A-F]{12}$""").matches(titleId.uppercase(Locale.ROOT))
    }

    private fun isValidBitmap(bytes: ByteArray): Boolean {
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
        return opts.outWidth >= 64 && opts.outHeight >= 64
    }

    private fun readUInt32LE(b: ByteArray, offset: Int): Long {
        return (b[offset].toLong() and 0xFF) or
            ((b[offset + 1].toLong() and 0xFF) shl 8) or
            ((b[offset + 2].toLong() and 0xFF) shl 16) or
            ((b[offset + 3].toLong() and 0xFF) shl 24)
    }

    private fun readUInt64LE(b: ByteArray, offset: Int): Long {
        var result = 0L
        for (i in 0 until 8) {
            result = result or ((b[offset + i].toLong() and 0xFF) shl (i * 8))
        }
        return result
    }

    private fun readFully(stream: InputStream, dst: ByteArray): Int {
        var total = 0
        while (total < dst.size) {
            val n = stream.read(dst, total, dst.size - total)
            if (n <= 0) break
            total += n
        }
        return total
    }

    private fun readUpTo(stream: InputStream, dst: ByteArray): Int {
        var total = 0
        while (total < dst.size) {
            val n = stream.read(dst, total, dst.size - total)
            if (n <= 0) break
            total += n
        }
        return total
    }

    private fun skipExact(stream: InputStream, bytesToSkip: Long): Boolean {
        var remaining = bytesToSkip
        while (remaining > 0L) {
            val skipped = stream.skip(remaining)
            if (skipped > 0L) {
                remaining -= skipped
            } else {
                if (stream.read() == -1) return false
                remaining--
            }
        }
        return true
    }
}
