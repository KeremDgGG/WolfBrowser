package com.wolfbrowser.app.browser

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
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

    private fun browserPackages(context: Context): Set<String> {
        cachedBrowserPackages?.let { return it }
        val pm = context.packageManager
        val probe = Intent(Intent.ACTION_VIEW, Uri.parse("https://example.com"))
            .addCategory(Intent.CATEGORY_BROWSABLE)
        val list = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(probe, PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_ALL.toLong()))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(probe, PackageManager.MATCH_ALL)
        }
        val set = list.mapNotNull { it.activityInfo?.packageName }.toMutableSet()
        set.add(context.packageName)
        cachedBrowserPackages = set
        return set
    }

    suspend fun findAppsForUrl(context: Context, url: String): List<ExternalAppMatch> = withContext(Dispatchers.IO) {
        if (!url.startsWith("http://", true) && !url.startsWith("https://", true)) {
            return@withContext emptyList()
        }
        runCatching {
            val pm = context.packageManager
            val browsers = browserPackages(context)
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                .addCategory(Intent.CATEGORY_BROWSABLE)
            val resolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong()))
            } else {
                @Suppress("DEPRECATION")
                pm.queryIntentActivities(intent, PackageManager.MATCH_DEFAULT_ONLY)
            }
            val seen = mutableSetOf<String>()
            resolved.mapNotNull { info ->
                val act = info.activityInfo ?: return@mapNotNull null
                val pkg = act.packageName ?: return@mapNotNull null
                if (pkg in browsers || !seen.add(pkg)) return@mapNotNull null
                val label = info.loadLabel(pm).toString().ifBlank { pkg }
                val icon = info.loadIcon(pm).toBitmap(96, 96).asImageBitmap()
                ExternalAppMatch(pkg, act.name, label, icon)
            }
        }.getOrDefault(emptyList())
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
        }.getOrDefault(false)
    }
}