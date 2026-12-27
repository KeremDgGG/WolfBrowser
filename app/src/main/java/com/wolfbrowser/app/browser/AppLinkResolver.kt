package com.wolfbrowser.app.browser

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.graphics.Bitmap
import android.graphics.Canvas
import android.net.Uri
import android.os.Build
import android.util.Log
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

data class ExternalAppMatch(
    val packageName: String,
    val activityName: String,
    val label: String,
    val icon: ImageBitmap
)

object AppLinkResolver {
    @Volatile
    private var cachedBrowserPackages: Set<String>? = null

    private val youtubePackages = listOf(
        "app.morphe.android.youtube",
        "app.revanced.android.youtube",
        "app.rvx.android.youtube",
        "com.vanced.android.youtube",
        "com.google.android.youtube"
    )

    private val knownHostPackages = listOf(
        "youtube.com" to youtubePackages,
        "youtu.be" to youtubePackages,
        "pixiv.net" to listOf("jp.pxv.android"),
        "reddit.com" to listOf("com.reddit.frontpage"),
        "github.com" to listOf("com.github.android"),
        "twitter.com" to listOf("com.twitter.android"),
        "x.com" to listOf("com.twitter.android"),
        "instagram.com" to listOf("com.instagram.android")
    )

    private val allKnownAppPackages: Set<String> = knownHostPackages
        .flatMap { it.second }
        .toSet()

    private fun queryAll(pm: PackageManager, intent: Intent): List<ResolveInfo> =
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
        set.removeAll(allKnownAppPackages)
        cachedBrowserPackages = set
        return set
    }

    private fun loadSafeIcon(pm: PackageManager, info: ResolveInfo, pkg: String): ImageBitmap? {
        val drawable = runCatching { info.loadIcon(pm) }.getOrNull()
            ?: runCatching { pm.getApplicationIcon(pkg) }.getOrNull()
            ?: return null
        return runCatching {
            val w = drawable.intrinsicWidth.takeIf { it > 0 }?.coerceIn(48, 128) ?: 96
            val h = drawable.intrinsicHeight.takeIf { it > 0 }?.coerceIn(48, 128) ?: 96
            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            val oldBounds = drawable.copyBounds()
            drawable.setBounds(0, 0, w, h)
            drawable.draw(canvas)
            drawable.bounds = oldBounds
            bmp.asImageBitmap()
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

    private fun preferredPackagesForHost(host: String): List<String> {
        val clean = host.lowercase(Locale.ROOT)
        return knownHostPackages
            .filter { (domain, _) -> clean == domain || clean.endsWith(".$domain") }
            .flatMap { it.second }
            .distinct()
    }

    suspend fun findAppsForUrl(context: Context, url: String): List<ExternalAppMatch> = withContext(Dispatchers.IO) {
        if (!url.startsWith("http://", true) && !url.startsWith("https://", true)) {
            return@withContext emptyList()
        }
        val pm = context.packageManager
        val browsers = browserPackages(context)
        val parsedHost = runCatching { Uri.parse(url).host.orEmpty() }.getOrDefault("")
        val preferred = preferredPackagesForHost(parsedHost)

        val candidates = buildList {
            add(url)
            val lower = url.lowercase(Locale.ROOT)
            if (lower.contains("://m.youtube.com")) {
                add(url.replaceFirst("://m.youtube.com", "://www.youtube.com", ignoreCase = true))
            }
            if (lower.contains("://music.youtube.com")) {
                add(url.replaceFirst("://music.youtube.com", "://www.youtube.com", ignoreCase = true))
            }
            if (lower.contains("://pixiv.net")) {
                add(url.replaceFirst("://pixiv.net", "://www.pixiv.net", ignoreCase = true))
            }
        }

        val seen = mutableSetOf<String>()
        val results = mutableListOf<ExternalAppMatch>()

        fun collectFrom(resolved: List<ResolveInfo>) {
            for (info in resolved) {
                val act = info.activityInfo ?: continue
                if (!act.exported || !act.enabled || act.applicationInfo?.enabled == false) continue
                val pkg = act.packageName ?: continue
                if (pkg in browsers || !seen.add(pkg)) continue
                val icon = loadSafeIcon(pm, info, pkg) ?: continue
                val label = runCatching { info.loadLabel(pm).toString() }.getOrDefault(pkg).ifBlank { pkg }
                results.add(ExternalAppMatch(pkg, act.name, label, icon))
            }
        }

        for (candidate in candidates) {
            val uri = Uri.parse(candidate)
            val browsableIntent = Intent(Intent.ACTION_VIEW, uri).addCategory(Intent.CATEGORY_BROWSABLE)
            val plainIntent = Intent(Intent.ACTION_VIEW, uri)

            runCatching { collectFrom(queryAll(pm, browsableIntent)) }
                .onFailure { Log.w("WolfAppLink", "BROWSABLE sorgu hatasi ($candidate): ${it.message}") }
            runCatching { collectFrom(queryAll(pm, plainIntent)) }
                .onFailure { Log.w("WolfAppLink", "VIEW sorgu hatasi ($candidate): ${it.message}") }

            for (pkg in preferred) {
                if (pkg in seen) continue
                val pkgIntent = Intent(Intent.ACTION_VIEW, uri).setPackage(pkg)
                runCatching { collectFrom(queryAll(pm, pkgIntent)) }
                    .onFailure { Log.w("WolfAppLink", "Paket sorgu hatasi ($pkg): ${it.message}") }
            }
        }

        val sorted = results.sortedBy { match ->
            val idx = preferred.indexOf(match.packageName)
            if (idx >= 0) idx else 100
        }
        Log.d("WolfAppLink", "host=$parsedHost browsers=${browsers.size} matches=${sorted.map { it.packageName }}")
        sorted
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
