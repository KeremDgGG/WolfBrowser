package com.wolfbrowser.app.ui

import android.content.Context
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

class PanelAction(
    val id: String,
    val icon: ImageVector,
    val label: String,
    val enabled: Boolean = true,
    val onClick: () -> Unit
)

/** Seçilebilir ve sıralanabilir alt düğme paneli. Bir düğmeye uzun basınca düzenlenir. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun BottomPanel(tr: Boolean, tint: androidx.compose.ui.graphics.Color?, actions: List<PanelAction>) {
    val context = LocalContext.current
    val store = remember { context.getSharedPreferences("wolf_view", Context.MODE_PRIVATE) }
    var ids by remember {
        mutableStateOf(
            (store.getString("panel", null) ?: "back,forward,ai,tabs,menu").split(",").filter { it.isNotBlank() }
        )
    }
    var editing by remember { mutableStateOf(false) }
    val save: (List<String>) -> Unit = {
        ids = it
        store.edit().putString("panel", it.joinToString(",")).apply()
    }
    val colors = MaterialTheme.colorScheme

    val background = if (tint == null) colors.surface
        else androidx.compose.ui.graphics.lerp(colors.surface, tint, 0.25f)
    Surface(color = background, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.navigationBarsPadding().height(52.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ids.mapNotNull { id -> actions.firstOrNull { it.id == id } }.forEach { action ->
                Box(
                    modifier = Modifier.weight(1f).fillMaxHeight().combinedClickable(
                        onClick = { if (action.enabled) action.onClick() },
                        onLongClick = { editing = true }
                    ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        action.icon, action.label,
                        tint = if (action.enabled) colors.onSurface else colors.onSurface.copy(alpha = 0.3f)
                    )
                }
            }
        }
    }

    if (editing) {
        AlertDialog(
            onDismissRequest = { editing = false },
            title = { Text(if (tr) "Alt panel (${ids.size}/6)" else "Bottom panel (${ids.size}/6)") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    // Seçililer panel sırasıyla üstte durur.
                    val ordered = ids.mapNotNull { id -> actions.firstOrNull { it.id == id } } +
                        actions.filter { it.id !in ids }
                    ordered.forEach { action ->
                        val index = ids.indexOf(action.id)
                        val toggle = {
                            if (index >= 0) {
                                if (ids.size > 1) save(ids - action.id)
                            } else if (ids.size < 6) {
                                save(ids + action.id)
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable { toggle() },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(checked = index >= 0, onCheckedChange = { toggle() })
                            Icon(action.icon, null, modifier = Modifier.size(20.dp))
                            Text(action.label, modifier = Modifier.weight(1f).padding(start = 8.dp))
                            if (index > 0) {
                                IconButton(onClick = {
                                    val list = ids.toMutableList()
                                    list.add(index - 1, list.removeAt(index))
                                    save(list)
                                }) { Icon(Icons.Rounded.KeyboardArrowUp, null) }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { editing = false }) { Text(if (tr) "Bitti" else "Done") }
            }
        )
    }
}
