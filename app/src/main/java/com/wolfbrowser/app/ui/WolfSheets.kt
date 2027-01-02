package com.wolfbrowser.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.FindInPage
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Screenshot
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Tab
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.zIndex
import com.wolfbrowser.app.browser.BrowserTab
import com.wolfbrowser.app.browser.DownloadEntry
import com.wolfbrowser.app.browser.DownloadHelper
import com.wolfbrowser.app.browser.DownloadStatus
import com.wolfbrowser.app.browser.ExtensionManager
import com.wolfbrowser.app.browser.ExtensionPopupState
import com.wolfbrowser.app.browser.ExtensionPromptKind
import com.wolfbrowser.app.browser.ExternalAppMatch
import com.wolfbrowser.app.browser.FaviconManager
import com.wolfbrowser.app.browser.InstallPromptRequest
import com.wolfbrowser.app.browser.PendingDownload
import com.wolfbrowser.app.browser.TabPreviewStore
import com.wolfbrowser.app.browser.formatByteSize
import com.wolfbrowser.app.data.BookmarkEntry
import com.wolfbrowser.app.data.ClosedTabEntry
import com.wolfbrowser.app.data.DefaultTabGroupColors
import com.wolfbrowser.app.data.HistoryEntry
import com.wolfbrowser.app.data.SitePermissionOverride
import com.wolfbrowser.app.data.TabGroup
import com.wolfbrowser.app.data.WolfStrings
import com.wolfbrowser.app.data.extractHostLabel
import com.wolfbrowser.app.data.isUrlKeepAlive
import com.wolfbrowser.app.data.normalizeDomain
import com.wolfbrowser.app.update.UpdateState
import org.mozilla.geckoview.GeckoView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val TrSheetLocale: Locale = Locale.forLanguageTag("tr-TR")

