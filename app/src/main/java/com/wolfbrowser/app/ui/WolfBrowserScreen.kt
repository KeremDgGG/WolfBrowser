package com.wolfbrowser.app.ui

import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.util.Log
import android.util.TypedValue
import android.view.Gravity
import android.view.KeyEvent
import android.view.TextureView
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.material.icons.rounded.*
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import com.wolfbrowser.app.BuildConfig
import com.wolfbrowser.app.browser.AppLinkResolver
import com.wolfbrowser.app.browser.BrowserTab
import com.wolfbrowser.app.browser.DownloadHelper
import com.wolfbrowser.app.browser.DownloadStatus
import com.wolfbrowser.app.browser.ExtensionManager
import com.wolfbrowser.app.browser.ExternalAppMatch
import com.wolfbrowser.app.browser.FaviconManager
import com.wolfbrowser.app.browser.FlatChoiceOption
import com.wolfbrowser.app.browser.WebPromptRequest
import com.wolfbrowser.app.data.BookmarkEntry
import com.wolfbrowser.app.data.ClosedTabEntry
import com.wolfbrowser.app.data.CustomSearchEngine
import com.wolfbrowser.app.data.HistoryEntry
import com.wolfbrowser.app.data.QuickShortcut
import com.wolfbrowser.app.data.SearchEngine
import com.wolfbrowser.app.data.SitePermissionOverride
import com.wolfbrowser.app.data.SiteSettingsStore
import com.wolfbrowser.app.data.TabGroup
import com.wolfbrowser.app.data.VisitStat
import com.wolfbrowser.app.data.WolfStrings
import com.wolfbrowser.app.data.extractHostLabel
import com.wolfbrowser.app.data.isUrlKeepAlive
import com.wolfbrowser.app.data.normalizeAddressInput
import com.wolfbrowser.app.theme.LocalWolfVisuals
import com.wolfbrowser.app.update.UpdateState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.mozilla.geckoview.GeckoRuntime
import org.mozilla.geckoview.GeckoSession
import org.mozilla.geckoview.GeckoView
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private enum class ActiveSheet {
    NONE, MENU, EXTENSIONS, DOWNLOADS, TABS, BOOKMARKS, HISTORY, SITE_SHIELD
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WolfBrowserScreen(
    s: WolfStrings,
    runtime: GeckoRuntime,
    allTabs: List<BrowserTab>,
    visibleTabs: List<BrowserTab>,
    activeTab: BrowserTab,
    isPrivateMode: Boolean,
    searchEngine: SearchEngine,
    shortcuts: List<QuickShortcut>,
    showAppLinkIcon: Boolean,
    trackingProtection: Boolean,
    keepAliveDomains: Set<String>,
    extensionManager: ExtensionManager,
    downloadHelper: DownloadHelper,
    updateState: UpdateState,
    openExtensionsTrigger: Int = 0,
    isSettingsOpen: Boolean = false,
    tabGroups: List<TabGroup> = emptyList(),
    activeCustomSearchEngine: CustomSearchEngine? = null,
    visitStats: List<VisitStat> = emptyList(),
    bookmarks: List<BookmarkEntry> = emptyList(),
    history: List<HistoryEntry> = emptyList(),
    recentlyClosed: List<ClosedTabEntry> = emptyList(),
    siteOverrides: List<SitePermissionOverride> = emptyList(),
    wallpaperUri: String = "",
    wallpaperPreset: String = "none",
    wallpaperDimPercent: Int = 45,
    wallpaperBlurDp: Int = 0,
    homeGridColumns: Int = 4,
    showContinueCard: Boolean = true,
    showShortcutsExpanded: Boolean = true,
    toolbarPosition: String = "bottom",
    showTabStrip: Boolean = true,
    tabStripIconsOnly: Boolean = false,
    swipeToolbarSwitchesTabs: Boolean = true,
    reverseSuggestions: Boolean = false,
    tabGroupsEnabled: Boolean = true,
    onTogglePrivateMode: (Boolean) -> Unit,
    onSelectTab: (String) -> Unit,
    onNewTab: (Boolean) -> Unit,
    onCloseTab: (String) -> Unit,
    onClearPrivateTabs: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenFirefoxStore: () -> Unit,
    onPickLocalXpi: () -> Unit,
    onOpenUrlInTab: (String, Boolean, Boolean) -> Unit = { _, _, _ -> },
    onCreateGroup: (String, Long, List<String>) -> Unit = { _, _, _ -> },
    onUpdateGroup: (TabGroup) -> Unit = {},
    onDeleteGroup: (String, Boolean) -> Unit = { _, _ -> },
    onAssignTabToGroup: (String, String?) -> Unit = { _, _ -> },
    onRestoreClosedTab: (ClosedTabEntry) -> Unit = {},
    onClearRecentlyClosed: () -> Unit = {},
    onToggleBookmarkCurrent: () -> Unit = {},
    onDeleteBookmark: (BookmarkEntry) -> Unit = {},
    onImportBookmarksClick: () -> Unit = {},
    onExportBookmarksHtmlClick: () -> Unit = {},
    onExportBookmarksJsonClick: () -> Unit = {},
    onDeleteHistoryItem: (HistoryEntry) -> Unit = {},
    onClearHistory: () -> Unit = {},
    onUpdateShortcuts: (List<QuickShortcut>) -> Unit = {},
    onToggleShowShortcutsExpanded: (Boolean) -> Unit = {},
    onUpsertSiteOverride: (SitePermissionOverride) -> Unit = {},
    onBurnData: (Boolean, Boolean, Boolean) -> Unit = { _, _, _ -> },
    onNotify: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    val visuals = LocalWolfVisuals.current
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current

    var editingUrl by remember { mutableStateOf(false) }
    var urlDraftText by remember { mutableStateOf("") }
    var urlEditRef by remember { mutableStateOf<EditText?>(null) }
    var activeSheet by remember { mutableStateOf(ActiveSheet.NONE) }
    var appMatches by remember { mutableStateOf<List<ExternalAppMatch>>(emptyList()) }
    var showAppPicker by remember { mutableStateOf(false) }
    var showBurnDialog by remember { mutableStateOf(false) }
    var geckoPoolRef by remember { mutableStateOf<GeckoTabPool?>(null) }

    var showFindBar by remember { mutableStateOf(false) }
    var findQuery by remember { mutableStateOf("") }
    var findCurrent by remember { mutableIntStateOf(0) }
    var findTotal by remember { mutableIntStateOf(0) }
    var findHasSearched by remember { mutableStateOf(false) }

    val tabListState = rememberLazyListState()

    val currentUrl = activeTab.url.value
    val isHome = currentUrl == "wolf://home"
    val isLoading = activeTab.isLoading.value
    val progress = activeTab.progress.intValue
    val blockedCount = activeTab.blockedTrackerCount.intValue
    val privateCount = allTabs.count { it.isPrivate }
    val activeDownloadCount = downloadHelper.entries.count { it.status.value == DownloadStatus.DOWNLOADING }
    val isBookmarked = remember(bookmarks, currentUrl) {
        !isHome && bookmarks.any { it.url.equals(currentUrl, ignoreCase = true) }
    }
    val isTopToolbar = toolbarPosition.equals("top", ignoreCase = true)

    val closeFindBar: () -> Unit = {
        runCatching { activeTab.session.finder.clear() }
        showFindBar = false
        findQuery = ""
        findCurrent = 0
        findTotal = 0
        findHasSearched = false
    }

    val runFind: (String, Boolean) -> Unit = { query, backwards ->
        if (query.isEmpty()) {
            runCatching { activeTab.session.finder.clear() }
            findCurrent = 0
            findTotal = 0
            findHasSearched = false
        } else {
            val flags = if (backwards) GeckoSession.FINDER_FIND_BACKWARDS else 0
            runCatching {
                activeTab.session.finder.find(query, flags).accept { res ->
                    ContextCompat.getMainExecutor(context).execute {
                        findHasSearched = true
                        if (res != null && res.found) {
                            findCurrent = res.current
                            findTotal = res.total
                        } else {
                            findCurrent = 0
                            findTotal = 0
                        }
                    }
                }
            }
        }
    }

    LaunchedEffect(activeTab.id, isPrivateMode) {
        editingUrl = false
        showFindBar = false
        findQuery = ""
        findCurrent = 0
        findTotal = 0
        findHasSearched = false
        focusManager.clearFocus()
        keyboard?.hide()
    }

    LaunchedEffect(isHome) {
        if (isHome && showFindBar) {
            closeFindBar()
        }
    }

    LaunchedEffect(openExtensionsTrigger) {
        if (openExtensionsTrigger > 0) {
            activeSheet = ActiveSheet.EXTENSIONS
        }
    }

    LaunchedEffect(visibleTabs.size, activeTab.id) {
        val idx = visibleTabs.indexOfFirst { it.id == activeTab.id }
        if (idx >= 0) {
            tabListState.animateScrollToItem(idx)
        }
    }

    LaunchedEffect(currentUrl, showAppLinkIcon) {
        appMatches = if (isHome || !showAppLinkIcon) {
            emptyList()
        } else {
            AppLinkResolver.findAppsForUrl(context, currentUrl)
        }
    }

    DisposableEffect(context, activeTab.id, isHome) {
        val lifecycle = (context as? LifecycleOwner)?.lifecycle
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME && !isSettingsOpen) {
                geckoPoolRef?.refreshActive(activeTab, !isHome || activeTab.awaitingGeckoUri.value, runtime, trackingProtection)
            }
        }
        lifecycle?.addObserver(observer)
        onDispose { lifecycle?.removeObserver(observer) }
    }

    LaunchedEffect(isSettingsOpen) {
        if (isSettingsOpen) {
            editingUrl = false
            focusManager.clearFocus()
            keyboard?.hide()
        } else {
            geckoPoolRef?.refreshActive(activeTab, !isHome || activeTab.awaitingGeckoUri.value, runtime, trackingProtection)
        }
    }

    LaunchedEffect(editingUrl) {
        if (!editingUrl) {
            urlEditRef?.let { et ->
                val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
                imm?.hideSoftInputFromWindow(et.windowToken, 0)
            }
            keyboard?.hide()
        }
    }

    val startEditingUrl: () -> Unit = {
        urlDraftText = if (isHome) "" else currentUrl
        editingUrl = true
    }

    val submitUrl: (String) -> Unit = { raw ->
        val dest = normalizeAddressInput(raw, searchEngine)
        editingUrl = false
        focusManager.clearFocus()
        keyboard?.hide()
        activeTab.navigate(dest, runtime, trackingProtection, if (isPrivateMode) s.privateTab else s.newTab)
    }

    val fullScreen = activeTab.isFullScreen.value
    FullScreenEffect(activeTab)

    val canHandleBack = fullScreen ||
        editingUrl ||
        showFindBar ||
        activeTab.pendingPrompt.value != null ||
        extensionManager.activePopup.value != null ||
        activeSheet != ActiveSheet.NONE ||
        showBurnDialog ||
        (activeTab.canGoBack.value && !isHome) ||
        visibleTabs.size > 1 ||
        isPrivateMode

    BackHandler(enabled = !isSettingsOpen && canHandleBack) {
        when {
            fullScreen -> activeTab.session.exitFullScreen()
            editingUrl -> {
                editingUrl = false
                focusManager.clearFocus()
                keyboard?.hide()
            }
            showFindBar -> closeFindBar()
            activeTab.pendingPrompt.value != null -> {
                activeTab.pendingPrompt.value?.dismiss()
                activeTab.pendingPrompt.value = null
            }
            extensionManager.activePopup.value != null -> extensionManager.closePopup()
            showBurnDialog -> showBurnDialog = false
            activeSheet != ActiveSheet.NONE -> activeSheet = ActiveSheet.NONE
            activeTab.canGoBack.value && !isHome -> activeTab.session.goBack()
            visibleTabs.size > 1 -> onCloseTab(activeTab.id)
            isPrivateMode -> onTogglePrivateMode(false)
        }
    }

    val dockBg = colors.surface.copy(alpha = visuals.dockAlpha)
    val dockBorder = if (visuals.isBozkurt) {
        visuals.goldAccent.copy(alpha = 0.42f)
    } else {
        colors.outline.copy(alpha = visuals.borderAlpha)
    }
    var clipText by remember { mutableStateOf("") }
    var lastClipTimestamp by remember { mutableStateOf(-1L) }

    val readClipboardIfNew: () -> Unit = {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        val desc = cm?.primaryClipDescription
        val isSensitive = desc?.extras?.let { extras ->
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                extras.getBoolean(ClipDescription.EXTRA_IS_SENSITIVE, false)
            } else {
                extras.getBoolean("android.content.extra.IS_SENSITIVE", false)
            }
        } ?: false
        val hasText = desc != null && !isSensitive && (
            desc.hasMimeType(ClipDescription.MIMETYPE_TEXT_PLAIN) ||
                desc.hasMimeType(ClipDescription.MIMETYPE_TEXT_HTML)
            )
        when {
            cm == null || !cm.hasPrimaryClip() || desc == null -> {
                lastClipTimestamp = -1L
                clipText = ""
            }
            !hasText -> {
                lastClipTimestamp = desc.timestamp
                clipText = ""
            }
            desc.timestamp != lastClipTimestamp -> {
                lastClipTimestamp = desc.timestamp
                clipText = runCatching {
                    cm.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString()?.trim().orEmpty()
                }.getOrDefault("")
            }
        }
    }

    LaunchedEffect(editingUrl) {
        if (editingUrl) {
            readClipboardIfNew()
        }
    }

    val findBarContent: @Composable () -> Unit = {
        if (showFindBar && !isHome) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                shape = RoundedCornerShape(14.dp),
                color = colors.surfaceVariant,
                border = BorderStroke(1.dp, colors.primary.copy(alpha = 0.45f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = findQuery,
                        onValueChange = { next ->
                            findQuery = next
                            runFind(next, false)
                        },
                        placeholder = { Text(s.findInPageTitle, fontSize = 12.sp) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { runFind(findQuery, false) }),
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(6.dp))
                    if (findHasSearched && findQuery.isNotEmpty()) {
                        Text(
                            text = "$findCurrent/$findTotal",
                            color = if (findTotal > 0) colors.primary else colors.error,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    IconButton(
                        onClick = { runFind(findQuery, true) },
                        enabled = findQuery.isNotEmpty(),
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(Icons.Rounded.KeyboardArrowUp, null, modifier = Modifier.size(20.dp))
                    }
                    IconButton(
                        onClick = { runFind(findQuery, false) },
                        enabled = findQuery.isNotEmpty(),
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(Icons.Rounded.KeyboardArrowDown, null, modifier = Modifier.size(20.dp))
                    }
                    IconButton(
                        onClick = closeFindBar,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(Icons.Rounded.Close, s.close, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }

    val bannersContent: @Composable () -> Unit = {
        val extMsg = extensionManager.message.value
        val dlBanner = downloadHelper.statusBanner.value
        if (!extMsg.isNullOrBlank() && activeSheet == ActiveSheet.NONE) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 4.dp)
                    .clickable {
                        extensionManager.refresh()
                        activeSheet = ActiveSheet.EXTENSIONS
                    },
                shape = RoundedCornerShape(12.dp),
                color = colors.surfaceVariant,
                border = BorderStroke(1.dp, colors.primary.copy(alpha = 0.5f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Extension, null, tint = colors.primary, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(extMsg, color = colors.onSurface, fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    Icon(
                        Icons.Rounded.Close,
                        s.close,
                        tint = colors.onSurfaceVariant,
                        modifier = Modifier
                            .size(16.dp)
                            .clickable { extensionManager.message.value = null }
                    )
                }
            }
        } else if (!dlBanner.isNullOrBlank() && activeSheet == ActiveSheet.NONE) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 4.dp)
                    .clickable {
                        downloadHelper.statusBanner.value = null
                        activeSheet = ActiveSheet.DOWNLOADS
                    },
                shape = RoundedCornerShape(12.dp),
                color = colors.surfaceVariant,
                border = BorderStroke(1.dp, colors.primary.copy(alpha = 0.45f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Download, null, tint = colors.primary, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(dlBanner, color = colors.onSurface, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    Icon(
                        Icons.Rounded.Close,
                        s.close,
                        tint = colors.onSurfaceVariant,
                        modifier = Modifier
                            .size(16.dp)
                            .clickable { downloadHelper.statusBanner.value = null }
                    )
                }
            }
        } else if (updateState is UpdateState.Available && activeSheet == ActiveSheet.NONE) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 4.dp)
                    .clickable(onClick = onOpenSettings),
                shape = RoundedCornerShape(12.dp),
                color = colors.surfaceVariant,
                border = BorderStroke(1.dp, colors.primary.copy(alpha = 0.5f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.SystemUpdate, null, tint = colors.primary, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("${s.newVersionReady}: ${updateState.info.tagName}", color = colors.onSurface, fontSize = 12.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
                    Text(s.updateNow, color = colors.primary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }

    val keyboardOpen = WindowInsets.ime.getBottom(androidx.compose.ui.platform.LocalDensity.current) > 0
    val panelVisible = !fullScreen && !editingUrl && !keyboardOpen

    val groupColor: (BrowserTab) -> Color? = { tab ->
        if (!tabGroupsEnabled || tab.isPrivate) null
        else tabGroups.firstOrNull { it.id == tab.groupId.value }?.let { Color(it.colorHex) }
    }

    val toolbarContent: @Composable () -> Unit = {
        val dockShape = if (isTopToolbar) {
            RoundedCornerShape(bottomStart = 22.dp, bottomEnd = 22.dp)
        } else {
            RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)
        }
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = dockShape,
            color = dockBg,
            border = BorderStroke(1.dp, dockBorder),
            shadowElevation = 12.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (isTopToolbar) Modifier.statusBarsPadding()
                        else if (panelVisible) Modifier
                        else Modifier.navigationBarsPadding().imePadding()
                    )
            ) {
                if (isLoading && !isHome && !isTopToolbar) {
                    LinearProgressIndicator(
                        progress = { (progress / 100f).coerceIn(0.05f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.5.dp),
                        color = if (visuals.isBozkurt) visuals.goldAccent else colors.primary,
                        trackColor = Color.Transparent
                    )
                }

                if (editingUrl && clipText.isNotEmpty() && !reverseSuggestions) {
                    Surface(
                        modifier = Modifier
                            .padding(start = 12.dp, end = 12.dp, top = 8.dp)
                            .clickable { submitUrl(clipText) },
                        shape = RoundedCornerShape(12.dp),
                        color = colors.surfaceVariant
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.ContentPaste, null, tint = colors.primary, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(clipText, color = colors.onSurface, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }

                if (!editingUrl && showTabStrip) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 8.dp, end = 8.dp, top = 8.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .height(32.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (isPrivateMode) colors.primary.copy(alpha = 0.25f)
                                    else colors.surfaceVariant
                                )
                                .border(
                                    width = if (isPrivateMode) 1.dp else 0.dp,
                                    color = if (isPrivateMode) colors.primary else Color.Transparent,
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .clickable { onTogglePrivateMode(!isPrivateMode) }
                                .padding(horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.VisibilityOff,
                                contentDescription = s.privateMode,
                                tint = if (isPrivateMode) colors.primary else colors.onSurfaceVariant,
                                modifier = Modifier.size(15.dp)
                            )
                            if (isPrivateMode) {
                                Spacer(Modifier.width(4.dp))
                                Text(s.privateModeShort, color = colors.primary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            } else if (privateCount > 0) {
                                Spacer(Modifier.width(4.dp))
                                Text("$privateCount", color = colors.primary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        LazyRow(
                            state = tabListState,
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            contentPadding = PaddingValues(end = 4.dp)
                        ) {
                            items(visibleTabs, key = { it.id }) { tab ->
                                val selected = tab.id == activeTab.id
                                val keepAlive = isUrlKeepAlive(tab.url.value, keepAliveDomains)
                                TabStripPill(
                                    s = s,
                                    tab = tab,
                                    selected = selected,
                                    keepAlive = keepAlive,
                                    groupTint = groupColor(tab),
                                    iconsOnly = tabStripIconsOnly,
                                    onSelect = { onSelectTab(tab.id) },
                                    onClose = { onCloseTab(tab.id) }
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(colors.surfaceVariant)
                                .clickable { onNewTab(isPrivateMode) },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Add, s.newTab, tint = colors.onSurface, modifier = Modifier.size(18.dp))
                        }
                    }
                }

                var hDrag by remember { mutableFloatStateOf(0f) }
                var vDrag by remember { mutableFloatStateOf(0f) }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 6.dp, end = 6.dp, bottom = 8.dp, top = if (editingUrl || !showTabStrip) 8.dp else 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (editingUrl) {
                        IconButton(
                            onClick = {
                                editingUrl = false
                                focusManager.clearFocus()
                                keyboard?.hide()
                            },
                            modifier = Modifier.size(38.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, s.back, tint = colors.onSurface, modifier = Modifier.size(20.dp))
                        }

                        val textColorArgb = colors.onSurface.toArgb()
                        val highlightArgb = colors.primary.copy(alpha = 0.35f).toArgb()
                        val hintColorArgb = colors.onSurfaceVariant.toArgb()

                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .background(colors.surfaceVariant, RoundedCornerShape(22.dp))
                                .border(1.5.dp, colors.primary, RoundedCornerShape(22.dp))
                                .padding(start = 14.dp, end = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AndroidView(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp),
                                factory = { ctx ->
                                    EditText(ctx).apply {
                                        layoutParams = ViewGroup.LayoutParams(
                                            ViewGroup.LayoutParams.MATCH_PARENT,
                                            ViewGroup.LayoutParams.MATCH_PARENT
                                        )
                                        background = null
                                        setPadding(0, 0, 0, 0)
                                        gravity = Gravity.CENTER_VERTICAL
                                        isSingleLine = true
                                        maxLines = 1
                                        setHorizontallyScrolling(true)
                                        setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                                        setTextColor(textColorArgb)
                                        setHintTextColor(hintColorArgb)
                                        hint = s.addressPlaceholder
                                        highlightColor = highlightArgb
                                        inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_URI
                                        imeOptions = EditorInfo.IME_ACTION_GO or EditorInfo.IME_FLAG_NO_EXTRACT_UI
                                        setText(urlDraftText)
                                        tag = false
                                        addTextChangedListener(object : TextWatcher {
                                            override fun beforeTextChanged(cs: CharSequence?, start: Int, count: Int, after: Int) = Unit
                                            override fun onTextChanged(cs: CharSequence?, start: Int, before: Int, count: Int) = Unit
                                            override fun afterTextChanged(ed: Editable?) {
                                                if (tag == true) return
                                                val v = ed?.toString().orEmpty()
                                                if (v != urlDraftText) {
                                                    urlDraftText = v
                                                }
                                            }
                                        })
                                        setOnEditorActionListener { _, actionId, event ->
                                            val isGo = actionId == EditorInfo.IME_ACTION_GO ||
                                                actionId == EditorInfo.IME_ACTION_DONE ||
                                                actionId == EditorInfo.IME_ACTION_SEARCH ||
                                                (event?.keyCode == KeyEvent.KEYCODE_ENTER && event.action == KeyEvent.ACTION_DOWN)
                                            if (isGo) {
                                                submitUrl(text?.toString().orEmpty())
                                                true
                                            } else {
                                                false
                                            }
                                        }
                                        urlEditRef = this
                                        post {
                                            requestFocus()
                                            if (!isHome && text?.isNotEmpty() == true) {
                                                selectAll()
                                            }
                                            val imm = ctx.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
                                            imm?.showSoftInput(this, InputMethodManager.SHOW_IMPLICIT)
                                        }
                                    }
                                },
                                update = { view ->
                                    urlEditRef = view
                                    view.setTextColor(textColorArgb)
                                    view.highlightColor = highlightArgb
                                    if (view.text?.toString().orEmpty() != urlDraftText) {
                                        view.tag = true
                                        view.setText(urlDraftText)
                                        view.setSelection(urlDraftText.length)
                                        view.tag = false
                                    }
                                },
                                onRelease = { view ->
                                    if (urlEditRef === view) urlEditRef = null
                                    val imm = view.context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
                                    imm?.hideSoftInputFromWindow(view.windowToken, 0)
                                    view.clearFocus()
                                }
                            )
                            if (urlDraftText.isNotEmpty()) {
                                Spacer(Modifier.width(6.dp))
                                IconButton(
                                    onClick = {
                                        urlDraftText = ""
                                        urlEditRef?.let { et ->
                                            et.tag = true
                                            et.setText("")
                                            et.tag = false
                                            et.requestFocus()
                                        }
                                    },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = s.clear,
                                        tint = colors.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        IconButton(
                            onClick = { submitUrl(urlEditRef?.text?.toString() ?: urlDraftText) },
                            modifier = Modifier.size(38.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowForward, s.open, tint = colors.primary, modifier = Modifier.size(21.dp))
                        }
                    } else {
                        IconButton(
                            onClick = { if (activeTab.canGoBack.value && !isHome) activeTab.session.goBack() },
                            enabled = activeTab.canGoBack.value && !isHome,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                Icons.AutoMirrored.Rounded.ArrowBack,
                                s.back,
                                tint = if (activeTab.canGoBack.value && !isHome) colors.onSurface else colors.onSurfaceVariant.copy(alpha = 0.35f),
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        IconButton(
                            onClick = { if (activeTab.canGoForward.value && !isHome) activeTab.session.goForward() },
                            enabled = activeTab.canGoForward.value && !isHome,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                Icons.AutoMirrored.Rounded.ArrowForward,
                                s.forward,
                                tint = if (activeTab.canGoForward.value && !isHome) colors.onSurface else colors.onSurfaceVariant.copy(alpha = 0.35f),
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .clip(RoundedCornerShape(21.dp))
                                .background(colors.surfaceVariant)
                                .border(0.8.dp, colors.outline.copy(alpha = 0.35f), RoundedCornerShape(21.dp))
                                .then(
                                    if (swipeToolbarSwitchesTabs) {
                                        Modifier.pointerInput(visibleTabs.size, activeTab.id) {
                                            detectHorizontalDragGestures(
                                                onDragStart = { hDrag = 0f },
                                                onDragEnd = {
                                                    val idx = visibleTabs.indexOfFirst { it.id == activeTab.id }
                                                    if (idx >= 0 && visibleTabs.size > 1) {
                                                        if (hDrag < -85f && idx < visibleTabs.lastIndex) {
                                                            onSelectTab(visibleTabs[idx + 1].id)
                                                        } else if (hDrag > 85f && idx > 0) {
                                                            onSelectTab(visibleTabs[idx - 1].id)
                                                        }
                                                    }
                                                    hDrag = 0f
                                                },
                                                onHorizontalDrag = { _, delta -> hDrag += delta }
                                            )
                                        }
                                    } else {
                                        Modifier
                                    }
                                )
                                .pointerInput(Unit) {
                                    detectVerticalDragGestures(
                                        onDragStart = { vDrag = 0f },
                                        onDragEnd = {
                                            if (if (isTopToolbar) vDrag > 65f else vDrag < -65f) {
                                                activeSheet = ActiveSheet.TABS
                                            }
                                            vDrag = 0f
                                        },
                                        onVerticalDrag = { _, delta -> vDrag += delta }
                                    )
                                }
                                .clickable(onClick = startEditingUrl)
                                .padding(start = 6.dp, end = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = {
                                    if (!isHome) activeSheet = ActiveSheet.SITE_SHIELD else startEditingUrl()
                                },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(
                                    imageVector = when {
                                        isPrivateMode -> Icons.Rounded.VisibilityOff
                                        isHome -> Icons.Rounded.Search
                                        blockedCount > 0 -> Icons.Rounded.Shield
                                        currentUrl.startsWith("https://") -> Icons.Rounded.Lock
                                        else -> Icons.Rounded.Public
                                    },
                                    contentDescription = if (!isHome) s.siteShieldTitle else null,
                                    tint = if (currentUrl.startsWith("https://") || isHome || isPrivateMode || blockedCount > 0) colors.primary else colors.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = extractHostLabel(currentUrl, s.addressPlaceholder),
                                color = if (isHome) colors.onSurfaceVariant else colors.onSurface,
                                fontSize = 14.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            if (showAppLinkIcon && appMatches.isNotEmpty() && !isHome) {
                                Spacer(Modifier.width(6.dp))
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(colors.background.copy(alpha = 0.65f))
                                        .border(0.8.dp, colors.primary.copy(alpha = 0.55f), RoundedCornerShape(8.dp))
                                        .clickable {
                                            if (appMatches.size == 1) {
                                                AppLinkResolver.openInApp(context, currentUrl, appMatches.first())
                                            } else {
                                                showAppPicker = true
                                            }
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Image(
                                        bitmap = appMatches.first().icon,
                                        contentDescription = s.openInAppTitle,
                                        modifier = Modifier
                                            .size(22.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                    )
                                }
                            }
                        }

                        IconButton(
                            onClick = {
                                if (isHome) startEditingUrl()
                                else if (isLoading) activeTab.session.stop()
                                else activeTab.reloadPage()
                            },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                if (isLoading && !isHome) Icons.Rounded.Close else Icons.Rounded.Refresh,
                                if (isLoading) s.stop else s.reload,
                                tint = colors.onSurface,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        IconButton(
                            onClick = { activeSheet = ActiveSheet.MENU },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(Icons.Rounded.MoreVert, s.menu, tint = colors.onSurface, modifier = Modifier.size(20.dp))
                        }
                    }
                }

                if (editingUrl && clipText.isNotEmpty() && reverseSuggestions) {
                    Surface(
                        modifier = Modifier
                            .padding(start = 12.dp, end = 12.dp, bottom = 8.dp)
                            .clickable { submitUrl(clipText) },
                        shape = RoundedCornerShape(12.dp),
                        color = colors.surfaceVariant
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.ContentPaste, null, tint = colors.primary, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(clipText, color = colors.onSurface, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }

                if (isLoading && !isHome && isTopToolbar) {
                    LinearProgressIndicator(
                        progress = { (progress / 100f).coerceIn(0.05f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.5.dp),
                        color = if (visuals.isBozkurt) visuals.goldAccent else colors.primary,
                        trackColor = Color.Transparent
                    )
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        if (isTopToolbar && !fullScreen) {
            toolbarContent()
            findBarContent()
            bannersContent()
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .then(
                    if (fullScreen) Modifier
                    else if (isTopToolbar && !panelVisible) Modifier.navigationBarsPadding().imePadding()
                    else Modifier.statusBarsPadding()
                )
        ) {
            val showGecko = !isHome || activeTab.awaitingGeckoUri.value
            val tabSnapshot = allTabs.toList()
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    FrameLayout(ctx).also { container ->
                        val pool = GeckoTabPool(container)
                        container.tag = pool
                        geckoPoolRef = pool
                        pool.sync(tabSnapshot, activeTab, showGecko, editingUrl, runtime, trackingProtection)
                    }
                },
                update = { container ->
                    val pool = container.tag as? GeckoTabPool ?: return@AndroidView
                    geckoPoolRef = pool
                    pool.sync(tabSnapshot, activeTab, showGecko, editingUrl, runtime, trackingProtection)
                },
                onRelease = { container ->
                    (container.tag as? GeckoTabPool)?.releaseAll()
                    geckoPoolRef = null
                }
            )

            androidx.compose.animation.AnimatedVisibility(
                visible = isHome,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                WolfHomeView(
                    s = s,
                    searchEngine = searchEngine,
                    shortcuts = shortcuts,
                    clipboardText = clipText,
                    wallpaperUri = wallpaperUri,
                    wallpaperPreset = wallpaperPreset,
                    wallpaperDimPercent = wallpaperDimPercent,
                    wallpaperBlurDp = wallpaperBlurDp,
                    homeGridColumns = homeGridColumns,
                    showShortcutsExpanded = showShortcutsExpanded,
                    showContinueCard = showContinueCard,
                    onToggleShowShortcutsExpanded = onToggleShowShortcutsExpanded,
                    onOpenUrl = submitUrl
                )
            }
        }

        if (!isTopToolbar && !fullScreen) {
            bannersContent()
            findBarContent()
            toolbarContent()
        }

        if (panelVisible) {
            val tr = s.isTurkish
            BottomPanel(
                tr,
                groupColor(activeTab),
                listOf(
                    PanelAction("back", Icons.AutoMirrored.Rounded.ArrowBack, if (tr) "Geri" else "Back",
                        activeTab.canGoBack.value && !isHome) { activeTab.session.goBack() },
                    PanelAction("forward", Icons.AutoMirrored.Rounded.ArrowForward, if (tr) "İleri" else "Forward",
                        activeTab.canGoForward.value && !isHome) { activeTab.session.goForward() },
                    PanelAction("ai", Icons.Rounded.AutoAwesome, if (tr) "Yapay zeka" else "AI") { openAi() },
                    PanelAction("tabs", Icons.Rounded.Tab, s.tabs) { activeSheet = ActiveSheet.TABS },
                    PanelAction("menu", Icons.Rounded.Menu, if (tr) "Menü" else "Menu") { activeSheet = ActiveSheet.MENU },
                    PanelAction("home", Icons.Rounded.Home, s.home) {
                        activeTab.navigate("wolf://home", runtime, trackingProtection, if (isPrivateMode) s.privateTab else s.newTab)
                    },
                    PanelAction("new", Icons.Rounded.Add, s.newTab) { onNewTab(isPrivateMode) },
                    PanelAction("reload", Icons.Rounded.Refresh, if (tr) "Yenile" else "Reload", !isHome) { activeTab.reloadPage() },
                    PanelAction("star", Icons.Rounded.Star, if (tr) "Yer imi ekle/kaldır" else "Toggle bookmark", !isHome) {
                        onToggleBookmarkCurrent()
                    },
                    PanelAction("bookmarks", Icons.Rounded.Bookmarks, s.bookmarksTitle) { activeSheet = ActiveSheet.BOOKMARKS },
                    PanelAction("history", Icons.Rounded.History, s.historyTitle) { activeSheet = ActiveSheet.HISTORY },
                    PanelAction("downloads", Icons.Rounded.Download, s.downloads) { activeSheet = ActiveSheet.DOWNLOADS }
                )
            )
        }
    }

    if (activeSheet != ActiveSheet.NONE) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { activeSheet = ActiveSheet.NONE },
            sheetState = sheetState,
            containerColor = colors.surface
        ) {
            when (activeSheet) {
                ActiveSheet.MENU -> QuickMenuSheet(
                    onOpenReading = { target ->
                        activeSheet = ActiveSheet.NONE
                        if (target == "wolf://ai") {
                            // Yalnızca menü kapanır; yapay zeka katmanı açılır.
                        } else if (target == "wolf://reader") {
                            com.wolfbrowser.app.browser.ReaderMode.onFailed = {
                                onNotify(
                                    if (s.isTurkish) "Okuma görünümü açılamadı, sayfayı yenileyip deneyin"
                                    else "Reader view unavailable, reload the page"
                                )
                            }
                            com.wolfbrowser.app.browser.ReaderMode.toggle(activeTab.session)
                        } else {
                            onOpenUrlInTab(target, true, false)
                        }
                    },
                    s = s,
                    activeTab = activeTab,
                    isPrivateMode = isPrivateMode,
                    isBookmarked = isBookmarked,
                    extensionManager = extensionManager,
                    activeDownloadCount = activeDownloadCount,
                    updateState = updateState,
                    onTogglePrivateMode = {
                        onTogglePrivateMode(!isPrivateMode)
                        activeSheet = ActiveSheet.NONE
                    },
                    onNewTab = { priv ->
                        onNewTab(priv)
                        activeSheet = ActiveSheet.NONE
                    },
                    onHome = {
                        activeTab.navigate("wolf://home", runtime, trackingProtection, if (isPrivateMode) s.privateTab else s.newTab)
                        activeSheet = ActiveSheet.NONE
                    },
                    onToggleDesktop = {
                        activeTab.toggleDesktopMode(runtime, trackingProtection)
                        activeSheet = ActiveSheet.NONE
                    },
                    onToggleBookmark = {
                        onToggleBookmarkCurrent()
                        activeSheet = ActiveSheet.NONE
                    },
                    onOpenTabs = { activeSheet = ActiveSheet.TABS },
                    onOpenBookmarks = { activeSheet = ActiveSheet.BOOKMARKS },
                    onOpenHistory = { activeSheet = ActiveSheet.HISTORY },
                    onOpenFindInPage = {
                        activeSheet = ActiveSheet.NONE
                        if (!isHome) {
                            showFindBar = true
                        }
                    },
                    onShare = {
                        activeSheet = ActiveSheet.NONE
                        if (!isHome) {
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, activeTab.title.value)
                                putExtra(Intent.EXTRA_TEXT, currentUrl)
                            }
                            runCatching {
                                context.startActivity(Intent.createChooser(sendIntent, s.shareTitle))
                            }
                        }
                    },
                    onScreenshot = {
                        activeSheet = ActiveSheet.NONE
                        if (!isHome) {
                            val bmp = geckoPoolRef?.captureActiveBitmap(activeTab.id)
                            if (bmp == null) {
                                onNotify(if (s.isTurkish) "Ekran görüntüsü alınamadı." else "Could not capture screenshot.")
                            } else {
                                val ok = saveBitmapToGallery(context, bmp, activeTab.title.value)
                                onNotify(
                                    if (ok) {
                                        if (s.isTurkish) "Ekran görüntüsü galeriye kaydedildi." else "Screenshot saved to gallery."
                                    } else {
                                        if (s.isTurkish) "Ekran görüntüsü kaydedilemedi." else "Failed to save screenshot."
                                    }
                                )
                            }
                        }
                    },
                    onOpenSiteShield = { activeSheet = ActiveSheet.SITE_SHIELD },
                    onOpenBurn = {
                        activeSheet = ActiveSheet.NONE
                        showBurnDialog = true
                    },
                    onOpenExtensions = {
                        extensionManager.refresh()
                        activeSheet = ActiveSheet.EXTENSIONS
                    },
                    onOpenDownloads = { activeSheet = ActiveSheet.DOWNLOADS },
                    onOpenSettings = {
                        activeSheet = ActiveSheet.NONE
                        onOpenSettings()
                    }
                )

                ActiveSheet.EXTENSIONS -> ExtensionsSheet(
                    s = s,
                    manager = extensionManager,
                    onOpenFirefoxStore = {
                        activeSheet = ActiveSheet.NONE
                        onOpenFirefoxStore()
                    },
                    onPickLocalXpi = onPickLocalXpi
                )

                ActiveSheet.DOWNLOADS -> DownloadsSheet(s = s, downloadHelper = downloadHelper)

                ActiveSheet.TABS -> TabSwitcherSheet(
                    s = s,
                    allTabs = allTabs,
                    activeTabId = activeTab.id,
                    tabGroups = tabGroups,
                    tabGroupsEnabled = tabGroupsEnabled,
                    isPrivateMode = isPrivateMode,
                    keepAliveDomains = keepAliveDomains,
                    recentlyClosed = recentlyClosed,
                    onSwitchMode = { priv -> onTogglePrivateMode(priv) },
                    onSelectTab = { id ->
                        onSelectTab(id)
                        activeSheet = ActiveSheet.NONE
                    },
                    onCloseTab = onCloseTab,
                    onNewTab = { priv ->
                        onNewTab(priv)
                        activeSheet = ActiveSheet.NONE
                    },
                    onClearPrivateTabs = {
                        onClearPrivateTabs()
                        activeSheet = ActiveSheet.NONE
                    },
                    onCreateGroup = onCreateGroup,
                    onUpdateGroup = onUpdateGroup,
                    onDeleteGroup = onDeleteGroup,
                    onAssignTabToGroup = onAssignTabToGroup,
                    onRestoreClosedTab = { entry ->
                        onRestoreClosedTab(entry)
                        activeSheet = ActiveSheet.NONE
                    },
                    onClearRecentlyClosed = onClearRecentlyClosed
                )

                ActiveSheet.BOOKMARKS -> BookmarksSheet(
                    s = s,
                    currentUrl = currentUrl,
                    bookmarks = bookmarks,
                    onToggleCurrentBookmark = onToggleBookmarkCurrent,
                    onOpenUrl = { url, inNewTab, priv ->
                        activeSheet = ActiveSheet.NONE
                        onOpenUrlInTab(url, inNewTab, priv)
                    },
                    onDeleteBookmark = onDeleteBookmark,
                    onImportClick = onImportBookmarksClick,
                    onExportHtmlClick = onExportBookmarksHtmlClick,
                    onExportJsonClick = onExportBookmarksJsonClick
                )

                ActiveSheet.HISTORY -> HistorySheet(
                    s = s,
                    history = history,
                    recentlyClosed = recentlyClosed,
                    onOpenUrl = { url, inNewTab ->
                        activeSheet = ActiveSheet.NONE
                        onOpenUrlInTab(url, inNewTab, isPrivateMode)
                    },
                    onRestoreClosed = { entry ->
                        activeSheet = ActiveSheet.NONE
                        onRestoreClosedTab(entry)
                    },
                    onDeleteItem = onDeleteHistoryItem,
                    onClearHistory = onClearHistory
                )

                ActiveSheet.SITE_SHIELD -> SiteShieldSheet(
                    s = s,
                    activeTab = activeTab,
                    existingOverride = SiteSettingsStore.forUrl(siteOverrides, currentUrl),
                    onSaveOverride = onUpsertSiteOverride
                )

                ActiveSheet.NONE -> Unit
            }
        }
    }

    if (showBurnDialog) {
        BurnConfirmDialog(
            s = s,
            onDismiss = { showBurnDialog = false },
            onConfirm = { closeTabs, clearHistory, clearCache ->
                showBurnDialog = false
                onBurnData(closeTabs, clearHistory, clearCache)
            }
        )
    }

    val popup = extensionManager.activePopup.value
    if (popup != null) {
        ExtensionPopupSheet(s = s, popup = popup, onDismiss = { extensionManager.closePopup() })
    }

    val installPrompt = extensionManager.pendingInstallPrompt.value
    if (installPrompt != null) {
        InstallPromptDialog(s = s, request = installPrompt)
    }

    val webPrompt = activeTab.pendingPrompt.value
    if (webPrompt != null && !isSettingsOpen) {
        WebPromptOverlay(
            s = s,
            request = webPrompt,
            onDone = {
                if (activeTab.pendingPrompt.value === webPrompt) {
                    activeTab.pendingPrompt.value = null
                }
            }
        )
    }

    AiOverlay(s.isTurkish, { activeTab.session }) { url -> onOpenUrlInTab(url, true, false) }

    val previewContext = androidx.compose.ui.platform.LocalContext.current
    LaunchedEffect(activeSheet) {
        if (activeSheet == ActiveSheet.TABS && !isHome) {
            com.wolfbrowser.app.browser.TabPreviewStore.captureFromView(
                previewContext, activeTab.id, geckoPoolRef?.viewFor(activeTab.id), activeTab.isPrivate
            )
        }
    }

    val contextTarget = activeTab.contextTarget.value
    if (contextTarget != null && !isSettingsOpen) {
        LinkContextMenu(
            s = s,
            runtime = runtime,
            element = contextTarget,
            pageUrl = activeTab.url.value,
            isPrivate = activeTab.isPrivate,
            downloadHelper = downloadHelper,
            onOpenUrlInTab = onOpenUrlInTab,
            onNotify = onNotify,
            onDismiss = { activeTab.contextTarget.value = null }
        )
    }

    val pendingDownload = downloadHelper.pendingPrompt.value
    if (pendingDownload != null) {
        DownloadChooserDialog(s = s, pending = pendingDownload, downloadHelper = downloadHelper)
    }

    if (showAppPicker && appMatches.isNotEmpty()) {
        AppLinkPickerDialog(
            s = s,
            url = currentUrl,
            matches = appMatches,
            onPick = { match ->
                showAppPicker = false
                AppLinkResolver.openInApp(context, currentUrl, match)
            },
            onDismiss = { showAppPicker = false }
        )
    }
}

@Composable
private fun TabStripPill(
    s: WolfStrings,
    tab: BrowserTab,
    selected: Boolean,
    keepAlive: Boolean,
    groupTint: Color?,
    iconsOnly: Boolean,
    onSelect: () -> Unit,
    onClose: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val visuals = LocalWolfVisuals.current
    var verticalDrag by remember { mutableFloatStateOf(0f) }
    val favicon = if (tab.url.value != "wolf://home") FaviconManager.getIcon(tab.url.value) else null

    val borderTint = when {
        selected && visuals.isBozkurt -> visuals.goldAccent.copy(alpha = 0.72f)
        selected -> colors.primary.copy(alpha = 0.78f)
        else -> Color.Transparent
    }

    Row(
        modifier = Modifier
            .height(32.dp)
            .then(
                if (iconsOnly) Modifier.width(38.dp)
                else Modifier.widthIn(min = 92.dp, max = 160.dp)
            )
            .clip(RoundedCornerShape(13.dp))
            .background(
                if (groupTint != null) groupTint.copy(alpha = if (selected) 0.5f else 0.28f)
                else if (selected) colors.primary.copy(alpha = 0.22f)
                else colors.surfaceVariant.copy(alpha = 0.72f)
            )
            .border(width = if (selected) 1.dp else 0.dp, color = borderTint, shape = RoundedCornerShape(13.dp))
            .pointerInput(tab.id) {
                detectVerticalDragGestures(
                    onDragStart = { verticalDrag = 0f },
                    onDragEnd = {
                        if (verticalDrag < -48f) onClose()
                        verticalDrag = 0f
                    },
                    onVerticalDrag = { _, delta -> verticalDrag += delta }
                )
            }
            .clickable(onClick = onSelect)
            .padding(horizontal = if (iconsOnly) 0.dp else 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = if (iconsOnly) Arrangement.Center else Arrangement.Start
    ) {
        if (favicon != null && !keepAlive) {
            Image(
                bitmap = favicon,
                contentDescription = null,
                modifier = Modifier
                    .size(14.dp)
                    .clip(RoundedCornerShape(3.dp))
            )
        } else {
            Icon(
                imageVector = when {
                    keepAlive -> Icons.Rounded.Bolt
                    tab.isPrivate -> Icons.Rounded.VisibilityOff
                    else -> Icons.Rounded.Language
                },
                contentDescription = null,
                tint = if (selected || keepAlive) colors.primary else colors.onSurfaceVariant,
                modifier = Modifier.size(13.dp)
            )
        }
        if (!iconsOnly) {
            Spacer(Modifier.width(5.dp))
            Text(
                text = tab.title.value,
                color = if (selected) colors.onSurface else colors.onSurfaceVariant,
                fontSize = 12.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )
            if (selected) {
                Spacer(Modifier.width(5.dp))
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = s.close,
                    tint = colors.onSurfaceVariant,
                    modifier = Modifier
                        .size(14.dp)
                        .clickable(onClick = onClose)
                )
            }
        }
    }
}

@Composable
private fun WolfHomeView(
    s: WolfStrings,
    searchEngine: SearchEngine,
    shortcuts: List<QuickShortcut>,
    clipboardText: String,
    wallpaperUri: String,
    wallpaperPreset: String,
    wallpaperDimPercent: Int,
    wallpaperBlurDp: Int,
    homeGridColumns: Int,
    showShortcutsExpanded: Boolean,
    showContinueCard: Boolean,
    onToggleShowShortcutsExpanded: (Boolean) -> Unit,
    onOpenUrl: (String) -> Unit
) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    val visuals = LocalWolfVisuals.current

    LaunchedEffect(shortcuts.size) {
        shortcuts.forEach { FaviconManager.requestIcon(context, it.url, persist = true) }
    }

    val wallpaperBitmap by produceState<ImageBitmap?>(initialValue = null, wallpaperUri) {
        value = if (wallpaperUri.isBlank()) null else withContext(Dispatchers.IO) {
            runCatching {
                val bmp = if (wallpaperUri.startsWith("content://") || wallpaperUri.startsWith("file://")) {
                    context.contentResolver.openInputStream(Uri.parse(wallpaperUri))?.use { stream ->
                        BitmapFactory.decodeStream(stream)
                    }
                } else {
                    val file = File(wallpaperUri)
                    if (file.exists()) BitmapFactory.decodeFile(file.absolutePath) else null
                }
                bmp?.asImageBitmap()
            }.getOrNull()
        }
    }

    val presetBrush = when (wallpaperPreset.lowercase()) {
        "midnight" -> Brush.verticalGradient(listOf(Color(0xFF0B132B), Color(0xFF1C2541), Color(0xFF070B17)))
        "aurora" -> Brush.verticalGradient(listOf(Color(0xFF062C30), Color(0xFF05595B), Color(0xFF061A1D)))
        "crimson" -> Brush.verticalGradient(listOf(Color(0xFF2B070E), Color(0xFF140407), Color(0xFF0B0204)))
        "bozkurt" -> Brush.verticalGradient(listOf(Color(0xFF0A2438), Color(0xFF071522), Color(0xFF071019)))
        else -> when {
            visuals.isPrivate -> Brush.verticalGradient(listOf(Color(0xFF140A24), Color(0xFF0C0714)))
            visuals.isBozkurt -> Brush.verticalGradient(
                listOf(Color(0xFF0A2438), Color(0xFF071522), Color(0xFF071019))
            )
            visuals.isGlass -> Brush.verticalGradient(
                listOf(colors.background, colors.primary.copy(alpha = 0.08f), colors.background)
            )
            else -> Brush.verticalGradient(listOf(colors.background, colors.background))
        }
    }

    val cols = homeGridColumns.coerceIn(2, 6)
    val shownShortcuts = if (showShortcutsExpanded) shortcuts else shortcuts.take(cols)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(presetBrush)
    ) {
        if (wallpaperBitmap != null && !visuals.isPrivate) {
            Image(
                bitmap = wallpaperBitmap!!,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .then(if (wallpaperBlurDp > 0) Modifier.blur(wallpaperBlurDp.dp) else Modifier)
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = (wallpaperDimPercent.coerceIn(0, 95) / 100f)))
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 28.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (visuals.isPrivate) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(colors.primary.copy(alpha = 0.16f))
                        .border(1.5.dp, colors.primary.copy(alpha = 0.55f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.VisibilityOff, null, tint = colors.primary, modifier = Modifier.size(34.dp))
                }
                Spacer(Modifier.height(14.dp))
                Text(s.privateMode, color = colors.onBackground, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                Text(s.privateSubtitle, color = colors.onSurfaceVariant, fontSize = 12.sp)
            } else {
                if (visuals.isBozkurt) {
                    BozkurtEmblem(
                        primary = colors.primary,
                        gold = visuals.goldAccent,
                        silver = Color(0xFFC7D9E8)
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(66.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(colors.primary.copy(alpha = 0.15f))
                            .border(1.dp, colors.primary.copy(alpha = 0.45f), RoundedCornerShape(20.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("W", color = colors.primary, fontSize = 30.sp, fontWeight = FontWeight.Black)
                    }
                }
                Spacer(Modifier.height(14.dp))
                Text("Wolf Browser", color = colors.onBackground, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                if (visuals.isBozkurt) {
                    Spacer(Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .width(64.dp)
                            .height(2.dp)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(Color.Transparent, visuals.goldAccent, Color.Transparent)
                                )
                            )
                    )
                    Spacer(Modifier.height(6.dp))
                }
                Text(
                    text = "${searchEngine.label} ${s.quickSearchHint} • ${s.versionPrefix} ${BuildConfig.VERSION_NAME}",
                    color = colors.onSurfaceVariant,
                    fontSize = 12.sp
                )
            }

            Spacer(Modifier.height(26.dp))

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                shownShortcuts.chunked(cols).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowItems.forEach { site ->
                            val accent = Color(site.accentHex)
                            val favicon = FaviconManager.getIcon(site.url)
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { onOpenUrl(site.url) },
                                shape = RoundedCornerShape(18.dp),
                                color = colors.surface.copy(alpha = if (wallpaperBitmap != null) 0.85f else 1f),
                                border = BorderStroke(
                                    1.dp,
                                    if (visuals.isBozkurt) visuals.goldAccent.copy(alpha = 0.30f) else colors.outline.copy(alpha = 0.35f)
                                )
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 13.dp, horizontal = 6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(accent.copy(alpha = 0.18f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (favicon != null) {
                                            Image(
                                                bitmap = favicon,
                                                contentDescription = site.label,
                                                modifier = Modifier
                                                    .size(22.dp)
                                                    .clip(RoundedCornerShape(6.dp))
                                            )
                                        } else {
                                            Text(
                                                site.label.firstOrNull()?.uppercase() ?: "?",
                                                color = accent,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 15.sp
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        site.label,
                                        color = colors.onSurface,
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        repeat(cols - rowItems.size) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }

            if (shortcuts.size > cols) {
                Spacer(Modifier.height(8.dp))
                TextButton(onClick = { onToggleShowShortcutsExpanded(!showShortcutsExpanded) }) {
                    Text(
                        if (showShortcutsExpanded) {
                            if (s.isTurkish) "Daha az göster" else "Show less"
                        } else {
                            if (s.isTurkish) "Tüm kısayolları göster" else "Show all shortcuts"
                        },
                        fontSize = 12.sp
                    )
                }
            }

            if (showContinueCard && (clipboardText.startsWith("http://", true) || clipboardText.startsWith("https://", true))) {
                Spacer(Modifier.height(14.dp))
                Surface(
                    modifier = Modifier.clickable { onOpenUrl(clipboardText) },
                    shape = RoundedCornerShape(16.dp),
                    color = colors.surfaceVariant,
                    border = BorderStroke(1.dp, colors.primary.copy(alpha = 0.4f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.ContentPaste, null, tint = colors.primary, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = extractHostLabel(clipboardText, s.addressPlaceholder),
                            color = colors.onSurface,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.widthIn(max = 220.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BozkurtEmblem(primary: Color, gold: Color, silver: Color) {
    Box(
        modifier = Modifier
            .size(116.dp)
            .clip(CircleShape)
            .background(
                Brush.radialGradient(listOf(primary.copy(alpha = 0.25f), Color(0xFF0A2033), Color(0xFF071019)))
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(104.dp)) {
            val w = size.width
            val h = size.height
            val cx = w / 2f

            drawCircle(color = gold.copy(alpha = 0.82f), radius = w * 0.47f, style = Stroke(width = 2.6f))
            drawCircle(color = primary.copy(alpha = 0.52f), radius = w * 0.41f, style = Stroke(width = 1.6f))

            for (angleDeg in listOf(0, 90, 180, 270)) {
                val rad = angleDeg * PI / 180.0
                val x = cx + (w * 0.44f) * cos(rad).toFloat()
                val y = (h / 2f) + (h * 0.44f) * sin(rad).toFloat()
                drawCircle(color = gold, radius = 3.2f, center = Offset(x, y))
            }

            val crescentCenter = Offset(cx - w * 0.01f, h * 0.23f)
            drawCircle(color = gold, radius = w * 0.075f, center = crescentCenter)
            drawCircle(color = Color(0xFF091B2C), radius = w * 0.062f, center = Offset(crescentCenter.x + w * 0.022f, crescentCenter.y))

            val starCenter = Offset(cx + w * 0.075f, h * 0.22f)
            val starPath = Path()
            val outerR = w * 0.036f
            val innerR = w * 0.015f
            for (i in 0 until 10) {
                val r = if (i % 2 == 0) outerR else innerR
                val a = (i * 36.0 - 90.0) * PI / 180.0
                val sx = starCenter.x + r * cos(a).toFloat()
                val sy = starCenter.y + r * sin(a).toFloat()
                if (i == 0) starPath.moveTo(sx, sy) else starPath.lineTo(sx, sy)
            }
            starPath.close()
            drawPath(starPath, color = gold)

            val head = Path().apply {
                moveTo(w * 0.24f, h * 0.34f)
                lineTo(w * 0.40f, h * 0.47f)
                lineTo(w * 0.50f, h * 0.40f)
                lineTo(w * 0.60f, h * 0.47f)
                lineTo(w * 0.76f, h * 0.34f)
                lineTo(w * 0.74f, h * 0.63f)
                lineTo(w * 0.61f, h * 0.74f)
                lineTo(w * 0.50f, h * 0.85f)
                lineTo(w * 0.39f, h * 0.74f)
                lineTo(w * 0.26f, h * 0.63f)
                close()
            }
            drawPath(head, color = primary.copy(alpha = 0.94f))
            drawPath(head, color = silver.copy(alpha = 0.35f), style = Stroke(width = 1.4f))

            val brow = Path().apply {
                moveTo(w * 0.50f, h * 0.40f)
                lineTo(w * 0.40f, h * 0.47f)
                lineTo(w * 0.50f, h * 0.56f)
                lineTo(w * 0.60f, h * 0.47f)
                close()
            }
            drawPath(brow, color = silver.copy(alpha = 0.45f))

            val leftEye = Path().apply {
                moveTo(w * 0.33f, h * 0.54f)
                lineTo(w * 0.45f, h * 0.60f)
                lineTo(w * 0.35f, h * 0.64f)
                close()
            }
            val rightEye = Path().apply {
                moveTo(w * 0.67f, h * 0.54f)
                lineTo(w * 0.55f, h * 0.60f)
                lineTo(w * 0.65f, h * 0.64f)
                close()
            }
            drawPath(leftEye, color = Color(0xFF071019))
            drawPath(rightEye, color = Color(0xFF071019))

            val nose = Path().apply {
                moveTo(w * 0.43f, h * 0.70f)
                lineTo(w * 0.50f, h * 0.78f)
                lineTo(w * 0.57f, h * 0.70f)
                lineTo(w * 0.50f, h * 0.725f)
                close()
            }
            drawPath(nose, color = silver)
        }
    }
}

internal fun applyTextureViewBackend(view: GeckoView): Boolean = runCatching {
    val backend = view.javaClass.getField("BACKEND_TEXTURE_VIEW").getInt(null)
    view.javaClass.getMethod("setViewBackend", Int::class.javaPrimitiveType).invoke(view, backend)
    true
}.onFailure { err ->
    Log.e("WolfTab", "setViewBackend(TEXTURE_VIEW) hatasi: ${err.message}")
}.getOrDefault(false)

private fun findTextureView(view: View): TextureView? {
    if (view is TextureView) return view
    if (view is ViewGroup) {
        for (i in 0 until view.childCount) {
            val found = findTextureView(view.getChildAt(i))
            if (found != null) return found
        }
    }
    return null
}

private fun saveBitmapToGallery(context: Context, bitmap: Bitmap, pageTitle: String): Boolean = runCatching {
    val safeName = pageTitle
        .replace(Regex("[^a-zA-Z0-9_-]"), "_")
        .take(28)
        .ifBlank { "wolf" }
    val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.ROOT).format(Date())
    val fileName = "${safeName}_$stamp.png"
    val values = ContentValues().apply {
        put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
        put(MediaStore.Images.Media.MIME_TYPE, "image/png")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/WolfBrowser")
            put(MediaStore.Images.Media.IS_PENDING, 1)
        }
    }
    val resolver = context.contentResolver
    val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return false
    val saved = runCatching {
        resolver.openOutputStream(uri)?.use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        } ?: false
    }.getOrDefault(false)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        if (saved) {
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
        } else {
            resolver.delete(uri, null, null)
        }
    } else if (!saved) {
        resolver.delete(uri, null, null)
    }
    saved
}.getOrDefault(false)

private class GeckoTabPool(val container: FrameLayout) {
    private val views = mutableMapOf<String, GeckoView>()
    private var lastActiveTabId: String? = null

    fun sync(
        allTabs: List<BrowserTab>,
        activeTab: BrowserTab,
        showActiveGecko: Boolean,
        editingUrl: Boolean,
        runtime: GeckoRuntime,
        trackingProtection: Boolean
    ) {
        val aliveIds = allTabs.mapTo(HashSet()) { it.id }
        val toRemove = views.keys.filter { it !in aliveIds }
        for (id in toRemove) {
            val dead = views.remove(id) ?: continue
            runCatching { dead.releaseSession() }
            container.removeView(dead)
            if (lastActiveTabId == id) lastActiveTabId = null
        }

        if (showActiveGecko) {
            activeTab.ensureOpened(runtime, trackingProtection)
            val gv = views.getOrPut(activeTab.id) {
                WolfGeckoView(container.context).apply {
                    val ok = !com.wolfbrowser.app.data.PreferencesStore(context).smoothScrolling &&
                        applyTextureViewBackend(this)
                    Log.d("WolfTab", "Created GeckoView tab=${activeTab.id.take(6)} textureView=$ok")
                    container.addView(
                        this,
                        FrameLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                    )
                }
            }
            (gv as? WolfGeckoView)?.onPullRefresh = { activeTab.reloadPage() }
            if (gv.session !== activeTab.session) {
                if (gv.session != null) runCatching { gv.releaseSession() }
                gv.setSession(activeTab.session)
                Log.d("WolfTab", "Bound session tab=${activeTab.id.take(6)} url=${activeTab.url.value}")
            }
        }

        val currentActiveId = if (showActiveGecko) activeTab.id else null
        val switched = lastActiveTabId != currentActiveId

        for ((id, gv) in views) {
            val isActive = id == currentActiveId
            if (isActive) {
                if (gv.visibility != View.VISIBLE) gv.visibility = View.VISIBLE
                if (container.childCount > 1 && container.getChildAt(container.childCount - 1) !== gv) {
                    gv.bringToFront()
                }
                gv.isFocusable = !editingUrl
                gv.isFocusableInTouchMode = !editingUrl
                if (editingUrl && gv.hasFocus()) gv.clearFocus()
                if (switched && activeTab.session.isOpen) {
                    activateView(gv, activeTab, "tab-switch")
                }
            } else {
                if (gv.visibility != View.INVISIBLE) gv.visibility = View.INVISIBLE
                gv.isFocusable = false
                gv.isFocusableInTouchMode = false
                if (gv.hasFocus()) gv.clearFocus()
                if (gv.session?.isOpen == false) {
                    runCatching { gv.releaseSession() }
                }
            }
        }
        lastActiveTabId = currentActiveId
    }

    fun refreshActive(
        activeTab: BrowserTab,
        showActiveGecko: Boolean,
        runtime: GeckoRuntime,
        trackingProtection: Boolean
    ) {
        if (!showActiveGecko) return
        activeTab.ensureOpened(runtime, trackingProtection)
        val gv = views[activeTab.id] ?: return
        if (gv.session === activeTab.session && activeTab.session.isOpen) {
            activateView(gv, activeTab, "refresh")
        }
    }

    fun viewFor(tabId: String): View? = views[tabId]

    fun captureActiveBitmap(tabId: String): Bitmap? {
        val gv = views[tabId] ?: return null
        val tv = findTextureView(gv) ?: return null
        return runCatching { tv.bitmap }.getOrNull()
    }

    private fun activateView(gv: GeckoView, tab: BrowserTab, reason: String) {
        if (tab.session.isOpen) tab.session.setActive(true)
        gv.post {
            if (gv.visibility == View.VISIBLE && gv.session === tab.session && tab.session.isOpen) {
                tab.session.setActive(true)
                gv.requestLayout()
                gv.invalidate()
                Log.d(
                    "WolfTab",
                    "Activated tab=${tab.id.take(6)} reason=$reason w=${gv.width} h=${gv.height} attached=${gv.isAttachedToWindow} painted=${tab.hasPainted.value}"
                )
            }
        }
    }

    fun releaseAll() {
        for ((_, gv) in views) {
            runCatching { gv.releaseSession() }
        }
        views.clear()
        container.removeAllViews()
        lastActiveTabId = null
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WebPromptOverlay(
    s: WolfStrings,
    request: WebPromptRequest,
    onDone: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val okLabel = if (s.isTurkish) "Tamam" else "OK"
    val cancelLabel = if (s.isTurkish) "İptal" else "Cancel"

    when (request) {
        is WebPromptRequest.Choice -> {
            val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
            var selectedIds by remember(request) {
                mutableStateOf(
                    request.options
                        .filter { it.selected && it.id != null }
                        .mapNotNull { it.id }
                        .toSet()
                )
            }

            ModalBottomSheet(
                onDismissRequest = {
                    request.dismiss()
                    onDone()
                },
                sheetState = sheetState,
                containerColor = colors.surface
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(bottom = 12.dp)
                ) {
                    val heading = request.title ?: request.message
                        ?: if (s.isTurkish) "Seçim yap" else "Select an option"
                    Text(
                        text = heading,
                        color = colors.onSurface,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
                    )
                    if (request.title != null && !request.message.isNullOrBlank()) {
                        Text(
                            text = request.message,
                            color = colors.onSurfaceVariant,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 8.dp)
                        )
                    }
                    HorizontalDivider(color = colors.outline.copy(alpha = 0.25f))

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 420.dp)
                    ) {
                        items(request.options) { opt: FlatChoiceOption ->
                            when {
                                opt.isSeparator -> {
                                    HorizontalDivider(
                                        modifier = Modifier.padding(vertical = 4.dp),
                                        color = colors.outline.copy(alpha = 0.25f)
                                    )
                                }
                                opt.isGroupHeader -> {
                                    Text(
                                        text = opt.label,
                                        color = colors.primary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 4.dp)
                                    )
                                }
                                else -> {
                                    val optId = opt.id ?: return@items
                                    val isChecked = if (request.multiple) optId in selectedIds else opt.selected
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable(enabled = !opt.disabled) {
                                                if (request.multiple) {
                                                    selectedIds = if (optId in selectedIds) selectedIds - optId else selectedIds + optId
                                                } else {
                                                    request.confirmSingle(optId)
                                                    onDone()
                                                }
                                            }
                                            .padding(horizontal = 20.dp, vertical = 13.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (request.multiple) {
                                            Checkbox(
                                                checked = isChecked,
                                                enabled = !opt.disabled,
                                                onCheckedChange = {
                                                    selectedIds = if (optId in selectedIds) selectedIds - optId else selectedIds + optId
                                                }
                                            )
                                            Spacer(Modifier.width(8.dp))
                                        }
                                        Text(
                                            text = opt.label,
                                            color = when {
                                                opt.disabled -> colors.onSurfaceVariant.copy(alpha = 0.45f)
                                                isChecked -> colors.primary
                                                else -> colors.onSurface
                                            },
                                            fontSize = 14.sp,
                                            fontWeight = if (isChecked) FontWeight.SemiBold else FontWeight.Normal,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (!request.multiple && isChecked) {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = null,
                                                tint = colors.primary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (request.multiple) {
                        HorizontalDivider(color = colors.outline.copy(alpha = 0.25f))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.End
                        ) {
                            TextButton(onClick = {
                                request.dismiss()
                                onDone()
                            }) {
                                Text(cancelLabel)
                            }
                            Spacer(Modifier.width(8.dp))
                            TextButton(onClick = {
                                request.confirmMultiple(selectedIds.toList())
                                onDone()
                            }) {
                                Text(okLabel, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }

        is WebPromptRequest.Alert -> {
            AlertDialog(
                onDismissRequest = {
                    request.dismiss()
                    onDone()
                },
                containerColor = colors.surface,
                title = request.title?.let { { Text(it, color = colors.onSurface) } },
                text = request.message?.let { { Text(it, color = colors.onSurfaceVariant) } },
                confirmButton = {
                    TextButton(onClick = {
                        request.dismiss()
                        onDone()
                    }) { Text(okLabel) }
                }
            )
        }

        is WebPromptRequest.Confirm -> {
            AlertDialog(
                onDismissRequest = {
                    request.dismiss()
                    onDone()
                },
                containerColor = colors.surface,
                title = request.title?.let { { Text(it, color = colors.onSurface) } },
                text = request.message?.let { { Text(it, color = colors.onSurfaceVariant) } },
                confirmButton = {
                    TextButton(onClick = {
                        request.answer(true)
                        onDone()
                    }) { Text(okLabel) }
                },
                dismissButton = {
                    TextButton(onClick = {
                        request.answer(false)
                        onDone()
                    }) { Text(cancelLabel) }
                }
            )
        }

        is WebPromptRequest.Text -> {
            var value by remember(request) { mutableStateOf(request.defaultValue) }
            AlertDialog(
                onDismissRequest = {
                    request.dismiss()
                    onDone()
                },
                containerColor = colors.surface,
                title = request.title?.let { { Text(it, color = colors.onSurface) } },
                text = {
                    Column {
                        if (!request.message.isNullOrBlank()) {
                            Text(request.message, color = colors.onSurfaceVariant, fontSize = 13.sp)
                            Spacer(Modifier.height(10.dp))
                        }
                        OutlinedTextField(
                            value = value,
                            onValueChange = { value = it },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        request.submit(value)
                        onDone()
                    }) { Text(okLabel) }
                },
                dismissButton = {
                    TextButton(onClick = {
                        request.dismiss()
                        onDone()
                    }) { Text(cancelLabel) }
                }
            )
        }
    }
}