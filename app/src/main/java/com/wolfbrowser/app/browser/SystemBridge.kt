package com.wolfbrowser.app.browser

import android.Manifest
import android.app.AlertDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.webkit.MimeTypeMap
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts

/** Web sayfalarının istediği sistem işlemleri. MainActivity alanı olarak oluşturulmalı. */
class SystemBridge(val activity: ComponentActivity) {
    private var fileResult: ((List<Uri>) -> Unit)? = null
    private var permissionResult: ((Boolean) -> Unit)? = null

    private val fileLauncher = activity.registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val done = fileResult
        fileResult = null
        val picked = mutableListOf<Uri>()
        val data = result.data
        if (result.resultCode == android.app.Activity.RESULT_OK && data != null) {
            val clip = data.clipData
            if (clip != null) {
                for (i in 0 until clip.itemCount) picked.add(clip.getItemAt(i).uri)
            } else {
                data.data?.let { picked.add(it) }
            }
        }
        done?.invoke(picked)
    }

    private val permissionLauncher = activity.registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val done = permissionResult
        permissionResult = null
        val location = setOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
        )
        val granted = results.isNotEmpty() && results.all { (name, ok) ->
            ok || (name in location && location.any { results[it] == true })
        }
        done?.invoke(granted)
    }

    fun pickFiles(mimeTypes: Array<String>?, multiple: Boolean, onResult: (List<Uri>) -> Unit) {
        if (fileResult != null) {
            onResult(emptyList())
            return
        }
        val types = mimeTypes.orEmpty().mapNotNull { raw ->
            if (raw.startsWith(".")) {
                MimeTypeMap.getSingleton().getMimeTypeFromExtension(raw.drop(1).lowercase())
            } else {
                raw.takeIf { it.contains("/") }
            }
        }.distinct()
        val intent = Intent(Intent.ACTION_GET_CONTENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = types.singleOrNull() ?: "*/*"
            if (types.size > 1) putExtra(Intent.EXTRA_MIME_TYPES, types.toTypedArray())
            putExtra(Intent.EXTRA_ALLOW_MULTIPLE, multiple)
        }
        fileResult = onResult
        runCatching { fileLauncher.launch(intent) }.onFailure {
            fileResult = null
            onResult(emptyList())
        }
    }

    fun requestPermissions(permissions: Array<String>, onResult: (Boolean) -> Unit) {
        val missing = permissions.filter {
            activity.checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED
        }
        if (missing.isEmpty()) {
            onResult(true)
            return
        }
        if (permissionResult != null) {
            onResult(false)
            return
        }
        permissionResult = onResult
        permissionLauncher.launch(permissions)
    }

    fun ask(message: String, allow: String, deny: String, onResult: (Boolean) -> Unit) {
        if (activity.isFinishing) {
            onResult(false)
            return
        }
        AlertDialog.Builder(activity)
            .setMessage(message)
            .setPositiveButton(allow) { _, _ -> onResult(true) }
            .setNegativeButton(deny) { _, _ -> onResult(false) }
            .setOnCancelListener { onResult(false) }
            .show()
    }

    companion object {
        var current: SystemBridge? = null
    }
}
