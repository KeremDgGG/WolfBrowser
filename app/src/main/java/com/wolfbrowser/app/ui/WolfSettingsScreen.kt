package com.wolfbrowser.app.ui

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayDisabled
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wolfbrowser.app.BuildConfig
import com.wolfbrowser.app.browser.AppLinkResolver
import com.wolfbrowser.app.data.AppLanguage
import com.wolfbrowser.app.data.BookmarkEntry
import com.wolfbrowser.app.data.BookmarksStore
import com.wolfbrowser.app.data.DownloadMode
import com.wolfbrowser.app.data.QuickShortcut
import com.wolfbrowser.app.data.SearchEngine
import com.wolfbrowser.app.data.WolfStrings
import com.wolfbrowser.app.data.normalizeDomain
import com.wolfbrowser.app.theme.CustomThemeColors
import com.wolfbrowser.app.theme.LocalWolfVisuals
import com.wolfbrowser.app.theme.WolfThemeId
import com.wolfbrowser.app.update.ReleaseInfo
import com.wolfbrowser.app.update.UpdateState
import kotlin.math.roundToInt

private enum class SettingsCategory {
    GENERAL, APPEARANCE, BOOKMARKS, SEARCH_HOME, TABS_PERF, PRIVACY, DOWNLOADS_APPS, EXTENSIONS, ABOUT
}

