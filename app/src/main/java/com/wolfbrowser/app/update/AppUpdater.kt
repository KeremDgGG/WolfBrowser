package com.wolfbrowser.app.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.wolfbrowser.app.BuildConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.Locale

data class ReleaseInfo(
    val tagName: String,
    val versionCode: Int,
    val notes: String,
    val apkUrl: String,
    val apkName: String,
    val sha256: String? = null
)

sealed interface UpdateState {
    data object Idle : UpdateState
    data object Checking : UpdateState
    data class UpToDate(val currentVersion: String) : UpdateState
    data class Available(val info: ReleaseInfo) : UpdateState
    data class Downloading(val progress: Int, val info: ReleaseInfo) : UpdateState
    data class ReadyToInstall(val apkFile: File, val info: ReleaseInfo) : UpdateState
    data class Error(val message: String) : UpdateState
}

object AppUpdater {
    private val semverRegex = Regex("""^v?(\d+)\.(\d+)\.(\d+)$""")

    private fun isAllowedGitHubUrl(rawUrl: String): Boolean {
        val parsed = runCatching { URL(rawUrl) }.getOrNull() ?: return false
        if (!parsed.protocol.equals("https", ignoreCase = true)) return false
        val host = parsed.host.lowercase(Locale.ROOT)
        return host == "github.com" || host.endsWith(".githubusercontent.com")
    }

    private fun parseSemver(raw: String): Triple<Int, Int, Int>? {
        val m = semverRegex.matchEntire(raw.trim()) ?: return null
        return Triple(
            m.groupValues[1].toIntOrNull() ?: return null,
            m.groupValues[2].toIntOrNull() ?: return null,
            m.groupValues[3].toIntOrNull() ?: return null
        )
    }

    private fun isRemoteNewer(remoteTag: String, remoteBuild: Int): Boolean {
        val remoteVer = parseSemver(remoteTag)
        val localVer = parseSemver(BuildConfig.VERSION_NAME)
        if (remoteVer != null && localVer != null) {
            return compareValuesBy(remoteVer, localVer, { it.first }, { it.second }, { it.third }) > 0
        }
        return remoteBuild > BuildConfig.VERSION_CODE
    }

    suspend fun checkLatestRelease(): UpdateState = withContext(Dispatchers.IO) {
        try {
            val apiUrl = "https://api.github.com/repos/${BuildConfig.GITHUB_REPO}/releases/latest"
            val conn = (URL(apiUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 10000
                readTimeout = 15000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "WolfBrowser/${BuildConfig.VERSION_NAME}")
            }
            val body = try {
                val code = conn.responseCode
                if (code == 404) {
                    return@withContext UpdateState.UpToDate(BuildConfig.VERSION_NAME)
                }
                if (code == 403 || code == 429) {
                    return@withContext UpdateState.Error("GitHub istek limiti asildi: HTTP $code")
                }
                if (code !in 200..299) {
                    return@withContext UpdateState.Error("Sunucu yaniti alinamadi: HTTP $code")
                }
                conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            } finally {
                conn.disconnect()
            }

            val json = JSONObject(body)
            val tag = json.optString("tag_name", "")
            val remoteBuild = tag.substringAfterLast(".").toIntOrNull() ?: 0
            val notes = json.optString("body", "").ifBlank { "Yeni iyilestirmeler icerir." }
            val assets = json.optJSONArray("assets")

            var apkUrl = ""
            var apkName = ""
            var apkSha256: String? = null
            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val asset = assets.getJSONObject(i)
                    val name = asset.optString("name", "")
                    val candidateUrl = asset.optString("browser_download_url", "")
                    if (name.endsWith(".apk", ignoreCase = true) && isAllowedGitHubUrl(candidateUrl)) {
                        apkName = name
                        apkUrl = candidateUrl
                        val rawDigest = asset.optString("digest", "").trim()
                        apkSha256 = if (rawDigest.startsWith("sha256:", ignoreCase = true)) {
                            rawDigest.substringAfter(':').trim().lowercase(Locale.ROOT).takeIf { it.length == 64 }
                        } else {
                            null
                        }
                        break
                    }
                }
            }

