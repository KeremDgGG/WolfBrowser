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
import androidx.compose.runtime.Composable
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
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    LazyVerticalGrid(
        columns = GridCells.Adaptive(150.dp),
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(tabs, key = { it.id }) { tab ->
            val group = groups.firstOrNull { it.id == tab.groupId.value }
            val accent = group?.let { Color(it.colorHex) }
            val selected = tab.id == activeTabId
            Card(
                modifier = Modifier.clickable { onSelect(tab.id) },
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(
                    if (selected) 2.dp else 1.dp,
                    if (selected) colors.primary else accent ?: colors.outline.copy(alpha = 0.3f)
                )
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = tab.title.value.ifBlank { tab.url.value },
                        style = MaterialTheme.typography.labelMedium,
                        color = accent ?: colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f).padding(start = 10.dp)
                    )
                    IconButton(onClick = { onClose(tab.id) }, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Rounded.Close, null, modifier = Modifier.size(16.dp))
                    }
                }
                Box(
                    modifier = Modifier.fillMaxWidth().aspectRatio(0.75f),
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
