package com.wolfbrowser.app.ui

import android.view.View
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.wolfbrowser.app.BuildConfig
import com.wolfbrowser.app.browser.BrowserTab
import com.wolfbrowser.app.data.SearchEngine
import com.wolfbrowser.app.data.extractHostLabel
import com.wolfbrowser.app.data.normalizeAddressInput
import com.wolfbrowser.app.theme.LocalWolfVisuals
import com.wolfbrowser.app.theme.WolfThemeId
import com.wolfbrowser.app.update.ReleaseInfo
import com.wolfbrowser.app.update.UpdateState
import org.mozilla.geckoview.GeckoRuntime
import org.mozilla.geckoview.GeckoView

private data class QuickSite(val label: String, val url: String, val accent: Color)

private val defaultQuickSites = listOf(
    QuickSite("Google", "https://www.google.com", Color(0xFF4285F4)),
    QuickSite("YouTube", "https://m.youtube.com", Color(0xFFFF3B30)),
    QuickSite("GitHub", "https://github.com", Color(0xFF8B949E)),
    QuickSite("Reddit", "https://www.reddit.com", Color(0xFFFF6A00))
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WolfBrowserScreen(
    runtime: GeckoRuntime,
    tabs: List<BrowserTab>,
    activeTab: BrowserTab,
    themeId: WolfThemeId,
    searchEngine: SearchEngine,
    updateState: UpdateState,
    onSelectTab: (String) -> Unit,
    onNewTab: (Boolean) -> Unit,
    onCloseTab: (String) -> Unit,
    onSelectTheme: (WolfThemeId) -> Unit,
    onSelectSearchEngine: (SearchEngine) -> Unit,
    onCheckUpdates: () -> Unit,
    onDownloadUpdate: (ReleaseInfo) -> Unit,
    onInstallUpdate: (UpdateState.ReadyToInstall) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val visuals = LocalWolfVisuals.current
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val clipboard = LocalClipboardManager.current

    var editingUrl by remember { mutableStateOf(false) }
    var urlDraft by remember { mutableStateOf("") }
    var menuOpen by remember { mutableStateOf(false) }
    val urlFocus = remember { FocusRequester() }

    val currentUrl = activeTab.url.value
    val isHome = currentUrl == "wolf://home"
    val isLoading = activeTab.isLoading.value
    val progress = activeTab.progress.intValue

    LaunchedEffect(editingUrl) {
        if (editingUrl) {
            urlDraft = if (isHome) "" else currentUrl
            urlFocus.requestFocus()
            keyboard?.show()
        }
    }

    val submitUrl: (String) -> Unit = { raw ->
        val dest = normalizeAddressInput(raw, searchEngine)
        editingUrl = false
        focusManager.clearFocus()
        keyboard?.hide()
        activeTab.navigate(dest, runtime)
    }

    BackHandler {
        when {
            editingUrl -> {
                editingUrl = false
                focusManager.clearFocus()
            }
            menuOpen -> menuOpen = false
            activeTab.canGoBack.value && !isHome -> activeTab.session.goBack()
            tabs.size > 1 -> onCloseTab(activeTab.id)
        }
    }

    val dockBg = colors.surface.copy(alpha = visuals.dockAlpha)
    val dockBorder = colors.outline.copy(alpha = visuals.borderAlpha)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(bottom = 112.dp)
        ) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    GeckoView(ctx).apply {
                        if (!isHome) activeTab.ensureOpen(runtime)
                        setSession(activeTab.session)
                        visibility = if (isHome) View.INVISIBLE else View.VISIBLE
                    }
                },
                update = { view ->
                    if (!isHome) activeTab.ensureOpen(runtime)
                    if (view.session !== activeTab.session) {
                        if (view.session != null) view.releaseSession()
                        view.setSession(activeTab.session)
                    }
                    view.visibility = if (isHome) View.INVISIBLE else View.VISIBLE
                }
            )

            AnimatedVisibility(
                visible = isHome,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                WolfHomeView(
                    searchEngine = searchEngine,
                    clipboardText = clipboard.getText()?.text?.trim().orEmpty(),
                    onOpenUrl = submitUrl
                )
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (updateState is UpdateState.Available && !menuOpen) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { menuOpen = true },
                    shape = RoundedCornerShape(14.dp),
                    color = colors.primary.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, colors.primary.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SystemUpdate,
                            contentDescription = null,
                            tint = colors.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Yeni surum hazir: ${updateState.info.tagName}",
                            color = colors.onSurface,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "Incele",
                            color = colors.primary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = dockBg,
                border = BorderStroke(1.dp, dockBorder),
                shadowElevation = 10.dp
            ) {
                Column {
                    if (isLoading && !isHome) {
                        LinearProgressIndicator(
                            progress = { (progress / 100f).coerceIn(0.05f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(2.5.dp),
                            color = colors.primary,
                            trackColor = Color.Transparent
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 8.dp, end = 6.dp, top = 7.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LazyRow(
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            contentPadding = PaddingValues(end = 6.dp)
                        ) {
                            items(tabs, key = { it.id }) { tab ->
                                val selected = tab.id == activeTab.id
                                TabStripPill(
                                    tab = tab,
                                    selected = selected,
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
                                .clickable { onNewTab(false) },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "Yeni sekme",
                                tint = colors.onSurface,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    var dragTotal by remember { mutableFloatStateOf(0f) }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 4.dp, end = 4.dp, bottom = 6.dp, top = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { if (activeTab.canGoBack.value && !isHome) activeTab.session.goBack() },
                            enabled = activeTab.canGoBack.value && !isHome,
                            modifier = Modifier.size(38.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Geri",
                                tint = if (activeTab.canGoBack.value && !isHome) colors.onSurface else colors.onSurfaceVariant.copy(alpha = 0.4f),
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        IconButton(
                            onClick = { if (activeTab.canGoForward.value && !isHome) activeTab.session.goForward() },
                            enabled = activeTab.canGoForward.value && !isHome,
                            modifier = Modifier.size(38.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = "Ileri",
                                tint = if (activeTab.canGoForward.value && !isHome) colors.onSurface else colors.onSurfaceVariant.copy(alpha = 0.4f),
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .clip(RoundedCornerShape(21.dp))
                                .background(colors.surfaceVariant.copy(alpha = if (visuals.isGlass) 0.65f else 0.92f))
                                .border(
                                    width = if (editingUrl) 1.5.dp else 0.8.dp,
                                    color = if (editingUrl) colors.primary else colors.outline.copy(alpha = 0.35f),
                                    shape = RoundedCornerShape(21.dp)
                                )
                                .pointerInput(tabs.size, activeTab.id, editingUrl) {
                                    if (!editingUrl && tabs.size > 1) {
                                        detectHorizontalDragGestures(
                                            onDragStart = { dragTotal = 0f },
                                            onDragEnd = {
                                                val idx = tabs.indexOfFirst { it.id == activeTab.id }
                                                if (idx >= 0) {
                                                    if (dragTotal < -90f && idx < tabs.lastIndex) {
                                                        onSelectTab(tabs[idx + 1].id)
                                                    } else if (dragTotal > 90f && idx > 0) {
                                                        onSelectTab(tabs[idx - 1].id)
                                                    }
                                                }
                                                dragTotal = 0f
                                            },
                                            onHorizontalDrag = { _, delta -> dragTotal += delta }
                                        )
                                    }
                                }
                                .clickable { if (!editingUrl) editingUrl = true }
                                .padding(horizontal = 12.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (editingUrl) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    BasicTextField(
                                        value = urlDraft,
                                        onValueChange = { urlDraft = it },
                                        singleLine = true,
                                        textStyle = TextStyle(color = colors.onSurface, fontSize = 14.sp),
                                        cursorBrush = SolidColor(colors.primary),
                                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                                        keyboardActions = KeyboardActions(onGo = { submitUrl(urlDraft) }),
                                        modifier = Modifier
                                            .weight(1f)
                                            .focusRequester(urlFocus)
                                    )
                                    if (urlDraft.isNotEmpty()) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Temizle",
                                            tint = colors.onSurfaceVariant,
                                            modifier = Modifier
                                                .size(18.dp)
                                                .clickable { urlDraft = "" }
                                        )
                                    }
                                }
                            } else {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(
                                        imageVector = when {
                                            activeTab.isPrivate -> Icons.Rounded.VisibilityOff
                                            isHome -> Icons.Rounded.Search
                                            currentUrl.startsWith("https://") -> Icons.Rounded.Lock
                                            else -> Icons.Rounded.Public
                                        },
                                        contentDescription = null,
                                        tint = if (currentUrl.startsWith("https://") || isHome) colors.primary else colors.onSurfaceVariant,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = extractHostLabel(currentUrl),
                                        color = if (isHome) colors.onSurfaceVariant else colors.onSurface,
                                        fontSize = 14.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }

                        IconButton(
                            onClick = {
                                if (isHome) {
                                    editingUrl = true
                                } else if (isLoading) {
                                    activeTab.session.stop()
                                } else {
                                    activeTab.session.reload()
                                }
                            },
                            modifier = Modifier.size(38.dp)
                        ) {
                            Icon(
                                imageVector = if (isLoading && !isHome) Icons.Rounded.Close else Icons.Rounded.Refresh,
                                contentDescription = if (isLoading) "Durdur" else "Yenile",
                                tint = colors.onSurface,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        IconButton(
                            onClick = { menuOpen = true },
                            modifier = Modifier.size(38.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MoreVert,
                                contentDescription = "Menu",
                                tint = colors.onSurface,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    if (menuOpen) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { menuOpen = false },
            sheetState = sheetState,
            containerColor = colors.surface
        ) {
            WolfMenuSheet(
                activeTab = activeTab,
                themeId = themeId,
                searchEngine = searchEngine,
                updateState = updateState,
                onNewTab = { isPriv ->
                    onNewTab(isPriv)
                    menuOpen = false
                },
                onHome = {
                    activeTab.navigate("wolf://home", runtime)
                    menuOpen = false
                },
                onToggleDesktop = {
                    activeTab.toggleDesktopMode(runtime)
                    menuOpen = false
                },
                onSelectTheme = onSelectTheme,
                onSelectSearchEngine = onSelectSearchEngine,
                onCheckUpdates = onCheckUpdates,
                onDownloadUpdate = onDownloadUpdate,
                onInstallUpdate = onInstallUpdate
            )
        }
    }
}

@Composable
private fun TabStripPill(
    tab: BrowserTab,
    selected: Boolean,
    onSelect: () -> Unit,
    onClose: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    var verticalDrag by remember { mutableFloatStateOf(0f) }

    Row(
        modifier = Modifier
            .height(34.dp)
            .widthIn(min = 96.dp, max = 165.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(
                if (selected) colors.primary.copy(alpha = 0.2f)
                else colors.surfaceVariant.copy(alpha = 0.55f)
            )
            .border(
                width = if (selected) 1.dp else 0.dp,
                color = if (selected) colors.primary.copy(alpha = 0.7f) else Color.Transparent,
                shape = RoundedCornerShape(14.dp)
            )
            .pointerInput(tab.id) {
                detectVerticalDragGestures(
                    onDragStart = { verticalDrag = 0f },
                    onDragEnd = {
                        if (verticalDrag < -50f) onClose()
                        verticalDrag = 0f
                    },
                    onVerticalDrag = { _, delta -> verticalDrag += delta }
                )
            }
            .clickable(onClick = onSelect)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = if (tab.isPrivate) Icons.Rounded.VisibilityOff else Icons.Rounded.Language,
            contentDescription = null,
            tint = if (selected) colors.primary else colors.onSurfaceVariant,
            modifier = Modifier.size(13.dp)
        )
        Spacer(Modifier.width(6.dp))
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
            Spacer(Modifier.width(6.dp))
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "Sekmeyi kapat",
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
    searchEngine: SearchEngine,
    clipboardText: String,
    onOpenUrl: (String) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val visuals = LocalWolfVisuals.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                if (visuals.isGlass) {
                    Brush.verticalGradient(
                        listOf(colors.background, colors.primary.copy(alpha = 0.08f), colors.background)
                    )
                } else {
                    Brush.verticalGradient(listOf(colors.background, colors.background))
                }
            )
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(colors.primary.copy(alpha = 0.14f))
                .border(1.dp, colors.primary.copy(alpha = 0.4f), RoundedCornerShape(20.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "W",
                color = colors.primary,
                fontSize = 30.sp,
                fontWeight = FontWeight.Black
            )
        }
        Spacer(Modifier.height(14.dp))
        Text(
            text = "Wolf Browser",
            color = colors.onBackground,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "${searchEngine.label} ile hizli arama • Surum ${BuildConfig.VERSION_NAME}",
            color = colors.onSurfaceVariant,
            fontSize = 12.sp
        )

        Spacer(Modifier.height(28.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            defaultQuickSites.forEach { site ->
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onOpenUrl(site.url) },
                    shape = RoundedCornerShape(18.dp),
                    color = colors.surface.copy(alpha = visuals.dockAlpha),
                    border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.35f))
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 14.dp, horizontal = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(site.accent.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = site.label.first().toString(),
                                color = site.accent,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = site.label,
                            color = colors.onSurface,
                            fontSize = 12.sp,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        if (clipboardText.startsWith("http://", true) || clipboardText.startsWith("https://", true)) {
            Spacer(Modifier.height(18.dp))
            Surface(
                modifier = Modifier.clickable { onOpenUrl(clipboardText) },
                shape = RoundedCornerShape(16.dp),
                color = colors.surfaceVariant.copy(alpha = 0.7f),
                border = BorderStroke(1.dp, colors.primary.copy(alpha = 0.35f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentPaste,
                        contentDescription = null,
                        tint = colors.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = extractHostLabel(clipboardText),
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
private fun WolfMenuSheet(
    activeTab: BrowserTab,
    themeId: WolfThemeId,
    searchEngine: SearchEngine,
    updateState: UpdateState,
    onNewTab: (Boolean) -> Unit,
    onHome: () -> Unit,
    onToggleDesktop: () -> Unit,
    onSelectTheme: (WolfThemeId) -> Unit,
    onSelectSearchEngine: (SearchEngine) -> Unit,
    onCheckUpdates: () -> Unit,
    onDownloadUpdate: (ReleaseInfo) -> Unit,
    onInstallUpdate: (UpdateState.ReadyToInstall) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp)
            .padding(bottom = 26.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "Hizli Islemler",
            color = colors.onSurface,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MenuActionTile(Icons.Rounded.Add, "Yeni Sekme", Modifier.weight(1f)) { onNewTab(false) }
            MenuActionTile(Icons.Rounded.VisibilityOff, "Gizli", Modifier.weight(1f)) { onNewTab(true) }
            MenuActionTile(Icons.Rounded.Home, "Ana Sayfa", Modifier.weight(1f), onHome)
            MenuActionTile(
                icon = if (activeTab.desktopMode.value) Icons.Rounded.Smartphone else Icons.Rounded.Computer,
                label = if (activeTab.desktopMode.value) "Mobil" else "Masaustu",
                modifier = Modifier.weight(1f),
                onClick = onToggleDesktop
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Temalar",
                color = colors.onSurface,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(WolfThemeId.entries) { candidate ->
                    val selected = candidate == themeId
                    Surface(
                        modifier = Modifier
                            .width(126.dp)
                            .clickable { onSelectTheme(candidate) },
                        shape = RoundedCornerShape(16.dp),
                        color = candidate.previewBg,
                        border = BorderStroke(
                            width = if (selected) 2.dp else 1.dp,
                            color = if (selected) colors.primary else colors.outline.copy(alpha = 0.4f)
                        )
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(Modifier.size(16.dp).clip(CircleShape).background(candidate.previewAccent))
                                Box(Modifier.size(12.dp).clip(CircleShape).background(candidate.previewSurface))
                                if (selected) {
                                    Spacer(Modifier.weight(1f))
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = candidate.previewAccent,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = candidate.title,
                                color = if (candidate == WolfThemeId.DAYLIGHT) Color(0xFF1B1D20) else Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                            Text(
                                text = candidate.subtitle,
                                color = if (candidate == WolfThemeId.DAYLIGHT) Color(0xFF5D6168) else Color(0xFFA8B3C2),
                                fontSize = 10.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "Arama Motoru",
                color = colors.onSurface,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SearchEngine.entries.forEach { engine ->
                    FilterChip(
                        selected = engine == searchEngine,
                        onClick = { onSelectSearchEngine(engine) },
                        label = { Text(engine.label, fontSize = 12.sp) }
                    )
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(18.dp),
            color = colors.surfaceVariant.copy(alpha = 0.55f),
            border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.35f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.SystemUpdate,
                        contentDescription = null,
                        tint = colors.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Uygulama Guncellemesi",
                            color = colors.onSurface,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Mevcut surum: ${BuildConfig.VERSION_NAME}",
                            color = colors.onSurfaceVariant,
                            fontSize = 11.sp
                        )
                    }
                }

                when (updateState) {
                    UpdateState.Idle -> {
                        OutlinedButton(onClick = onCheckUpdates, modifier = Modifier.fillMaxWidth()) {
                            Text("Guncellemeleri Denetle")
                        }
                    }
                    UpdateState.Checking -> {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        Text("GitHub Releases kontrol ediliyor...", color = colors.onSurfaceVariant, fontSize = 12.sp)
                    }
                    is UpdateState.UpToDate -> {
                        Text("Uygulama guncel.", color = colors.primary, fontSize = 12.sp)
                        OutlinedButton(onClick = onCheckUpdates, modifier = Modifier.fillMaxWidth()) {
                            Text("Tekrar Denetle")
                        }
                    }
                    is UpdateState.Available -> {
                        Text(
                            text = "Yeni surum bulundu: ${updateState.info.tagName}",
                            color = colors.onSurface,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = updateState.info.notes,
                            color = colors.onSurfaceVariant,
                            fontSize = 11.sp,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                        Button(onClick = { onDownloadUpdate(updateState.info) }, modifier = Modifier.fillMaxWidth()) {
                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Indir ve Guncelle")
                        }
                    }
                    is UpdateState.Downloading -> {
                        if (updateState.progress >= 0) {
                            LinearProgressIndicator(
                                progress = { updateState.progress / 100f },
                                modifier = Modifier.fillMaxWidth()
                            )
                            Text("Indiriliyor: %${updateState.progress}", color = colors.onSurfaceVariant, fontSize = 12.sp)
                        } else {
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                            Text("Indiriliyor...", color = colors.onSurfaceVariant, fontSize = 12.sp)
                        }
                    }
                    is UpdateState.ReadyToInstall -> {
                        Button(onClick = { onInstallUpdate(updateState) }, modifier = Modifier.fillMaxWidth()) {
                            Text("Kurulumu Baslat")
                        }
                    }
                    is UpdateState.Error -> {
                        Text(updateState.message, color = colors.error, fontSize = 12.sp)
                        OutlinedButton(onClick = onCheckUpdates, modifier = Modifier.fillMaxWidth()) {
                            Text("Tekrar Dene")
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
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = colors.surfaceVariant.copy(alpha = 0.65f)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = colors.primary, modifier = Modifier.size(20.dp))
            Spacer(Modifier.height(6.dp))
            Text(text = label, color = colors.onSurface, fontSize = 11.sp, maxLines = 1)
        }
    }
}