            if (isRemoteNewer(tag, remoteBuild) && apkUrl.isNotBlank()) {
                UpdateState.Available(
                    ReleaseInfo(
                        tagName = tag,
                        versionCode = remoteBuild,
                        notes = notes,
                        apkUrl = apkUrl,
                        apkName = apkName,
                        sha256 = apkSha256
                    )
                )
            } else {
                UpdateState.UpToDate(BuildConfig.VERSION_NAME)
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (err: Exception) {
            UpdateState.Error(err.localizedMessage ?: "Guncelleme kontrol edilemedi")
        }
    }

    suspend fun downloadApk(
        context: Context,
        info: ReleaseInfo,
        onProgress: (Int) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "updates").apply { mkdirs() }
        val target = File(dir, "wolf-update.apk")
        try {
            if (!isAllowedGitHubUrl(info.apkUrl)) {
                error("Guvenilmeyen indirme adresi")
            }
            if (target.exists()) target.delete()

            val conn = (URL(info.apkUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 15000
                readTimeout = 30000
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", "WolfBrowser/${BuildConfig.VERSION_NAME}")
            }
            val expectedSha = info.sha256?.lowercase(Locale.ROOT)?.takeIf { it.length == 64 }
            val digester = if (expectedSha != null) MessageDigest.getInstance("SHA-256") else null
            try {
                if (conn.responseCode !in 200..299) {
                    error("Indirme hatasi: HTTP ${conn.responseCode}")
                }
                if (!isAllowedGitHubUrl(conn.url.toString())) {
                    error("Guvenilmeyen yonlendirme adresi")
                }
                val total = conn.contentLengthLong
                if (total <= 0L) {
                    withContext(Dispatchers.Main) { onProgress(-1) }
                }
                var downloaded = 0L
                conn.inputStream.use { input ->
                    FileOutputStream(target).use { output ->
                        val buffer = ByteArray(16 * 1024)
                        var lastPercent = -1
                        while (true) {
                            ensureActive()
                            val read = input.read(buffer)
                            if (read == -1) break
                            output.write(buffer, 0, read)
                            digester?.update(buffer, 0, read)
                            downloaded += read
                            if (total > 0L) {
                                val pct = ((downloaded * 100L) / total).toInt().coerceIn(0, 100)
                                if (pct != lastPercent) {
                                    lastPercent = pct
                                    withContext(Dispatchers.Main) { onProgress(pct) }
                                }
                            }
                        }
                    }
                }
                if (downloaded <= 0L) {
                    error("Indirilen dosya bos")
                }
                if (total > 0L && downloaded != total) {
                    error("Indirme eksik kaldi ($downloaded/$total)")
                }
                if (digester != null && expectedSha != null) {
                    val actualSha = digester.digest().joinToString("") { "%02x".format(Locale.ROOT, it) }
                    if (actualSha != expectedSha) {
                        error("APK butunluk dogrulamasi basarisiz")
                    }
                }
            } finally {
                conn.disconnect()
            }
            Result.success(target)
        } catch (ce: CancellationException) {
            target.delete()
            throw ce
        } catch (err: Exception) {
            target.delete()
            Result.failure(err)
        }
    }

    fun installApk(context: Context, apkFile: File): Boolean {
        if (!apkFile.exists() || apkFile.length() <= 0L) {
            return false
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            !context.packageManager.canRequestPackageInstalls()
        ) {
            val permIntent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            runCatching { context.startActivity(permIntent) }
            return false
        }
        val uri = runCatching {
            FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                apkFile
            )
        }.getOrNull() ?: return false
        val installIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(installIntent)
            true
        }.getOrDefault(false)
    }
}