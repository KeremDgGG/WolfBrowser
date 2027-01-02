package com.wolfbrowser.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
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
import androidx.compose.ui.graphics.compositeOver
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
    var openGroup by remember { mutableStateOf<String?>(null) }
    val opened = groups.firstOrNull { g -> g.id == openGroup && tabs.any { it.groupId.value == g.id } }
    val entries: List<Pair<String, List<BrowserTab>>> = if (opened != null) {
        tabs.filter { it.groupId.value == opened.id }.map { it.id to listOf(it) }
    } else {
        tabs.groupBy { tab ->
            val id = tab.groupId.value
            if (id != null && groups.any { it.id == id }) "g:$id" else tab.id
        }.toList()
    }
    val entriesNow by rememberUpdatedState(entries)
    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (opened != null) {
            item(key = "header", span = { GridItemSpan(maxLineSpan) }) {
                TextButton(onClick = { openGroup = null }) {
                    Text("← " + opened.name, color = Color(opened.colorHex))
                }
            }
        }
        items(entries, key = { it.first }) { (key, members) ->
            val tab = members.first()
            val group = groups.firstOrNull { it.id == tab.groupId.value }
            val accent = group?.let { Color(it.colorHex) }
            val isGroup = key.startsWith("g:")
            val selected = members.any { it.id == activeTabId }
            val target = hover == key
            DisposableEffect(key) { onDispose { bounds.remove(key) } }
            Card(
                modifier = Modifier
                    .zIndex(if (dragging == key) 1f else 0f)
                    // Konum, sürükleme ötelemesinden önce ölçülür.
                    .onGloballyPositioned { bounds[key] = it.boundsInRoot() }
                    .graphicsLayer {
                        if (dragging == key) {
                            translationX = offset.x
                            translationY = offset.y
                            alpha = 0.85f
                        }
                    }
                    .pointerInput(key) {
                        if (isGroup) return@pointerInput
                        var point = Offset.Zero
                        fun reset() {
                            dragging = null
                            hover = null
                            offset = Offset.Zero
                        }
                        detectDragGesturesAfterLongPress(
                            onDragStart = { start ->
                                dragging = key
                                point = (bounds[key]?.topLeft ?: Offset.Zero) + start
                            },
                            onDrag = { change, amount ->
                                change.consume()
                                offset += amount
                                point += amount
                                hover = bounds.entries.firstOrNull { it.key != key && it.value.contains(point) }?.key
                            },
                            onDragEnd = {
                                val over = hover
                                val leftSelf = bounds[key]?.contains(point) == false
                                val real = over?.let { o -> entriesNow.firstOrNull { it.first == o }?.second?.first()?.id }
                                if (over != null || leftSelf) drop(tab.id, real)
                                reset()
                            },
                            onDragCancel = { reset() }
                        )
                    }
                    .clickable { if (isGroup) openGroup = group?.id else onSelect(tab.id) },
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(
                    containerColor = accent?.copy(alpha = 0.28f)?.compositeOver(colors.surfaceVariant) ?: colors.surfaceVariant
                ),
                border = BorderStroke(
                    if (target) 4.dp else if (selected) 2.dp else 1.dp,
                    if (selected || target) colors.primary else accent ?: colors.outline.copy(alpha = 0.3f)
                )
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = if (isGroup) "${group?.name} (${members.size})" else tab.title.value.ifBlank { tab.url.value },
                        style = MaterialTheme.typography.labelMedium,
                        color = accent ?: colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f).padding(start = 8.dp)
                    )
                    if (!isGroup) {
                        IconButton(onClick = { onClose(tab.id) }, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Rounded.Close, null, modifier = Modifier.size(16.dp))
                        }
                    } else {
                        Spacer(Modifier.size(28.dp))
                    }
                }
                if (isGroup) {
                    // Chrome'daki gibi grubun ilk dört sekmesi tek kartta.
                    Column(
                        modifier = Modifier.fillMaxWidth().aspectRatio(1.25f).padding(4.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        for (row in 0..1) {
                            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                for (column in 0..1) {
                                    val member = members.getOrNull(row * 2 + column)
                                    Box(Modifier.weight(1f).fillMaxHeight()) {
                                        if (member != null) TabThumb(member)
                                    }
                                }
                            }
                        }
                    }
                } else {
                    Box(Modifier.fillMaxWidth().aspectRatio(1.25f)) { TabThumb(tab) }
                }
            }
        }
    }
}

@Composable
private fun TabThumb(tab: BrowserTab) {
    val preview = TabPreviewStore.previews[tab.id]
    if (preview != null) {
        Image(preview, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop, alignment = Alignment.TopCenter)
    } else {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                tab.title.value.take(1).uppercase(),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}
