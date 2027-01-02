package com.wolfbrowser.app.browser

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Handler
import android.os.Looper
import android.view.TextureView
import android.view.View
import android.view.ViewGroup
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

object TabPreviewStore {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mainHandler = Handler(Looper.getMainLooper())

    val previews = mutableStateMapOf<String, ImageBitmap>()

    private fun previewDir(context: Context): File =
        File(context.applicationContext.filesDir, "tab_thumbs").apply { mkdirs() }

    private fun fileForTab(context: Context, tabId: String): File {
        val safeId = tabId.replace(Regex("[^a-zA-Z0-9_-]"), "_")
        return File(previewDir(context), "$safeId.jpg")
    }

    fun findTextureView(root: View?): TextureView? {
        if (root == null) return null
        if (root is TextureView) return root
        if (root is ViewGroup) {
            for (i in 0 until root.childCount) {
                val found = findTextureView(root.getChildAt(i))
                if (found != null) return found
            }
        }
        return null
    }

    fun captureFromView(context: Context, tabId: String, rootView: View?, isPrivate: Boolean) {
        val tv = findTextureView(rootView)
        if (tv == null) {
            // SurfaceView modunda önizleme GeckoView'den alınır.
            val gecko = rootView as? org.mozilla.geckoview.GeckoView ?: return
            if (gecko.width < 32 || gecko.height < 32) return
            runCatching {
                gecko.capturePixels().accept({ full ->
                    if (full != null) {
                        val height = (360f * full.height / full.width).toInt().coerceIn(220, 680)
                        previews[tabId] = Bitmap.createScaledBitmap(full, 360, height, true).asImageBitmap()
                    }
                }, { _ -> })
            }
            return
        }
        if (!tv.isAvailable || tv.width < 32 || tv.height < 32) return
        val targetW = 360
        val targetH = (targetW.toFloat() * tv.height.toFloat() / tv.width.toFloat()).toInt().coerceIn(220, 680)
        val bmp = runCatching { tv.getBitmap(targetW, targetH) }.getOrNull() ?: return
        val img = bmp.asImageBitmap()
        mainHandler.post { previews[tabId] = img }
        if (!isPrivate) {
            val appCtx = context.applicationContext
            scope.launch {
                runCatching {
                    val out = fileForTab(appCtx, tabId)
                    FileOutputStream(out).use { stream ->
                        bmp.compress(Bitmap.CompressFormat.JPEG, 78, stream)
                    }
                }
            }
        }
    }

    fun captureFullBitmap(rootView: View?): Bitmap? {
        val tv = findTextureView(rootView) ?: return null
        if (!tv.isAvailable || tv.width < 32 || tv.height < 32) return null
        return runCatching { tv.getBitmap() }.getOrNull()
    }

    fun loadFromDisk(context: Context, tabIds: Collection<String>) {
        val appCtx = context.applicationContext
        scope.launch {
            val loaded = mutableMapOf<String, ImageBitmap>()
            tabIds.forEach { id ->
                if (!previews.containsKey(id)) {
                    val f = fileForTab(appCtx, id)
                    if (f.exists() && f.length() > 128L) {
                        val bmp = runCatching { BitmapFactory.decodeFile(f.absolutePath) }.getOrNull()
                        if (bmp != null) loaded[id] = bmp.asImageBitmap()
                    }
                }
            }
            if (loaded.isNotEmpty()) {
                withContext(Dispatchers.Main) {
                    previews.putAll(loaded)
                }
            }
        }
    }

    fun remove(context: Context, tabId: String) {
        previews.remove(tabId)
        val appCtx = context.applicationContext
        scope.launch {
            runCatching { fileForTab(appCtx, tabId).delete() }
        }
    }

    fun prune(context: Context, aliveIds: Set<String>) {
        val deadKeys = previews.keys.filter { it !in aliveIds }
        deadKeys.forEach { previews.remove(it) }
        val appCtx = context.applicationContext
        scope.launch {
            val dir = previewDir(appCtx)
            val aliveFiles = aliveIds.map { it.replace(Regex("[^a-zA-Z0-9_-]"), "_") + ".jpg" }.toSet()
            runCatching {
                dir.listFiles()?.forEach { f ->
                    if (f.name !in aliveFiles) f.delete()
                }
            }
        }
    }

    fun clearAll(context: Context) {
        previews.clear()
        val appCtx = context.applicationContext
        scope.launch {
            runCatching { previewDir(appCtx).listFiles()?.forEach { it.delete() } }
        }
    }
}
