package com.wolfbrowser.app.ui

import android.content.Context
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

@Composable
fun NotesButton(tr: Boolean, url: String, isPrivate: Boolean) {
    val context = LocalContext.current
    val store = remember { context.getSharedPreferences("wolf_notes", Context.MODE_PRIVATE) }
    var open by remember { mutableStateOf(false) }
    var text by remember { mutableStateOf(store.getString("text", "") ?: "") }
    val save: (String) -> Unit = {
        text = it
        store.edit().putString("text", it).apply()
    }

    TextButton(onClick = { open = true }) { Text(if (tr) "Notlar" else "Notes") }

    if (open) {
        AlertDialog(
            onDismissRequest = { open = false },
            title = { Text(if (tr) "Notlar" else "Notes") },
            text = {
                Column {
                    OutlinedTextField(
                        value = text,
                        onValueChange = save,
                        modifier = Modifier.fillMaxWidth().height(260.dp)
                    )
                    if (!isPrivate && url.startsWith("http")) {
                        TextButton(onClick = { save(if (text.isBlank()) url else "$text\n$url") }) {
                            Text(if (tr) "Sayfa adresini ekle" else "Add page address")
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { open = false }) { Text(if (tr) "Kapat" else "Close") }
            }
        )
    }
}
