package com.wolfbrowser.app.ui

import android.content.Context
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.json.JSONArray
import org.json.JSONObject

@Composable
fun ReadingListSection(
    tr: Boolean,
    url: String,
    title: String,
    isPrivate: Boolean,
    onOpen: (String) -> Unit
) {
    val context = LocalContext.current
    val store = remember { context.getSharedPreferences("wolf_reading", Context.MODE_PRIVATE) }
    var items by remember {
        mutableStateOf(
            runCatching {
                val array = JSONArray(store.getString("items", "[]"))
                List(array.length()) { array.getJSONObject(it) }
                    .map { it.getString("url") to it.getString("title") }
            }.getOrDefault(emptyList())
        )
    }
    var expanded by remember { mutableStateOf(false) }

    val save: (List<Pair<String, String>>) -> Unit = { list ->
        items = list
        val array = JSONArray()
        list.forEach { array.put(JSONObject().put("url", it.first).put("title", it.second)) }
        store.edit().putString("items", array.toString()).apply()
    }

    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = { expanded = !expanded }) {
                Text((if (tr) "Okuma listesi" else "Reading list") + " (${items.size})")
            }
            if (!isPrivate && url.startsWith("http") && items.none { it.first == url }) {
                TextButton(onClick = { save(listOf(url to title.ifBlank { url }) + items) }) {
                    Text(if (tr) "+ Bu sayfayı ekle" else "+ Add this page")
                }
            }
        }
        if (url.startsWith("http")) {
            TextButton(onClick = { onOpen("wolf://reader") }) {
                Text(if (tr) "Okuma görünümü" else "Reader view")
            }
        }
        NotesButton(tr, url, isPrivate)
        if (expanded) {
            items.take(20).forEach { entry ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = entry.second,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f).clickable { onOpen(entry.first) }.padding(12.dp)
                    )
                    TextButton(onClick = { save(items - entry) }) { Text("✕") }
                }
            }
        }
    }
}
