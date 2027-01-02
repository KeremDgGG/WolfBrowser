package com.wolfbrowser.app.ui

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.wolfbrowser.app.WolfApp
import com.wolfbrowser.app.data.PreferencesStore
import org.mozilla.geckoview.StorageController

@Composable
fun WebAccessControls(tr: Boolean) {
    val context = LocalContext.current
    val prefs = remember { PreferencesStore(context) }
    var forceZoom by remember { mutableStateOf(prefs.forceZoom) }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(if (tr) "Her sitede yakınlaştır" else "Zoom on every site", modifier = Modifier.weight(1f))
        Switch(
            checked = forceZoom,
            onCheckedChange = {
                forceZoom = it
                prefs.forceZoom = it
                WolfApp.getRuntime(context).settings.forceUserScalableEnabled = it
            }
        )
    }

    var smooth by remember { mutableStateOf(prefs.smoothScrolling) }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            if (tr) "Akıcı kaydırma (uygulamayı yeniden başlat)" else "Smooth scrolling (restart app)",
            modifier = Modifier.weight(1f)
        )
        Switch(checked = smooth, onCheckedChange = { smooth = it; prefs.smoothScrolling = it })
    }

    OutlinedButton(
        onClick = {
            WolfApp.getRuntime(context).storageController
                .clearData(StorageController.ClearFlags.PERMISSIONS)
                .accept { _ ->
                    Toast.makeText(
                        context,
                        if (tr) "Site izinleri sıfırlandı" else "Site permissions reset",
                        Toast.LENGTH_SHORT
                    ).show()
                }
        },
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(if (tr) "Kayıtlı site izinlerini sıfırla" else "Reset saved site permissions")
    }
}
