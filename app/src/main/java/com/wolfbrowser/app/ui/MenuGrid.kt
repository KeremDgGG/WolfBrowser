package com.wolfbrowser.app.ui

import android.content.Context
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

class MenuItem(
    val id: String,
    val icon: ImageVector,
    val label: String,
    val enabled: Boolean = true,
    val highlighted: Boolean = false,
    val onClick: () -> Unit
)

/** İlk 8 kısayolu gösterir; genişletilebilir ve düzenlenebilir. */
@Composable
fun MenuGrid(tr: Boolean, items: List<MenuItem>, expanded: Boolean, onExpandedChange: (Boolean) -> Unit) {
    val context = LocalContext.current
    val store = remember { context.getSharedPreferences("wolf_view", Context.MODE_PRIVATE) }
    var pins by remember {
        mutableStateOf(
            (store.getString("menu_pins", null) ?: "new,private,tabs,bookmarks,history,downloads,find,settings")
                .split(",").filter { it.isNotBlank() }
        )
    }
    var editing by remember { mutableStateOf(false) }
    val pinned = pins.mapNotNull { id -> items.firstOrNull { it.id == id } }
    val shown = if (expanded || editing) pinned + items.filter { it.id !in pins } else pinned

    if (editing) {
        Text(if (tr) "İlk ekran için dokunarak seç (en fazla 8): ${pins.size}/8" else "Tap to pick up to 8: ${pins.size}/8")
    }
    shown.chunked(4).forEach { row ->
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            row.forEach { item ->
                val order = pins.indexOf(item.id)
                MenuActionTile(
                    icon = item.icon,
                    label = if (editing && order >= 0) "${order + 1}. ${item.label}" else item.label,
                    modifier = Modifier.weight(1f),
                    highlighted = if (editing) order >= 0 else item.highlighted,
                    enabled = editing || item.enabled
                ) {
                    if (!editing) {
                        item.onClick()
                    } else {
                        pins = if (order >= 0) pins - item.id else if (pins.size < 8) pins + item.id else pins
                        store.edit().putString("menu_pins", pins.joinToString(",")).apply()
                    }
                }
            }
            repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
        }
    }
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        TextButton(onClick = { editing = !editing }) {
            Text(if (editing) { if (tr) "Bitti" else "Done" } else { if (tr) "Düzenle" else "Edit" })
        }
        TextButton(onClick = { onExpandedChange(!expanded) }) {
            Text(if (expanded) { if (tr) "Daha az" else "Less" } else { if (tr) "Tümünü göster" else "Show all" })
        }
    }
}