private fun sheetMatches(text: String, query: String): Boolean =
    text.lowercase(TrSheetLocale).contains(query.lowercase(TrSheetLocale)) ||
        text.lowercase(Locale.ROOT).contains(query.lowercase(Locale.ROOT))

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuickMenuSheet(
    s: WolfStrings,
    activeTab: BrowserTab,
    isPrivateMode: Boolean,
    isBookmarked: Boolean,
    extensionManager: ExtensionManager,
    activeDownloadCount: Int,
    updateState: UpdateState,
    onTogglePrivateMode: () -> Unit,
    onNewTab: (Boolean) -> Unit,
    onHome: () -> Unit,
    onToggleDesktop: () -> Unit,
    onToggleBookmark: () -> Unit,
    onOpenTabs: () -> Unit,
    onOpenBookmarks: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenFindInPage: () -> Unit,
    onShare: () -> Unit,
    onScreenshot: () -> Unit,
    onOpenSiteShield: () -> Unit,
    onOpenBurn: () -> Unit,
    onOpenExtensions: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenReading: (String) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val installed = extensionManager.extensions.filter { it.metaData.enabled }
    val isHome = activeTab.url.value == "wolf://home"
    val blockedCount = activeTab.blockedTrackerCount.intValue

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp)
            .padding(bottom = 26.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        AiButton(s.isTurkish) { activeTab.session }
        ReadingListSection(s.isTurkish, activeTab.url.value, activeTab.title.value, activeTab.isPrivate, onOpenReading)

        if (!isHome) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleBookmark),
                shape = RoundedCornerShape(14.dp),
                color = if (isBookmarked) colors.primary.copy(alpha = 0.16f) else colors.surfaceVariant.copy(alpha = 0.65f),
                border = BorderStroke(1.dp, if (isBookmarked) colors.primary.copy(alpha = 0.6f) else colors.outline.copy(alpha = 0.25f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                        contentDescription = null,
                        tint = colors.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (isBookmarked) { if (s.isTurkish) "Yer imlerinden kaldır" else "Remove bookmark" } else { if (s.isTurkish) "Yer imlerine ekle" else "Bookmark this page" },
                        color = colors.onSurface,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.weight(1f)
                    )
                    if (blockedCount > 0) {
                        Text(
                            text = "${s.blockedTrackersLabel}: $blockedCount",
                            color = colors.primary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.clickable(onClick = onOpenSiteShield)
                        )
                    }
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MenuActionTile(Icons.Rounded.Tab, s.tabs, Modifier.weight(1f), onClick = onOpenTabs)
            MenuActionTile(Icons.Rounded.Bookmark, s.bookmarksTitle, Modifier.weight(1f), onClick = onOpenBookmarks)
            MenuActionTile(Icons.Rounded.History, s.historyTitle, Modifier.weight(1f), onClick = onOpenHistory)
            MenuActionTile(
                icon = Icons.Rounded.Download,
                label = if (activeDownloadCount > 0) "${s.downloads} $activeDownloadCount" else s.downloads,
                modifier = Modifier.weight(1f),
                highlighted = activeDownloadCount > 0,
                onClick = onOpenDownloads
            )
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MenuActionTile(Icons.Rounded.FindInPage, s.findInPageTitle, Modifier.weight(1f), enabled = !isHome, onClick = onOpenFindInPage)
            MenuActionTile(Icons.Rounded.Share, s.shareTitle, Modifier.weight(1f), enabled = !isHome, onClick = onShare)
            MenuActionTile(Icons.Rounded.Screenshot, s.screenshotTitle, Modifier.weight(1f), enabled = !isHome, onClick = onScreenshot)
            MenuActionTile(
                icon = Icons.Rounded.Shield,
                label = s.siteShieldTitle,
                modifier = Modifier.weight(1f),
                highlighted = blockedCount > 0,
                enabled = !isHome,
                onClick = onOpenSiteShield
            )
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MenuActionTile(Icons.Rounded.Extension, s.extensions, Modifier.weight(1f), onClick = onOpenExtensions)
            MenuActionTile(Icons.Rounded.LocalFireDepartment, s.burnTitle, Modifier.weight(1f), onClick = onOpenBurn)
            MenuActionTile(
                icon = Icons.Rounded.Settings,
                label = s.settings,
                modifier = Modifier.weight(1f),
                highlighted = updateState is UpdateState.Available,
                onClick = onOpenSettings
            )
            Spacer(Modifier.weight(1f))
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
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
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Extension, null, tint = colors.primary, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(10.dp))
                        Text(s.extensionStripEmpty, color = colors.onSurfaceVariant, fontSize = 12.sp)
                    }
                }
            } else {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    maxItemsInEachRow = 3
                ) {
                    installed.forEach { ext ->
                        val icon = extensionManager.icons[ext.id]
                        val act = extensionManager.actionStates[ext.id]
                        Surface(
                            modifier = Modifier
                                .weight(1f)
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
                                            modifier = Modifier.size(28.dp).clip(RoundedCornerShape(8.dp))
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
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = modifier.clickable(enabled = enabled, onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = when {
            !enabled -> colors.surfaceVariant.copy(alpha = 0.3f)
            highlighted -> colors.primary.copy(alpha = 0.22f)
            else -> colors.surfaceVariant.copy(alpha = 0.72f)
        },
        border = if (highlighted && enabled) BorderStroke(1.dp, colors.primary.copy(alpha = 0.65f)) else null
    ) {
        Column(
            modifier = Modifier.padding(vertical = 11.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                icon,
                null,
                tint = if (enabled) colors.primary else colors.onSurfaceVariant.copy(alpha = 0.45f),
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.height(5.dp))
            Text(
                text = label,
                color = if (enabled) colors.onSurface else colors.onSurfaceVariant.copy(alpha = 0.5f),
                fontSize = 10.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private sealed class TabDropTarget {
    data object Ungroup : TabDropTarget()
    data class Group(val groupId: String) : TabDropTarget()
    data class Tab(val tabId: String) : TabDropTarget()
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TabSwitcherSheet(
    s: WolfStrings,
    allTabs: List<BrowserTab>,
    activeTabId: String,
    tabGroups: List<TabGroup>,
    tabGroupsEnabled: Boolean,
    isPrivateMode: Boolean,
    keepAliveDomains: Set<String>,
    recentlyClosed: List<ClosedTabEntry>,
    onSwitchMode: (Boolean) -> Unit,
    onSelectTab: (String) -> Unit,
    onCloseTab: (String) -> Unit,
    onNewTab: (Boolean) -> Unit,
    onClearPrivateTabs: () -> Unit,
    onCreateGroup: (name: String, colorHex: Long, tabIds: List<String>) -> Unit,
    onUpdateGroup: (TabGroup) -> Unit,
    onDeleteGroup: (groupId: String, closeTabs: Boolean) -> Unit,
    onAssignTabToGroup: (tabId: String, groupId: String?) -> Unit,
    onRestoreClosedTab: (ClosedTabEntry) -> Unit,
    onClearRecentlyClosed: () -> Unit
) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    val normalCount = allTabs.count { !it.isPrivate }
    val privateCount = allTabs.count { it.isPrivate }
    var searchQuery by remember { mutableStateOf("") }
    var showCreateGroupDialog by remember { mutableStateOf(false) }
    var editingGroup by remember { mutableStateOf<TabGroup?>(null) }
    var showClosedSection by remember { mutableStateOf(false) }

    val tabBounds = remember { mutableStateMapOf<String, Rect>() }
    val groupBounds = remember { mutableStateMapOf<String, Rect>() }
    var ungroupBounds by remember { mutableStateOf<Rect?>(null) }
    var draggingTabId by remember { mutableStateOf<String?>(null) }
    var dragStartCenterY by remember { mutableFloatStateOf(0f) }
    var dragDeltaY by remember { mutableFloatStateOf(0f) }
    var hoverTarget by remember { mutableStateOf<TabDropTarget?>(null) }

    LaunchedEffect(allTabs.size) {
        allTabs.forEach { t ->
            if (t.url.value != "wolf://home") {
                FaviconManager.requestIcon(context, t.url.value, persist = !t.isPrivate)
            }
        }
    }

    val showingAll = allTabs.filter { it.isPrivate == isPrivateMode }
    val q = searchQuery.trim()
    val showing = if (q.isEmpty()) showingAll else showingAll.filter {
        sheetMatches(it.title.value, q) || sheetMatches(it.url.value, q)
    }

    val activeGroups = if (tabGroupsEnabled && !isPrivateMode) tabGroups else emptyList()
    val validGroupIds = activeGroups.mapTo(mutableSetOf()) { it.id }
    val ungroupedTabs = showing.filter { it.groupId.value == null || it.groupId.value !in validGroupIds }

    val updateHoverTarget: (String, Float) -> Unit = { draggedId, pointerY ->
        val draggedTab = allTabs.firstOrNull { it.id == draggedId }
        hoverTarget = when {
            draggedTab?.groupId?.value != null && ungroupBounds?.let { pointerY in it.top..it.bottom } == true -> {
                TabDropTarget.Ungroup
            }
            else -> {
                val grpHit = groupBounds.entries.firstOrNull { pointerY in it.value.top..it.value.bottom }?.key
                if (grpHit != null) {
                    TabDropTarget.Group(grpHit)
                } else {
                    val tabHit = tabBounds.entries.firstOrNull { (tid, r) ->
                        tid != draggedId && pointerY in r.top..r.bottom
                    }?.key
                    if (tabHit != null) TabDropTarget.Tab(tabHit) else null
                }
            }
        }
    }

    val finishDrag: (String) -> Unit = { draggedId ->
        val target = hoverTarget
        val draggedTab = allTabs.firstOrNull { it.id == draggedId }
        if (draggedTab != null && target != null) {
            when (target) {
                TabDropTarget.Ungroup -> onAssignTabToGroup(draggedId, null)
                is TabDropTarget.Group -> onAssignTabToGroup(draggedId, target.groupId)
                is TabDropTarget.Tab -> {
                    val other = allTabs.firstOrNull { it.id == target.tabId }
                    if (other != null && other.id != draggedId) {
                        val otherGid = other.groupId.value?.takeIf { it in validGroupIds }
                        val draggedGid = draggedTab.groupId.value?.takeIf { it in validGroupIds }
                        when {
                            otherGid != null -> onAssignTabToGroup(draggedId, otherGid)
                            draggedGid != null -> onAssignTabToGroup(other.id, draggedGid)
                            else -> {
                                val nextColor = DefaultTabGroupColors[tabGroups.size % DefaultTabGroupColors.size]
                                val defaultName = if (s.isTurkish) "Grup ${tabGroups.size + 1}" else "Group ${tabGroups.size + 1}"
                                onCreateGroup(defaultName, nextColor, listOf(other.id, draggedId))
                            }
                        }
                    }
                }
            }
        }
        draggingTabId = null
        dragDeltaY = 0f
        hoverTarget = null
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight(0.84f)
            .padding(horizontal = 16.dp)
            .padding(bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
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
            if (tabGroupsEnabled && !isPrivateMode) {
                IconButton(onClick = { showCreateGroupDialog = true }) {
                    Icon(Icons.Rounded.CreateNewFolder, s.createGroupTitle, tint = colors.primary)
                }
            }
            IconButton(onClick = { onNewTab(isPrivateMode) }) {
                Icon(Icons.Rounded.Add, s.newTab, tint = colors.primary)
            }
        }

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text(s.searchTabsHint, fontSize = 13.sp) },
            leadingIcon = { Icon(Icons.Rounded.Search, null, modifier = Modifier.size(18.dp)) },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(Icons.Rounded.Close, s.clear, modifier = Modifier.size(16.dp))
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )

        if (isPrivateMode && privateCount > 0) {
            OutlinedButton(onClick = onClearPrivateTabs, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Rounded.Delete, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(s.closeAllPrivate, fontSize = 12.sp)
            }
        }

        val showUngroupDrop = draggingTabId != null &&
            allTabs.firstOrNull { it.id == draggingTabId }?.groupId?.value != null
        if (showUngroupDrop) {
            val isOver = hoverTarget is TabDropTarget.Ungroup
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .onGloballyPositioned { ungroupBounds = it.boundsInRoot() },
                shape = RoundedCornerShape(12.dp),
                color = if (isOver) colors.primary.copy(alpha = 0.25f) else colors.surfaceVariant,
                border = BorderStroke(if (isOver) 2.dp else 1.dp, if (isOver) colors.primary else colors.outline.copy(alpha = 0.4f))
            ) {
                Row(
                    modifier = Modifier.padding(vertical = 9.dp, horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(Icons.Rounded.FolderOpen, null, tint = colors.primary, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(s.ungroupTab, color = colors.onSurface, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                }
            }
        } else {
            ungroupBounds = null
        }

        if (tabGroupsEnabled && !isPrivateMode && showingAll.size > 1 && draggingTabId == null) {
            Text(
                text = if (s.isTurkish) "Sekmeleri sürükleyerek grup üstüne veya başka sekmeye bırakabilirsin"
                else "Drag tabs onto a group or another tab to group them",
                color = colors.onSurfaceVariant,
                fontSize = 11.sp
            )
        }

        val viewPrefs = remember { context.getSharedPreferences("wolf_view", android.content.Context.MODE_PRIVATE) }
        var gridView by remember { mutableStateOf(viewPrefs.getBoolean("tab_grid", true)) }
        TextButton(onClick = {
            gridView = !gridView
            viewPrefs.edit().putBoolean("tab_grid", gridView).apply()
        }) {
            Text(
                if (gridView) { if (s.isTurkish) "Liste görünümü" else "List view" }
                else { if (s.isTurkish) "Izgara görünümü" else "Grid view" }
            )
        }

        if (gridView) {
            TabGrid(showing, activeGroups, activeTabId, onSelectTab, onCloseTab, Modifier.weight(1f))
        } else LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            activeGroups.forEach { group ->
                val members = showing.filter { it.groupId.value == group.id }
                if (q.isNotEmpty() && members.isEmpty()) return@forEach
                val groupColor = Color(group.colorHex)
                val isGroupDropTarget = hoverTarget is TabDropTarget.Group && (hoverTarget as TabDropTarget.Group).groupId == group.id

                item(key = "grp_${group.id}") {
                    var menuOpen by remember { mutableStateOf(false) }
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .onGloballyPositioned { groupBounds[group.id] = it.boundsInRoot() }
                            .clickable { onUpdateGroup(group.copy(collapsed = !group.collapsed)) },
                        shape = RoundedCornerShape(14.dp),
                        color = if (isGroupDropTarget) groupColor.copy(alpha = 0.25f) else groupColor.copy(alpha = 0.12f),
                        border = BorderStroke(
                            width = if (isGroupDropTarget) 2.dp else 1.dp,
                            color = if (isGroupDropTarget) groupColor else groupColor.copy(alpha = 0.45f)
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(groupColor)
                            )
                            Spacer(Modifier.width(9.dp))
                            Text(
                                text = group.name,
                                color = colors.onSurface,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "${members.size}",
                                color = colors.onSurfaceVariant,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(end = 4.dp)
                            )
                            Icon(
                                imageVector = if (group.collapsed) Icons.Rounded.ExpandMore else Icons.Rounded.ExpandLess,
                                contentDescription = null,
                                tint = colors.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                            Box {
                                IconButton(onClick = { menuOpen = true }, modifier = Modifier.size(28.dp)) {
                                    Icon(Icons.Rounded.MoreVert, s.menu, tint = colors.onSurfaceVariant, modifier = Modifier.size(16.dp))
                                }
                                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                                    DropdownMenuItem(
                                        text = { Text(s.editShortcut) },
                                        leadingIcon = { Icon(Icons.Rounded.Edit, null, modifier = Modifier.size(18.dp)) },
                                        onClick = {
                                            menuOpen = false
                                            editingGroup = group
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text(s.ungroupTab) },
                                        leadingIcon = { Icon(Icons.Rounded.FolderOpen, null, modifier = Modifier.size(18.dp)) },
                                        onClick = {
                                            menuOpen = false
                                            onDeleteGroup(group.id, false)
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text(s.closeGroup, color = colors.error) },
                                        leadingIcon = { Icon(Icons.Rounded.Delete, null, tint = colors.error, modifier = Modifier.size(18.dp)) },
                                        onClick = {
                                            menuOpen = false
                                            onDeleteGroup(group.id, true)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                if (!group.collapsed || q.isNotEmpty()) {
                    items(members, key = { "tab_${it.id}" }) { tab ->
                        val isDragging = draggingTabId == tab.id
                        val isDropOver = hoverTarget is TabDropTarget.Tab && (hoverTarget as TabDropTarget.Tab).tabId == tab.id
                        VerticalTabCard(
                            s = s,
                            tab = tab,
                            selected = tab.id == activeTabId,
                            keepAlive = isUrlKeepAlive(tab.url.value, keepAliveDomains),
                            groupColor = groupColor,
                            tabGroups = activeGroups,
                            groupsEnabled = tabGroupsEnabled && !isPrivateMode,
                            isDragging = isDragging,
                            dragDeltaY = if (isDragging) dragDeltaY else 0f,
                            isDropOver = isDropOver,
                            indented = true,
                            onBoundsChanged = { rect ->
                                if (!isDragging) tabBounds[tab.id] = rect
                            },
                            onDragStart = {
                                draggingTabId = tab.id
                                dragStartCenterY = tabBounds[tab.id]?.center?.y ?: 0f
                                dragDeltaY = 0f
                                hoverTarget = null
                            },
                            onDragDelta = { dy ->
                                dragDeltaY += dy
                                updateHoverTarget(tab.id, dragStartCenterY + dragDeltaY)
                            },
                            onDragEnd = { finishDrag(tab.id) },
                            onDragCancel = {
                                draggingTabId = null
                                dragDeltaY = 0f
                                hoverTarget = null
                            },
                            onSelect = { onSelectTab(tab.id) },
                            onClose = { onCloseTab(tab.id) },
                            onAssignGroup = { gid -> onAssignTabToGroup(tab.id, gid) }
                        )
                    }
                }
            }

            if (activeGroups.isNotEmpty() && ungroupedTabs.isNotEmpty()) {
                item(key = "hdr_ungrouped") {
                    Text(
                        text = if (s.isTurkish) "Diğer Sekmeler" else "Other Tabs",
                        color = colors.onSurfaceVariant,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(top = 6.dp, start = 4.dp)
                    )
                }
            }

            items(ungroupedTabs, key = { "tab_${it.id}" }) { tab ->
                val isDragging = draggingTabId == tab.id
                val isDropOver = hoverTarget is TabDropTarget.Tab && (hoverTarget as TabDropTarget.Tab).tabId == tab.id
                VerticalTabCard(
                    s = s,
                    tab = tab,
                    selected = tab.id == activeTabId,
                    keepAlive = isUrlKeepAlive(tab.url.value, keepAliveDomains),
                    groupColor = null,
                    tabGroups = activeGroups,
                    groupsEnabled = tabGroupsEnabled && !isPrivateMode,
                    isDragging = isDragging,
                    dragDeltaY = if (isDragging) dragDeltaY else 0f,
                    isDropOver = isDropOver,
                    indented = false,
                    onBoundsChanged = { rect ->
                        if (!isDragging) tabBounds[tab.id] = rect
                    },
                    onDragStart = {
                        draggingTabId = tab.id
                        dragStartCenterY = tabBounds[tab.id]?.center?.y ?: 0f
                        dragDeltaY = 0f
                        hoverTarget = null
                    },
                    onDragDelta = { dy ->
                        dragDeltaY += dy
                        updateHoverTarget(tab.id, dragStartCenterY + dragDeltaY)
                    },
                    onDragEnd = { finishDrag(tab.id) },
                    onDragCancel = {
                        draggingTabId = null
                        dragDeltaY = 0f
                        hoverTarget = null
                    },
                    onSelect = { onSelectTab(tab.id) },
                    onClose = { onCloseTab(tab.id) },
                    onAssignGroup = { gid -> onAssignTabToGroup(tab.id, gid) }
                )
            }

            if (!isPrivateMode && recentlyClosed.isNotEmpty()) {
                item(key = "hdr_closed") {
                    HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp), color = colors.outline.copy(alpha = 0.25f))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showClosedSection = !showClosedSection }
                            .padding(vertical = 6.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Restore, null, tint = colors.primary, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "${s.recentlyClosedTitle} ${recentlyClosed.size}",
                            color = colors.onSurface,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )
                        if (showClosedSection) {
                            Text(
                                text = s.clear,
                                color = colors.error,
                                fontSize = 11.sp,
                                modifier = Modifier
                                    .padding(end = 8.dp)
                                    .clickable { onClearRecentlyClosed() }
                            )
                        }
                        Icon(
                            imageVector = if (showClosedSection) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = null,
                            tint = colors.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                if (showClosedSection) {
                    items(recentlyClosed.take(10), key = { "cls_${it.id}" }) { entry ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onRestoreClosedTab(entry) },
                            shape = RoundedCornerShape(12.dp),
                            color = colors.surfaceVariant.copy(alpha = 0.45f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Restore, null, tint = colors.onSurfaceVariant, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(entry.title, color = colors.onSurface, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(extractHostLabel(entry.url, s.addressPlaceholder), color = colors.onSurfaceVariant, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateGroupDialog) {
        TabGroupEditorDialog(
            s = s,
            initialName = if (s.isTurkish) "Grup ${tabGroups.size + 1}" else "Group ${tabGroups.size + 1}",
            initialColorHex = DefaultTabGroupColors[tabGroups.size % DefaultTabGroupColors.size],
            onDismiss = { showCreateGroupDialog = false },
            onSave = { name, colorHex ->
                showCreateGroupDialog = false
                onCreateGroup(name, colorHex, emptyList())
            }
        )
    }

    editingGroup?.let { grp ->
        TabGroupEditorDialog(
            s = s,
            initialName = grp.name,
            initialColorHex = grp.colorHex,
            onDismiss = { editingGroup = null },
            onSave = { name, colorHex ->
                editingGroup = null
                onUpdateGroup(grp.copy(name = name, colorHex = colorHex))
            }
        )
    }
}

@Composable
private fun VerticalTabCard(
    s: WolfStrings,
    tab: BrowserTab,
    selected: Boolean,
    keepAlive: Boolean,
    groupColor: Color?,
    tabGroups: List<TabGroup>,
    groupsEnabled: Boolean,
    isDragging: Boolean,
    dragDeltaY: Float,
    isDropOver: Boolean,
    indented: Boolean,
    onBoundsChanged: (Rect) -> Unit,
    onDragStart: () -> Unit,
    onDragDelta: (Float) -> Unit,
    onDragEnd: () -> Unit,
    onDragCancel: () -> Unit,
    onSelect: () -> Unit,
    onClose: () -> Unit,
    onAssignGroup: (String?) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val preview = TabPreviewStore.previews[tab.id]
    val favicon = FaviconManager.getIcon(tab.url.value)
    var groupMenuOpen by remember { mutableStateOf(false) }

    val borderColor = when {
        isDropOver -> colors.primary
        isDragging -> colors.primary
        selected -> colors.primary
        groupColor != null -> groupColor.copy(alpha = 0.45f)
        else -> colors.outline.copy(alpha = 0.25f)
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = if (indented) 14.dp else 0.dp)
            .zIndex(if (isDragging) 10f else 0f)
            .onGloballyPositioned { coords -> onBoundsChanged(coords.boundsInRoot()) }
            .graphicsLayer {
                if (isDragging) {
                    translationY = dragDeltaY
                    scaleX = 1.02f
                    scaleY = 1.02f
                    shadowElevation = 18f
                    alpha = 0.94f
                }
            }
            .pointerInput(tab.id, groupsEnabled) {
                if (groupsEnabled) {
                    detectDragGesturesAfterLongPress(
                        onDragStart = { onDragStart() },
                        onDragEnd = { onDragEnd() },
                        onDragCancel = { onDragCancel() },
                        onDrag = { change, amount ->
                            change.consume()
                            onDragDelta(amount.y)
                        }
                    )
                }
            }
            .clickable(onClick = onSelect),
        shape = RoundedCornerShape(14.dp),
        color = when {
            isDropOver -> colors.primary.copy(alpha = 0.26f)
            selected -> colors.primary.copy(alpha = 0.18f)
            else -> colors.surfaceVariant.copy(alpha = 0.58f)
        },
        border = BorderStroke(if (selected || isDropOver || isDragging) 1.8.dp else 1.dp, borderColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(46.dp)
                    .height(58.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(colors.background.copy(alpha = 0.7f)),
                contentAlignment = Alignment.Center
            ) {
                when {
                    preview != null -> Image(
                        bitmap = preview,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    favicon != null -> Image(
                        bitmap = favicon,
                        contentDescription = null,
                        modifier = Modifier.size(24.dp).clip(RoundedCornerShape(6.dp))
                    )
                    else -> Icon(
                        imageVector = if (tab.isPrivate) Icons.Rounded.VisibilityOff else Icons.Rounded.Language,
                        contentDescription = null,
                        tint = if (selected) colors.primary else colors.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(Modifier.width(10.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = tab.title.value,
                    color = colors.onSurface,
                    fontSize = 13.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(3.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (favicon != null) {
                        Image(
                            bitmap = favicon,
                            contentDescription = null,
                            modifier = Modifier.size(13.dp).clip(RoundedCornerShape(3.dp))
                        )
                        Spacer(Modifier.width(5.dp))
                    }
                    Text(
                        text = extractHostLabel(tab.url.value, s.addressPlaceholder),
                        color = colors.onSurfaceVariant,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (keepAlive) {
                        Spacer(Modifier.width(4.dp))
                        Icon(Icons.Rounded.Bolt, s.keepAliveActive, tint = colors.primary, modifier = Modifier.size(13.dp))
                    }
                }
                if (tab.isSleeping.value) {
                    Text(
                        text = if (s.isTurkish) "Uyku modunda" else "Sleeping",
                        color = colors.onSurfaceVariant.copy(alpha = 0.7f),
                        fontSize = 10.sp
                    )
                }
            }

            if (groupsEnabled && tabGroups.isNotEmpty()) {
                Box {
                    IconButton(onClick = { groupMenuOpen = true }, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Rounded.Folder, s.tabGroupsTitle, tint = groupColor ?: colors.onSurfaceVariant, modifier = Modifier.size(17.dp))
                    }
                    DropdownMenu(expanded = groupMenuOpen, onDismissRequest = { groupMenuOpen = false }) {
                        tabGroups.forEach { g ->
                            DropdownMenuItem(
                                text = { Text(g.name) },
                                leadingIcon = {
                                    Box(Modifier.size(10.dp).clip(CircleShape).background(Color(g.colorHex)))
                                },
                                onClick = {
                                    groupMenuOpen = false
                                    onAssignGroup(g.id)
                                }
                            )
                        }
                        if (tab.groupId.value != null) {
                            DropdownMenuItem(
                                text = { Text(s.ungroupTab) },
                                leadingIcon = { Icon(Icons.Rounded.FolderOpen, null, modifier = Modifier.size(17.dp)) },
                                onClick = {
                                    groupMenuOpen = false
                                    onAssignGroup(null)
                                }
                            )
                        }
                    }
                }
            }

            IconButton(onClick = onClose, modifier = Modifier.size(28.dp)) {
                Icon(Icons.Rounded.Close, s.close, tint = colors.onSurfaceVariant, modifier = Modifier.size(17.dp))
            }

            if (groupsEnabled) {
                Icon(
                    imageVector = Icons.Rounded.DragIndicator,
                    contentDescription = null,
                    tint = colors.onSurfaceVariant.copy(alpha = 0.7f),
                    modifier = Modifier
                        .size(24.dp)
                        .pointerInput(tab.id) {
                            detectDragGestures(
                                onDragStart = { onDragStart() },
                                onDragEnd = { onDragEnd() },
                                onDragCancel = { onDragCancel() },
                                onDrag = { change, amount ->
                                    change.consume()
                                    onDragDelta(amount.y)
                                }
                            )
                        }
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TabGroupEditorDialog(
    s: WolfStrings,
    initialName: String,
    initialColorHex: Long,
    onDismiss: () -> Unit,
    onSave: (String, Long) -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    var colorHex by remember { mutableStateOf(initialColorHex) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(s.createGroupTitle) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(s.groupNameHint) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    DefaultTabGroupColors.forEach { hex ->
                        val selected = colorHex == hex
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(Color(hex))
                                .border(
                                    width = if (selected) 2.5.dp else 1.dp,
                                    color = if (selected) Color.White else Color.Gray.copy(alpha = 0.4f),
                                    shape = CircleShape
                                )
                                .clickable { colorHex = hex }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onSave(name.trim(), colorHex) }) { Text(s.save) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(s.cancel) }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BookmarksSheet(
    s: WolfStrings,
    currentUrl: String,
    bookmarks: List<BookmarkEntry>,
    onToggleCurrentBookmark: () -> Unit,
    onOpenUrl: (String, Boolean, Boolean) -> Unit,
    onDeleteBookmark: (BookmarkEntry) -> Unit,
    onImportClick: () -> Unit,
    onExportHtmlClick: () -> Unit,
    onExportJsonClick: () -> Unit
) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    var searchQuery by remember { mutableStateOf("") }
    var selectedFolder by remember { mutableStateOf("") }

    val folders = remember(bookmarks) {
        bookmarks.map { it.folder }.filter { it.isNotBlank() }.distinct().sorted()
    }
    val q = searchQuery.trim()
    val filtered = remember(bookmarks, q, selectedFolder) {
        bookmarks.filter { b ->
            (selectedFolder.isBlank() || b.folder == selectedFolder) &&
                (q.isEmpty() || sheetMatches(b.title, q) || sheetMatches(b.url, q) || sheetMatches(b.folder, q))
        }
    }
    val currentSaved = currentUrl != "wolf://home" && bookmarks.any { it.url.equals(currentUrl, ignoreCase = true) }

    LaunchedEffect(filtered.size) {
        filtered.take(30).forEach { FaviconManager.requestIcon(context, it.url, persist = true) }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight(0.84f)
            .padding(horizontal = 16.dp)
            .padding(bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(s.bookmarksTitle, color = colors.onSurface, fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            Text("${bookmarks.size}", color = colors.onSurfaceVariant, fontSize = 12.sp)
        }

        if (currentUrl != "wolf://home") {
            Button(onClick = onToggleCurrentBookmark, modifier = Modifier.fillMaxWidth()) {
                Icon(if (currentSaved) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkAdd, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    if (currentSaved) { if (s.isTurkish) "Yer imlerinden kaldır" else "Remove bookmark" }
                    else if (s.isTurkish) "Açık sayfayı yer imlerine ekle" else "Bookmark current page"
                )
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onImportClick, modifier = Modifier.weight(1f)) {
                Icon(Icons.Rounded.FileUpload, null, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(4.dp))
                Text(if (s.isTurkish) "İçe Aktar" else "Import", fontSize = 11.sp)
            }
            OutlinedButton(onClick = onExportHtmlClick, modifier = Modifier.weight(1f)) {
                Icon(Icons.Rounded.FileDownload, null, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(4.dp))
                Text("HTML", fontSize = 11.sp)
            }
            OutlinedButton(onClick = onExportJsonClick, modifier = Modifier.weight(1f)) {
                Icon(Icons.Rounded.FileDownload, null, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(4.dp))
                Text("JSON", fontSize = 11.sp)
            }
        }

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text(if (s.isTurkish) "Yer imlerinde ara" else "Search bookmarks", fontSize = 13.sp) },
            leadingIcon = { Icon(Icons.Rounded.Search, null, modifier = Modifier.size(18.dp)) },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(Icons.Rounded.Close, s.clear, modifier = Modifier.size(16.dp))
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )

        if (folders.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                FilterChip(
                    selected = selectedFolder.isBlank(),
                    onClick = { selectedFolder = "" },
                    label = { Text(if (s.isTurkish) "Tümü" else "All", fontSize = 11.sp) }
                )
                folders.forEach { folder ->
                    FilterChip(
                        selected = selectedFolder == folder,
                        onClick = { selectedFolder = folder },
                        label = { Text(folder, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                Text(if (s.isTurkish) "Kayıt bulunamadı." else "No bookmarks found.", color = colors.onSurfaceVariant, fontSize = 13.sp)
            }
        } else {
            LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(filtered, key = { it.id }) { b ->
                    val icon = FaviconManager.getIcon(b.url)
                    var menuOpen by remember { mutableStateOf(false) }
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenUrl(b.url, false, false) },
                        shape = RoundedCornerShape(13.dp),
                        color = colors.surfaceVariant.copy(alpha = 0.55f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (icon != null) {
                                Image(icon, null, modifier = Modifier.size(24.dp).clip(RoundedCornerShape(6.dp)))
                            } else {
                                Icon(Icons.Rounded.Bookmark, null, tint = colors.primary, modifier = Modifier.size(20.dp))
                            }
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(b.title, color = colors.onSurface, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(b.url, color = colors.onSurfaceVariant, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                if (b.folder.isNotBlank()) {
                                    Text(b.folder, color = colors.primary, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                            Box {
                                IconButton(onClick = { menuOpen = true }, modifier = Modifier.size(28.dp)) {
                                    Icon(Icons.Rounded.MoreVert, s.menu, tint = colors.onSurfaceVariant, modifier = Modifier.size(17.dp))
                                }
                                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                                    DropdownMenuItem(
                                        text = { Text(s.openInNewTab) },
                                        onClick = {
                                            menuOpen = false
                                            onOpenUrl(b.url, true, false)
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text(s.openInPrivateTab) },
                                        onClick = {
                                            menuOpen = false
                                            onOpenUrl(b.url, true, true)
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text(s.remove, color = colors.error) },
                                        onClick = {
                                            menuOpen = false
                                            onDeleteBookmark(b)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun HistorySheet(
    s: WolfStrings,
    history: List<HistoryEntry>,
    recentlyClosed: List<ClosedTabEntry>,
    onOpenUrl: (String, Boolean) -> Unit,
    onRestoreClosed: (ClosedTabEntry) -> Unit,
    onDeleteItem: (HistoryEntry) -> Unit,
    onClearHistory: () -> Unit
) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    var searchQuery by remember { mutableStateOf("") }
    val fmt = remember { SimpleDateFormat("dd.MM HH:mm", Locale.getDefault()) }

    val q = searchQuery.trim()
    val filtered = remember(history, q) {
        if (q.isEmpty()) history else history.filter {
            sheetMatches(it.title, q) || sheetMatches(it.url, q)
        }
    }

    LaunchedEffect(filtered.size) {
        filtered.take(25).forEach { FaviconManager.requestIcon(context, it.url, persist = true) }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight(0.84f)
            .padding(horizontal = 16.dp)
            .padding(bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(s.historyTitle, color = colors.onSurface, fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            if (history.isNotEmpty()) {
                TextButton(onClick = onClearHistory) {
                    Text(s.clear, color = colors.error, fontSize = 12.sp)
                }
            }
        }

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text(if (s.isTurkish) "Geçmişte ara" else "Search history", fontSize = 13.sp) },
            leadingIcon = { Icon(Icons.Rounded.Search, null, modifier = Modifier.size(18.dp)) },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(Icons.Rounded.Close, s.clear, modifier = Modifier.size(16.dp))
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )

        LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (q.isEmpty() && recentlyClosed.isNotEmpty()) {
                item(key = "sec_closed") {
                    Text(s.recentlyClosedTitle, color = colors.primary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                items(recentlyClosed.take(5), key = { "rc_${it.id}" }) { c ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onRestoreClosed(c) },
                        shape = RoundedCornerShape(12.dp),
                        color = colors.primary.copy(alpha = 0.12f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Restore, null, tint = colors.primary, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(c.title, color = colors.onSurface, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(extractHostLabel(c.url, s.addressPlaceholder), color = colors.onSurfaceVariant, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
                item(key = "sec_hist") {
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp), color = colors.outline.copy(alpha = 0.25f))
                    Text(s.historyTitle, color = colors.primary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }

            if (filtered.isEmpty()) {
                item(key = "hist_empty") {
                    Box(modifier = Modifier.fillMaxWidth().padding(vertical = 36.dp), contentAlignment = Alignment.Center) {
                        Text(if (s.isTurkish) "Geçmiş kaydı yok." else "No history entries.", color = colors.onSurfaceVariant, fontSize = 13.sp)
                    }
                }
            } else {
                items(filtered, key = { "h_${it.id}" }) { h ->
                    val icon = FaviconManager.getIcon(h.url)
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenUrl(h.url, false) },
                        shape = RoundedCornerShape(13.dp),
                        color = colors.surfaceVariant.copy(alpha = 0.55f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (icon != null) {
                                Image(icon, null, modifier = Modifier.size(22.dp).clip(RoundedCornerShape(5.dp)))
                            } else {
                                Icon(Icons.Rounded.History, null, tint = colors.onSurfaceVariant, modifier = Modifier.size(20.dp))
                            }
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(h.title, color = colors.onSurface, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    text = "${extractHostLabel(h.url, h.url)} • ${fmt.format(Date(h.visitedAt))}",
                                    color = colors.onSurfaceVariant,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(onClick = { onDeleteItem(h) }, modifier = Modifier.size(28.dp)) {
                                Icon(Icons.Rounded.Close, s.remove, tint = colors.onSurfaceVariant, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SiteShieldSheet(
    s: WolfStrings,
    activeTab: BrowserTab,
    existingOverride: SitePermissionOverride?,
    onSaveOverride: (SitePermissionOverride) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val url = activeTab.url.value
    val domain = normalizeDomain(url)
    val isHttps = url.startsWith("https://", true)
    val blocked = activeTab.blockedTrackerCount.intValue
    val categories = activeTab.blockedCategories.value

    var desktopOpt by remember(domain, existingOverride) { mutableStateOf(existingOverride?.desktopMode) }
    var trackingOpt by remember(domain, existingOverride) { mutableStateOf(existingOverride?.trackingProtection) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp)
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = if (isHttps) Icons.Rounded.Lock else Icons.Rounded.Warning,
                contentDescription = null,
                tint = if (isHttps) colors.primary else colors.error,
                modifier = Modifier.size(22.dp)
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(s.siteShieldTitle, color = colors.onSurface, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Text(domain.ifBlank { url }, color = colors.onSurfaceVariant, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = colors.surfaceVariant.copy(alpha = 0.6f),
            border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.25f))
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Shield, null, tint = colors.primary, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("${s.blockedTrackersLabel}: $blocked", color = colors.onSurface, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                }
                Text(
                    text = if (isHttps) {
                        if (s.isTurkish) "Bağlantı şifreli." else "Connection is encrypted."
                    } else {
                        if (s.isTurkish) "Bağlantı şifreli değil." else "Connection is not encrypted."
                    },
                    color = colors.onSurfaceVariant,
                    fontSize = 12.sp
                )
                if (categories.isNotEmpty()) {
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp), color = colors.outline.copy(alpha = 0.22f))
                    categories.entries.sortedByDescending { it.value }.forEach { (cat, count) ->
                        Row(modifier = Modifier.fillMaxWidth()) {
                            Text(cat, color = colors.onSurface, fontSize = 12.sp, modifier = Modifier.weight(1f))
                            Text("$count", color = colors.primary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        if (domain.isNotBlank()) {
            TriStateOverrideRow(
                s = s,
                title = s.trackingTitle,
                value = trackingOpt,
                onChange = { next ->
                    trackingOpt = next
                    onSaveOverride(
                        SitePermissionOverride(
                            domain = domain,
                            desktopMode = desktopOpt,
                            jsEnabled = existingOverride?.jsEnabled,
                            trackingProtection = next,
                            blockCookies = existingOverride?.blockCookies
                        )
                    )
                }
            )
            TriStateOverrideRow(
                s = s,
                title = s.desktop,
                value = desktopOpt,
                onChange = { next ->
                    desktopOpt = next
                    onSaveOverride(
                        SitePermissionOverride(
                            domain = domain,
                            desktopMode = next,
                            jsEnabled = existingOverride?.jsEnabled,
                            trackingProtection = trackingOpt,
                            blockCookies = existingOverride?.blockCookies
                        )
                    )
                }
            )
        }
    }
}

@Composable
private fun TriStateOverrideRow(
    s: WolfStrings,
    title: String,
    value: Boolean?,
    onChange: (Boolean?) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title, color = colors.onSurface, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = value == null,
                onClick = { onChange(null) },
                label = { Text(if (s.isTurkish) "Varsayılan" else "Default", fontSize = 12.sp) }
            )
            FilterChip(
                selected = value == true,
                onClick = { onChange(true) },
                label = { Text(if (s.isTurkish) "Açık" else "On", fontSize = 12.sp) }
            )
            FilterChip(
                selected = value == false,
                onClick = { onChange(false) },
                label = { Text(if (s.isTurkish) "Kapalı" else "Off", fontSize = 12.sp) }
            )
        }
    }
}

@Composable
fun BurnConfirmDialog(
    s: WolfStrings,
    onDismiss: () -> Unit,
    onConfirm: (closeTabs: Boolean, clearHistory: Boolean, clearCache: Boolean) -> Unit
) {
    var closeTabs by remember { mutableStateOf(true) }
    var clearHistory by remember { mutableStateOf(true) }
    var clearCache by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.LocalFireDepartment, null, tint = MaterialTheme.colorScheme.error)
                Spacer(Modifier.width(8.dp))
                Text(s.burnTitle)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth().clickable { clearCache = !clearCache },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(checked = clearCache, onCheckedChange = { clearCache = it })
                    Text(if (s.isTurkish) "Çerezler ve önbellek" else "Cookies and cache", fontSize = 13.sp)
                }
                Row(
                    modifier = Modifier.fillMaxWidth().clickable { clearHistory = !clearHistory },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(checked = clearHistory, onCheckedChange = { clearHistory = it })
                    Text(if (s.isTurkish) "Geçmiş ve son kapatılanlar" else "History and recently closed", fontSize = 13.sp)
                }
                Row(
                    modifier = Modifier.fillMaxWidth().clickable { closeTabs = !closeTabs },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(checked = closeTabs, onCheckedChange = { closeTabs = it })
                    Text(if (s.isTurkish) "Açık sekmeleri kapat" else "Close all tabs", fontSize = 13.sp)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(closeTabs, clearHistory, clearCache) },
                enabled = closeTabs || clearHistory || clearCache
            ) {
                Text(s.burnTitle)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(s.cancel) }
        }
    )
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
            Surface(shape = RoundedCornerShape(12.dp), color = colors.primary.copy(alpha = 0.14f)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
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
            Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                Text(s.noExtensionsInstalled, color = colors.onSurfaceVariant, fontSize = 13.sp)
            }
        } else {
            LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(manager.extensions, key = { it.id }) { ext ->
                    val icon = manager.icons[ext.id]
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = colors.surfaceVariant.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.3f))
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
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
                            Switch(checked = ext.metaData.enabled, onCheckedChange = { manager.toggleEnabled(ext, it) })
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
            Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                Text(s.downloadsEmpty, color = colors.onSurfaceVariant, fontSize = 13.sp)
            }
        } else {
            LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
        Column(modifier = Modifier.fillMaxWidth().fillMaxHeight(0.75f)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(popup.title, color = colors.onSurface, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                IconButton(onClick = onDismiss) { Icon(Icons.Rounded.Close, s.close) }
            }
            AndroidView(
                modifier = Modifier.fillMaxWidth().weight(1f),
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
    var allowPrivate by remember(request) { mutableStateOf(false) }
    var allowDataCollection by remember(request) { mutableStateOf(false) }

    val dialogTitle = when (request.kind) {
        ExtensionPromptKind.INSTALL -> s.installExtensionTitle
        ExtensionPromptKind.UPDATE -> if (s.isTurkish) "Eklenti güncellensin mi?" else "Update extension?"
        ExtensionPromptKind.OPTIONAL -> if (s.isTurkish) "Ek izin istendi" else "Additional permissions requested"
        ExtensionPromptKind.DATA_COLLECTION -> if (s.isTurkish) "Veri toplama izni" else "Data collection permission"
    }
    val originsLabel = if (s.isTurkish) "Site erişimi" else "Site access"
    val dataLabel = if (s.isTurkish) "Veri toplama" else "Data collection"
    val allowDataLabel = if (s.isTurkish) "Veri toplamaya izin ver" else "Allow data collection"
    val confirmLabel = when (request.kind) {
        ExtensionPromptKind.INSTALL -> s.installAction
        else -> if (s.isTurkish) "İzin Ver" else "Allow"
    }

    AlertDialog(
        onDismissRequest = { request.onDecision(false, false, false) },
        title = { Text(dialogTitle) },
        text = {
            Column(
                modifier = Modifier.heightIn(max = 320.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(text = request.extension.metaData.name ?: request.extension.id, fontWeight = FontWeight.SemiBold)
                if (request.permissions.isNotEmpty()) {
                    Text(text = "${s.permissionsLabel}: ${request.permissions.joinToString(", ")}", fontSize = 12.sp)
                }
                if (request.origins.isNotEmpty()) {
                    Text(text = "$originsLabel: ${request.origins.joinToString(", ")}", fontSize = 12.sp)
                }
                if (request.dataPermissions.isNotEmpty()) {
                    Text(text = "$dataLabel: ${request.dataPermissions.joinToString(", ")}", fontSize = 12.sp)
                }
                if (request.kind == ExtensionPromptKind.INSTALL || request.kind == ExtensionPromptKind.UPDATE) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(s.allowInPrivate, fontSize = 12.sp, modifier = Modifier.weight(1f))
                        Switch(checked = allowPrivate, onCheckedChange = { allowPrivate = it })
                    }
                }
                if (request.dataPermissions.isNotEmpty() && request.kind != ExtensionPromptKind.DATA_COLLECTION) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(allowDataLabel, fontSize = 12.sp, modifier = Modifier.weight(1f))
                        Switch(checked = allowDataCollection, onCheckedChange = { allowDataCollection = it })
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val dataGranted = if (request.kind == ExtensionPromptKind.DATA_COLLECTION) true else allowDataCollection
                    request.onDecision(true, allowPrivate, dataGranted)
                }
            ) { Text(confirmLabel) }
        },
        dismissButton = {
            TextButton(onClick = { request.onDecision(false, false, false) }) { Text(s.cancel) }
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
                        modifier = Modifier.fillMaxWidth().clickable { onPick(match) },
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                    ) {
                        Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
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