package com.wolfbrowser.app.browser

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import android.util.Log
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class ExternalAppMatch(
    val packageName: String,
    val activityName: String,
    val label: String,
    val icon: ImageBitmap
)

object AppLinkResolver {
    @Volatile
    private var cachedBrowserPackages: Set<String>? = null

    private fun queryAll(pm: PackageManager, intent: Intent) =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_ALL.toLong()))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(intent, PackageManager.MATCH_ALL)
        }

    private fun browserPackages(context: Context): Set<String> {
        cachedBrowserPackages?.let { return it }
        val pm = context.packageManager
        val probeHttps = Intent(Intent.ACTION_VIEW, Uri.parse("https://wolf-probe-nonexistent-domain.invalid/"))
            .addCategory(Intent.CATEGORY_BROWSABLE)
        val probeHttp = Intent(Intent.ACTION_VIEW, Uri.parse("http://wolf-probe-nonexistent-domain.invalid/"))
            .addCategory(Intent.CATEGORY_BROWSABLE)
        val set = mutableSetOf(
            context.packageName,
            "android",
            "com.android.intentresolver",
            "com.google.android.intentresolver"
        )
        runCatching {
            queryAll(pm, probeHttps).mapNotNullTo(set) { it.activityInfo?.packageName }
            queryAll(pm, probeHttp).mapNotNullTo(set) { it.activityInfo?.packageName }
        }
        cachedBrowserPackages = set
        return set
    }

    private fun safeIcon(drawable: Drawable): ImageBitmap? {
        return runCatching {
            val w = drawable.intrinsicWidth.takeIf { it > 0 } ?: 96
            val h = drawable.intrinsicHeight.takeIf { it > 0 } ?: 96
            drawable.toBitmap(w.coerceIn(48, 128), h.coerceIn(48, 128)).asImageBitmap()
        }.getOrNull()
    }

    fun isPackageInstalled(context: Context, pkg: String): Boolean = runCatching {
        val pm = context.packageManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.getPackageInfo(pkg, PackageManager.PackageInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            pm.getPackageInfo(pkg, 0)
        }
        true
    }.getOrDefault(false)

    suspend fun findAppsForUrl(context: Context, url: String): List<ExternalAppMatch> = withContext(Dispatchers.IO) {
        if (!url.startsWith("http://", true) && !url.startsWith("https://", true)) {
            return@withContext emptyList()
        }
        val pm = context.packageManager
        val browsers = browserPackages(context)

        val candidates = buildList {
            add(url)
            val lower = url.lowercase()
            if (lower.contains("://m.youtube.com")) {
                add(url.replaceFirst("://m.youtube.com", "://www.youtube.com", ignoreCase = true))
            }
            if (lower.contains("://pixiv.net")) {
                add(url.replaceFirst("://pixiv.net", "://www.pixiv.net", ignoreCase = true))
            }
        }

        val seen = mutableSetOf<String>()
        val results = mutableListOf<ExternalAppMatch>()

        for (candidate in candidates) {
            val browsableIntent = Intent(Intent.ACTION_VIEW, Uri.parse(candidate))
                .addCategory(Intent.CATEGORY_BROWSABLE)
            val plainIntent = Intent(Intent.ACTION_VIEW, Uri.parse(candidate))

            val resolved = runCatching {
                val first = queryAll(pm, browsableIntent)
                if (first.isNotEmpty()) first else queryAll(pm, plainIntent)
            }.onFailure {
                Log.w("WolfAppLink", "Sorgu hatası ($candidate): ${it.message}")
            }.getOrDefault(emptyList())

            for (info in resolved) {
                val act = info.activityInfo ?: continue
                if (!act.exported) continue
                val pkg = act.packageName ?: continue
                if (pkg in browsers || !seen.add(pkg)) continue
                val icon = safeIcon(info.loadIcon(pm)) ?: continue
                val label = runCatching { info.loadLabel(pm).toString() }.getOrDefault(pkg).ifBlank { pkg }
                results.add(ExternalAppMatch(pkg, act.name, label, icon))
            }
            if (results.isNotEmpty()) break
        }
        results
    }

    fun openInApp(context: Context, url: String, match: ExternalAppMatch): Boolean {
        return runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addCategory(Intent.CATEGORY_BROWSABLE)
                component = ComponentName(match.packageName, match.activityName)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.getOrElse {
            runCatching {
                val fallback = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                    setPackage(match.packageName)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(fallback)
                true
            }.getOrDefault(false)
        }
    }
}