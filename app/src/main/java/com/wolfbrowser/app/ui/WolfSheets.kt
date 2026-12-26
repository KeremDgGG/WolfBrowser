package com.wolfbrowser.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Tab
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.wolfbrowser.app.browser.BrowserTab
import com.wolfbrowser.app.browser.DownloadEntry
import com.wolfbrowser.app.browser.DownloadHelper
import com.wolfbrowser.app.browser.DownloadStatus
import com.wolfbrowser.app.browser.ExtensionManager
import com.wolfbrowser.app.browser.ExtensionPopupState
import com.wolfbrowser.app.browser.ExternalAppMatch
import com.wolfbrowser.app.browser.InstallPromptRequest
import com.wolfbrowser.app.browser.PendingDownload
import com.wolfbrowser.app.browser.formatByteSize
import com.wolfbrowser.app.data.WolfStrings
import com.wolfbrowser.app.data.extractHostLabel
import com.wolfbrowser.app.data.isUrlKeepAlive
import com.wolfbrowser.app.update.UpdateState
import org.mozilla.geckoview.GeckoView

@Composable
fun QuickMenuSheet(
    s: WolfStrings,
    activeTab: BrowserTab,
    isPrivateMode: Boolean,
    extensionManager: ExtensionManager,
    activeDownloadCount: Int,
    updateState: UpdateState,
    onTogglePrivateMode: () -> Unit,
    onNewTab: (Boolean) -> Unit,
    onHome: () -> Unit,
    onToggleDesktop: () -> Unit,
    onOpenTabs: () -> Unit,
    onOpenExtensions: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val installed = extensionManager.extensions.filter { it.metaData.enabled }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp)
            .padding(bottom = 26.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MenuActionTile(Icons.Rounded.Add, s.newTab, Modifier.weight(1f)) { onNewTab(isPrivateMode) }
            MenuActionTile(
                icon = Icons.Rounded.VisibilityOff,
                label = if (isPrivateMode) s.normalMode else s.privateMode,
                modifier = Modifier.weight(1f),
                highlighted = isPrivateMode,
                onClick = onTogglePrivateMode
            )
            MenuActionTile(Icons.Rounded.Home, s.home, Modifier.weight(1f), onClick = onHome)
            MenuActionTile(
                icon = if (activeTab.desktopMode.value) Icons.Rounded.Smartphone else Icons.Rounded.Computer,
                label = if (activeTab.desktopMode.value) s.mobile else s.desktop,
                modifier = Modifier.weight(1f),
                highlighted = activeTab.desktopMode.value,
                onClick = onToggleDesktop
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MenuActionTile(Icons.Rounded.Tab, s.tabs, Modifier.weight(1f), onClick = onOpenTabs)
            MenuActionTile(Icons.Rounded.Extension, s.extensions, Modifier.weight(1f), onClick = onOpenExtensions)
            MenuActionTile(
                icon = Icons.Rounded.Download,
                label = if (activeDownloadCount > 0) "${s.downloads} ($activeDownloadCount)" else s.downloads,
                modifier = Modifier.weight(1f),
                highlighted = activeDownloadCount > 0,
                onClick = onOpenDownloads
            )
            MenuActionTile(
                icon = Icons.Rounded.Settings,
                label = s.settings,
                modifier = Modifier.weight(1f),
                highlighted = updateState is UpdateState.Available,
                onClick = onOpenSettings
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = s.extensionStrip,
                    color = colors.onSurface,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = s.manage,
                    color = colors.primary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.clickable(onClick = onOpenExtensions)
                )
            }

            if (installed.isEmpty()) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenExtensions),
                    shape = RoundedCornerShape(14.dp),
                    color = colors.surfaceVariant.copy(alpha = 0.6f),
                    border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.3f))
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Extension, null, tint = colors.primary, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(10.dp))
                        Text(s.extensionStripEmpty, color = colors.onSurfaceVariant, fontSize = 12.sp)
                    }
                }
            } else {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(installed, key = { it.id }) { ext ->
                        val icon = extensionManager.icons[ext.id]
                        val act = extensionManager.actionStates[ext.id]
                        Surface(
                            modifier = Modifier
                                .width(84.dp)
                                .clickable { extensionManager.triggerAction(ext) },
                            shape = RoundedCornerShape(14.dp),
                            color = colors.surfaceVariant.copy(alpha = 0.72f),
                            border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.35f))
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box {
                                    if (icon != null) {
                                        Image(
                                            bitmap = icon,
                                            contentDescription = ext.metaData.name,
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                        )
                                    } else {
                                        Icon(Icons.Rounded.Extension, null, tint = colors.primary, modifier = Modifier.size(28.dp))
                                    }
                                    val badge = act?.badgeText
                                    if (!badge.isNullOrBlank()) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(colors.primary)
                                                .padding(horizontal = 3.dp, vertical = 1.dp)
                                        ) {
                                            Text(badge, color = colors.onPrimary, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = ext.metaData.name ?: ext.id,
                                    color = colors.onSurface,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MenuActionTile(
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = if (highlighted) colors.primary.copy(alpha = 0.22f) else colors.surfaceVariant.copy(alpha = 0.72f),
        border = if (highlighted) BorderStroke(1.dp, colors.primary.copy(alpha = 0.65f)) else null
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(icon, null, tint = colors.primary, modifier = Modifier.size(20.dp))
            Spacer(Modifier.height(6.dp))
            Text(text = label, color = colors.onSurface, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
fun ExtensionsSheet(
    s: WolfStrings,
    manager: ExtensionManager,
    onOpenFirefoxStore: () -> Unit,
    onPickLocalXpi: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    var showManualUrl by remember { mutableStateOf(false) }
    var installInput by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight(0.84f)
            .padding(horizontal = 18.dp)
            .padding(bottom = 22.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(s.extensions, color = colors.onSurface, fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            TextButton(onClick = { manager.refresh() }) { Text(s.refresh) }
        }

        Button(
            onClick = onOpenFirefoxStore,
            enabled = !manager.isBusy.value,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Rounded.Storefront, null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(s.openFirefoxStore)
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = onPickLocalXpi,
                enabled = !manager.isBusy.value,
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Rounded.FolderOpen, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(s.pickLocalXpi, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            TextButton(onClick = { showManualUrl = !showManualUrl }) {
                Text(s.manualUrlToggle, fontSize = 12.sp)
            }
        }

        if (showManualUrl) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = installInput,
                    onValueChange = { installInput = it },
                    placeholder = { Text(s.manualUrlHint, fontSize = 12.sp) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.None,
                        autoCorrectEnabled = false,
                        keyboardType = KeyboardType.Uri
                    ),
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = {
                        if (installInput.isNotBlank()) {
                            manager.installFromUrl(installInput)
                            installInput = ""
                        }
                    },
                    enabled = !manager.isBusy.value && installInput.isNotBlank()
                ) {
                    Text(s.installFromUrl, fontSize = 12.sp)
                }
            }
        }

        if (manager.isBusy.value) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }

        val statusMsg = manager.message.value
        if (!statusMsg.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = colors.primary.copy(alpha = 0.14f)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(statusMsg, color = colors.onSurface, fontSize = 12.sp, modifier = Modifier.weight(1f))
                    IconButton(onClick = { manager.message.value = null }, modifier = Modifier.size(24.dp)) {
                        Icon(Icons.Rounded.Close, s.close, tint = colors.onSurfaceVariant, modifier = Modifier.size(15.dp))
                    }
                }
            }
        }

        HorizontalDivider(color = colors.outline.copy(alpha = 0.25f))

        if (manager.extensions.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Text(s.noExtensionsInstalled, color = colors.onSurfaceVariant, fontSize = 13.sp)
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(manager.extensions, key = { it.id }) { ext ->
                    val icon = manager.icons[ext.id]
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = colors.surfaceVariant.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.3f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (icon != null) {
                                Image(icon, null, modifier = Modifier.size(34.dp).clip(RoundedCornerShape(8.dp)))
                            } else {
                                Icon(Icons.Rounded.Extension, null, tint = colors.primary, modifier = Modifier.size(30.dp))
                            }
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = ext.metaData.name ?: ext.id,
                                    color = colors.onSurface,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text("v${ext.metaData.version ?: "?"}", color = colors.onSurfaceVariant, fontSize = 11.sp)
                            }
                            Switch(
                                checked = ext.metaData.enabled,
                                onCheckedChange = { manager.toggleEnabled(ext, it) }
                            )
                            IconButton(onClick = { manager.uninstall(ext) }) {
                                Icon(Icons.Rounded.Delete, s.remove, tint = colors.error, modifier = Modifier.size(19.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DownloadsSheet(s: WolfStrings, downloadHelper: DownloadHelper) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight(0.75f)
            .padding(horizontal = 18.dp)
            .padding(bottom = 22.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(s.downloads, color = colors.onSurface, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        if (downloadHelper.entries.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Text(s.downloadsEmpty, color = colors.onSurfaceVariant, fontSize = 13.sp)
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(downloadHelper.entries, key = { it.id }) { entry ->
                    DownloadItemCard(
                        s = s,
                        entry = entry,
                        onCancel = { downloadHelper.cancelDownload(entry) },
                        onOpen = { downloadHelper.openDownloadedFile(entry) }
                    )
                }
            }
        }
    }
}

@Composable
private fun DownloadItemCard(
    s: WolfStrings,
    entry: DownloadEntry,
    onCancel: () -> Unit,
    onOpen: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val done = entry.downloadedBytes.value
    val total = entry.totalBytes
    val status = entry.status.value

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = colors.surfaceVariant.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.3f))
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(entry.fileName, color = colors.onSurface, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    val info = when (status) {
                        DownloadStatus.DOWNLOADING -> if (total > 0L) "${formatByteSize(done)} / ${formatByteSize(total)}" else formatByteSize(done)
                        DownloadStatus.COMPLETED -> "${s.downloadCompleted} - ${formatByteSize(done)}"
                        DownloadStatus.CANCELED -> s.downloadCanceled
                        DownloadStatus.FAILED -> entry.message.value.ifBlank { s.downloadFailed }
                    }
                    Text(info, color = colors.onSurfaceVariant, fontSize = 11.sp)
                }
                when (status) {
                    DownloadStatus.DOWNLOADING -> IconButton(onClick = onCancel) {
                        Icon(Icons.Rounded.Close, s.cancel, tint = colors.error)
                    }
                    DownloadStatus.COMPLETED -> IconButton(onClick = onOpen) {
                        Icon(Icons.Rounded.OpenInNew, s.open, tint = colors.primary)
                    }
                    else -> Unit
                }
            }
            if (status == DownloadStatus.DOWNLOADING) {
                if (total > 0L) {
                    LinearProgressIndicator(progress = { (done.toFloat() / total.toFloat()).coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth())
                } else {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
            }
        }
    }
}

@Composable
fun TabSwitcherSheet(
    s: WolfStrings,
    allTabs: List<BrowserTab>,
    activeTabId: String,
    isPrivateMode: Boolean,
    keepAliveDomains: Set<String>,
    onSwitchMode: (Boolean) -> Unit,
    onSelectTab: (String) -> Unit,
    onCloseTab: (String) -> Unit,
    onNewTab: (Boolean) -> Unit,
    onClearPrivateTabs: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val normalCount = allTabs.count { !it.isPrivate }
    val privateCount = allTabs.count { it.isPrivate }
    val showing = allTabs.filter { it.isPrivate == isPrivateMode }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight(0.75f)
            .padding(horizontal = 18.dp)
            .padding(bottom = 22.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = !isPrivateMode,
                onClick = { onSwitchMode(false) },
                label = { Text("${s.normalMode} $normalCount", fontSize = 12.sp) }
            )
            FilterChip(
                selected = isPrivateMode,
                onClick = { onSwitchMode(true) },
                leadingIcon = { Icon(Icons.Rounded.VisibilityOff, null, modifier = Modifier.size(15.dp)) },
                label = { Text("${s.privateModeShort} $privateCount", fontSize = 12.sp) }
            )
            Spacer(Modifier.weight(1f))
            IconButton(onClick = { onNewTab(isPrivateMode) }) {
                Icon(Icons.Rounded.Add, s.newTab, tint = colors.primary)
            }
        }

        if (isPrivateMode && privateCount > 0) {
            OutlinedButton(onClick = onClearPrivateTabs, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Rounded.Delete, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(s.closeAllPrivate, fontSize = 12.sp)
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(showing, key = { it.id }) { tab ->
                val selected = tab.id == activeTabId
                val keepAlive = isUrlKeepAlive(tab.url.value, keepAliveDomains)
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelectTab(tab.id) },
                    shape = RoundedCornerShape(14.dp),
                    color = if (selected) colors.primary.copy(alpha = 0.2f) else colors.surfaceVariant.copy(alpha = 0.55f),
                    border = if (selected) BorderStroke(1.5.dp, colors.primary) else BorderStroke(1.dp, colors.outline.copy(alpha = 0.25f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (tab.isPrivate) Icons.Rounded.VisibilityOff else Icons.Rounded.Language,
                            contentDescription = null,
                            tint = if (selected) colors.primary else colors.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(tab.title.value, color = colors.onSurface, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(extractHostLabel(tab.url.value, s.addressPlaceholder), color = colors.onSurfaceVariant, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        if (keepAlive) {
                            Icon(Icons.Rounded.Bolt, s.keepAliveActive, tint = colors.primary, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                        }
                        IconButton(onClick = { onCloseTab(tab.id) }, modifier = Modifier.size(30.dp)) {
                            Icon(Icons.Rounded.Close, s.close, tint = colors.onSurfaceVariant, modifier = Modifier.size(17.dp))
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExtensionPopupSheet(
    s: WolfStrings,
    popup: ExtensionPopupState,
    onDismiss: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.75f)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(popup.title, color = colors.onSurface, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                IconButton(onClick = onDismiss) { Icon(Icons.Rounded.Close, s.close) }
            }
            AndroidView(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                factory = { ctx ->
                    GeckoView(ctx).apply {
                        applyTextureViewBackend(this)
                        setSession(popup.session)
                    }
                },
                update = { view ->
                    if (view.session !== popup.session) {
                        if (view.session != null) runCatching { view.releaseSession() }
                        view.setSession(popup.session)
                    }
                },
                onRelease = { view ->
                    if (view.session != null) runCatching { view.releaseSession() }
                }
            )
        }
    }
}

@Composable
fun InstallPromptDialog(s: WolfStrings, request: InstallPromptRequest) {
    var allowPrivate by remember(request) { mutableStateOf(true) }
    AlertDialog(
        onDismissRequest = { request.onDecision(false, false) },
        title = { Text(s.installExtensionTitle) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(request.extension.metaData.name ?: request.extension.id, fontWeight = FontWeight.SemiBold)
                if (request.permissions.isNotEmpty()) {
                    Text("${s.permissionsLabel}: ${request.permissions.joinToString(", ")}", fontSize = 12.sp)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(s.allowInPrivate, fontSize = 12.sp, modifier = Modifier.weight(1f))
                    Switch(checked = allowPrivate, onCheckedChange = { allowPrivate = it })
                }
            }
        },
        confirmButton = {
            Button(onClick = { request.onDecision(true, allowPrivate) }) { Text(s.installAction) }
        },
        dismissButton = {
            TextButton(onClick = { request.onDecision(false, false) }) { Text(s.cancel) }
        }
    )
}

@Composable
fun DownloadChooserDialog(
    s: WolfStrings,
    pending: PendingDownload,
    downloadHelper: DownloadHelper
) {
    AlertDialog(
        onDismissRequest = { downloadHelper.dismissPending() },
        title = { Text(s.downloadChoiceTitle) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(pending.fileName, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                if (pending.contentLength > 0L) {
                    Text("${s.downloadSizeLabel}: ${formatByteSize(pending.contentLength)}", fontSize = 12.sp)
                }
                Button(onClick = { downloadHelper.startInternalDownload(pending) }, modifier = Modifier.fillMaxWidth()) {
                    Text(s.downloadInternalBtn)
                }
                if (downloadHelper.isOneDmInstalled()) {
                    OutlinedButton(
                        onClick = {
                            downloadHelper.openInExternalManager(
                                pending,
                                listOf("idm.internet.download.manager.plus", "idm.internet.download.manager", "idm.internet.download.manager.adm.lite"),
                                "1DM"
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("1DM") }
                }
                if (downloadHelper.isAdmInstalled()) {
                    OutlinedButton(
                        onClick = {
                            downloadHelper.openInExternalManager(pending, listOf("com.dv.adm.pay", "com.dv.adm"), "ADM")
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("ADM") }
                }
                OutlinedButton(onClick = { downloadHelper.openSystemChooser(pending) }, modifier = Modifier.fillMaxWidth()) {
                    Text(s.downloadOtherBtn)
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = { downloadHelper.dismissPending() }) { Text(s.cancel) }
        }
    )
}

@Composable
fun AppLinkPickerDialog(
    s: WolfStrings,
    url: String,
    matches: List<ExternalAppMatch>,
    onPick: (ExternalAppMatch) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(s.openInAppTitle) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(extractHostLabel(url, s.addressPlaceholder), fontSize = 12.sp)
                matches.forEach { match ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onPick(match) },
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Image(match.icon, null, modifier = Modifier.size(28.dp).clip(RoundedCornerShape(7.dp)))
                            Spacer(Modifier.width(10.dp))
                            Text(match.label, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text(s.close) } }
    )
}
