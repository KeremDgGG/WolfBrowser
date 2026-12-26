package com.wolfbrowser.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Palette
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
import com.wolfbrowser.app.data.DownloadMode
import com.wolfbrowser.app.data.QuickShortcut
import com.wolfbrowser.app.data.SearchEngine
import com.wolfbrowser.app.data.WolfStrings
import com.wolfbrowser.app.data.normalizeDomain
import com.wolfbrowser.app.theme.LocalWolfVisuals
import com.wolfbrowser.app.theme.WolfThemeId
import com.wolfbrowser.app.update.ReleaseInfo
import com.wolfbrowser.app.update.UpdateState
import kotlin.math.roundToInt

private enum class SettingsCategory {
    GENERAL, APPEARANCE, SEARCH_HOME, TABS_PERF, PRIVACY, DOWNLOADS_APPS, EXTENSIONS, ABOUT
}

@Composable
fun WolfSettingsScreen(
    s: WolfStrings,
    currentUrl: String,
    language: AppLanguage,
    themeId: WolfThemeId,
    fontSizePercent: Int,
    searchEngine: SearchEngine,
    shortcuts: List<QuickShortcut>,
    defaultDesktopMode: Boolean,
    javascriptEnabled: Boolean,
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
    val colors = MaterialTheme.colorScheme
    var selectedCategory by remember { mutableStateOf<SettingsCategory?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var infoBanner by remember { mutableStateOf<String?>(null) }
    var confirmReset by remember { mutableStateOf(false) }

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
                IconButton(
                    onClick = {
                        if (selectedCategory != null) selectedCategory = null else onClose()
                    }
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, s.back, tint = colors.onSurface)
                }
                Text(
                    text = headerTitle,
                    color = colors.onSurface,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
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
                SettingsCategoryCard(Icons.Rounded.Language, s.sectionGeneral, langSummary) {
                    selectedCategory = SettingsCategory.GENERAL
                }
                SettingsCategoryCard(Icons.Rounded.Palette, s.sectionAppearance, "${themeId.title(s)} • %$fontSizePercent") {
                    selectedCategory = SettingsCategory.APPEARANCE
                }
                SettingsCategoryCard(Icons.Rounded.Search, s.sectionSearchAndHome, "${searchEngine.label} • ${shortcuts.size}") {
                    selectedCategory = SettingsCategory.SEARCH_HOME
                }
                SettingsCategoryCard(Icons.Rounded.Speed, s.sectionTabsAndPerf, "${s.keepAliveTitle}: ${keepAliveDomains.size}") {
                    selectedCategory = SettingsCategory.TABS_PERF
                }
                SettingsCategoryCard(Icons.Rounded.Shield, s.sectionPrivacy, if (trackingProtection) s.trackingTitle else s.clearDataTitle) {
                    selectedCategory = SettingsCategory.PRIVACY
                }
                SettingsCategoryCard(Icons.Rounded.Download, s.sectionDownloadsAndApps, downloadMode.label(s)) {
                    selectedCategory = SettingsCategory.DOWNLOADS_APPS
                }
                SettingsCategoryCard(Icons.Rounded.Extension, s.sectionExtensions, "$installedExtensionCount") {
                    selectedCategory = SettingsCategory.EXTENSIONS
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
                    if (selectedCategory != null) {
                        selectedCategory == cat
                    } else {
                        keywords.any { it.lowercase().contains(q) }
                    }
                }

                if (show(SettingsCategory.GENERAL, listOf(s.sectionGeneral, s.languageLabel, s.resetSettings, "dil", "language", "reset", "sıfırla"))) {
                    GeneralSection(
                        s = s,
                        language = language,
                        onSelectLanguage = onSelectLanguage,
                        onRequestReset = { confirmReset = true }
                    )
                }

                if (show(SettingsCategory.APPEARANCE, listOf(s.sectionAppearance, s.themesLabel, s.fontSizeLabel, "tema", "theme", "bozkurt", "yazı", "font"))) {
                    AppearanceSection(
                        s = s,
                        themeId = themeId,
                        fontSizePercent = fontSizePercent,
                        onSelectTheme = onSelectTheme,
                        onChangeFontSize = onChangeFontSize
                    )
                }

                if (show(SettingsCategory.SEARCH_HOME, listOf(s.sectionSearchAndHome, s.searchEngineLabel, s.shortcutsLabel, "google", "duckduckgo", "kısayol", "shortcut"))) {
                    SearchAndHomeSection(
                        s = s,
                        searchEngine = searchEngine,
                        shortcuts = shortcuts,
                        onSelectSearchEngine = onSelectSearchEngine,
                        onUpdateShortcuts = onUpdateShortcuts
                    )
                }

                if (show(SettingsCategory.TABS_PERF, listOf(s.sectionTabsAndPerf, s.defaultDesktopTitle, s.javascriptTitle, s.keepAliveTitle, "masaüstü", "desktop", "javascript", "erolabs"))) {
                    TabsAndPerfSection(
                        s = s,
                        currentUrl = currentUrl,
                        defaultDesktopMode = defaultDesktopMode,
                        javascriptEnabled = javascriptEnabled,
                        keepAliveDomains = keepAliveDomains,
                        onToggleDefaultDesktop = onToggleDefaultDesktop,
                        onToggleJavascript = onToggleJavascript,
                        onUpdateKeepAliveDomains = onUpdateKeepAliveDomains
                    )
                }

                if (show(SettingsCategory.PRIVACY, listOf(s.sectionPrivacy, s.securePrivateTitle, s.trackingTitle, s.clearDataTitle, "gizli", "private", "takipçi", "çerez"))) {
                    PrivacySection(
                        s = s,
                        securePrivateMode = securePrivateMode,
                        trackingProtection = trackingProtection,
                        onToggleSecurePrivate = onToggleSecurePrivate,
                        onToggleTrackingProtection = onToggleTrackingProtection,
                        onClearBrowsingData = {
                            onClearBrowsingData()
                            infoBanner = s.clearDataDone
                        }
                    )
                }

                if (show(SettingsCategory.DOWNLOADS_APPS, listOf(s.sectionDownloadsAndApps, s.downloadManagerTitle, s.showAppLinkTitle, "1dm", "adm", "youtube", "pixiv", "indirme"))) {
                    DownloadsAndAppsSection(
                        s = s,
                        downloadMode = downloadMode,
                        showAppLinkIcon = showAppLinkIcon,
                        onSelectDownloadMode = onSelectDownloadMode,
                        onToggleShowAppLink = onToggleShowAppLink
                    )
                }

                if (show(SettingsCategory.EXTENSIONS, listOf(s.sectionExtensions, s.openFirefoxStore, s.openExtensionsManager, "eklenti", "firefox", "ublock", "xpi"))) {
                    ExtensionsSection(
                        s = s,
                        installedCount = installedExtensionCount,
                        onOpenExtensions = onOpenExtensions,
                        onOpenFirefoxStore = onOpenFirefoxStore
                    )
                }

                if (show(SettingsCategory.ABOUT, listOf(s.sectionAbout, s.appUpdateTitle, s.checkUpdates, "sürüm", "version", "güncelle", "update"))) {
                    AboutSection(
                        s = s,
                        updateState = updateState,
                        onCheckUpdates = onCheckUpdates,
                        onDownloadUpdate = onDownloadUpdate,
                        onInstallUpdate = onInstallUpdate
                    )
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
                Button(
                    onClick = {
                        confirmReset = false
                        onResetSettings()
                        infoBanner = s.resetSettingsDone
                    }
                ) { Text(s.resetSettings) }
            },
            dismissButton = {
                TextButton(onClick = { confirmReset = false }) { Text(s.cancel) }
            }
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
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = colors.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (highlight) colors.primary.copy(alpha = 0.7f) else colors.outline.copy(alpha = 0.28f)
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(colors.primary.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, null, tint = colors.primary, modifier = Modifier.size(20.dp))
            }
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
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(title, color = colors.primary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            content()
        }
    }
}