@Composable
fun WolfSettingsScreen(
    s: WolfStrings,
    currentUrl: String,
    language: AppLanguage,
    themeId: WolfThemeId,
    customThemeColors: CustomThemeColors,
    onUpdateCustomTheme: (CustomThemeColors) -> Unit,
    bookmarks: List<BookmarkEntry>,
    onUpdateBookmarks: (List<BookmarkEntry>) -> Unit,
    onOpenBookmarkUrl: (String) -> Unit,
    fontSizePercent: Int,
    searchEngine: SearchEngine,
    shortcuts: List<QuickShortcut>,
    defaultDesktopMode: Boolean,
    javascriptEnabled: Boolean,
    strictTrackingMode: Boolean,
    onToggleStrictTracking: (Boolean) -> Unit,
    httpsOnlyMode: Boolean,
    onToggleHttpsOnly: (Boolean) -> Unit,
    doNotTrack: Boolean,
    onToggleDoNotTrack: (Boolean) -> Unit,
    clearOnExit: Boolean,
    onToggleClearOnExit: (Boolean) -> Unit,
    blockAutoplay: Boolean,
    onToggleBlockAutoplay: (Boolean) -> Unit,
    tabSleepMinutes: Int,
    onSelectTabSleep: (Int) -> Unit,
    downloadMode: DownloadMode,
    showAppLinkIcon: Boolean,
    securePrivateMode: Boolean,
    trackingProtection: Boolean,
    keepAliveDomains: Set<String>,
    installedExtensionCount: Int,
    updateState: UpdateState,
    onClose: () -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit,
    onSelectTheme: (WolfThemeId) -> Unit,
    onChangeFontSize: (Int) -> Unit,
    onSelectSearchEngine: (SearchEngine) -> Unit,
    onUpdateShortcuts: (List<QuickShortcut>) -> Unit,
    onToggleDefaultDesktop: (Boolean) -> Unit,
    onToggleJavascript: (Boolean) -> Unit,
    onSelectDownloadMode: (DownloadMode) -> Unit,
    onToggleShowAppLink: (Boolean) -> Unit,
    onToggleSecurePrivate: (Boolean) -> Unit,
    onToggleTrackingProtection: (Boolean) -> Unit,
    onUpdateKeepAliveDomains: (Set<String>) -> Unit,
    onClearBrowsingData: () -> Unit,
    onResetSettings: () -> Unit,
    onOpenExtensions: () -> Unit,
    onOpenFirefoxStore: () -> Unit,
    onCheckUpdates: () -> Unit,
    onDownloadUpdate: (ReleaseInfo) -> Unit,
    onInstallUpdate: (UpdateState.ReadyToInstall) -> Unit
) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    var selectedCategory by remember { mutableStateOf<SettingsCategory?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var infoBanner by remember { mutableStateOf<String?>(null) }
    var confirmReset by remember { mutableStateOf(false) }

    val importBookmarksLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching {
            val content = context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            val parsed = BookmarksStore.importFromContent(content)
            val (merged, addedCount) = BookmarksStore.merge(bookmarks, parsed)
            onUpdateBookmarks(merged)
            infoBanner = if (s.isTurkish) "$addedCount yeni yer imi içe aktarıldı (Toplam: ${merged.size})." else "Imported $addedCount bookmarks (Total: ${merged.size})."
        }.onFailure {
            infoBanner = if (s.isTurkish) "Yer imi dosyası okunamadı." else "Could not read bookmarks file."
        }
    }

    val exportHtmlLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/html")
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching {
            context.contentResolver.openOutputStream(uri)?.bufferedWriter(Charsets.UTF_8)?.use {
                it.write(BookmarksStore.exportNetscapeHtml(bookmarks))
            } ?: error("stream null")
            infoBanner = if (s.isTurkish) "Yer imleri HTML olarak dışa aktarıldı." else "Bookmarks exported as HTML."
        }.onFailure {
            infoBanner = if (s.isTurkish) "Yer imleri HTML olarak dışa aktarılamadı." else "Bookmarks could not be exported as HTML."
        }
    }

    val exportJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching {
            context.contentResolver.openOutputStream(uri)?.bufferedWriter(Charsets.UTF_8)?.use {
                it.write(BookmarksStore.exportJson(bookmarks))
            } ?: error("stream null")
            infoBanner = if (s.isTurkish) "Yer imleri JSON olarak dışa aktarıldı." else "Bookmarks exported as JSON."
        }.onFailure {
            infoBanner = if (s.isTurkish) "Yer imleri JSON olarak dışa aktarılamadı." else "Bookmarks could not be exported as JSON."
        }
    }

    BackHandler {
        when {
            searchQuery.isNotBlank() -> searchQuery = ""
            selectedCategory != null -> selectedCategory = null
            else -> onClose()
        }
    }

    val headerTitle = when (selectedCategory) {
        null -> s.settings
        SettingsCategory.GENERAL -> s.sectionGeneral
        SettingsCategory.APPEARANCE -> s.sectionAppearance
        SettingsCategory.BOOKMARKS -> s.sectionBookmarks
        SettingsCategory.SEARCH_HOME -> s.sectionSearchAndHome
        SettingsCategory.TABS_PERF -> s.sectionTabsAndPerf
        SettingsCategory.PRIVACY -> s.sectionPrivacy
        SettingsCategory.DOWNLOADS_APPS -> s.sectionDownloadsAndApps
        SettingsCategory.EXTENSIONS -> s.sectionExtensions
        SettingsCategory.ABOUT -> s.sectionAbout
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = colors.surface,
            border = BorderStroke(0.5.dp, colors.outline.copy(alpha = 0.25f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { if (selectedCategory != null) selectedCategory = null else onClose() }) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, s.back, tint = colors.onSurface)
                }
                Text(headerTitle, color = colors.onSurface, fontSize = 19.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            }
        }

        if (selectedCategory == null) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text(s.settingsSearchHint, fontSize = 13.sp) },
                leadingIcon = { Icon(Icons.Rounded.Search, null, modifier = Modifier.size(18.dp)) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Rounded.Close, s.clear, modifier = Modifier.size(16.dp))
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            )
        }

        if (!infoBanner.isNullOrBlank()) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                shape = RoundedCornerShape(12.dp),
                color = colors.primary.copy(alpha = 0.16f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(infoBanner!!, color = colors.onSurface, fontSize = 12.sp, modifier = Modifier.weight(1f))
                    IconButton(onClick = { infoBanner = null }, modifier = Modifier.size(24.dp)) {
                        Icon(Icons.Rounded.Close, s.close, modifier = Modifier.size(15.dp))
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val q = searchQuery.trim().lowercase()
            if (selectedCategory == null && q.isEmpty()) {
                val langSummary = when (language) {
                    AppLanguage.SYSTEM -> s.langSystem
                    AppLanguage.TR -> s.langTr
                    AppLanguage.EN -> s.langEn
                }
                SettingsCategoryCard(Icons.Rounded.Palette, s.sectionAppearance, "${themeId.title(s)} • %$fontSizePercent") {
                    selectedCategory = SettingsCategory.APPEARANCE
                }
                SettingsCategoryCard(
                    Icons.Rounded.Bookmark,
                    s.sectionBookmarks,
                    if (s.isTurkish) "${bookmarks.size} kayıt • Firefox / Chromium" else "${bookmarks.size} saved • Firefox / Chromium"
                ) {
                    selectedCategory = SettingsCategory.BOOKMARKS
                }
                SettingsCategoryCard(Icons.Rounded.Shield, s.sectionPrivacy, if (httpsOnlyMode) "HTTPS-Only • ${s.trackingTitle}" else s.trackingTitle) {
                    selectedCategory = SettingsCategory.PRIVACY
                }
                SettingsCategoryCard(Icons.Rounded.Speed, s.sectionTabsAndPerf, "${s.keepAliveTitle}: ${keepAliveDomains.size}") {
                    selectedCategory = SettingsCategory.TABS_PERF
                }
                SettingsCategoryCard(Icons.Rounded.Search, s.sectionSearchAndHome, "${searchEngine.label} • ${shortcuts.size}") {
                    selectedCategory = SettingsCategory.SEARCH_HOME
                }
                SettingsCategoryCard(Icons.Rounded.Download, s.sectionDownloadsAndApps, downloadMode.label(s)) {
                    selectedCategory = SettingsCategory.DOWNLOADS_APPS
                }
                SettingsCategoryCard(Icons.Rounded.Extension, s.sectionExtensions, "$installedExtensionCount") {
                    selectedCategory = SettingsCategory.EXTENSIONS
                }
                SettingsCategoryCard(Icons.Rounded.Language, s.sectionGeneral, langSummary) {
                    selectedCategory = SettingsCategory.GENERAL
                }
                SettingsCategoryCard(
                    icon = Icons.Rounded.Info,
                    title = s.sectionAbout,
                    subtitle = if (updateState is UpdateState.Available) "${s.newVersionReady}: ${updateState.info.tagName}" else "${s.versionPrefix} ${BuildConfig.VERSION_NAME}",
                    highlight = updateState is UpdateState.Available
                ) {
                    selectedCategory = SettingsCategory.ABOUT
                }
            } else {
                val show: (SettingsCategory, List<String>) -> Boolean = { cat, keywords ->
                    if (selectedCategory != null) selectedCategory == cat else keywords.any { it.lowercase().contains(q) }
                }

                if (show(SettingsCategory.APPEARANCE, listOf(s.sectionAppearance, s.themesLabel, "tema", "bozkurt", "ay-yıldız", "özel", "renk", "font"))) {
                    AppearanceSection(
                        s = s,
                        themeId = themeId,
                        customColors = customThemeColors,
                        fontSizePercent = fontSizePercent,
                        onSelectTheme = onSelectTheme,
                        onUpdateCustomTheme = onUpdateCustomTheme,
                        onChangeFontSize = onChangeFontSize
                    )
                }
                if (show(SettingsCategory.BOOKMARKS, listOf(s.sectionBookmarks, "yer imi", "bookmark", "firefox", "chrome", "brave", "yedek", "export", "import"))) {
                    BookmarksSection(
                        s = s,
                        currentUrl = currentUrl,
                        bookmarks = bookmarks,
                        onAddCurrent = {
                            if (currentUrl != "wolf://home") {
                                val (merged, added) = BookmarksStore.merge(
                                    bookmarks,
                                    listOf(BookmarkEntry(title = currentUrl, url = currentUrl))
                                )
                                onUpdateBookmarks(merged)
                                infoBanner = if (added > 0) {
                                    if (s.isTurkish) "Eklendi." else "Added."
                                } else {
                                    if (s.isTurkish) "Zaten kayıtlı." else "Already saved."
                                }
                            }
                        },
                        onOpenBookmark = onOpenBookmarkUrl,
                        onDeleteBookmark = { item -> onUpdateBookmarks(bookmarks.filterNot { it.id == item.id }) },
                        onImportClick = { importBookmarksLauncher.launch(arrayOf("text/html", "application/json", "*/*")) },
                        onExportHtmlClick = { exportHtmlLauncher.launch("wolf_bookmarks.html") },
                        onExportJsonClick = { exportJsonLauncher.launch("wolf_bookmarks.json") }
                    )
                }
                if (show(SettingsCategory.PRIVACY, listOf(s.sectionPrivacy, "https", "dnt", "izleyici", "gizlilik", "çıkış", "temizle"))) {
                    PrivacySection(
                        s = s,
                        securePrivateMode = securePrivateMode,
                        trackingProtection = trackingProtection,
                        strictTrackingMode = strictTrackingMode,
                        httpsOnlyMode = httpsOnlyMode,
                        doNotTrack = doNotTrack,
                        clearOnExit = clearOnExit,
                        onToggleSecurePrivate = onToggleSecurePrivate,
                        onToggleTrackingProtection = onToggleTrackingProtection,
                        onToggleStrictTracking = onToggleStrictTracking,
                        onToggleHttpsOnly = onToggleHttpsOnly,
                        onToggleDoNotTrack = onToggleDoNotTrack,
                        onToggleClearOnExit = onToggleClearOnExit,
                        onClearBrowsingData = {
                            onClearBrowsingData()
                            infoBanner = s.clearDataDone
                        }
                    )
                }
                if (show(SettingsCategory.TABS_PERF, listOf(s.sectionTabsAndPerf, "uyku", "autoplay", "masaüstü", "javascript", "erolabs"))) {
                    TabsAndPerfSection(
                        s = s,
                        currentUrl = currentUrl,
                        defaultDesktopMode = defaultDesktopMode,
                        javascriptEnabled = javascriptEnabled,
                        blockAutoplay = blockAutoplay,
                        tabSleepMinutes = tabSleepMinutes,
                        keepAliveDomains = keepAliveDomains,
                        onToggleDefaultDesktop = onToggleDefaultDesktop,
                        onToggleJavascript = onToggleJavascript,
                        onToggleBlockAutoplay = onToggleBlockAutoplay,
                        onSelectTabSleep = onSelectTabSleep,
                        onUpdateKeepAliveDomains = onUpdateKeepAliveDomains
                    )
                }
                if (show(SettingsCategory.SEARCH_HOME, listOf(s.sectionSearchAndHome, "arama", "google", "kısayol"))) {
                    SearchAndHomeSection(s, searchEngine, shortcuts, onSelectSearchEngine, onUpdateShortcuts)
                }
                if (show(SettingsCategory.DOWNLOADS_APPS, listOf(s.sectionDownloadsAndApps, "1dm", "adm", "youtube", "morphe", "indirme"))) {
                    DownloadsAndAppsSection(s, downloadMode, showAppLinkIcon, onSelectDownloadMode, onToggleShowAppLink)
                }
                if (show(SettingsCategory.EXTENSIONS, listOf(s.sectionExtensions, "eklenti", "firefox", "xpi"))) {
                    ExtensionsSection(s, installedExtensionCount, onOpenExtensions, onOpenFirefoxStore)
                }
                if (show(SettingsCategory.GENERAL, listOf(s.sectionGeneral, "dil", "sıfırla", "reset"))) {
                    GeneralSection(s, language, onSelectLanguage) { confirmReset = true }
                }
                if (show(SettingsCategory.ABOUT, listOf(s.sectionAbout, "sürüm", "güncelle"))) {
                    AboutSection(s, updateState, onCheckUpdates, onDownloadUpdate, onInstallUpdate)
                }
            }
            Spacer(Modifier.height(20.dp))
        }
    }

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = { Text(s.resetSettings) },
            confirmButton = {
                Button(onClick = {
                    confirmReset = false
                    onResetSettings()
                    infoBanner = s.resetSettingsDone
                }) { Text(s.resetSettings) }
            },
            dismissButton = { TextButton(onClick = { confirmReset = false }) { Text(s.cancel) } }
        )
    }
}

