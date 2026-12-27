package com.wolfbrowser.app.browser

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.Collections
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

object FaviconManager {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val inFlight = Collections.synchronizedSet(mutableSetOf<String>())
    private val failedAt = ConcurrentHashMap<String, Long>()
    private const val FAIL_COOLDOWN_MS = 5 * 60 * 1000L

    val icons = mutableStateMapOf<String, ImageBitmap>()

    fun hostFromUrl(rawUrl: String): String? {
        if (!rawUrl.startsWith("http://", true) && !rawUrl.startsWith("https://", true)) return null
        return runCatching {
            Uri.parse(rawUrl).host
                ?.lowercase(Locale.ROOT)
                ?.removePrefix("www.")
                ?.trim('.')
                ?.takeIf { it.isNotBlank() }
        }.getOrNull()
    }

    private fun faviconDir(context: Context): File =
        File(context.applicationContext.filesDir, "favicons").apply { mkdirs() }

    private fun fileForHost(context: Context, host: String): File {
        val hash = MessageDigest.getInstance("SHA-256")
            .digest(host.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
            .take(32)
        return File(faviconDir(context), "$hash.png")
    }

    fun getIcon(url: String): ImageBitmap? {
        val host = hostFromUrl(url) ?: return null
        return icons[host]
    }

    fun requestIcon(context: Context, url: String, persist: Boolean = true) {
        val host = hostFromUrl(url) ?: return
        if (icons.containsKey(host)) return
        val lastFail = failedAt[host]
        if (lastFail != null && System.currentTimeMillis() - lastFail < FAIL_COOLDOWN_MS) return
        if (!inFlight.add(host)) return

        val appCtx = context.applicationContext
        scope.launch {
            try {
                val diskFile = fileForHost(appCtx, host)
                if (diskFile.exists() && diskFile.length() > 64L) {
                    val cached = runCatching { BitmapFactory.decodeFile(diskFile.absolutePath) }.getOrNull()
                    if (cached != null && cached.width >= 16 && cached.height >= 16) {
                        val img = cached.asImageBitmap()
                        withContext(Dispatchers.Main) { icons[host] = img }
                        return@launch
                    }
                }

                val candidates = listOf(
                    "https://www.google.com/s2/favicons?domain=${Uri.encode(host)}&sz=128",
                    "https://$host/apple-touch-icon.png",
                    "https://$host/favicon.ico"
                )
                val downloaded = candidates.firstNotNullOfOrNull { fetchBitmap(it) }
                if (downloaded != null) {
                    val scaled = scaleDownIfNeeded(downloaded, 128)
                    if (persist) {
                        runCatching {
                            FileOutputStream(diskFile).use { out ->
                                scaled.compress(Bitmap.CompressFormat.PNG, 95, out)
                            }
                        }
                    }
                    val img = scaled.asImageBitmap()
                    withContext(Dispatchers.Main) {
                        icons[host] = img
                        failedAt.remove(host)
                    }
                } else {
                    failedAt[host] = System.currentTimeMillis()
                }
            } catch (_: Exception) {
                failedAt[host] = System.currentTimeMillis()
            } finally {
                inFlight.remove(host)
            }
        }
    }

    fun preloadUrls(context: Context, urls: Collection<String>) {
        urls.forEach { url -> requestIcon(context, url, persist = true) }
    }

    fun clearAll(context: Context) {
        val dir = faviconDir(context)
        scope.launch {
            runCatching { dir.listFiles()?.forEach { it.delete() } }
            withContext(Dispatchers.Main) {
                icons.clear()
                failedAt.clear()
            }
        }
    }

    private fun fetchBitmap(targetUrl: String): Bitmap? {
        return runCatching {
            var current = targetUrl
            var hops = 0
            while (hops < 4) {
                val conn = (URL(current).openConnection() as HttpURLConnection).apply {
                    instanceFollowRedirects = false
                    connectTimeout = 5000
                    readTimeout = 6000
                    setRequestProperty("User-Agent", "Mozilla/5.0 (Android 17; Mobile) WolfBrowser")
                }
                val code = conn.responseCode
                if (code in 300..399) {
                    val loc = conn.getHeaderField("Location")
                    conn.disconnect()
                    if (loc.isNullOrBlank()) return@runCatching null
                    current = URL(URL(current), loc).toString()
                    hops++
                    continue
                }
                if (code !in 200..299) {
                    conn.disconnect()
                    return@runCatching null
                }
                val bytes = conn.inputStream.use { it.readBytes() }
                conn.disconnect()
                if (bytes.size < 64 || bytes.size > 512 * 1024) return@runCatching null
                val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return@runCatching null
                return@runCatching if (bmp.width >= 16 && bmp.height >= 16) bmp else null
            }
            null
        }.getOrNull()
    }

    private fun scaleDownIfNeeded(src: Bitmap, maxDim: Int): Bitmap {
        val biggest = maxOf(src.width, src.height)
        if (biggest <= maxDim) return src
        val ratio = maxDim.toFloat() / biggest.toFloat()
        val nw = (src.width * ratio).toInt().coerceAtLeast(16)
        val nh = (src.height * ratio).toInt().coerceAtLeast(16)
        val scaled = Bitmap.createScaledBitmap(src, nw, nh, true)
        if (scaled !== src) src.recycle()
        return scaled
    }
}