@Composable
private fun GeneralSection(
    s: WolfStrings,
    language: AppLanguage,
    onSelectLanguage: (AppLanguage) -> Unit,
    onRequestReset: () -> Unit
) {
    SectionCard(s.sectionGeneral) {
        Text(s.languageLabel, color = MaterialTheme.colorScheme.onSurface, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val options = listOf(
                AppLanguage.SYSTEM to s.langSystem,
                AppLanguage.TR to s.langTr,
                AppLanguage.EN to s.langEn
            )
            items(options) { (code, label) ->
                FilterChip(
                    selected = language == code,
                    onClick = { onSelectLanguage(code) },
                    label = { Text(label, fontSize = 12.sp) }
                )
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
private fun AppearanceSection(
    s: WolfStrings,
    themeId: WolfThemeId,
    fontSizePercent: Int,
    onSelectTheme: (WolfThemeId) -> Unit,
    onChangeFontSize: (Int) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val visuals = LocalWolfVisuals.current
    SectionCard(s.sectionAppearance) {
        Text(s.themesLabel, color = colors.onSurface, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(WolfThemeId.entries) { candidate ->
                val selected = candidate == themeId
                val borderTint = when {
                    selected && candidate == WolfThemeId.BOZKURT -> visuals.goldAccent
                    selected -> colors.primary
                    else -> colors.outline.copy(alpha = 0.35f)
                }
                Surface(
                    modifier = Modifier
                        .width(142.dp)
                        .clickable { onSelectTheme(candidate) },
                    shape = RoundedCornerShape(16.dp),
                    color = candidate.previewBg,
                    border = BorderStroke(if (selected) 2.dp else 1.dp, borderTint)
                ) {
                    Column(modifier = Modifier.padding(11.dp)) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(Modifier.size(16.dp).clip(CircleShape).background(candidate.previewAccent))
                            if (candidate == WolfThemeId.BOZKURT) {
                                Box(Modifier.size(12.dp).clip(CircleShape).background(visuals.goldAccent))
                            } else {
                                Box(Modifier.size(12.dp).clip(CircleShape).background(candidate.previewSurface))
                            }
                            if (selected) {
                                Spacer(Modifier.weight(1f))
                                Icon(Icons.Rounded.CheckCircle, null, tint = candidate.previewAccent, modifier = Modifier.size(16.dp))
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = candidate.title(s),
                            color = if (candidate == WolfThemeId.DAYLIGHT) Color(0xFF1B1D20) else Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                        Text(
                            text = candidate.subtitle(s),
                            color = if (candidate == WolfThemeId.DAYLIGHT) Color(0xFF5D6168) else Color(0xFFA8B3C2),
                            fontSize = 10.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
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
        Slider(
            value = fontSizePercent.toFloat(),
            onValueChange = { onChangeFontSize((it / 5f).roundToInt() * 5) },
            valueRange = 75f..150f,
            steps = 14
        )
    }
}

@Composable
private fun SearchAndHomeSection(
    s: WolfStrings,
    searchEngine: SearchEngine,
    shortcuts: List<QuickShortcut>,
    onSelectSearchEngine: (SearchEngine) -> Unit,
    onUpdateShortcuts: (List<QuickShortcut>) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    var nameInput by remember { mutableStateOf("") }
    var urlInput by remember { mutableStateOf("") }

    SectionCard(s.sectionSearchAndHome) {
        Text(s.searchEngineLabel, color = colors.onSurface, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(SearchEngine.entries) { engine ->
                FilterChip(
                    selected = engine == searchEngine,
                    onClick = { onSelectSearchEngine(engine) },
                    label = { Text(engine.label, fontSize = 12.sp) }
                )
            }
        }
        HorizontalDivider(color = colors.outline.copy(alpha = 0.22f))
        Text(s.shortcutsLabel, color = colors.onSurface, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = nameInput,
                onValueChange = { nameInput = it },
                placeholder = { Text(s.shortcutNameHint, fontSize = 12.sp) },
                singleLine = true,
                modifier = Modifier.weight(0.4f)
            )
            OutlinedTextField(
                value = urlInput,
                onValueChange = { urlInput = it },
                placeholder = { Text(s.shortcutUrlHint, fontSize = 12.sp) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.None,
                    autoCorrectEnabled = false,
                    keyboardType = KeyboardType.Uri
                ),
                modifier = Modifier.weight(0.6f)
            )
        }
        Button(
            onClick = {
                val lbl = nameInput.trim()
                var url = urlInput.trim()
                if (lbl.isNotEmpty() && url.isNotEmpty()) {
                    if (!url.startsWith("http://", true) && !url.startsWith("https://", true)) {
                        url = "https://$url"
                    }
                    onUpdateShortcuts(shortcuts + QuickShortcut(lbl, url))
                    nameInput = ""
                    urlInput = ""
                }
            },
            enabled = nameInput.isNotBlank() && urlInput.isNotBlank(),
            modifier = Modifier.fillMaxWidth()
        ) { Text(s.add) }

        shortcuts.forEach { item ->
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = colors.surfaceVariant.copy(alpha = 0.5f)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(item.label, color = colors.onSurface, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        Text(item.url, color = colors.onSurfaceVariant, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    IconButton(
                        onClick = { onUpdateShortcuts(shortcuts - item) },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(Icons.Rounded.Close, s.remove, tint = colors.onSurfaceVariant, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun TabsAndPerfSection(
    s: WolfStrings,
    currentUrl: String,
    defaultDesktopMode: Boolean,
    javascriptEnabled: Boolean,
    keepAliveDomains: Set<String>,
    onToggleDefaultDesktop: (Boolean) -> Unit,
    onToggleJavascript: (Boolean) -> Unit,
    onUpdateKeepAliveDomains: (Set<String>) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    var domainInput by remember { mutableStateOf("") }
    val currentDomain = remember(currentUrl) {
        if (currentUrl == "wolf://home") "" else normalizeDomain(currentUrl)
    }

    SectionCard(s.sectionTabsAndPerf) {
        SettingsSwitchRow(Icons.Rounded.Computer, s.defaultDesktopTitle, s.defaultDesktopDesc, defaultDesktopMode, onToggleDefaultDesktop)
        SettingsSwitchRow(Icons.Rounded.Code, s.javascriptTitle, s.javascriptDesc, javascriptEnabled, onToggleJavascript)
        HorizontalDivider(color = colors.outline.copy(alpha = 0.22f))
        Text(s.keepAliveTitle, color = colors.onSurface, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        Text(s.keepAliveDesc, color = colors.onSurfaceVariant, fontSize = 12.sp)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = domainInput,
                onValueChange = { domainInput = it },
                placeholder = { Text(s.keepAliveHint, fontSize = 12.sp) },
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
                    val cleaned = normalizeDomain(domainInput)
                    if (cleaned.isNotBlank()) {
                        onUpdateKeepAliveDomains(keepAliveDomains + cleaned)
                        domainInput = ""
                    }
                }
            ) { Text(s.add, fontSize = 12.sp) }
        }
        if (currentDomain.isNotBlank() && currentDomain !in keepAliveDomains) {
            TextButton(
                onClick = { onUpdateKeepAliveDomains(keepAliveDomains + currentDomain) },
                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp)
            ) {
                Icon(Icons.Rounded.Bolt, null, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(4.dp))
                Text("${s.addCurrentSite}: $currentDomain", fontSize = 12.sp)
            }
        }
        keepAliveDomains.sorted().forEach { domain ->
            Surface(shape = RoundedCornerShape(12.dp), color = colors.surfaceVariant.copy(alpha = 0.55f)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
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
private fun PrivacySection(
    s: WolfStrings,
    securePrivateMode: Boolean,
    trackingProtection: Boolean,
    onToggleSecurePrivate: (Boolean) -> Unit,
    onToggleTrackingProtection: (Boolean) -> Unit,
    onClearBrowsingData: () -> Unit
) {
    SectionCard(s.sectionPrivacy) {
        SettingsSwitchRow(Icons.Rounded.Security, s.securePrivateTitle, s.securePrivateDesc, securePrivateMode, onToggleSecurePrivate)
        SettingsSwitchRow(Icons.Rounded.Shield, s.trackingTitle, s.trackingDesc, trackingProtection, onToggleTrackingProtection)
        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.22f))
        OutlinedButton(onClick = onClearBrowsingData, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Rounded.DeleteSweep, null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(s.clearDataTitle)
        }
    }
}

@Composable
private fun DownloadsAndAppsSection(
    s: WolfStrings,
    downloadMode: DownloadMode,
    showAppLinkIcon: Boolean,
    onSelectDownloadMode: (DownloadMode) -> Unit,
    onToggleShowAppLink: (Boolean) -> Unit
) {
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
                FilterChip(
                    selected = mode == downloadMode,
                    onClick = { onSelectDownloadMode(mode) },
                    label = { Text(mode.label(s), fontSize = 12.sp) }
                )
            }
        }
        SettingsSwitchRow(Icons.Rounded.Link, s.showAppLinkTitle, s.showAppLinkDesc, showAppLinkIcon, onToggleShowAppLink)
        HorizontalDivider(color = colors.outline.copy(alpha = 0.22f))
        Text(s.detectedAppsLabel, color = colors.onSurface, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        probes.forEach { (label, pkgs) ->
            val found = pkgs.any { AppLinkResolver.isPackageInstalled(context, it) }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(label, color = colors.onSurface, fontSize = 12.sp, modifier = Modifier.weight(1f))
                Text(
                    text = if (found) s.installedText else s.notInstalledText,
                    color = if (found) colors.primary else colors.onSurfaceVariant,
                    fontSize = 12.sp,
                    fontWeight = if (found) FontWeight.SemiBold else FontWeight.Normal
                )
            }
        }
    }
}

@Composable
private fun ExtensionsSection(
    s: WolfStrings,
    installedCount: Int,
    onOpenExtensions: () -> Unit,
    onOpenFirefoxStore: () -> Unit
) {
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
private fun AboutSection(
    s: WolfStrings,
    updateState: UpdateState,
    onCheckUpdates: () -> Unit,
    onDownloadUpdate: (ReleaseInfo) -> Unit,
    onInstallUpdate: (UpdateState.ReadyToInstall) -> Unit
) {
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
            UpdateState.Idle -> OutlinedButton(onClick = onCheckUpdates, modifier = Modifier.fillMaxWidth()) {
                Text(s.checkUpdates)
            }
            UpdateState.Checking -> {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                Text(s.checkingUpdates, color = colors.onSurfaceVariant, fontSize = 12.sp)
            }
            is UpdateState.UpToDate -> {
                Text(s.upToDate, color = colors.primary, fontSize = 12.sp)
                OutlinedButton(onClick = onCheckUpdates, modifier = Modifier.fillMaxWidth()) {
                    Text(s.recheckUpdates)
                }
            }
            is UpdateState.Available -> {
                Text("${s.newVersionReady}: ${updateState.info.tagName}", color = colors.onSurface, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                Text(updateState.info.notes, color = colors.onSurfaceVariant, fontSize = 11.sp, maxLines = 4, overflow = TextOverflow.Ellipsis)
                Button(onClick = { onDownloadUpdate(updateState.info) }, modifier = Modifier.fillMaxWidth()) {
                    Text(s.downloadAndUpdate)
                }
            }
            is UpdateState.Downloading -> {
                if (updateState.progress >= 0) {
                    LinearProgressIndicator(progress = { updateState.progress / 100f }, modifier = Modifier.fillMaxWidth())
                    Text("${s.downloadingPercent}: %${updateState.progress}", color = colors.onSurfaceVariant, fontSize = 12.sp)
                } else {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    Text(s.downloadingGeneric, color = colors.onSurfaceVariant, fontSize = 12.sp)
                }
            }
            is UpdateState.ReadyToInstall -> Button(onClick = { onInstallUpdate(updateState) }, modifier = Modifier.fillMaxWidth()) {
                Text(s.startInstall)
            }
            is UpdateState.Error -> {
                Text(updateState.message, color = colors.error, fontSize = 12.sp)
                OutlinedButton(onClick = onCheckUpdates, modifier = Modifier.fillMaxWidth()) {
                    Text(s.retry)
                }
            }
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = colors.primary, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = colors.onSurface, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            Text(subtitle, color = colors.onSurfaceVariant, fontSize = 11.sp)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
