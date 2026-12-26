package com.wolfbrowser.app.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.core.content.FileProvider
import com.wolfbrowser.app.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

data class ReleaseInfo(
    val tagName: String,
    val versionCode: Int,
    val notes: String,
    val apkUrl: String,
    val apkName: String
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
    suspend fun checkLatestRelease(): UpdateState = withContext(Dispatchers.IO) {
        runCatching {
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
                if (code !in 200..299) {
                    return@withContext UpdateState.Error("Sunucu yaniti alinamadi: HTTP $code")
                }
                conn.inputStream.bufferedReader().use { it.readText() }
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
            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val asset = assets.getJSONObject(i)
                    val name = asset.optString("name", "")
                    if (name.endsWith(".apk", ignoreCase = true)) {
                        apkName = name
                        apkUrl = asset.optString("browser_download_url", "")
                        break
                    }
                }
            }

            if (remoteBuild > BuildConfig.VERSION_CODE && apkUrl.isNotBlank()) {
                UpdateState.Available(
                    ReleaseInfo(
                        tagName = tag,
                        versionCode = remoteBuild,
                        notes = notes,
                        apkUrl = apkUrl,
                        apkName = apkName
                    )
                )
            } else {
                UpdateState.UpToDate(BuildConfig.VERSION_NAME)
            }
        }.getOrElse { err ->
            UpdateState.Error(err.localizedMessage ?: "Guncelleme kontrol edilemedi")
        }
    }

    suspend fun downloadApk(
        context: Context,
        info: ReleaseInfo,
        onProgress: (Int) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val dir = File(context.cacheDir, "updates").apply { mkdirs() }
            val target = File(dir, "wolf-update.apk")
            if (target.exists()) target.delete()

            val conn = (URL(info.apkUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 15000
                readTimeout = 30000
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", "WolfBrowser/${BuildConfig.VERSION_NAME}")
            }
            try {
                if (conn.responseCode !in 200..299) {
                    error("Indirme hatasi: HTTP ${conn.responseCode}")
                }
                val total = conn.contentLengthLong
                if (total <= 0L) {
                    withContext(Dispatchers.Main) { onProgress(-1) }
                }
                conn.inputStream.use { input ->
                    FileOutputStream(target).use { output ->
                        val buffer = ByteArray(16 * 1024)
                        var downloaded = 0L
                        var lastPercent = -1
                        while (true) {
                            val read = input.read(buffer)
                            if (read == -1) break
                            output.write(buffer, 0, read)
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
            } catch (err: Exception) {
                target.delete()
                throw err
            } finally {
                conn.disconnect()
            }
            target
        }
    }

    fun installApk(context: Context, apkFile: File): Boolean {
        if (!context.packageManager.canRequestPackageInstalls()) {
            val permIntent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(permIntent)
            return false
        }
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile
        )
        val installIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(installIntent)
        return true
    }
}