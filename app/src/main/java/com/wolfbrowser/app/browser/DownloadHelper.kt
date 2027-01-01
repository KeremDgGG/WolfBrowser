package com.wolfbrowser.app.browser

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.webkit.MimeTypeMap
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.core.content.FileProvider
import com.wolfbrowser.app.data.DownloadMode
import com.wolfbrowser.app.data.WolfStrings
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.mozilla.geckoview.WebResponse
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.net.URLDecoder
import java.util.Locale
import java.util.UUID

enum class DownloadStatus { DOWNLOADING, COMPLETED, FAILED, CANCELED }

class DownloadEntry(
    val id: String = UUID.randomUUID().toString(),
    val fileName: String,
    val url: String,
    val mimeType: String,
    val totalBytes: Long
) {
    val downloadedBytes = mutableStateOf(0L)
    val status = mutableStateOf(DownloadStatus.DOWNLOADING)
    val message = mutableStateOf("")
    var savedUri: Uri? = null
    var job: Job? = null
}

data class PendingDownload(
    val response: WebResponse,
    val referer: String,
    val fileName: String,
    val mimeType: String,
    val contentLength: Long
)

class DownloadHelper(
    private val context: Context,
    private val stringsProvider: () -> WolfStrings
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    val entries = mutableStateListOf<DownloadEntry>()
    val pendingPrompt = mutableStateOf<PendingDownload?>(null)
    val statusBanner = mutableStateOf<String?>(null)

    fun handleIncoming(response: WebResponse, referer: String, mode: DownloadMode) {
        val fileName = guessFileName(response)
        val mime = guessMimeType(response, fileName)
        val length = headerValue(response.headers, "content-length")?.toLongOrNull() ?: -1L
        val pending = PendingDownload(response, referer, fileName, mime, length)

        val setPending: (PendingDownload) -> Unit = { next ->
            val old = pendingPrompt.value
            if (old != null && old !== next) {
                scope.launch { runCatching { old.response.body?.close() } }
            }
            pendingPrompt.value = next
        }

        when (mode) {
            DownloadMode.ASK -> setPending(pending)
            DownloadMode.INTERNAL -> startInternalDownload(pending)
            DownloadMode.ONEDM -> {
                if (!openInExternalManager(
                        pending,
                        listOf("idm.internet.download.manager.plus", "idm.internet.download.manager", "idm.internet.download.manager.adm.lite"),
                        "1DM"
                    )
                ) {
                    setPending(pending)
                }
            }
            DownloadMode.ADM -> {
                if (!openInExternalManager(pending, listOf("com.dv.adm.pay", "com.dv.adm"), "ADM")) {
                    setPending(pending)
                }
            }
            DownloadMode.SYSTEM -> openSystemChooser(pending)
        }
    }

    fun saveDirectly(response: WebResponse, referer: String) {
        val fileName = guessFileName(response)
        val mime = guessMimeType(response, fileName)
        val length = headerValue(response.headers, "content-length")?.toLongOrNull() ?: -1L
        val extension = MimeTypeMap.getSingleton().getExtensionFromMimeType(mime)
        val finalName = if (fileName.contains('.') || extension == null) fileName else "$fileName.$extension"
        startInternalDownload(PendingDownload(response, referer, finalName, mime, length))
    }

    fun dismissPending() {
        val pending = pendingPrompt.value ?: return
        pendingPrompt.value = null
        scope.launch { runCatching { pending.response.body?.close() } }
    }

    fun startInternalDownload(pending: PendingDownload) {
        val s = stringsProvider()
        pendingPrompt.value = null
        val entry = DownloadEntry(
            fileName = pending.fileName,
            url = pending.response.uri,
            mimeType = pending.mimeType,
            totalBytes = pending.contentLength
        )
        entries.add(0, entry)
        statusBanner.value = "${s.downloadStarted}: ${pending.fileName}"

        entry.job = scope.launch {
            var targetUri: Uri? = null
            var targetFile: File? = null
            try {
                val input = pending.response.body ?: error(s.downloadFailed)
                input.use { inp ->
                    val custom = createInChosenFolder(pending)
                    if (custom != null) {
                        targetUri = custom
                        context.contentResolver.openOutputStream(custom)?.use { out ->
                            copyStream(inp, out, entry)
                        } ?: error(s.downloadFailed)
                    } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        val values = ContentValues().apply {
                            put(MediaStore.Downloads.DISPLAY_NAME, pending.fileName)
                            put(MediaStore.Downloads.MIME_TYPE, pending.mimeType)
                            put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                            put(MediaStore.Downloads.IS_PENDING, 1)
                        }
                        val resolver = context.contentResolver
                        val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                            ?: error(s.downloadFailed)
                        targetUri = uri
                        resolver.openOutputStream(uri)?.use { out ->
                            copyStream(inp, out, entry)
                        } ?: error(s.downloadFailed)
                        val doneValues = ContentValues().apply {
                            put(MediaStore.Downloads.IS_PENDING, 0)
                        }
                        resolver.update(uri, doneValues, null, null)
                    } else {
                        @Suppress("DEPRECATION")
                        val dir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
                        dir.mkdirs()
                        val file = uniqueFile(dir, pending.fileName)
                        targetFile = file
                        targetUri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                        FileOutputStream(file).use { out ->
                            copyStream(inp, out, entry)
                        }
                    }
                }
                withContext(Dispatchers.Main) {
                    entry.savedUri = targetUri
                    entry.status.value = DownloadStatus.COMPLETED
                    statusBanner.value = "${stringsProvider().downloadCompleted}: ${entry.fileName}"
                }
            } catch (_: CancellationException) {
                deletePartial(targetUri, targetFile)
                runCatching { pending.response.body?.close() }
                withContext(Dispatchers.Main) {
                    entry.status.value = DownloadStatus.CANCELED
                    entry.message.value = stringsProvider().downloadCanceled
                }
            } catch (err: Exception) {
                deletePartial(targetUri, targetFile)
                runCatching { pending.response.body?.close() }
                withContext(Dispatchers.Main) {
                    val fallback = stringsProvider().downloadFailed
                    entry.status.value = DownloadStatus.FAILED
                    entry.message.value = err.localizedMessage ?: fallback
                    statusBanner.value = "$fallback: ${entry.fileName}"
                }
            }
        }
    }

    private fun createInChosenFolder(pending: PendingDownload): Uri? {
        val saved = context.getSharedPreferences("wolf_prefs", android.content.Context.MODE_PRIVATE)
            .getString("download_tree", null) ?: return null
        return runCatching {
            val tree = Uri.parse(saved)
            val folder = android.provider.DocumentsContract.buildDocumentUriUsingTree(
                tree, android.provider.DocumentsContract.getTreeDocumentId(tree)
            )
            android.provider.DocumentsContract.createDocument(
                context.contentResolver, folder, pending.mimeType, pending.fileName
            )
        }.getOrNull()
    }

    private fun deletePartial(uri: Uri?, file: File?) {
        runCatching {
            if (uri != null && android.provider.DocumentsContract.isDocumentUri(context, uri)) {
                android.provider.DocumentsContract.deleteDocument(context.contentResolver, uri)
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                uri?.let { context.contentResolver.delete(it, null, null) }
            } else {
                file?.delete()
            }
        }
    }

    private suspend fun copyStream(input: InputStream, output: OutputStream, entry: DownloadEntry) {
        val buffer = ByteArray(32 * 1024)
        var total = 0L
        var lastEmit = 0L
        while (true) {
            if (!currentCoroutineContext().isActive) throw CancellationException()
            val read = input.read(buffer)
            if (read == -1) break
            output.write(buffer, 0, read)
            total += read
            if (total - lastEmit >= 128 * 1024L || read < buffer.size) {
                lastEmit = total
                withContext(Dispatchers.Main) { entry.downloadedBytes.value = total }
            }
        }
        output.flush()
        withContext(Dispatchers.Main) { entry.downloadedBytes.value = total }
    }

    fun cancelDownload(entry: DownloadEntry) {
        entry.job?.cancel()
    }

    fun openDownloadedFile(entry: DownloadEntry): Boolean {
        val uri = entry.savedUri ?: return false
        return runCatching {
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, entry.mimeType.ifBlank { "*/*" })
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(
                Intent.createChooser(intent, stringsProvider().open).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
            true
        }.getOrDefault(false)
    }

    fun openInExternalManager(pending: PendingDownload, packages: List<String>, label: String): Boolean {
        val s = stringsProvider()
        val pm = context.packageManager
        val found = packages.firstOrNull { pkg -> isInstalled(pm, pkg) }
        if (found == null) {
            statusBanner.value = "$label ${s.downloadNotFound}"
            return false
        }
        pendingPrompt.value = null
        scope.launch { runCatching { pending.response.body?.close() } }
        return runCatching {
            val headers = Bundle().apply {
                if (pending.referer.startsWith("http", true)) {
                    putString("Referer", pending.referer)
                }
            }
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(pending.response.uri)).apply {
                setPackage(found)
                putExtra(Intent.EXTRA_TITLE, pending.fileName)
                putExtra("extra_filename", pending.fileName)
                putExtra("extra_headers", headers)
                putExtra("android.intent.extra.HEADERS", headers)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            statusBanner.value = "$label ${s.downloadSentTo}"
            true
        }.getOrElse {
            statusBanner.value = "$label: ${s.downloadOpenError}"
            false
        }
    }

    fun openSystemChooser(pending: PendingDownload) {
        val s = stringsProvider()
        pendingPrompt.value = null
        scope.launch { runCatching { pending.response.body?.close() } }
        runCatching {
            val headers = Bundle().apply {
                if (pending.referer.startsWith("http", true)) {
                    putString("Referer", pending.referer)
                }
            }
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(pending.response.uri)).apply {
                putExtra(Intent.EXTRA_TITLE, pending.fileName)
                putExtra("extra_filename", pending.fileName)
                putExtra("extra_headers", headers)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val chooser = Intent.createChooser(intent, s.downloadChooserTitle).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
        }.onFailure {
            statusBanner.value = s.downloadOpenError
        }
    }

    fun isOneDmInstalled(): Boolean {
        val pm = context.packageManager
        return listOf(
            "idm.internet.download.manager.plus",
            "idm.internet.download.manager",
            "idm.internet.download.manager.adm.lite"
        ).any { isInstalled(pm, it) }
    }

    fun isAdmInstalled(): Boolean {
        val pm = context.packageManager
        return listOf("com.dv.adm.pay", "com.dv.adm").any { isInstalled(pm, it) }
    }

    private fun isInstalled(pm: PackageManager, pkg: String): Boolean = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.getPackageInfo(pkg, PackageManager.PackageInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            pm.getPackageInfo(pkg, 0)
        }
        true
    }.getOrDefault(false)

    private fun headerValue(headers: Map<String, String>, target: String): String? {
        return headers.entries.firstOrNull { it.key.equals(target, ignoreCase = true) }?.value
    }

    private fun guessFileName(response: WebResponse): String {
        val disp = headerValue(response.headers, "content-disposition").orEmpty()
        val utf8Match = Regex("filename\\*\\s*=\\s*UTF-8''([^;]+)", RegexOption.IGNORE_CASE).find(disp)
        val rawName = utf8Match?.groupValues?.getOrNull(1)?.let {
            runCatching { URLDecoder.decode(it.replace("+", "%2B"), "UTF-8") }.getOrDefault(it)
        } ?: Regex("filename\\s*=\\s*\"?([^\";]+)\"?", RegexOption.IGNORE_CASE).find(disp)?.groupValues?.getOrNull(1)
        ?: runCatching {
            val path = Uri.parse(response.uri).lastPathSegment.orEmpty()
            URLDecoder.decode(path.replace("+", "%2B"), "UTF-8")
        }.getOrDefault("")
        val cleaned = rawName.trim().replace(Regex("[\\\\/:*?\"<>|]"), "_")
        return cleaned.ifBlank { "wolf_download_${System.currentTimeMillis()}" }
    }

    private fun guessMimeType(response: WebResponse, fileName: String): String {
        val headerMime = headerValue(response.headers, "content-type")?.substringBefore(';')?.trim()
        if (!headerMime.isNullOrBlank() && headerMime != "application/octet-stream") return headerMime
        val ext = fileName.substringAfterLast('.', "").lowercase(Locale.ROOT)
        val mapped = MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext)
        return mapped ?: headerMime ?: "application/octet-stream"
    }

    private fun uniqueFile(dir: File, name: String): File {
        val candidate = File(dir, name)
        if (!candidate.exists()) return candidate
        val dot = name.lastIndexOf('.')
        val base = if (dot > 0) name.substring(0, dot) else name
        val ext = if (dot > 0) name.substring(dot) else ""
        var i = 1
        while (true) {
            val next = File(dir, "${base}_$i$ext")
            if (!next.exists()) return next
            i++
        }
    }
}

fun formatByteSize(bytes: Long): String {
    if (bytes <= 0L) return "0 B"
    val kb = bytes / 1024.0
    if (kb < 1024.0) return String.format("%.0f KB", kb)
    val mb = kb / 1024.0
    if (mb < 1024.0) return String.format("%.1f MB", mb)
    return String.format("%.2f GB", mb / 1024.0)
}