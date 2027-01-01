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
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayDisabled
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import com.wolfbrowser.app.data.CustomSearchEngine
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
import java.util.Locale
import kotlin.math.roundToInt

private val TrSearchLocale: Locale = Locale.forLanguageTag("tr-TR")

private fun matchesSettingsSearch(keyword: String, query: String): Boolean =
    keyword.lowercase(TrSearchLocale).contains(query.lowercase(TrSearchLocale)) ||
        keyword.lowercase(Locale.ROOT).contains(query.lowercase(Locale.ROOT))

private enum class SettingsCategory {
    GENERAL, APPEARANCE, BOOKMARKS, SEARCH_HOME, TABS_PERF, PRIVACY, DOWNLOADS_APPS, EXTENSIONS, ABOUT
}

@Composable
fun WolfSettingsScreen(
    s: WolfStrings,
    currentUrl: String,
    currentTitle: String = "",
    externalBanner: String? = null,
    onClearExternalBanner: () -> Unit = {},
    language: AppLanguage,
    themeId: WolfThemeId,
    customThemeColors: CustomThemeColors,
    onUpdateCustomTheme: (CustomThemeColors) -> Unit,
    wallpaperUri: String = "",
    wallpaperPreset: String = "none",
    wallpaperDimPercent: Int = 45,
    wallpaperBlurDp: Int = 0,
    onPickWallpaper: () -> Unit = {},
    onClearWallpaper: () -> Unit = {},
    onSelectWallpaperPreset: (String) -> Unit = {},
    onChangeWallpaperDim: (Int) -> Unit = {},
    onChangeWallpaperBlur: (Int) -> Unit = {},
    bookmarks: List<BookmarkEntry>,
    onUpdateBookmarks: (List<BookmarkEntry>) -> Unit,
    onOpenBookmarkUrl: (String) -> Unit,
    fontSizePercent: Int,
    searchEngine: SearchEngine,
    customSearchEngines: List<CustomSearchEngine> = emptyList(),
    activeCustomSearchEngineId: String = "",
    onSelectCustomSearchEngine: (String) -> Unit = {},
    onUpdateCustomSearchEngines: (List<CustomSearchEngine>) -> Unit = {},
    shortcuts: List<QuickShortcut>,
    homeGridColumns: Int = 4,
    onSelectHomeGridColumns: (Int) -> Unit = {},
    showContinueCard: Boolean = true,
    onToggleShowContinueCard: (Boolean) -> Unit = {},
    toolbarPosition: String = "bottom",
    onSelectToolbarPosition: (String) -> Unit = {},
    showTabStrip: Boolean = true,
    onToggleShowTabStrip: (Boolean) -> Unit = {},
    tabStripIconsOnly: Boolean = false,
    onToggleTabStripIconsOnly: (Boolean) -> Unit = {},
    hideStatusBar: Boolean = false,
    onToggleHideStatusBar: (Boolean) -> Unit = {},
    swipeToolbarSwitchesTabs: Boolean = true,
    onToggleSwipeToolbarSwitchesTabs: (Boolean) -> Unit = {},
    pullToRefreshEnabled: Boolean = true,
    onTogglePullToRefresh: (Boolean) -> Unit = {},
    reverseSuggestions: Boolean = false,
    onToggleReverseSuggestions: (Boolean) -> Unit = {},
    doubleBackToExit: Boolean = false,
    onToggleDoubleBackToExit: (Boolean) -> Unit = {},
    defaultDesktopMode: Boolean,
    javascriptEnabled: Boolean,
    backgroundAudio: Boolean = false,
    onToggleBackgroundAudio: (Boolean) -> Unit = {},
    forceDarkWeb: Boolean = false,
    onToggleForceDarkWeb: (Boolean) -> Unit = {},
    nightFilterPercent: Int = 0,
    onChangeNightFilter: (Int) -> Unit = {},
    strictTrackingMode: Boolean,
    onToggleStrictTracking: (Boolean) -> Unit,
    httpsOnlyMode: Boolean,
    onToggleHttpsOnly: (Boolean) -> Unit,
    doNotTrack: Boolean,
    onToggleDoNotTrack: (Boolean) -> Unit,
    biometricPrivateLock: Boolean = false,
    onToggleBiometricPrivateLock: (Boolean) -> Unit = {},
    cookieBannerBlock: Boolean = false,
    onToggleCookieBannerBlock: (Boolean) -> Unit = {},
    thirdPartyCookies: Boolean = true,
    onToggleThirdPartyCookies: (Boolean) -> Unit = {},
    tabGroupsEnabled: Boolean = true,
    onToggleTabGroupsEnabled: (Boolean) -> Unit = {},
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
    onClearHistory: () -> Unit = {},
    onClearBrowsingData: () -> Unit,
    onExportFullBackup: () -> Unit = {},
    onImportFullBackup: () -> Unit = {},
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
            infoBanner = if (s.isTurkish) "$addedCount yeni yer imi içe aktarıldı. Toplam: ${merged.size}." else "Imported $addedCount bookmarks. Total: ${merged.size}."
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

        val activeBanner = externalBanner ?: infoBanner
        if (!activeBanner.isNullOrBlank()) {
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
                    Text(activeBanner, color = colors.onSurface, fontSize = 12.sp, modifier = Modifier.weight(1f))
                    IconButton(
                        onClick = {
                            if (externalBanner != null) onClearExternalBanner() else infoBanner = null
                        },
                        modifier = Modifier.size(24.dp)
                    ) {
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
            val q = searchQuery.trim()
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
                    if (selectedCategory != null) selectedCategory == cat else keywords.any { matchesSettingsSearch(it, q) }
                }

                if (show(SettingsCategory.APPEARANCE, listOf(s.sectionAppearance, s.themesLabel, "tema", "duvar", "wallpaper", "bozkurt", "ay-yıldız", "özel", "renk", "font", "karanlık", "gece"))) {
                    AppearanceSection(
                        s = s,
                        themeId = themeId,
                        customColors = customThemeColors,
                        fontSizePercent = fontSizePercent,
                        wallpaperUri = wallpaperUri,
                        wallpaperPreset = wallpaperPreset,
                        wallpaperDimPercent = wallpaperDimPercent,
                        wallpaperBlurDp = wallpaperBlurDp,
                        forceDarkWeb = forceDarkWeb,
                        nightFilterPercent = nightFilterPercent,
                        hideStatusBar = hideStatusBar,
                        onSelectTheme = onSelectTheme,
                        onUpdateCustomTheme = onUpdateCustomTheme,
                        onChangeFontSize = onChangeFontSize,
                        onPickWallpaper = onPickWallpaper,
                        onClearWallpaper = onClearWallpaper,
                        onSelectWallpaperPreset = onSelectWallpaperPreset,
                        onChangeWallpaperDim = onChangeWallpaperDim,
                        onChangeWallpaperBlur = onChangeWallpaperBlur,
                        onToggleForceDarkWeb = onToggleForceDarkWeb,
                        onChangeNightFilter = onChangeNightFilter,
                        onToggleHideStatusBar = onToggleHideStatusBar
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
                                    listOf(BookmarkEntry(title = currentTitle.ifBlank { currentUrl }, url = currentUrl))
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
                if (show(SettingsCategory.PRIVACY, listOf(s.sectionPrivacy, "https", "dnt", "izleyici", "gizlilik", "çerez", "cookie", "biyometrik", "geçmiş", "çıkış", "temizle"))) {
                    PrivacySection(
                        s = s,
                        securePrivateMode = securePrivateMode,
                        trackingProtection = trackingProtection,
                        strictTrackingMode = strictTrackingMode,
                        httpsOnlyMode = httpsOnlyMode,
                        doNotTrack = doNotTrack,
                        biometricPrivateLock = biometricPrivateLock,
                        cookieBannerBlock = cookieBannerBlock,
                        thirdPartyCookies = thirdPartyCookies,
                        clearOnExit = clearOnExit,
                        onToggleSecurePrivate = onToggleSecurePrivate,
                        onToggleTrackingProtection = onToggleTrackingProtection,
                        onToggleStrictTracking = onToggleStrictTracking,
                        onToggleHttpsOnly = onToggleHttpsOnly,
                        onToggleDoNotTrack = onToggleDoNotTrack,
                        onToggleBiometricPrivateLock = onToggleBiometricPrivateLock,
                        onToggleCookieBannerBlock = onToggleCookieBannerBlock,
                        onToggleThirdPartyCookies = onToggleThirdPartyCookies,
                        onToggleClearOnExit = onToggleClearOnExit,
                        onClearHistory = {
                            onClearHistory()
                            infoBanner = if (s.isTurkish) "Geçmiş temizlendi." else "History cleared."
                        },
                        onClearBrowsingData = {
                            onClearBrowsingData()
                            infoBanner = s.clearDataDone
                        }
                    )
                }
                if (show(SettingsCategory.TABS_PERF, listOf(s.sectionTabsAndPerf, "uyku", "autoplay", "masaüstü", "javascript", "grup", "sekme", "ses", "yenile", "erolabs"))) {
                    TabsAndPerfSection(
                        s = s,
                        currentUrl = currentUrl,
                        defaultDesktopMode = defaultDesktopMode,
                        javascriptEnabled = javascriptEnabled,
                        blockAutoplay = blockAutoplay,
                        backgroundAudio = backgroundAudio,
                        tabGroupsEnabled = tabGroupsEnabled,
                        pullToRefreshEnabled = pullToRefreshEnabled,
                        doubleBackToExit = doubleBackToExit,
                        tabSleepMinutes = tabSleepMinutes,
                        keepAliveDomains = keepAliveDomains,
                        onToggleDefaultDesktop = onToggleDefaultDesktop,
                        onToggleJavascript = onToggleJavascript,
                        onToggleBlockAutoplay = onToggleBlockAutoplay,
                        onToggleBackgroundAudio = onToggleBackgroundAudio,
                        onToggleTabGroupsEnabled = onToggleTabGroupsEnabled,
                        onTogglePullToRefresh = onTogglePullToRefresh,
                        onToggleDoubleBackToExit = onToggleDoubleBackToExit,
                        onSelectTabSleep = onSelectTabSleep,
                        onUpdateKeepAliveDomains = onUpdateKeepAliveDomains
                    )
                }
                if (show(SettingsCategory.SEARCH_HOME, listOf(s.sectionSearchAndHome, "arama", "google", "kısayol", "araç", "toolbar", "şerit", "kaydırma", "öneri", "ızgara"))) {
                    SearchAndHomeSection(
                        s = s,
                        searchEngine = searchEngine,
                        customEngineCount = customSearchEngines.size,
                        activeCustomSearchEngineId = activeCustomSearchEngineId,
                        shortcuts = shortcuts,
                        homeGridColumns = homeGridColumns,
                        showContinueCard = showContinueCard,
                        toolbarPosition = toolbarPosition,
                        showTabStrip = showTabStrip,
                        tabStripIconsOnly = tabStripIconsOnly,
                        swipeToolbarSwitchesTabs = swipeToolbarSwitchesTabs,
                        reverseSuggestions = reverseSuggestions,
                        onSelectSearchEngine = onSelectSearchEngine,
                        onClearCustomSearchEngine = { onSelectCustomSearchEngine("") },
                        onUpdateShortcuts = onUpdateShortcuts,
                        onSelectHomeGridColumns = onSelectHomeGridColumns,
                        onToggleShowContinueCard = onToggleShowContinueCard,
                        onSelectToolbarPosition = onSelectToolbarPosition,
                        onToggleShowTabStrip = onToggleShowTabStrip,
                        onToggleTabStripIconsOnly = onToggleTabStripIconsOnly,
                        onToggleSwipeToolbarSwitchesTabs = onToggleSwipeToolbarSwitchesTabs,
                        onToggleReverseSuggestions = onToggleReverseSuggestions
                    )
                }
                if (show(SettingsCategory.DOWNLOADS_APPS, listOf(s.sectionDownloadsAndApps, "1dm", "adm", "youtube", "morphe", "indirme"))) {
                    DownloadsAndAppsSection(s, downloadMode, showAppLinkIcon, onSelectDownloadMode, onToggleShowAppLink)
                }
                if (show(SettingsCategory.EXTENSIONS, listOf(s.sectionExtensions, "eklenti", "firefox", "xpi"))) {
                    ExtensionsSection(s, installedExtensionCount, onOpenExtensions, onOpenFirefoxStore)
                }
                if (show(SettingsCategory.GENERAL, listOf(s.sectionGeneral, "dil", "yedek", "backup", "sıfırla", "reset"))) {
                    GeneralSection(
                        s = s,
                        language = language,
                        onSelectLanguage = onSelectLanguage,
                        onExportFullBackup = onExportFullBackup,
                        onImportFullBackup = onImportFullBackup,
                        onRequestReset = { confirmReset = true }
                    )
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
    val palette = listOf(0xFF7C4DFF, 0xFF00897B, 0xFFE65100, 0xFF1E88E5, 0xFFD81B60, 0xFF43A047)
    val accent = androidx.compose.ui.graphics.Color(palette[Math.floorMod(icon.name.hashCode(), palette.size)])
    Surface(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(22.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, if (highlight) colors.primary.copy(alpha = 0.7f) else colors.outline.copy(alpha = 0.28f))
    ) {
        Row(modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier.size(46.dp).clip(RoundedCornerShape(15.dp)).background(
                    androidx.compose.ui.graphics.Brush.linearGradient(listOf(accent, accent.copy(alpha = 0.6f)))
                ),
                contentAlignment = Alignment.Center
            ) { Icon(icon, null, tint = androidx.compose.ui.graphics.Color.White, modifier = Modifier.size(24.dp)) }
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
private fun VerticalOptionRow(
    label: String,
    subtitle: String? = null,
    selected: Boolean,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = if (selected) colors.primary.copy(alpha = 0.16f) else colors.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(if (selected) 1.5.dp else 0.5.dp, if (selected) colors.primary else colors.outline.copy(alpha = 0.25f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(label, color = colors.onSurface, fontSize = 13.sp, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal)
                if (!subtitle.isNullOrBlank()) {
                    Text(subtitle, color = colors.onSurfaceVariant, fontSize = 11.sp)
                }
            }
            if (selected) {
                Icon(Icons.Rounded.CheckCircle, null, tint = colors.primary, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun AppearanceSection(
    s: WolfStrings,
    themeId: WolfThemeId,
    customColors: CustomThemeColors,
    fontSizePercent: Int,
    wallpaperUri: String,
    wallpaperPreset: String,
    wallpaperDimPercent: Int,
    wallpaperBlurDp: Int,
    forceDarkWeb: Boolean,
    nightFilterPercent: Int,
    hideStatusBar: Boolean,
    onSelectTheme: (WolfThemeId) -> Unit,
    onUpdateCustomTheme: (CustomThemeColors) -> Unit,
    onChangeFontSize: (Int) -> Unit,
    onPickWallpaper: () -> Unit,
    onClearWallpaper: () -> Unit,
    onSelectWallpaperPreset: (String) -> Unit,
    onChangeWallpaperDim: (Int) -> Unit,
    onChangeWallpaperBlur: (Int) -> Unit,
    onToggleForceDarkWeb: (Boolean) -> Unit,
    onChangeNightFilter: (Int) -> Unit,
    onToggleHideStatusBar: (Boolean) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val visuals = LocalWolfVisuals.current
    val bgPalette = listOf(0xFF000000L, 0xFF071019L, 0xFF160609L, 0xFF0D0A14L, 0xFF121417L, 0xFFF6F4EFL)
    val accentPalette = listOf(0xFFE30A17L, 0xFF1DC4E8L, 0xFFD9B45AL, 0xFF00E5D4L, 0xFFB388FFL, 0xFF245A8EL, 0xFFFF6A00L)
    val presets = listOf(
        "none" to (if (s.isTurkish) "Tema varsayılanı" else "Theme default"),
        "midnight" to (if (s.isTurkish) "Gece mavisi" else "Midnight"),
        "aurora" to "Aurora",
        "crimson" to (if (s.isTurkish) "Koyu kırmızı" else "Crimson"),
        "bozkurt" to "Bozkurt"
    )

    SectionCard(s.sectionAppearance) {
        Text(s.themesLabel, color = colors.onSurface, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            WolfThemeId.entries.forEach { candidate ->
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
                    modifier = Modifier.fillMaxWidth().clickable { onSelectTheme(candidate) },
                    shape = RoundedCornerShape(14.dp),
                    color = bg,
                    border = BorderStroke(if (selected) 2.dp else 1.dp, borderTint)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(Modifier.size(18.dp).clip(CircleShape).background(acc))
                        Spacer(Modifier.width(6.dp))
                        Box(
                            Modifier
                                .size(13.dp)
                                .clip(CircleShape)
                                .background(
                                    when (candidate) {
                                        WolfThemeId.BOZKURT -> visuals.crimsonAccent
                                        WolfThemeId.AY_YILDIZ -> Color.White
                                        else -> candidate.previewSurface
                                    }
                                )
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                candidate.title(s),
                                color = if (candidate == WolfThemeId.DAYLIGHT) Color(0xFF1B1D20) else Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                candidate.subtitle(s),
                                color = if (candidate == WolfThemeId.DAYLIGHT) Color(0xFF5D6168) else Color(0xFFA8B3C2),
                                fontSize = 11.sp
                            )
                        }
                        if (selected) {
                            Icon(Icons.Rounded.CheckCircle, null, tint = acc, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }

        if (themeId == WolfThemeId.CUSTOM) {
            HorizontalDivider(color = colors.outline.copy(alpha = 0.22f))
            Text(if (s.isTurkish) "Tema Oluşturucu" else "Theme Builder", color = colors.onSurface, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Text(if (s.isTurkish) "Arka Plan" else "Background", color = colors.onSurfaceVariant, fontSize = 11.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                bgPalette.forEach { hex ->
                    ColorDot(Color(hex), customColors.bgHex == hex) {
                        val nextSurface = if (hex == 0xFFF6F4EFL) 0xFFFFFFFFL else 0xFF161E26L
                        val nextText = if (hex == 0xFFF6F4EFL) 0xFF1A1D21L else 0xFFF1F5F9L
                        onUpdateCustomTheme(customColors.copy(bgHex = hex, surfaceHex = nextSurface, textHex = nextText))
                    }
                }
            }
            Text(if (s.isTurkish) "Vurgu Rengi" else "Accent Color", color = colors.onSurfaceVariant, fontSize = 11.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                accentPalette.forEach { hex ->
                    ColorDot(Color(hex), customColors.accentHex == hex) {
                        onUpdateCustomTheme(customColors.copy(accentHex = hex))
                    }
                }
            }
        }

        HorizontalDivider(color = colors.outline.copy(alpha = 0.22f))
        Text(if (s.isTurkish) "Ana Sayfa Duvar Kağıdı" else "Home Wallpaper", color = colors.onSurface, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Button(onClick = onPickWallpaper, modifier = Modifier.weight(1f)) {
                Text(if (s.isTurkish) "Görsel Seç" else "Pick Image", fontSize = 12.sp)
            }
            if (wallpaperUri.isNotBlank()) {
                OutlinedButton(onClick = onClearWallpaper, modifier = Modifier.weight(1f)) {
                    Text(if (s.isTurkish) "Kaldır" else "Clear", fontSize = 12.sp)
                }
            }
        }
        presets.forEach { (id, label) ->
            VerticalOptionRow(label = label, selected = wallpaperPreset == id) {
                onSelectWallpaperPreset(id)
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(if (s.isTurkish) "Karartma" else "Dim", color = colors.onSurface, fontSize = 12.sp, modifier = Modifier.weight(1f))
            Text("%$wallpaperDimPercent", color = colors.primary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
        Slider(value = wallpaperDimPercent.toFloat(), onValueChange = { onChangeWallpaperDim(it.roundToInt()) }, valueRange = 0f..90f)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(if (s.isTurkish) "Bulanıklık" else "Blur", color = colors.onSurface, fontSize = 12.sp, modifier = Modifier.weight(1f))
            Text("$wallpaperBlurDp dp", color = colors.primary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
        Slider(value = wallpaperBlurDp.toFloat(), onValueChange = { onChangeWallpaperBlur(it.roundToInt()) }, valueRange = 0f..25f)

        HorizontalDivider(color = colors.outline.copy(alpha = 0.22f))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.TextFields, null, tint = colors.primary, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(s.fontSizeLabel, color = colors.onSurface, fontSize = 13.sp, modifier = Modifier.weight(1f))
            Text("%$fontSizePercent", color = colors.primary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }
        Slider(value = fontSizePercent.toFloat(), onValueChange = { onChangeFontSize((it / 5f).roundToInt() * 5) }, valueRange = 75f..150f, steps = 14)

        HorizontalDivider(color = colors.outline.copy(alpha = 0.22f))
        SettingsSwitchRow(
            Icons.Rounded.Palette,
            if (s.isTurkish) "Siteleri karanlık moda zorla" else "Force dark web pages",
            if (s.isTurkish) "Açık renkli sitelere koyu tema uygular" else "Applies dark rendering to light websites",
            forceDarkWeb,
            onToggleForceDarkWeb
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(if (s.isTurkish) "Gece filtresi" else "Night filter", color = colors.onSurface, fontSize = 13.sp, modifier = Modifier.weight(1f))
            Text("%$nightFilterPercent", color = colors.primary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }
        Slider(value = nightFilterPercent.toFloat(), onValueChange = { onChangeNightFilter(it.roundToInt()) }, valueRange = 0f..60f)
        SettingsSwitchRow(
            Icons.Rounded.VisibilityOff,
            if (s.isTurkish) "Durum çubuğunu gizle" else "Hide status bar",
            if (s.isTurkish) "Daha geniş gezinme alanı sağlar" else "Gives more vertical browsing space",
            hideStatusBar,
            onToggleHideStatusBar
        )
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
            if (s.isTurkish) "Firefox ve Chromium tabanlı tarayıcıların HTML veya JSON yedeklerini içe ve dışa aktarabilirsin."
            else "Import or export Firefox and Chromium HTML or JSON bookmark backups.",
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
    biometricPrivateLock: Boolean,
    cookieBannerBlock: Boolean,
    thirdPartyCookies: Boolean,
    clearOnExit: Boolean,
    onToggleSecurePrivate: (Boolean) -> Unit,
    onToggleTrackingProtection: (Boolean) -> Unit,
    onToggleStrictTracking: (Boolean) -> Unit,
    onToggleHttpsOnly: (Boolean) -> Unit,
    onToggleDoNotTrack: (Boolean) -> Unit,
    onToggleBiometricPrivateLock: (Boolean) -> Unit,
    onToggleCookieBannerBlock: (Boolean) -> Unit,
    onToggleThirdPartyCookies: (Boolean) -> Unit,
    onToggleClearOnExit: (Boolean) -> Unit,
    onClearHistory: () -> Unit,
    onClearBrowsingData: () -> Unit
) {
    SectionCard(s.sectionPrivacy) {
        SettingsSwitchRow(Icons.Rounded.Shield, s.trackingTitle, s.trackingDesc, trackingProtection, onToggleTrackingProtection)
        SettingsSwitchRow(Icons.Rounded.Shield, if (s.isTurkish) "Katı izleyici engelleme" else "Strict tracker blocking", if (s.isTurkish) "Brave ve Firefox katı moduna benzer ek filtreleme" else "Extra strict filtering like Brave and Firefox", strictTrackingMode, onToggleStrictTracking)
        SettingsSwitchRow(Icons.Rounded.Shield, if (s.isTurkish) "Çerez uyarılarını engelle" else "Block cookie banners", if (s.isTurkish) "Uygun sitelerde çerez onay pencerelerini bastırır" else "Suppresses cookie consent banners where supported", cookieBannerBlock, onToggleCookieBannerBlock)
        SettingsSwitchRow(Icons.Rounded.Security, if (s.isTurkish) "Üçüncü taraf çerezler" else "Third-party cookies", if (s.isTurkish) "Kapatmak izleyicileri azaltır ama bazı oturumları bozabilir" else "Disabling reduces tracking but may break some logins", thirdPartyCookies, onToggleThirdPartyCookies)
        SettingsSwitchRow(Icons.Rounded.Security, if (s.isTurkish) "HTTPS-Only Modu" else "HTTPS-Only Mode", if (s.isTurkish) "Mümkün olduğunda şifreli bağlantı kullanır" else "Prefer encrypted connections whenever possible", httpsOnlyMode, onToggleHttpsOnly)
        SettingsSwitchRow(Icons.Rounded.Security, "Do Not Track", if (s.isTurkish) "Sitelerden takip edilmeme isteği gönderir" else "Send Do Not Track header to websites", doNotTrack, onToggleDoNotTrack)
        SettingsSwitchRow(Icons.Rounded.Security, s.securePrivateTitle, s.securePrivateDesc, securePrivateMode, onToggleSecurePrivate)
        SettingsSwitchRow(Icons.Rounded.Lock, if (s.isTurkish) "Gizli sekmelerde biyometrik kilit" else "Biometric lock for private tabs", if (s.isTurkish) "Gizli moda geçerken kimlik doğrulama ister" else "Requires authentication to enter private mode", biometricPrivateLock, onToggleBiometricPrivateLock)
        SettingsSwitchRow(Icons.Rounded.DeleteSweep, if (s.isTurkish) "Çıkışta verileri temizle" else "Clear data on exit", if (s.isTurkish) "Uygulama kapanınca çerez ve önbelleği siler" else "Deletes cookies and cache on close", clearOnExit, onToggleClearOnExit)
        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.22f))
        OutlinedButton(onClick = onClearHistory, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Rounded.DeleteSweep, null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(if (s.isTurkish) "Geçmişi temizle" else "Clear history")
        }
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
    backgroundAudio: Boolean,
    tabGroupsEnabled: Boolean,
    pullToRefreshEnabled: Boolean,
    doubleBackToExit: Boolean,
    tabSleepMinutes: Int,
    keepAliveDomains: Set<String>,
    onToggleDefaultDesktop: (Boolean) -> Unit,
    onToggleJavascript: (Boolean) -> Unit,
    onToggleBlockAutoplay: (Boolean) -> Unit,
    onToggleBackgroundAudio: (Boolean) -> Unit,
    onToggleTabGroupsEnabled: (Boolean) -> Unit,
    onTogglePullToRefresh: (Boolean) -> Unit,
    onToggleDoubleBackToExit: (Boolean) -> Unit,
    onSelectTabSleep: (Int) -> Unit,
    onUpdateKeepAliveDomains: (Set<String>) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    var domainInput by remember { mutableStateOf("") }
    val currentDomain = remember(currentUrl) { if (currentUrl == "wolf://home") "" else normalizeDomain(currentUrl) }

    SectionCard(s.sectionTabsAndPerf) {
        SettingsSwitchRow(Icons.Rounded.Computer, s.defaultDesktopTitle, s.defaultDesktopDesc, defaultDesktopMode, onToggleDefaultDesktop)
        SettingsSwitchRow(Icons.Rounded.Code, s.javascriptTitle, s.javascriptDesc, javascriptEnabled, onToggleJavascript)
        SettingsSwitchRow(Icons.Rounded.PlayDisabled, if (s.isTurkish) "Otomatik oynatmayı engelle" else "Block autoplay", if (s.isTurkish) "Video ve sesin kendiliğinden başlamasını sınırlar" else "Prevents automatic media playback", blockAutoplay, onToggleBlockAutoplay)
        SettingsSwitchRow(Icons.Rounded.Bolt, if (s.isTurkish) "Arka planda ses çalma" else "Background audio", if (s.isTurkish) "Ekran kapandığında veya sekme değişince medya devam eder" else "Keep media playing in the background", backgroundAudio, onToggleBackgroundAudio)
        SettingsSwitchRow(Icons.Rounded.Speed, if (s.isTurkish) "Sekme grupları" else "Tab groups", if (s.isTurkish) "Sekmeleri gruplayarak düzenlemeyi açar" else "Enable organizing tabs into groups", tabGroupsEnabled, onToggleTabGroupsEnabled)
        SettingsSwitchRow(Icons.Rounded.Refresh, if (s.isTurkish) "Aşağı çekip yenile" else "Pull to refresh", if (s.isTurkish) "Sayfayı yukarıdan çekerek yeniler" else "Refresh page by pulling down", pullToRefreshEnabled, onTogglePullToRefresh)
        SettingsSwitchRow(Icons.Rounded.Speed, if (s.isTurkish) "Çıkmak için çift geri" else "Double back to exit", if (s.isTurkish) "Yanlışlıkla uygulamadan çıkmayı önler" else "Prevents accidental exit on back press", doubleBackToExit, onToggleDoubleBackToExit)
        HorizontalDivider(color = colors.outline.copy(alpha = 0.22f))
        Text(if (s.isTurkish) "Sekme Uyku Süresi" else "Tab Sleep Timeout", color = colors.onSurface, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        val opts = listOf(
            0 to (if (s.isTurkish) "Kapalı" else "Off"),
            15 to (if (s.isTurkish) "15 dakika" else "15 minutes"),
            60 to (if (s.isTurkish) "1 saat" else "1 hour"),
            360 to (if (s.isTurkish) "6 saat" else "6 hours")
        )
        opts.forEach { (mins, label) ->
            VerticalOptionRow(label = label, selected = tabSleepMinutes == mins) {
                onSelectTabSleep(mins)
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
private fun GeneralSection(
    s: WolfStrings,
    language: AppLanguage,
    onSelectLanguage: (AppLanguage) -> Unit,
    onExportFullBackup: () -> Unit,
    onImportFullBackup: () -> Unit,
    onRequestReset: () -> Unit
) {
    SectionCard(s.sectionGeneral) {
        val settingsContext = androidx.compose.ui.platform.LocalContext.current
        OutlinedButton(
            onClick = {
                runCatching {
                    settingsContext.startActivity(
                        android.content.Intent(android.provider.Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS)
                    )
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(s.setDefaultBrowser)
        }
        WebAccessControls(s.isTurkish)
        Text(s.languageLabel, color = MaterialTheme.colorScheme.onSurface, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        listOf(AppLanguage.SYSTEM to s.langSystem, AppLanguage.TR to s.langTr, AppLanguage.EN to s.langEn).forEach { (code, label) ->
            VerticalOptionRow(label = label, selected = language == code) {
                onSelectLanguage(code)
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.22f))
        Text(if (s.isTurkish) "Tam Yedekleme" else "Full Backup", color = MaterialTheme.colorScheme.onSurface, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(onClick = onExportFullBackup, modifier = Modifier.weight(1f)) {
                Icon(Icons.Rounded.FileDownload, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (s.isTurkish) "Dışa Aktar" else "Export", fontSize = 12.sp)
            }
            OutlinedButton(onClick = onImportFullBackup, modifier = Modifier.weight(1f)) {
                Icon(Icons.Rounded.FileUpload, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (s.isTurkish) "İçe Aktar" else "Import", fontSize = 12.sp)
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
private fun SearchAndHomeSection(
    s: WolfStrings,
    searchEngine: SearchEngine,
    customEngineCount: Int,
    activeCustomSearchEngineId: String,
    shortcuts: List<QuickShortcut>,
    homeGridColumns: Int,
    showContinueCard: Boolean,
    toolbarPosition: String,
    showTabStrip: Boolean,
    tabStripIconsOnly: Boolean,
    swipeToolbarSwitchesTabs: Boolean,
    reverseSuggestions: Boolean,
    onSelectSearchEngine: (SearchEngine) -> Unit,
    onClearCustomSearchEngine: () -> Unit,
    onUpdateShortcuts: (List<QuickShortcut>) -> Unit,
    onSelectHomeGridColumns: (Int) -> Unit,
    onToggleShowContinueCard: (Boolean) -> Unit,
    onSelectToolbarPosition: (String) -> Unit,
    onToggleShowTabStrip: (Boolean) -> Unit,
    onToggleTabStripIconsOnly: (Boolean) -> Unit,
    onToggleSwipeToolbarSwitchesTabs: (Boolean) -> Unit,
    onToggleReverseSuggestions: (Boolean) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    var nameInput by remember { mutableStateOf("") }
    var urlInput by remember { mutableStateOf("") }
    SectionCard(s.sectionSearchAndHome) {
        Text(s.searchEngineLabel, color = colors.onSurface, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        SearchEngine.entries.forEach { engine ->
            VerticalOptionRow(
                label = engine.label,
                selected = engine == searchEngine && activeCustomSearchEngineId.isBlank()
            ) {
                if (activeCustomSearchEngineId.isNotBlank()) onClearCustomSearchEngine()
                onSelectSearchEngine(engine)
            }
        }
        if (customEngineCount > 0 || activeCustomSearchEngineId.isNotBlank()) {
            Text(
                if (s.isTurkish) "Kayıtlı özel arama motoru sayısı: $customEngineCount."
                else "Custom search engines saved: $customEngineCount.",
                color = colors.onSurfaceVariant,
                fontSize = 11.sp
            )
            if (activeCustomSearchEngineId.isNotBlank()) {
                OutlinedButton(onClick = onClearCustomSearchEngine, modifier = Modifier.fillMaxWidth()) {
                    Text(if (s.isTurkish) "Varsayılan arama motoruna dön" else "Use built-in search engine")
                }
            }
        }

        HorizontalDivider(color = colors.outline.copy(alpha = 0.22f))
        Text(if (s.isTurkish) "Araç Çubuğu Konumu" else "Toolbar Position", color = colors.onSurface, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        VerticalOptionRow(if (s.isTurkish) "Alt kısım" else "Bottom", selected = !toolbarPosition.equals("top", true)) {
            onSelectToolbarPosition("bottom")
        }
        VerticalOptionRow(if (s.isTurkish) "Üst kısım" else "Top", selected = toolbarPosition.equals("top", true)) {
            onSelectToolbarPosition("top")
        }
        SettingsSwitchRow(Icons.Rounded.Speed, if (s.isTurkish) "Sekme şeridini göster" else "Show tab strip", if (s.isTurkish) "Araç çubuğunda hızlı sekme şeridi" else "Show quick tab strip in toolbar", showTabStrip, onToggleShowTabStrip)
        SettingsSwitchRow(Icons.Rounded.Speed, if (s.isTurkish) "Şeritte sadece simge" else "Icons only in tab strip", if (s.isTurkish) "Başlık yerine kompakt simgeler gösterir" else "Show compact icons instead of titles", tabStripIconsOnly, onToggleTabStripIconsOnly)
        SettingsSwitchRow(Icons.Rounded.Search, if (s.isTurkish) "Adres çubuğunda kaydırarak sekme değiştir" else "Swipe toolbar to switch tabs", if (s.isTurkish) "Yatay kaydırmayla önceki veya sonraki sekmeye geçer" else "Swipe horizontally on address bar to change tabs", swipeToolbarSwitchesTabs, onToggleSwipeToolbarSwitchesTabs)
        SettingsSwitchRow(Icons.Rounded.Search, if (s.isTurkish) "Önerileri ters sırala" else "Reverse suggestions", if (s.isTurkish) "Pano önerisini adres çubuğunun altına taşır" else "Places clipboard suggestion below address bar", reverseSuggestions, onToggleReverseSuggestions)

        HorizontalDivider(color = colors.outline.copy(alpha = 0.22f))
        Text(if (s.isTurkish) "Ana Sayfa Kısayol Sütunları" else "Home Grid Columns", color = colors.onSurface, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        listOf(3, 4, 5).forEach { col ->
            VerticalOptionRow(if (s.isTurkish) "$col sütun" else "$col columns", selected = homeGridColumns == col) {
                onSelectHomeGridColumns(col)
            }
        }
        SettingsSwitchRow(Icons.Rounded.Search, if (s.isTurkish) "Devam et ve pano kartı" else "Show continue card", if (s.isTurkish) "Ana sayfada kopyalanan bağlantı kartını gösterir" else "Show clipboard link card on home page", showContinueCard, onToggleShowContinueCard)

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
        DownloadFolderControl(s.isTurkish)
        Text(s.downloadManagerTitle, color = colors.onSurface, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        DownloadMode.entries.forEach { mode ->
            VerticalOptionRow(label = mode.label(s), selected = mode == downloadMode) {
                onSelectDownloadMode(mode)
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