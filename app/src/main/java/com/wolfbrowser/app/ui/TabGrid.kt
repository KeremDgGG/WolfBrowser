package com.wolfbrowser.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.zIndex
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.wolfbrowser.app.browser.BrowserTab
import com.wolfbrowser.app.browser.TabPreviewStore
import com.wolfbrowser.app.data.TabGroup

@Composable
fun TabGrid(
    tabs: List<BrowserTab>,
    groups: List<TabGroup>,
    activeTabId: String,
    onSelect: (String) -> Unit,
    onClose: (String) -> Unit,
    onDrop: (dragged: String, target: String?) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val bounds = remember { mutableMapOf<String, Rect>() }
    var dragging by remember { mutableStateOf<String?>(null) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    var hover by remember { mutableStateOf<String?>(null) }
    val drop by rememberUpdatedState(onDrop)
    LazyVerticalGrid(
        columns = GridCells.Adaptive(108.dp),
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(tabs, key = { it.id }) { tab ->
            val group = groups.firstOrNull { it.id == tab.groupId.value }
            val accent = group?.let { Color(it.colorHex) }
            val selected = tab.id == activeTabId
            val target = hover == tab.id
            DisposableEffect(tab.id) { onDispose { bounds.remove(tab.id) } }
            Card(
                modifier = Modifier
                    .zIndex(if (dragging == tab.id) 1f else 0f)
                    // Konum, sürükleme ötelemesinden önce ölçülür.
                    .onGloballyPositioned { bounds[tab.id] = it.boundsInRoot() }
                    .graphicsLayer {
                        if (dragging == tab.id) {
                            translationX = offset.x
                            translationY = offset.y
                            alpha = 0.85f
                        }
                    }
                    .pointerInput(tab.id) {
                        var point = Offset.Zero
                        fun reset() {
                            dragging = null
                            hover = null
                            offset = Offset.Zero
                        }
                        detectDragGesturesAfterLongPress(
                            onDragStart = { start ->
                                dragging = tab.id
                                point = (bounds[tab.id]?.topLeft ?: Offset.Zero) + start
                            },
                            onDrag = { change, amount ->
                                change.consume()
                                offset += amount
                                point += amount
                                hover = bounds.entries.firstOrNull { it.key != tab.id && it.value.contains(point) }?.key
                            },
                            onDragEnd = {
                                val over = hover
                                val leftSelf = bounds[tab.id]?.contains(point) == false
                                if (over != null || leftSelf) drop(tab.id, over)
                                reset()
                            },
                            onDragCancel = { reset() }
                        )
                    }
                    .clickable { onSelect(tab.id) },
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(
                    if (target) 4.dp else if (selected) 2.dp else 1.dp,
                    if (selected || target) colors.primary else accent ?: colors.outline.copy(alpha = 0.3f)
                )
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = (group?.let { it.name + " · " } ?: "") + tab.title.value.ifBlank { tab.url.value },
                        style = MaterialTheme.typography.labelMedium,
                        color = accent ?: colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f).padding(start = 8.dp)
                    )
                    IconButton(onClick = { onClose(tab.id) }, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Rounded.Close, null, modifier = Modifier.size(16.dp))
                    }
                }
                Box(
                    modifier = Modifier.fillMaxWidth().aspectRatio(0.8f),
                    contentAlignment = Alignment.Center
                ) {
                    val preview = TabPreviewStore.previews[tab.id]
                    if (preview != null) {
                        Image(preview, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop, alignment = Alignment.TopCenter)
                    } else {
                        Text(
                            tab.title.value.take(1).uppercase(),
                            style = MaterialTheme.typography.displaySmall,
                            color = colors.primary
                        )
                    }
                }
            }
        }
    }
}