@Composable
private fun SettingsCategoryCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    highlight: Boolean = false,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, if (highlight) colors.primary.copy(alpha = 0.7f) else colors.outline.copy(alpha = 0.28f))
    ) {
        Row(modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier.size(38.dp).clip(RoundedCornerShape(11.dp)).background(colors.primary.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) { Icon(icon, null, tint = colors.primary, modifier = Modifier.size(20.dp)) }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, color = colors.onSurface, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                Text(subtitle, color = colors.onSurfaceVariant, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = colors.onSurfaceVariant)
        }
    }
}

@Composable
private fun SectionCard(title: String, content: @Composable () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.28f))
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(title, color = colors.primary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            content()
        }
    }
}

@Composable
private fun AppearanceSection(
    s: WolfStrings,
    themeId: WolfThemeId,
    customColors: CustomThemeColors,
    fontSizePercent: Int,
    onSelectTheme: (WolfThemeId) -> Unit,
    onUpdateCustomTheme: (CustomThemeColors) -> Unit,
    onChangeFontSize: (Int) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val visuals = LocalWolfVisuals.current
    val bgPalette = listOf(0xFF000000L, 0xFF071019L, 0xFF160609L, 0xFF0D0A14L, 0xFF121417L, 0xFFF6F4EFL)
    val accentPalette = listOf(0xFFE30A17L, 0xFF1DC4E8L, 0xFFD9B45AL, 0xFF00E5D4L, 0xFFB388FFL, 0xFF245A8EL, 0xFFFF6A00L)

    SectionCard(s.sectionAppearance) {
        Text(s.themesLabel, color = colors.onSurface, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(WolfThemeId.entries) { candidate ->
                val selected = candidate == themeId
                val borderTint = when {
                    selected && candidate == WolfThemeId.BOZKURT -> visuals.crimsonAccent
                    selected && candidate == WolfThemeId.AY_YILDIZ -> Color.White
                    selected -> colors.primary
                    else -> colors.outline.copy(alpha = 0.35f)
                }
                val bg = if (candidate == WolfThemeId.CUSTOM) Color(customColors.bgHex) else candidate.previewBg
                val acc = if (candidate == WolfThemeId.CUSTOM) Color(customColors.accentHex) else candidate.previewAccent
                Surface(
                    modifier = Modifier.width(142.dp).clickable { onSelectTheme(candidate) },
                    shape = RoundedCornerShape(16.dp),
                    color = bg,
                    border = BorderStroke(if (selected) 2.dp else 1.dp, borderTint)
                ) {
                    Column(modifier = Modifier.padding(11.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(16.dp).clip(CircleShape).background(acc))
                            if (candidate == WolfThemeId.BOZKURT) {
                                Box(Modifier.size(12.dp).clip(CircleShape).background(visuals.crimsonAccent))
                                Box(Modifier.size(10.dp).clip(CircleShape).background(visuals.goldAccent))
                            } else if (candidate == WolfThemeId.AY_YILDIZ) {
                                Box(Modifier.size(12.dp).clip(CircleShape).background(Color.White))
                            } else {
                                Box(Modifier.size(12.dp).clip(CircleShape).background(candidate.previewSurface))
                            }
                            if (selected) {
                                Spacer(Modifier.weight(1f))
                                Icon(Icons.Rounded.CheckCircle, null, tint = acc, modifier = Modifier.size(16.dp))
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(candidate.title(s), color = if (candidate == WolfThemeId.DAYLIGHT) Color(0xFF1B1D20) else Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                        Text(candidate.subtitle(s), color = if (candidate == WolfThemeId.DAYLIGHT) Color(0xFF5D6168) else Color(0xFFA8B3C2), fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }

        if (themeId == WolfThemeId.CUSTOM) {
            HorizontalDivider(color = colors.outline.copy(alpha = 0.22f))
            Text(if (s.isTurkish) "Tema Oluşturucu (Canlı)" else "Theme Builder (Live)", color = colors.onSurface, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Text(if (s.isTurkish) "Arka Plan" else "Background", color = colors.onSurfaceVariant, fontSize = 11.sp)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(bgPalette) { hex ->
                    ColorDot(Color(hex), customColors.bgHex == hex) {
                        val nextSurface = if (hex == 0xFFF6F4EFL) 0xFFFFFFFFL else 0xFF161E26L
                        val nextText = if (hex == 0xFFF6F4EFL) 0xFF1A1D21L else 0xFFF1F5F9L
                        onUpdateCustomTheme(customColors.copy(bgHex = hex, surfaceHex = nextSurface, textHex = nextText))
                    }
                }
            }
            Text(if (s.isTurkish) "Vurgu Rengi" else "Accent Color", color = colors.onSurfaceVariant, fontSize = 11.sp)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(accentPalette) { hex ->
                    ColorDot(Color(hex), customColors.accentHex == hex) {
                        onUpdateCustomTheme(customColors.copy(accentHex = hex))
                    }
                }
            }
        }

        HorizontalDivider(color = colors.outline.copy(alpha = 0.22f))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.TextFields, null, tint = colors.primary, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(s.fontSizeLabel, color = colors.onSurface, fontSize = 13.sp, modifier = Modifier.weight(1f))
            Text("%$fontSizePercent", color = colors.primary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }
        Slider(value = fontSizePercent.toFloat(), onValueChange = { onChangeFontSize((it / 5f).roundToInt() * 5) }, valueRange = 75f..150f, steps = 14)
    }
}

@Composable
private fun ColorDot(color: Color, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(color)
            .border(width = if (selected) 2.5.dp else 1.dp, color = if (selected) Color.White else Color.Gray.copy(alpha = 0.45f), shape = CircleShape)
            .clickable(onClick = onClick)
    )
}

@Composable
private fun BookmarksSection(
    s: WolfStrings,
    currentUrl: String,
    bookmarks: List<BookmarkEntry>,
    onAddCurrent: () -> Unit,
    onOpenBookmark: (String) -> Unit,
    onDeleteBookmark: (BookmarkEntry) -> Unit,
    onImportClick: () -> Unit,
    onExportHtmlClick: () -> Unit,
    onExportJsonClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    SectionCard(s.sectionBookmarks) {
        Text(
            if (s.isTurkish) "Firefox (HTML / JSON) ve Chrome / Brave / Edge (HTML / Bookmarks JSON) yedeklerini içe veya dışa aktarabilirsin."
            else "Import or export Firefox (HTML/JSON) and Chrome / Brave / Edge (HTML/JSON) bookmark backups.",
            color = colors.onSurfaceVariant,
            fontSize = 12.sp
        )
        if (currentUrl != "wolf://home") {
            Button(onClick = onAddCurrent, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Rounded.BookmarkAdd, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(8.dp))
                Text(if (s.isTurkish) "Açık siteyi yer imlerine ekle" else "Bookmark current site")
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(onClick = onImportClick, modifier = Modifier.weight(1f)) {
                Icon(Icons.Rounded.FileUpload, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (s.isTurkish) "İçe Aktar" else "Import", fontSize = 12.sp)
            }
            OutlinedButton(onClick = onExportHtmlClick, modifier = Modifier.weight(1f)) {
                Icon(Icons.Rounded.FileDownload, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("HTML", fontSize = 12.sp)
            }
            OutlinedButton(onClick = onExportJsonClick, modifier = Modifier.weight(1f)) {
                Icon(Icons.Rounded.FileDownload, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("JSON", fontSize = 12.sp)
            }
        }
        HorizontalDivider(color = colors.outline.copy(alpha = 0.22f))
        if (bookmarks.isEmpty()) {
            Text(if (s.isTurkish) "Henüz yer imi yok." else "No bookmarks yet.", color = colors.onSurfaceVariant, fontSize = 12.sp)
        } else {
            bookmarks.take(40).forEach { b ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = colors.surfaceVariant.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth().clickable { onOpenBookmark(b.url) }
                ) {
                    Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(b.title, color = colors.onSurface, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(b.url, color = colors.onSurfaceVariant, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        IconButton(onClick = { onDeleteBookmark(b) }, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Rounded.Close, s.remove, tint = colors.onSurfaceVariant, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
            if (bookmarks.size > 40) {
                Text(
                    text = if (s.isTurkish) "... ve ${bookmarks.size - 40} kayıt daha" else "... and ${bookmarks.size - 40} more",
                    color = colors.onSurfaceVariant,
                    fontSize = 11.sp
                )
            }
        }
    }
}

@Composable
private fun PrivacySection(
    s: WolfStrings,
    securePrivateMode: Boolean,
    trackingProtection: Boolean,
    strictTrackingMode: Boolean,
    httpsOnlyMode: Boolean,
    doNotTrack: Boolean,
    clearOnExit: Boolean,
    onToggleSecurePrivate: (Boolean) -> Unit,
    onToggleTrackingProtection: (Boolean) -> Unit,
    onToggleStrictTracking: (Boolean) -> Unit,
    onToggleHttpsOnly: (Boolean) -> Unit,
    onToggleDoNotTrack: (Boolean) -> Unit,
    onToggleClearOnExit: (Boolean) -> Unit,
    onClearBrowsingData: () -> Unit
) {
    SectionCard(s.sectionPrivacy) {
        SettingsSwitchRow(Icons.Rounded.Shield, s.trackingTitle, s.trackingDesc, trackingProtection, onToggleTrackingProtection)
        SettingsSwitchRow(Icons.Rounded.Shield, if (s.isTurkish) "Katı izleyici engelleme" else "Strict tracker blocking", if (s.isTurkish) "Brave/Firefox katı moduna benzer ek filtreleme" else "Extra strict filtering like Brave/Firefox", strictTrackingMode, onToggleStrictTracking)
        SettingsSwitchRow(Icons.Rounded.Security, if (s.isTurkish) "HTTPS-Only Modu" else "HTTPS-Only Mode", if (s.isTurkish) "Mümkün olduğunda şifreli bağlantı kullanır" else "Prefer encrypted connections whenever possible", httpsOnlyMode, onToggleHttpsOnly)
        SettingsSwitchRow(Icons.Rounded.Security, "Do Not Track (DNT)", if (s.isTurkish) "Sitelerden takip edilmeme isteği gönderir" else "Send Do Not Track header to websites", doNotTrack, onToggleDoNotTrack)
        SettingsSwitchRow(Icons.Rounded.Security, s.securePrivateTitle, s.securePrivateDesc, securePrivateMode, onToggleSecurePrivate)
        SettingsSwitchRow(Icons.Rounded.DeleteSweep, if (s.isTurkish) "Çıkışta verileri temizle" else "Clear data on exit", if (s.isTurkish) "Uygulama kapanınca çerez ve önbelleği siler" else "Deletes cookies and cache on close", clearOnExit, onToggleClearOnExit)
        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.22f))
        OutlinedButton(onClick = onClearBrowsingData, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Rounded.DeleteSweep, null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(s.clearDataTitle)
        }
    }
}

@Composable
private fun TabsAndPerfSection(
    s: WolfStrings,
    currentUrl: String,
    defaultDesktopMode: Boolean,
    javascriptEnabled: Boolean,
    blockAutoplay: Boolean,
    tabSleepMinutes: Int,
    keepAliveDomains: Set<String>,
    onToggleDefaultDesktop: (Boolean) -> Unit,
    onToggleJavascript: (Boolean) -> Unit,
    onToggleBlockAutoplay: (Boolean) -> Unit,
    onSelectTabSleep: (Int) -> Unit,
    onUpdateKeepAliveDomains: (Set<String>) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    var domainInput by remember { mutableStateOf("") }
    val currentDomain = remember(currentUrl) { if (currentUrl == "wolf://home") "" else normalizeDomain(currentUrl) }

    SectionCard(s.sectionTabsAndPerf) {
        SettingsSwitchRow(Icons.Rounded.Computer, s.defaultDesktopTitle, s.defaultDesktopDesc, defaultDesktopMode, onToggleDefaultDesktop)
        SettingsSwitchRow(Icons.Rounded.Code, s.javascriptTitle, s.javascriptDesc, javascriptEnabled, onToggleJavascript)
        SettingsSwitchRow(Icons.Rounded.PlayDisabled, if (s.isTurkish) "Otomatik oynatmayı engelle" else "Block autoplay", if (s.isTurkish) "Video/sesin kendiliğinden başlamasını sınırlar" else "Prevents automatic media playback", blockAutoplay, onToggleBlockAutoplay)
        HorizontalDivider(color = colors.outline.copy(alpha = 0.22f))
        Text(if (s.isTurkish) "Sekme Uyku Süresi" else "Tab Sleep Timeout", color = colors.onSurface, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val opts = listOf(
                0 to (if (s.isTurkish) "Kapalı" else "Off"),
                15 to (if (s.isTurkish) "15 dk" else "15m"),
                60 to (if (s.isTurkish) "1 sa" else "1h"),
                360 to (if (s.isTurkish) "6 sa" else "6h")
            )
            items(opts) { (mins, label) ->
                FilterChip(selected = tabSleepMinutes == mins, onClick = { onSelectTabSleep(mins) }, label = { Text(label, fontSize = 12.sp) })
            }
        }
        HorizontalDivider(color = colors.outline.copy(alpha = 0.22f))
        Text(s.keepAliveTitle, color = colors.onSurface, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        Text(s.keepAliveDesc, color = colors.onSurfaceVariant, fontSize = 12.sp)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = domainInput,
                onValueChange = { domainInput = it },
                placeholder = { Text(s.keepAliveHint, fontSize = 12.sp) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.None, autoCorrectEnabled = false, keyboardType = KeyboardType.Uri),
                modifier = Modifier.weight(1f)
            )
            Button(onClick = {
                val cleaned = normalizeDomain(domainInput)
                if (cleaned.isNotBlank()) { onUpdateKeepAliveDomains(keepAliveDomains + cleaned); domainInput = "" }
            }) { Text(s.add, fontSize = 12.sp) }
        }
        if (currentDomain.isNotBlank() && currentDomain !in keepAliveDomains) {
            TextButton(onClick = { onUpdateKeepAliveDomains(keepAliveDomains + currentDomain) }, contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp)) {
                Icon(Icons.Rounded.Bolt, null, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(4.dp))
                Text("${s.addCurrentSite}: $currentDomain", fontSize = 12.sp)
            }
        }
        keepAliveDomains.sorted().forEach { domain ->
            Surface(shape = RoundedCornerShape(12.dp), color = colors.surfaceVariant.copy(alpha = 0.55f)) {
                Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Bolt, null, tint = colors.primary, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(domain, color = colors.onSurface, fontSize = 13.sp, modifier = Modifier.weight(1f))
                    IconButton(onClick = { onUpdateKeepAliveDomains(keepAliveDomains - domain) }, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Rounded.Close, s.remove, tint = colors.onSurfaceVariant, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun GeneralSection(s: WolfStrings, language: AppLanguage, onSelectLanguage: (AppLanguage) -> Unit, onRequestReset: () -> Unit) {
    SectionCard(s.sectionGeneral) {
        Text(s.languageLabel, color = MaterialTheme.colorScheme.onSurface, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(listOf(AppLanguage.SYSTEM to s.langSystem, AppLanguage.TR to s.langTr, AppLanguage.EN to s.langEn)) { (code, label) ->
                FilterChip(selected = language == code, onClick = { onSelectLanguage(code) }, label = { Text(label, fontSize = 12.sp) })
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.22f))
        OutlinedButton(onClick = onRequestReset, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Rounded.RestartAlt, null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(8.dp))
            Text(s.resetSettings)
        }
    }
}

@Composable
private fun SearchAndHomeSection(s: WolfStrings, searchEngine: SearchEngine, shortcuts: List<QuickShortcut>, onSelectSearchEngine: (SearchEngine) -> Unit, onUpdateShortcuts: (List<QuickShortcut>) -> Unit) {
    val colors = MaterialTheme.colorScheme
    var nameInput by remember { mutableStateOf("") }
    var urlInput by remember { mutableStateOf("") }
    SectionCard(s.sectionSearchAndHome) {
        Text(s.searchEngineLabel, color = colors.onSurface, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(SearchEngine.entries) { engine ->
                FilterChip(selected = engine == searchEngine, onClick = { onSelectSearchEngine(engine) }, label = { Text(engine.label, fontSize = 12.sp) })
            }
        }
        HorizontalDivider(color = colors.outline.copy(alpha = 0.22f))
        Text(s.shortcutsLabel, color = colors.onSurface, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(value = nameInput, onValueChange = { nameInput = it }, placeholder = { Text(s.shortcutNameHint, fontSize = 12.sp) }, singleLine = true, modifier = Modifier.weight(0.4f))
            OutlinedTextField(value = urlInput, onValueChange = { urlInput = it }, placeholder = { Text(s.shortcutUrlHint, fontSize = 12.sp) }, singleLine = true, keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.None, autoCorrectEnabled = false, keyboardType = KeyboardType.Uri), modifier = Modifier.weight(0.6f))
        }
        Button(onClick = {
            val lbl = nameInput.trim()
            var url = urlInput.trim()
            if (lbl.isNotEmpty() && url.isNotEmpty()) {
                if (!url.startsWith("http://", true) && !url.startsWith("https://", true)) url = "https://$url"
                onUpdateShortcuts(shortcuts + QuickShortcut(lbl, url))
                nameInput = ""; urlInput = ""
            }
        }, enabled = nameInput.isNotBlank() && urlInput.isNotBlank(), modifier = Modifier.fillMaxWidth()) { Text(s.add) }
        shortcuts.forEach { item ->
            Surface(shape = RoundedCornerShape(12.dp), color = colors.surfaceVariant.copy(alpha = 0.5f)) {
                Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(item.label, color = colors.onSurface, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        Text(item.url, color = colors.onSurfaceVariant, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    IconButton(onClick = { onUpdateShortcuts(shortcuts - item) }, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Rounded.Close, s.remove, tint = colors.onSurfaceVariant, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun DownloadsAndAppsSection(s: WolfStrings, downloadMode: DownloadMode, showAppLinkIcon: Boolean, onSelectDownloadMode: (DownloadMode) -> Unit, onToggleShowAppLink: (Boolean) -> Unit) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    val probes = remember {
        listOf(
            "YouTube" to listOf("com.google.android.youtube"),
            "YouTube Morphe" to listOf("app.morphe.android.youtube"),
            "YouTube ReVanced" to listOf("app.revanced.android.youtube"),
            "YouTube RVX" to listOf("app.rvx.android.youtube"),
            "Pixiv" to listOf("jp.pxv.android"),
            "Reddit" to listOf("com.reddit.frontpage"),
            "GitHub" to listOf("com.github.android"),
            "1DM" to listOf("idm.internet.download.manager.plus", "idm.internet.download.manager", "idm.internet.download.manager.adm.lite"),
            "ADM" to listOf("com.dv.adm.pay", "com.dv.adm")
        )
    }
    SectionCard(s.sectionDownloadsAndApps) {
        Text(s.downloadManagerTitle, color = colors.onSurface, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(DownloadMode.entries) { mode ->
                FilterChip(selected = mode == downloadMode, onClick = { onSelectDownloadMode(mode) }, label = { Text(mode.label(s), fontSize = 12.sp) })
            }
        }
        SettingsSwitchRow(Icons.Rounded.Link, s.showAppLinkTitle, s.showAppLinkDesc, showAppLinkIcon, onToggleShowAppLink)
        HorizontalDivider(color = colors.outline.copy(alpha = 0.22f))
        Text(s.detectedAppsLabel, color = colors.onSurface, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        probes.forEach { (label, pkgs) ->
            val found = pkgs.any { AppLinkResolver.isPackageInstalled(context, it) }
            Row(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(label, color = colors.onSurface, fontSize = 12.sp, modifier = Modifier.weight(1f))
                Text(if (found) s.installedText else s.notInstalledText, color = if (found) colors.primary else colors.onSurfaceVariant, fontSize = 12.sp, fontWeight = if (found) FontWeight.SemiBold else FontWeight.Normal)
            }
        }
    }
}

@Composable
private fun ExtensionsSection(s: WolfStrings, installedCount: Int, onOpenExtensions: () -> Unit, onOpenFirefoxStore: () -> Unit) {
    SectionCard(s.sectionExtensions) {
        Text("${s.extensions}: $installedCount", color = MaterialTheme.colorScheme.onSurface, fontSize = 13.sp)
        Button(onClick = onOpenFirefoxStore, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Rounded.Storefront, null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(8.dp))
            Text(s.openFirefoxStore)
        }
        OutlinedButton(onClick = onOpenExtensions, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Rounded.Extension, null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(8.dp))
            Text(s.openExtensionsManager)
        }
    }
}

@Composable
private fun AboutSection(s: WolfStrings, updateState: UpdateState, onCheckUpdates: () -> Unit, onDownloadUpdate: (ReleaseInfo) -> Unit, onInstallUpdate: (UpdateState.ReadyToInstall) -> Unit) {
    val colors = MaterialTheme.colorScheme
    SectionCard(s.sectionAbout) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.SystemUpdate, null, tint = colors.primary, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(s.appUpdateTitle, color = colors.onSurface, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Text("${s.versionPrefix} ${BuildConfig.VERSION_NAME}", color = colors.onSurfaceVariant, fontSize = 12.sp)
            }
        }
        when (updateState) {
            UpdateState.Idle -> OutlinedButton(onClick = onCheckUpdates, modifier = Modifier.fillMaxWidth()) { Text(s.checkUpdates) }
            UpdateState.Checking -> { LinearProgressIndicator(modifier = Modifier.fillMaxWidth()); Text(s.checkingUpdates, color = colors.onSurfaceVariant, fontSize = 12.sp) }
            is UpdateState.UpToDate -> { Text(s.upToDate, color = colors.primary, fontSize = 12.sp); OutlinedButton(onClick = onCheckUpdates, modifier = Modifier.fillMaxWidth()) { Text(s.recheckUpdates) } }
            is UpdateState.Available -> { Text("${s.newVersionReady}: ${updateState.info.tagName}", color = colors.onSurface, fontSize = 12.sp, fontWeight = FontWeight.Medium); Text(updateState.info.notes, color = colors.onSurfaceVariant, fontSize = 11.sp, maxLines = 4, overflow = TextOverflow.Ellipsis); Button(onClick = { onDownloadUpdate(updateState.info) }, modifier = Modifier.fillMaxWidth()) { Text(s.downloadAndUpdate) } }
            is UpdateState.Downloading -> { if (updateState.progress >= 0) { LinearProgressIndicator(progress = { updateState.progress / 100f }, modifier = Modifier.fillMaxWidth()); Text("${s.downloadingPercent}: %${updateState.progress}", color = colors.onSurfaceVariant, fontSize = 12.sp) } else { LinearProgressIndicator(modifier = Modifier.fillMaxWidth()); Text(s.downloadingGeneric, color = colors.onSurfaceVariant, fontSize = 12.sp) } }
            is UpdateState.ReadyToInstall -> Button(onClick = { onInstallUpdate(updateState) }, modifier = Modifier.fillMaxWidth()) { Text(s.startInstall) }
            is UpdateState.Error -> { Text(updateState.message, color = colors.error, fontSize = 12.sp); OutlinedButton(onClick = onCheckUpdates, modifier = Modifier.fillMaxWidth()) { Text(s.retry) } }
        }
    }
}

@Composable
private fun SettingsSwitchRow(icon: ImageVector, title: String, subtitle: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    val colors = MaterialTheme.colorScheme
    Row(modifier = Modifier.fillMaxWidth().clickable { onCheckedChange(!checked) }.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = colors.primary, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = colors.onSurface, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            Text(subtitle, color = colors.onSurfaceVariant, fontSize = 11.sp)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
