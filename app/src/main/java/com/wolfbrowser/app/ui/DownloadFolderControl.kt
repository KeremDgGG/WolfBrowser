package com.wolfbrowser.app.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext

@Composable
fun DownloadFolderControl(tr: Boolean) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("wolf_prefs", Context.MODE_PRIVATE) }
    var folder by remember { mutableStateOf(prefs.getString("download_tree", null)) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                )
                prefs.edit().putString("download_tree", uri.toString()).apply()
                folder = uri.toString()
            }
        }
    }
    val name = folder?.let { Uri.parse(it).lastPathSegment?.substringAfter(':')?.ifBlank { "/" } }
        ?: if (tr) "İndirilenler" else "Downloads"

    OutlinedButton(onClick = { runCatching { picker.launch(null) } }, modifier = Modifier.fillMaxWidth()) {
        Text((if (tr) "İndirme klasörü: " else "Download folder: ") + name)
    }
    if (folder != null) {
        TextButton(onClick = {
            prefs.edit().remove("download_tree").apply()
            folder = null
        }) {
            Text(if (tr) "Varsayılan klasöre dön" else "Use default folder")
        }
    }
}
