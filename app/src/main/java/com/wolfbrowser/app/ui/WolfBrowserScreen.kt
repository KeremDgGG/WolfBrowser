package com.wolfbrowser.app.ui

import android.view.View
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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.wolfbrowser.app.BuildConfig
import com.wolfbrowser.app.browser.AppLinkResolver
import com.wolfbrowser.app.browser.BrowserTab
import com.wolfbrowser.app.browser.DownloadHelper
import com.wolfbrowser.app.browser.DownloadStatus
import com.wolfbrowser.app.browser.ExtensionManager
import com.wolfbrowser.app.browser.ExternalAppMatch
import com.wolfbrowser.app.data.QuickShortcut
import com.wolfbrowser.app.data.SearchEngine
import com.wolfbrowser.app.data.WolfStrings
import com.wolfbrowser.app.data.extractHostLabel
import com.wolfbrowser.app.data.isUrlKeepAlive
import com.wolfbrowser.app.data.normalizeAddressInput
import com.wolfbrowser.app.theme.LocalWolfVisuals
import com.wolfbrowser.app.update.UpdateState
import kotlinx.coroutines.delay
import org.mozilla.geckoview.GeckoRuntime
import androidx.compose.runtime.key
import org.mozilla.geckoview.GeckoSession
import org.mozilla.geckoview.GeckoView
import java.util.WeakHashMap
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private enum class ActiveSheet { NONE, MENU, EXTENSIONS, DOWNLOADS, TABS }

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
    onTogglePrivateMode: (Boolean) -> Unit,
    onSelectTab: (String) -> Unit,
    onNewTab: (Boolean) -> Unit,
    onCloseTab: (String) -> Unit,
    onClearPrivateTabs: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenFirefoxStore: () -> Unit,
    onPickLocalXpi: () -> Unit
) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    val visuals = LocalWolfVisuals.current
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val clipboard = LocalClipboardManager.current

    var editingUrl by remember { mutableStateOf(false) }
    var urlDraft by remember { mutableStateOf(TextFieldValue("")) }
    var activeSheet by remember { mutableStateOf(ActiveSheet.NONE) }
    var appMatches by remember { mutableStateOf<List<ExternalAppMatch>>(emptyList()) }
    var showAppPicker by remember { mutableStateOf(false) }

    val urlFocus = remember { FocusRequester() }
    val tabListState = rememberLazyListState()

    val currentUrl = activeTab.url.value
    val isHome = currentUrl == "wolf://home"
    val isLoading = activeTab.isLoading.value
    val progress = activeTab.progress.intValue
    val privateCount = allTabs.count { it.isPrivate }
    val activeDownloadCount = downloadHelper.entries.count { it.status.value == DownloadStatus.DOWNLOADING }

    LaunchedEffect(activeTab.id, isPrivateMode) {
        editingUrl = false
        focusManager.clearFocus()
        keyboard?.hide()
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

    LaunchedEffect(editingUrl) {
        if (editingUrl) {
            urlFocus.requestFocus()
            delay(30)
            if (!isHome && urlDraft.text.isNotEmpty()) {
                urlDraft = urlDraft.copy(selection = TextRange(0, urlDraft.text.length))
            }
            keyboard?.show()
        }
    }

    val startEditingUrl: () -> Unit = {
        val seed = if (isHome) "" else currentUrl
        urlDraft = TextFieldValue(text = seed, selection = TextRange(0, seed.length))
        editingUrl = true
    }

    val submitUrl: (String) -> Unit = { raw ->
        val dest = normalizeAddressInput(raw, searchEngine)
        editingUrl = false
        focusManager.clearFocus()
        keyboard?.hide()
        activeTab.navigate(dest, runtime, trackingProtection, if (isPrivateMode) s.privateTab else s.newTab)
    }

    BackHandler {
        when {
            editingUrl -> {
                editingUrl = false
                focusManager.clearFocus()
            }
            extensionManager.activePopup.value != null -> extensionManager.closePopup()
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
    val clipText = clipboard.getText()?.text?.trim().orEmpty()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .statusBarsPadding()
        ) {
            val showGecko = !isHome || activeTab.openedByGecko
            if (showGecko) {
                key(activeTab.id) {
                    AndroidView(
                        modifier = Modifier.fillMaxSize(),
                        factory = { ctx ->
                            GeckoView(ctx).apply {
                                applyTextureViewBackend(this)
                                if (!isHome) activeTab.ensureOpened(runtime, trackingProtection)
                                bindSessionSafely(this, activeTab.session)
                                val ready = (!isHome || activeTab.openedByGecko) && activeTab.session.isOpen
                                tag = ready
                                if (ready) {
                                    activeTab.session.setActive(true)
                                    post {
                                        if (session === activeTab.session && activeTab.session.isOpen) {
                                            activeTab.session.setActive(true)
                                            requestLayout()
                                            invalidate()
                                        }
                                    }
                                }
                            }
                        },
                        update = { view ->
                            if (!isHome) activeTab.ensureOpened(runtime, trackingProtection)
                            val justAttached = view.session !== activeTab.session
                            if (justAttached) {
                                bindSessionSafely(view, activeTab.session)
                            }
                            val shouldActivate = (!isHome || activeTab.openedByGecko) && activeTab.session.isOpen
                            if (shouldActivate && (justAttached || view.tag != true)) {
                                view.tag = true
                                activeTab.session.setActive(true)
                                view.post {
                                    if (view.session === activeTab.session && activeTab.session.isOpen) {
                                        activeTab.session.setActive(true)
                                        view.requestLayout()
                                        view.invalidate()
                                    }
                                }
                            } else if (!shouldActivate) {
                                view.tag = false
                            }
                        },
                        onRelease = { view ->
                            releaseSessionSafely(view)
                        }
                    )
                }
            }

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
                    onOpenUrl = submitUrl
                )
            }
        }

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

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
            color = dockBg,
            border = BorderStroke(1.dp, dockBorder),
            shadowElevation = 12.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .imePadding()
            ) {
                if (isLoading && !isHome) {
                    LinearProgressIndicator(
                        progress = { (progress / 100f).coerceIn(0.05f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.5.dp),
                        color = if (visuals.isBozkurt) visuals.goldAccent else colors.primary,
                        trackColor = Color.Transparent
                    )
                }

                if (editingUrl && clipText.isNotEmpty()) {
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

                if (!editingUrl) {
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
                        .padding(start = 6.dp, end = 6.dp, bottom = 8.dp, top = if (editingUrl) 8.dp else 2.dp),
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

                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .clip(RoundedCornerShape(22.dp))
                                .background(colors.surfaceVariant)
                                .border(1.5.dp, colors.primary, RoundedCornerShape(22.dp))
                                .padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            BasicTextField(
                                value = urlDraft,
                                onValueChange = { urlDraft = it },
                                singleLine = true,
                                textStyle = TextStyle(color = colors.onSurface, fontSize = 14.sp),
                                cursorBrush = SolidColor(colors.primary),
                                keyboardOptions = KeyboardOptions(
                                    capitalization = KeyboardCapitalization.None,
                                    autoCorrectEnabled = false,
                                    keyboardType = KeyboardType.Uri,
                                    imeAction = ImeAction.Go
                                ),
                                keyboardActions = KeyboardActions(onGo = { submitUrl(urlDraft.text) }),
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 8.dp)
                                    .focusRequester(urlFocus)
                            )
                            if (urlDraft.text.isNotEmpty()) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = s.clear,
                                    tint = colors.onSurfaceVariant,
                                    modifier = Modifier
                                        .size(18.dp)
                                        .clickable { urlDraft = TextFieldValue("") }
                                )
                            }
                        }

                        IconButton(
                            onClick = { submitUrl(urlDraft.text) },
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
                                .pointerInput(visibleTabs.size, activeTab.id) {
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
                                .pointerInput(Unit) {
                                    detectVerticalDragGestures(
                                        onDragStart = { vDrag = 0f },
                                        onDragEnd = {
                                            if (vDrag < -65f) activeSheet = ActiveSheet.TABS
                                            vDrag = 0f
                                        },
                                        onVerticalDrag = { _, delta -> vDrag += delta }
                                    )
                                }
                                .clickable(onClick = startEditingUrl)
                                .padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = when {
                                    isPrivateMode -> Icons.Rounded.VisibilityOff
                                    isHome -> Icons.Rounded.Search
                                    currentUrl.startsWith("https://") -> Icons.Rounded.Lock
                                    else -> Icons.Rounded.Public
                                },
                                contentDescription = null,
                                tint = if (currentUrl.startsWith("https://") || isHome || isPrivateMode) colors.primary else colors.onSurfaceVariant,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(8.dp))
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
                                else activeTab.session.reload()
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
            }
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
                    s = s,
                    activeTab = activeTab,
                    isPrivateMode = isPrivateMode,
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
                    onOpenTabs = { activeSheet = ActiveSheet.TABS },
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
                    isPrivateMode = isPrivateMode,
                    keepAliveDomains = keepAliveDomains,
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
                    }
                )

                ActiveSheet.NONE -> Unit
            }
        }
    }

    val popup = extensionManager.activePopup.value
    if (popup != null) {
        ExtensionPopupSheet(s = s, popup = popup, onDismiss = { extensionManager.closePopup() })
    }

    val installPrompt = extensionManager.pendingInstallPrompt.value
    if (installPrompt != null) {
        InstallPromptDialog(s = s, request = installPrompt)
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
    onSelect: () -> Unit,
    onClose: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val visuals = LocalWolfVisuals.current
    var verticalDrag by remember { mutableFloatStateOf(0f) }

    val borderTint = when {
        selected && visuals.isBozkurt -> visuals.goldAccent.copy(alpha = 0.72f)
        selected -> colors.primary.copy(alpha = 0.78f)
        else -> Color.Transparent
    }

    Row(
        modifier = Modifier
            .height(32.dp)
            .widthIn(min = 92.dp, max = 160.dp)
            .clip(RoundedCornerShape(13.dp))
            .background(
                if (selected) colors.primary.copy(alpha = 0.22f)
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
            .padding(horizontal = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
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

@Composable
private fun WolfHomeView(
    s: WolfStrings,
    searchEngine: SearchEngine,
    shortcuts: List<QuickShortcut>,
    clipboardText: String,
    onOpenUrl: (String) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val visuals = LocalWolfVisuals.current

    val bgBrush = when {
        visuals.isPrivate -> Brush.verticalGradient(listOf(Color(0xFF140A24), Color(0xFF0C0714)))
        visuals.isBozkurt -> Brush.verticalGradient(
            listOf(Color(0xFF0A2438), Color(0xFF071522), Color(0xFF071019))
        )
        visuals.isGlass -> Brush.verticalGradient(
            listOf(colors.background, colors.primary.copy(alpha = 0.08f), colors.background)
        )
        else -> Brush.verticalGradient(listOf(colors.background, colors.background))
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(bgBrush)
            .padding(horizontal = 20.dp),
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

        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
            contentPadding = PaddingValues(horizontal = 4.dp)
        ) {
            items(shortcuts) { site ->
                val accent = Color(site.accentHex)
                Surface(
                    modifier = Modifier
                        .width(74.dp)
                        .clickable { onOpenUrl(site.url) },
                    shape = RoundedCornerShape(18.dp),
                    color = colors.surface,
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
                            Text(site.label.first().uppercase(), color = accent, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(site.label, color = colors.onSurface, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }

        if (clipboardText.startsWith("http://", true) || clipboardText.startsWith("https://", true)) {
            Spacer(Modifier.height(16.dp))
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
            val cy = h / 2f

            // Dis altin cember ve ic Gokturk turkuaz cember
            drawCircle(color = gold.copy(alpha = 0.82f), radius = w * 0.47f, style = Stroke(width = 2.6f))
            drawCircle(color = primary.copy(alpha = 0.52f), radius = w * 0.41f, style = Stroke(width = 1.6f))

            // Dort yonde kucuk altin tamga isaretleri
            for (angleDeg in listOf(0, 90, 180, 270)) {
                val rad = angleDeg * PI / 180.0
                val x = cx + (w * 0.44f) * cos(rad).toFloat()
                val y = cy + (h * 0.44f) * sin(rad).toFloat()
                drawCircle(color = gold, radius = 3.2f, center = Offset(x, y))
            }

            // Ust kisimda hilal ve yildiz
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

            // Keskin hatli Bozkurt bas silueti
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

private val attachedGeckoViews = WeakHashMap<GeckoSession, GeckoView>()

internal fun applyTextureViewBackend(view: GeckoView) {
    runCatching {
        val backend = view.javaClass.getField("BACKEND_TEXTURE_VIEW").getInt(null)
        view.javaClass.getMethod("setViewBackend", Int::class.javaPrimitiveType).invoke(view, backend)
    }
}

private fun bindSessionSafely(view: GeckoView, session: GeckoSession) {
    val previousOwner = attachedGeckoViews[session]
    if (previousOwner != null && previousOwner !== view) {
        runCatching { previousOwner.releaseSession() }
    }
    if (view.session !== session) {
        view.session?.let { old ->
            attachedGeckoViews.remove(old)
            runCatching { view.releaseSession() }
        }
        view.setSession(session)
    }
    attachedGeckoViews[session] = view
}

private fun releaseSessionSafely(view: GeckoView) {
    val current = view.session ?: return
    if (attachedGeckoViews[current] === view) {
        attachedGeckoViews.remove(current)
    }
    runCatching { view.releaseSession() }
}
