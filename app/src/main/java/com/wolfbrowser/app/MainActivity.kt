package com.wolfbrowser.app

import android.app.KeyguardManager
import android.content.Context
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.CancellationSignal
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.wolfbrowser.app.browser.BrowserTab
import com.wolfbrowser.app.browser.DownloadHelper
import com.wolfbrowser.app.browser.ExtensionManager
import com.wolfbrowser.app.browser.FaviconManager
import com.wolfbrowser.app.browser.TabPreviewStore
import com.wolfbrowser.app.data.BackupManager
import com.wolfbrowser.app.data.BookmarkEntry
import com.wolfbrowser.app.data.BookmarksStore
import com.wolfbrowser.app.data.ClosedTabEntry
import com.wolfbrowser.app.data.CustomSearchEngine
import com.wolfbrowser.app.data.HistoryEntry
import com.wolfbrowser.app.data.HistoryStore
import com.wolfbrowser.app.data.PreferencesStore
import com.wolfbrowser.app.data.RecentlyClosedStore
import com.wolfbrowser.app.data.SavedTabState
import com.wolfbrowser.app.data.SitePermissionOverride
import com.wolfbrowser.app.data.SiteSettingsStore
import com.wolfbrowser.app.data.TabGroup
import com.wolfbrowser.app.data.TabGroupStore
import com.wolfbrowser.app.data.VisitCounterStore
import com.wolfbrowser.app.data.WolfStrings
import com.wolfbrowser.app.data.isUrlKeepAlive
import com.wolfbrowser.app.data.normalizeDomain
import com.wolfbrowser.app.data.resolveWolfStrings
import com.wolfbrowser.app.theme.WolfTheme
import com.wolfbrowser.app.theme.WolfThemeId
import com.wolfbrowser.app.ui.WolfBrowserScreen
import com.wolfbrowser.app.ui.WolfSettingsScreen
import com.wolfbrowser.app.update.AppUpdater
import com.wolfbrowser.app.update.UpdateState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.mozilla.geckoview.GeckoRuntime
import org.mozilla.geckoview.GeckoSession
import org.mozilla.geckoview.GeckoSessionSettings
import org.mozilla.geckoview.StorageController
import java.io.File
import java.io.FileOutputStream

class MainActivity : ComponentActivity() {
    private lateinit var runtime: GeckoRuntime
    private lateinit var prefs: PreferencesStore
    private lateinit var downloadHelper: DownloadHelper
    private val tabsRef = mutableListOf<BrowserTab>()
    private var extensionManagerRef: ExtensionManager? = null
    private var pendingAuthSuccess: (() -> Unit)? = null
    private val systemBridge = com.wolfbrowser.app.browser.SystemBridge(this)
    private val externalUrl = androidx.compose.runtime.mutableStateOf<String?>(null)

    private fun readExternalUrl(intent: android.content.Intent?): String? {
        if (intent == null) return null
        if (intent.flags and android.content.Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0) return null
        val raw = when (intent.action) {
            android.content.Intent.ACTION_VIEW -> intent.dataString
            android.content.Intent.ACTION_SEND -> intent.getStringExtra(android.content.Intent.EXTRA_TEXT)
                ?.let { Regex("https?://\\S+", RegexOption.IGNORE_CASE).find(it)?.value }
            else -> null
        }
        return raw?.takeIf { it.startsWith("http://", true) || it.startsWith("https://", true) }
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        readExternalUrl(intent)?.let { externalUrl.value = it }
    }

    @Volatile
    private lateinit var activeStrings: WolfStrings

    private val legacyCredentialLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val action = pendingAuthSuccess
        pendingAuthSuccess = null
        if (result.resultCode == RESULT_OK) {
            action?.invoke()
        }
    }

    private fun requestPrivateUnlock(title: String, onUnlocked: () -> Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val bm = getSystemService(Context.BIOMETRIC_SERVICE) as? BiometricManager
            val authenticators = BiometricManager.Authenticators.BIOMETRIC_WEAK or
                BiometricManager.Authenticators.DEVICE_CREDENTIAL
            if (bm == null || bm.canAuthenticate(authenticators) != BiometricManager.BIOMETRIC_SUCCESS) {
                onUnlocked()
                return
            }
            runCatching {
                val prompt = BiometricPrompt.Builder(this)
                    .setTitle(title)
                    .setAllowedAuthenticators(authenticators)
                    .build()
                prompt.authenticate(
                    CancellationSignal(),
                    ContextCompat.getMainExecutor(this),
                    object : BiometricPrompt.AuthenticationCallback() {
                        override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult?) {
                            onUnlocked()
                        }
                    }
                )
            }.onFailure { onUnlocked() }
        } else {
            val km = getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
            if (km == null || !km.isDeviceSecure) {
                onUnlocked()
                return
            }
            @Suppress("DEPRECATION")
            val intent = km.createConfirmDeviceCredentialIntent(title, null)
            if (intent == null) {
                onUnlocked()
                return
            }
            pendingAuthSuccess = onUnlocked
            legacyCredentialLauncher.launch(intent)
        }
    }

    private fun applyExtraRuntimePrefs() {
        runCatching {
            val settings = runtime.settings
            val rClass = Class.forName("org.mozilla.geckoview.GeckoRuntimeSettings")
            val darkConst = rClass.getField("COLOR_SCHEME_DARK").getInt(null)
            val systemConst = rClass.getField("COLOR_SCHEME_SYSTEM").getInt(null)
            settings.javaClass
                .getMethod("setPreferredColorScheme", Int::class.javaPrimitiveType)
                .invoke(settings, if (prefs.forceDarkWeb) darkConst else systemConst)
        }
        runCatching {
            val cb = runtime.settings.javaClass.getMethod("getContentBlocking").invoke(runtime.settings) ?: return@runCatching
            val behaviorClass = Class.forName("org.mozilla.geckoview.ContentBlocking\$CookieBehavior")
            val targetField = when {
                !prefs.thirdPartyCookies -> "ACCEPT_FIRST_PARTY"
                prefs.strictTrackingMode -> "ACCEPT_NON_TRACKERS"
                else -> "ACCEPT_ALL"
            }
            val code = behaviorClass.getField(targetField).getInt(null)
            cb.javaClass.getMethod("setCookieBehavior", Int::class.javaPrimitiveType).invoke(cb, code)
        }
        runCatching {
            val cb = runtime.settings.javaClass.getMethod("getContentBlocking").invoke(runtime.settings) ?: return@runCatching
            val modeClass = Class.forName("org.mozilla.geckoview.ContentBlocking\$CBCookieBannerMode")
            val fieldName = if (prefs.cookieBannerBlock) "COOKIE_BANNER_MODE_REJECT" else "COOKIE_BANNER_MODE_DISABLED"
            val code = modeClass.getField(fieldName).getInt(null)
            cb.javaClass.getMethod("setCookieBannerMode", Int::class.javaPrimitiveType).invoke(cb, code)
        }
    }

    private fun copyWallpaperToInternal(uri: Uri): String? = runCatching {
        val outFile = File(filesDir, "wolf_home_wallpaper.img")
        contentResolver.openInputStream(uri)?.use { inp ->
            FileOutputStream(outFile).use { out ->
                inp.copyTo(out, bufferSize = 32 * 1024)
            }
        } ?: return null
        outFile.absolutePath
    }.getOrNull()

    private fun deleteInternalWallpaper(path: String) {
        if (path.isNotBlank() && path.startsWith(filesDir.absolutePath)) {
            runCatching { File(path).delete() }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        com.wolfbrowser.app.browser.SystemBridge.current = systemBridge
        enableEdgeToEdge()

        runtime = WolfApp.getRuntime(this)
        prefs = PreferencesStore(this)
        activeStrings = resolveWolfStrings(prefs.language)
        downloadHelper = DownloadHelper(this) { activeStrings }
        applyExtraRuntimePrefs()
        if (savedInstanceState == null) externalUrl.value = readExternalUrl(intent)

        setContent {
            val scope = rememberCoroutineScope()
            var language by remember { mutableStateOf(prefs.language) }
            val s = remember(language) {
                resolveWolfStrings(language).also { activeStrings = it }
            }

            var themeId by remember { mutableStateOf(WolfThemeId.fromId(prefs.themeId)) }
            var customThemeColors by remember { mutableStateOf(prefs.loadCustomTheme()) }
            var wallpaperUri by remember { mutableStateOf(prefs.wallpaperUri) }
            var wallpaperPreset by remember { mutableStateOf(prefs.wallpaperPreset) }
            var wallpaperDimPercent by remember { mutableIntStateOf(prefs.wallpaperDimPercent) }
            var wallpaperBlurDp by remember { mutableIntStateOf(prefs.wallpaperBlurDp) }
            var homeGridColumns by remember { mutableIntStateOf(prefs.homeGridColumns) }
            var showContinueCard by remember { mutableStateOf(prefs.showContinueCard) }
            var showShortcutsExpanded by remember { mutableStateOf(prefs.showShortcutsExpanded) }
            var toolbarPosition by remember { mutableStateOf(prefs.toolbarPosition) }
            var showTabStrip by remember { mutableStateOf(prefs.showTabStrip) }
            var tabStripIconsOnly by remember { mutableStateOf(prefs.tabStripIconsOnly) }
            var hideStatusBar by remember { mutableStateOf(prefs.hideStatusBar) }
            var swipeToolbarSwitchesTabs by remember { mutableStateOf(prefs.swipeToolbarSwitchesTabs) }
            var pullToRefreshEnabled by remember { mutableStateOf(prefs.pullToRefreshEnabled) }
            var reverseSuggestions by remember { mutableStateOf(prefs.reverseSuggestions) }
            var doubleBackToExit by remember { mutableStateOf(prefs.doubleBackToExit) }
            var backgroundAudio by remember { mutableStateOf(prefs.backgroundAudio) }
            var forceDarkWeb by remember { mutableStateOf(prefs.forceDarkWeb) }
            var nightFilterPercent by remember { mutableIntStateOf(prefs.nightFilterPercent) }
            var biometricPrivateLock by remember { mutableStateOf(prefs.biometricPrivateLock) }
            var cookieBannerBlock by remember { mutableStateOf(prefs.cookieBannerBlock) }
            var thirdPartyCookies by remember { mutableStateOf(prefs.thirdPartyCookies) }
            var tabGroupsEnabled by remember { mutableStateOf(prefs.tabGroupsEnabled) }

            var bookmarks by remember { mutableStateOf(BookmarksStore.load(this@MainActivity)) }
            var tabGroups by remember { mutableStateOf(TabGroupStore.load(this@MainActivity)) }
            var history by remember { mutableStateOf(HistoryStore.load(this@MainActivity)) }
            var recentlyClosed by remember { mutableStateOf(RecentlyClosedStore.load(this@MainActivity)) }
            var visitStats by remember { mutableStateOf(VisitCounterStore.load(this@MainActivity)) }
            var siteOverrides by remember { mutableStateOf(SiteSettingsStore.load(this@MainActivity)) }

            var strictTrackingMode by remember { mutableStateOf(prefs.strictTrackingMode) }
            var httpsOnlyMode by remember { mutableStateOf(prefs.httpsOnlyMode) }
            var doNotTrack by remember { mutableStateOf(prefs.doNotTrack) }
            var clearOnExit by remember { mutableStateOf(prefs.clearOnExit) }
            var blockAutoplay by remember { mutableStateOf(prefs.blockAutoplay) }
            var tabSleepMinutes by remember { mutableIntStateOf(prefs.tabSleepMinutes) }
            var fontSizePercent by remember { mutableIntStateOf(prefs.fontSizePercent) }
            var searchEngine by remember { mutableStateOf(prefs.searchEngine) }
            var customSearchEngines by remember { mutableStateOf(prefs.loadCustomSearchEngines()) }
            var activeCustomSearchEngineId by remember { mutableStateOf(prefs.activeCustomSearchEngineId) }
            var shortcuts by remember { mutableStateOf(prefs.loadShortcuts()) }
            var defaultDesktopMode by remember { mutableStateOf(prefs.defaultDesktopMode) }
            var javascriptEnabled by remember { mutableStateOf(prefs.javascriptEnabled) }
            var downloadMode by remember { mutableStateOf(prefs.downloadMode) }
            var showAppLinkIcon by remember { mutableStateOf(prefs.showAppLinkIcon) }
            var securePrivateMode by remember { mutableStateOf(prefs.securePrivateMode) }
            var trackingProtection by remember { mutableStateOf(prefs.trackingProtection) }
            var keepAliveDomains by remember { mutableStateOf(prefs.keepAliveDomains) }

            var isPrivateMode by remember { mutableStateOf(false) }
            var showSettingsScreen by remember { mutableStateOf(false) }
            var openExtensionsTrigger by remember { mutableIntStateOf(0) }
            var updateState by remember { mutableStateOf<UpdateState>(UpdateState.Idle) }
            var settingsBanner by remember { mutableStateOf<String?>(null) }
            var lastBackPressMs by remember { mutableLongStateOf(0L) }

            val tabs = remember { mutableStateListOf<BrowserTab>() }
            var activeNormalTabId by remember { mutableStateOf("") }
            var activePrivateTabId by remember { mutableStateOf("") }

            val activeCustomSearchEngine = remember(customSearchEngines, activeCustomSearchEngineId) {
                customSearchEngines.firstOrNull { it.id == activeCustomSearchEngineId }
            }

            val showFeedback: (String) -> Unit = { msg ->
                if (showSettingsScreen) {
                    settingsBanner = msg
                } else {
                    Toast.makeText(this@MainActivity, msg, Toast.LENGTH_SHORT).show()
                }
            }

            val persistNormalTabs: () -> Unit = {
                val normal = tabs.filter { !it.isPrivate }
                val idx = normal.indexOfFirst { it.id == activeNormalTabId }.coerceAtLeast(0)
                prefs.saveNormalTabs(
                    tabs = normal.map {
                        SavedTabState(
                            url = it.url.value,
                            title = it.title.value,
                            desktopMode = it.desktopMode.value,
                            groupId = it.groupId.value,
                            lastActiveAt = it.lastActiveAt.value
                        )
                    },
                    activeIndex = idx
                )
            }

            val applySiteOverrideToTab: (BrowserTab, String) -> Unit = { tab, targetUrl ->
                val ov = SiteSettingsStore.forUrl(siteOverrides, targetUrl)
                val targetDesktop = ov?.desktopMode ?: tab.desktopMode.value
                val targetTracking = ov?.trackingProtection ?: trackingProtection
                tab.session.settings.useTrackingProtection = targetTracking
                if (targetDesktop != tab.desktopMode.value) {
                    tab.desktopMode.value = targetDesktop
                    tab.session.settings.userAgentMode = if (targetDesktop) {
                        GeckoSessionSettings.USER_AGENT_MODE_DESKTOP
                    } else {
                        GeckoSessionSettings.USER_AGENT_MODE_MOBILE
                    }
                }
            }

            val activeSessionHolder = remember { arrayOfNulls<GeckoSession>(1) }

            val importBookmarksLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.OpenDocument()
            ) { uri: Uri? ->
                if (uri == null) return@rememberLauncherForActivityResult
                runCatching {
                    val content = contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
                    val parsed = BookmarksStore.importFromContent(content)
                    val (merged, addedCount) = BookmarksStore.merge(bookmarks, parsed)
                    bookmarks = merged
                    BookmarksStore.save(this@MainActivity, merged)
                    FaviconManager.preloadUrls(this@MainActivity, merged.map { it.url })
                    val msg = if (s.isTurkish) "$addedCount yeni yer imi içe aktarıldı" else "Imported $addedCount bookmarks"
                    showFeedback(msg)
                }.onFailure {
                    showFeedback(if (s.isTurkish) "Yer imi dosyası okunamadı." else "Could not read bookmarks file.")
                }
            }

            val exportHtmlLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.CreateDocument("text/html")
            ) { uri: Uri? ->
                if (uri == null) return@rememberLauncherForActivityResult
                runCatching {
                    contentResolver.openOutputStream(uri)?.bufferedWriter(Charsets.UTF_8)?.use {
                        it.write(BookmarksStore.exportNetscapeHtml(bookmarks))
                    } ?: error("stream null")
                    showFeedback(if (s.isTurkish) "Yer imleri HTML olarak kaydedildi." else "Bookmarks exported as HTML.")
                }.onFailure {
                    showFeedback(if (s.isTurkish) "HTML dışa aktarılamadı." else "HTML export failed.")
                }
            }

            val exportJsonLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.CreateDocument("application/json")
            ) { uri: Uri? ->
                if (uri == null) return@rememberLauncherForActivityResult
                runCatching {
                    contentResolver.openOutputStream(uri)?.bufferedWriter(Charsets.UTF_8)?.use {
                        it.write(BookmarksStore.exportJson(bookmarks))
                    } ?: error("stream null")
                    showFeedback(if (s.isTurkish) "Yer imleri JSON olarak kaydedildi." else "Bookmarks exported as JSON.")
                }.onFailure {
                    showFeedback(if (s.isTurkish) "JSON dışa aktarılamadı." else "JSON export failed.")
                }
            }

            val wallpaperPickerLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.OpenDocument()
            ) { uri: Uri? ->
                if (uri == null) return@rememberLauncherForActivityResult
                val savedPath = copyWallpaperToInternal(uri)
                if (savedPath != null) {
                    wallpaperUri = savedPath
                    prefs.wallpaperUri = savedPath
                    showFeedback(if (s.isTurkish) "Duvar kağıdı ayarlandı." else "Wallpaper updated.")
                } else {
                    showFeedback(if (s.isTurkish) "Görsel okunamadı." else "Could not read image.")
                }
            }

            val reloadAllFromPrefs: () -> Unit = {
                language = prefs.language
                themeId = WolfThemeId.fromId(prefs.themeId)
                customThemeColors = prefs.loadCustomTheme()
                wallpaperUri = prefs.wallpaperUri
                wallpaperPreset = prefs.wallpaperPreset
                wallpaperDimPercent = prefs.wallpaperDimPercent
                wallpaperBlurDp = prefs.wallpaperBlurDp
                homeGridColumns = prefs.homeGridColumns
                showContinueCard = prefs.showContinueCard
                showShortcutsExpanded = prefs.showShortcutsExpanded
                toolbarPosition = prefs.toolbarPosition
                showTabStrip = prefs.showTabStrip
                tabStripIconsOnly = prefs.tabStripIconsOnly
                hideStatusBar = prefs.hideStatusBar
                swipeToolbarSwitchesTabs = prefs.swipeToolbarSwitchesTabs
                pullToRefreshEnabled = prefs.pullToRefreshEnabled
                reverseSuggestions = prefs.reverseSuggestions
                doubleBackToExit = prefs.doubleBackToExit
                backgroundAudio = prefs.backgroundAudio
                forceDarkWeb = prefs.forceDarkWeb
                nightFilterPercent = prefs.nightFilterPercent
                biometricPrivateLock = prefs.biometricPrivateLock
                cookieBannerBlock = prefs.cookieBannerBlock
                thirdPartyCookies = prefs.thirdPartyCookies
                tabGroupsEnabled = prefs.tabGroupsEnabled
                fontSizePercent = prefs.fontSizePercent
                searchEngine = prefs.searchEngine
                customSearchEngines = prefs.loadCustomSearchEngines()
                activeCustomSearchEngineId = prefs.activeCustomSearchEngineId
                shortcuts = prefs.loadShortcuts()
                defaultDesktopMode = prefs.defaultDesktopMode
                javascriptEnabled = prefs.javascriptEnabled
                strictTrackingMode = prefs.strictTrackingMode
                httpsOnlyMode = prefs.httpsOnlyMode
                doNotTrack = prefs.doNotTrack
                clearOnExit = prefs.clearOnExit
                blockAutoplay = prefs.blockAutoplay
                tabSleepMinutes = prefs.tabSleepMinutes
                downloadMode = prefs.downloadMode
                showAppLinkIcon = prefs.showAppLinkIcon
                securePrivateMode = prefs.securePrivateMode
                trackingProtection = prefs.trackingProtection
                keepAliveDomains = prefs.keepAliveDomains
                bookmarks = BookmarksStore.load(this@MainActivity)
                tabGroups = TabGroupStore.load(this@MainActivity)
                siteOverrides = SiteSettingsStore.load(this@MainActivity)
                tabs.forEach { tab ->
                    val ov = SiteSettingsStore.forUrl(siteOverrides, tab.url.value)
                    tab.session.settings.useTrackingProtection = ov?.trackingProtection ?: trackingProtection
                }
                WolfApp.applyRuntimePreferences(runtime, prefs)
                applyExtraRuntimePrefs()
            }

            val exportFullBackupLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.CreateDocument("application/json")
            ) { uri: Uri? ->
                if (uri == null) return@rememberLauncherForActivityResult
                runCatching {
                    val json = BackupManager.exportFullJson(this@MainActivity, prefs)
                    contentResolver.openOutputStream(uri)?.bufferedWriter(Charsets.UTF_8)?.use {
                        it.write(json)
                    } ?: error("stream null")
                    showFeedback(if (s.isTurkish) "Tam yedek dışa aktarıldı." else "Full backup exported.")
                }.onFailure {
                    showFeedback(if (s.isTurkish) "Tam yedek oluşturulamadı." else "Full backup failed.")
                }
            }

            val importFullBackupLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.OpenDocument()
            ) { uri: Uri? ->
                if (uri == null) return@rememberLauncherForActivityResult
                val raw = runCatching {
                    contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
                }.getOrDefault("")
                if (raw.isBlank()) {
                    showFeedback(if (s.isTurkish) "Yedek dosyası boş." else "Backup file is empty.")
                    return@rememberLauncherForActivityResult
                }
                BackupManager.importFullJson(this@MainActivity, prefs, raw)
                    .onSuccess { count ->
                        reloadAllFromPrefs()
                        FaviconManager.preloadUrls(this@MainActivity, shortcuts.map { it.url } + bookmarks.map { it.url })
                        showFeedback(if (s.isTurkish) "$count bölüm geri yüklendi." else "Restored $count sections.")
                    }
                    .onFailure {
                        showFeedback(if (s.isTurkish) "Yedek dosyası geçersiz." else "Invalid backup file.")
                    }
            }

            lateinit var createTab: (Boolean, Boolean, String, String, Boolean, String?, Boolean) -> BrowserTab
            val closeTab: (String) -> Unit = { targetId ->
                val idx = tabs.indexOfFirst { it.id == targetId }
                if (idx >= 0) {
                    val removed = tabs[idx]
                    val wasPrivate = removed.isPrivate
                    if (!wasPrivate && removed.url.value != "wolf://home") {
                        recentlyClosed = RecentlyClosedStore.push(
                            this@MainActivity,
                            removed.title.value,
                            removed.url.value,
                            removed.desktopMode.value
                        )
                    }
                    tabs.removeAt(idx)
                    tabsRef.remove(removed)
                    TabPreviewStore.remove(this@MainActivity, targetId)
                    removed.close()

                    val sameMode = tabs.filter { it.isPrivate == wasPrivate }
                    if (wasPrivate) {
                        if (sameMode.isEmpty()) {
                            activePrivateTabId = ""
                            if (isPrivateMode) isPrivateMode = false
                        } else if (activePrivateTabId == targetId) {
                            activePrivateTabId = sameMode.last().id
                        }
                    } else {
                        if (sameMode.isEmpty()) {
                            val fresh = createTab(false, false, "wolf://home", activeStrings.newTab, defaultDesktopMode, null, true)
                            activeNormalTabId = fresh.id
                        } else if (activeNormalTabId == targetId) {
                            activeNormalTabId = sameMode.last().id
                        }
                        persistNormalTabs()
                    }
                }
            }

            createTab = { isPriv, openedByGecko, initUrl, initTitle, desktop, initGroupId, shouldPersist ->
                val ov = SiteSettingsStore.forUrl(siteOverrides, initUrl)
                val effectiveDesktop = ov?.desktopMode ?: desktop
                val effectiveTracking = ov?.trackingProtection ?: trackingProtection
                val created = BrowserTab(
                    isPrivate = isPriv,
                    initialUrl = initUrl,
                    initialTitle = initTitle,
                    initialDesktopMode = effectiveDesktop,
                    openedByGecko = openedByGecko,
                    trackingProtection = effectiveTracking,
                    initialGroupId = initGroupId,
                    onNewSessionRequested = { priv ->
                        val child = createTab(
                            priv,
                            true,
                            "wolf://home",
                            if (priv) activeStrings.privateTab else activeStrings.newTab,
                            defaultDesktopMode,
                            null,
                            false
                        )
                        if (priv) {
                            activePrivateTabId = child.id
                            isPrivateMode = true
                        } else {
                            activeNormalTabId = child.id
                            isPrivateMode = false
                            persistNormalTabs()
                        }
                        child
                    },
                    onCloseRequested = closeTab,
                    onExtensionDownloadRequested = { xpiUrl ->
                        runOnUiThread {
                            extensionManagerRef?.installFromUrl(xpiUrl)
                        }
                    },
                    onDownloadRequested = { response, referer ->
                        runOnUiThread {
                            downloadHelper.handleIncoming(response, referer, downloadMode)
                        }
                    },
                    onStateChanged = {
                        if (!isPriv) persistNormalTabs()
                    },
                    onPageVisited = { visitedUrl, visitedTitle ->
                        FaviconManager.requestIcon(this@MainActivity, visitedUrl, persist = !isPriv)
                        if (!isPriv) {
                            history = HistoryStore.recordVisit(this@MainActivity, visitedUrl, visitedTitle)
                            visitStats = VisitCounterStore.recordVisit(this@MainActivity, visitedUrl, visitedTitle)
                        }
                    },
                    onTitleReady = { pageUrl, pageTitle ->
                        FaviconManager.requestIcon(this@MainActivity, pageUrl, persist = !isPriv)
                        if (!isPriv) {
                            val first = history.firstOrNull()
                            if (first != null && first.url.equals(pageUrl, ignoreCase = true) && first.title != pageTitle) {
                                history = HistoryStore.recordVisit(this@MainActivity, pageUrl, pageTitle)
                            }
                        }
                    },
                    isTurkishProvider = { activeStrings.isTurkish }
                )
                tabs.add(created)
                tabsRef.add(created)
                if (!isPriv && shouldPersist) persistNormalTabs()
                created
            }

            LaunchedEffect(Unit) {
                if (tabs.isEmpty()) {
                    val restored = prefs.loadNormalTabs(activeStrings.newTab)
                    val validGroupIds = tabGroups.mapTo(mutableSetOf()) { it.id }
                    if (restored.tabs.isNotEmpty()) {
                        restored.tabs.forEach { st ->
                            val safeGid = st.groupId?.takeIf { it in validGroupIds }
                            val t = createTab(false, false, st.url, st.title, st.desktopMode, safeGid, false)
                            t.lastActiveAt.value = st.lastActiveAt
                        }
                        activeNormalTabId = tabs.getOrNull(restored.activeIndex)?.id ?: tabs.first().id
                        persistNormalTabs()
                    } else {
                        val fresh = createTab(false, false, "wolf://home", activeStrings.newTab, defaultDesktopMode, null, false)
                        activeNormalTabId = fresh.id
                        persistNormalTabs()
                    }
                    TabPreviewStore.loadFromDisk(this@MainActivity, tabs.filter { !it.isPrivate }.map { it.id })
                    TabPreviewStore.prune(this@MainActivity, tabs.mapTo(mutableSetOf()) { it.id })
                    FaviconManager.preloadUrls(
                        this@MainActivity,
                        shortcuts.map { it.url } + bookmarks.map { it.url } + tabs.map { it.url.value }
                    )
                }
            }

            val performSwitchMode: (Boolean) -> Unit = { targetPrivate ->
                if (targetPrivate) {
                    val existingPriv = tabs.filter { it.isPrivate }
                    if (existingPriv.isEmpty()) {
                        val freshPriv = createTab(true, false, "wolf://home", activeStrings.privateTab, defaultDesktopMode, null, false)
                        activePrivateTabId = freshPriv.id
                    } else if (existingPriv.none { it.id == activePrivateTabId }) {
                        activePrivateTabId = existingPriv.last().id
                    }
                    isPrivateMode = true
                } else {
                    val existingNormal = tabs.filter { !it.isPrivate }
                    if (existingNormal.isEmpty()) {
                        val freshNormal = createTab(false, false, "wolf://home", activeStrings.newTab, defaultDesktopMode, null, true)
                        activeNormalTabId = freshNormal.id
                    } else if (existingNormal.none { it.id == activeNormalTabId }) {
                        activeNormalTabId = existingNormal.last().id
                    }
                    isPrivateMode = false
                }
            }

            val switchMode: (Boolean) -> Unit = { targetPrivate ->
                if (targetPrivate && !isPrivateMode && biometricPrivateLock) {
                    requestPrivateUnlock(s.privateMode) { performSwitchMode(true) }
                } else {
                    performSwitchMode(targetPrivate)
                }
            }

            val extensionManager = remember {
                ExtensionManager(
                    context = this@MainActivity,
                    runtime = runtime,
                    stringsProvider = { activeStrings },
                    isPrivateProvider = { isPrivateMode },
                    activeSessionProvider = { activeSessionHolder[0] },
                    onOpenTabUrl = { extUrl, makeActive ->
                        val isBlank = extUrl.isBlank() || extUrl == "wolf://home"
                        val targetUrl = if (isBlank) "wolf://home" else extUrl
                        val created = createTab(
                            isPrivateMode,
                            !isBlank,
                            targetUrl,
                            if (isPrivateMode) activeStrings.privateTab else activeStrings.newTab,
                            defaultDesktopMode,
                            null,
                            false
                        )
                        if (isBlank) {
                            created.ensureOpened(runtime, trackingProtection)
                        }
                        if (makeActive) {
                            if (isPrivateMode) activePrivateTabId = created.id
                            else activeNormalTabId = created.id
                        }
                        if (!isPrivateMode) persistNormalTabs()
                        created.session
                    }
                ).also { extensionManagerRef = it }
            }

            val xpiPicker = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.OpenDocument()
            ) { uri ->
                if (uri != null) {
                    extensionManager.installFromLocalUri(uri)
                }
            }

            val visibleTabs = tabs.filter { it.isPrivate == isPrivateMode }
            val desiredId = if (isPrivateMode) activePrivateTabId else activeNormalTabId
            val activeTab = visibleTabs.firstOrNull { it.id == desiredId }
                ?: visibleTabs.firstOrNull()
                ?: tabs.firstOrNull()

            SideEffect {
                activeSessionHolder[0] = activeTab?.session
            }
            LaunchedEffect(activeTab?.id, activeTab?.session) {
                extensionManager.onActiveSessionChanged(activeTab?.session)
            }

            LaunchedEffect(hideStatusBar) {
                val controller = WindowCompat.getInsetsController(window, window.decorView)
                controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                if (hideStatusBar) {
                    controller.hide(WindowInsetsCompat.Type.statusBars())
                } else {
                    controller.show(WindowInsetsCompat.Type.statusBars())
                }
            }

            val openFirefoxStore: () -> Unit = {
                val currentTab = activeTab
                if (currentTab != null) {
                    showSettingsScreen = false
                    val storeUrl = if (s.isTurkish) {
                        "https://addons.mozilla.org/tr/android/"
                    } else {
                        "https://addons.mozilla.org/en-US/android/"
                    }
                    if (currentTab.url.value == "wolf://home") {
                        currentTab.navigate(storeUrl, runtime, trackingProtection, if (isPrivateMode) s.privateTab else s.newTab)
                    } else {
                        val created = createTab(isPrivateMode, false, storeUrl, "Firefox Add-ons", false, null, false)
                        created.ensureOpened(runtime, trackingProtection)
                        if (isPrivateMode) activePrivateTabId = created.id
                        else {
                            activeNormalTabId = created.id
                            persistNormalTabs()
                        }
                    }
                }
            }

            LaunchedEffect(isPrivateMode, securePrivateMode) {
                if (isPrivateMode && securePrivateMode) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                }
            }

            var previousActiveTabId by remember { mutableStateOf("") }
            LaunchedEffect(activeTab?.id, keepAliveDomains, tabSleepMinutes, backgroundAudio, tabs.size) {
                val currentTab = activeTab ?: return@LaunchedEffect
                val prevId = previousActiveTabId
                if (prevId.isNotEmpty() && prevId != currentTab.id) {
                    tabs.firstOrNull { it.id == prevId }?.let { prevTab ->
                        prevTab.markActive()
                        if (!backgroundAudio && prevTab.url.value != "wolf://home" && !isUrlKeepAlive(prevTab.url.value, keepAliveDomains)) {
                            prevTab.setBackgroundActive(false)
                        }
                    }
                }
                previousActiveTabId = currentTab.id
                currentTab.markActive()
                if (!isPrivateMode) persistNormalTabs()

                if (tabSleepMinutes <= 0) {
                    if (backgroundAudio) {
                        tabs.forEach { tab ->
                            if (tab.id != currentTab.id && tab.isSleeping.value && tab.url.value != "wolf://home") {
                                tab.setBackgroundActive(true)
                            }
                        }
                    }
                    return@LaunchedEffect
                }

                while (true) {
                    tabs.forEach { tab ->
                        if (tab.id != currentTab.id && tab.url.value != "wolf://home") {
                            if (isUrlKeepAlive(tab.url.value, keepAliveDomains)) {
                                if (tab.isSleeping.value) tab.setBackgroundActive(true)
                            } else {
                                tab.sleepIfIdle(tabSleepMinutes, keepAliveDomains)
                            }
                        }
                    }
                    delay(60_000L)
                }
            }

            LaunchedEffect(Unit) {
                val check = AppUpdater.checkLatestRelease()
                if (check is UpdateState.Available) {
                    updateState = check
                }
            }

            BackHandler(enabled = !showSettingsScreen && doubleBackToExit) {
                val now = System.currentTimeMillis()
                if (now - lastBackPressMs < 2000L) {
                    finish()
                } else {
                    lastBackPressMs = now
                    Toast.makeText(
                        this@MainActivity,
                        if (s.isTurkish) "Çıkmak için tekrar geri basın" else "Press back again to exit",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }

            val openUrlInTab: (String, Boolean, Boolean) -> Unit = { targetUrl, inNewTab, priv ->
                val doOpen: () -> Unit = {
                    if (inNewTab || activeTab == null) {
                        val created = createTab(
                            priv,
                            false,
                            "wolf://home",
                            if (priv) activeStrings.privateTab else activeStrings.newTab,
                            defaultDesktopMode,
                            null,
                            false
                        )
                        if (priv) {
                            activePrivateTabId = created.id
                            isPrivateMode = true
                        } else {
                            activeNormalTabId = created.id
                            isPrivateMode = false
                        }
                        applySiteOverrideToTab(created, targetUrl)
                        created.navigate(targetUrl, runtime, SiteSettingsStore.forUrl(siteOverrides, targetUrl)?.trackingProtection ?: trackingProtection, if (priv) s.privateTab else s.newTab)
                        if (!priv) persistNormalTabs()
                    } else {
                        applySiteOverrideToTab(activeTab, targetUrl)
                        activeTab.navigate(targetUrl, runtime, SiteSettingsStore.forUrl(siteOverrides, targetUrl)?.trackingProtection ?: trackingProtection, if (isPrivateMode) s.privateTab else s.newTab)
                    }
                }
                if (priv && !isPrivateMode && biometricPrivateLock) {
                    requestPrivateUnlock(s.privateMode, doOpen)
                } else {
                    doOpen()
                }
            }

            LaunchedEffect(externalUrl.value, tabs.isEmpty()) {
                val incoming = externalUrl.value
                if (incoming != null && tabs.isNotEmpty()) {
                    externalUrl.value = null
                    showSettingsScreen = false
                    openUrlInTab(incoming, true, false)
                }
            }

            val toggleBookmarkCurrent: () -> Unit = {
                val cur = activeTab
                if (cur != null && cur.url.value != "wolf://home") {
                    val exists = bookmarks.firstOrNull { it.url.equals(cur.url.value, ignoreCase = true) }
                    if (exists != null) {
                        val updated = bookmarks.filterNot { it.id == exists.id }
                        bookmarks = updated
                        BookmarksStore.save(this@MainActivity, updated)
                        showFeedback(s.bookmarkRemoved)
                    } else {
                        val entry = BookmarkEntry(title = cur.title.value.ifBlank { cur.url.value }, url = cur.url.value)
                        val (merged, _) = BookmarksStore.merge(bookmarks, listOf(entry))
                        bookmarks = merged
                        BookmarksStore.save(this@MainActivity, merged)
                        FaviconManager.requestIcon(this@MainActivity, cur.url.value, persist = !cur.isPrivate)
                        showFeedback(s.bookmarkAdded)
                    }
                }
            }

            val updateGroups: (List<TabGroup>) -> Unit = { next ->
                tabGroups = next
                TabGroupStore.save(this@MainActivity, next)
            }

            val createGroup: (String, Long, List<String>) -> Unit = { name, colorHex, tabIds ->
                val cleanName = name.trim().ifBlank {
                    if (s.isTurkish) "Grup ${tabGroups.size + 1}" else "Group ${tabGroups.size + 1}"
                }
                val newGroup = TabGroup(name = cleanName, colorHex = colorHex)
                updateGroups(tabGroups + newGroup)
                tabIds.forEach { tid ->
                    tabs.firstOrNull { it.id == tid }?.groupId?.value = newGroup.id
                }
                persistNormalTabs()
            }

            val assignTabToGroup: (String, String?) -> Unit = { tabId, groupId ->
                tabs.firstOrNull { it.id == tabId }?.groupId?.value = groupId
                persistNormalTabs()
            }

            val deleteGroup: (String, Boolean) -> Unit = { groupId, closeTabs ->
                val members = tabs.filter { it.groupId.value == groupId }.toList()
                if (closeTabs) {
                    members.forEach { closeTab(it.id) }
                } else {
                    members.forEach { it.groupId.value = null }
                }
                updateGroups(tabGroups.filterNot { it.id == groupId })
                persistNormalTabs()
            }

            val restoreClosedTab: (ClosedTabEntry) -> Unit = { entry ->
                recentlyClosed = RecentlyClosedStore.removeById(this@MainActivity, entry.id)
                val restored = createTab(false, false, entry.url, entry.title, entry.desktopMode, null, true)
                activeNormalTabId = restored.id
                isPrivateMode = false
                persistNormalTabs()
            }

            val handleBurnData: (Boolean, Boolean, Boolean) -> Unit = { closeTabsFlag, clearHistoryFlag, clearCacheFlag ->
                if (clearCacheFlag) {
                    runCatching { runtime.storageController.clearData(StorageController.ClearFlags.ALL) }
                    TabPreviewStore.clearAll(this@MainActivity)
                }
                if (clearHistoryFlag) {
                    HistoryStore.clear(this@MainActivity)
                    RecentlyClosedStore.clear(this@MainActivity)
                    VisitCounterStore.clear(this@MainActivity)
                    history = emptyList()
                    recentlyClosed = emptyList()
                    visitStats = emptyList()
                }
                if (closeTabsFlag) {
                    val toClose = tabs.toList()
                    toClose.forEach { t ->
                        tabs.remove(t)
                        tabsRef.remove(t)
                        TabPreviewStore.remove(this@MainActivity, t.id)
                        t.close()
                    }
                    activePrivateTabId = ""
                    isPrivateMode = false
                    val fresh = createTab(false, false, "wolf://home", activeStrings.newTab, defaultDesktopMode, null, true)
                    activeNormalTabId = fresh.id
                    persistNormalTabs()
                }
                showFeedback(s.clearDataDone)
            }

            val upsertSiteOverride: (SitePermissionOverride) -> Unit = { ov ->
                val updated = SiteSettingsStore.upsert(this@MainActivity, ov)
                siteOverrides = updated
                val cur = activeTab
                if (cur != null && cur.url.value != "wolf://home") {
                    val cleanCur = normalizeDomain(cur.url.value)
                    val cleanOv = normalizeDomain(ov.domain)
                    if (cleanCur == cleanOv || cleanCur.endsWith(".$cleanOv")) {
                        cur.session.settings.useTrackingProtection = ov.trackingProtection ?: trackingProtection
                        val desiredDesktop = ov.desktopMode ?: defaultDesktopMode
                        if (desiredDesktop != cur.desktopMode.value) {
                            cur.setDesktopMode(desiredDesktop, runtime, ov.trackingProtection ?: trackingProtection)
                        } else {
                            cur.session.reload()
                        }
                    }
                }
            }

            WolfTheme(themeId = themeId, isPrivateMode = isPrivateMode, customColors = customThemeColors) {
                val currentActiveTab = activeTab
                if (currentActiveTab == null) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.background)
                    )
                } else {
                    Box(modifier = Modifier.fillMaxSize()) {
                        WolfBrowserScreen(
                            s = s,
                            runtime = runtime,
                            allTabs = tabs,
                            visibleTabs = visibleTabs,
                            activeTab = currentActiveTab,
                            tabGroups = tabGroups,
                            isPrivateMode = isPrivateMode,
                            searchEngine = searchEngine,
                            activeCustomSearchEngine = activeCustomSearchEngine,
                            shortcuts = shortcuts,
                            visitStats = visitStats,
                            bookmarks = bookmarks,
                            history = history,
                            recentlyClosed = recentlyClosed,
                            siteOverrides = siteOverrides,
                            showAppLinkIcon = showAppLinkIcon,
                            trackingProtection = trackingProtection,
                            keepAliveDomains = keepAliveDomains,
                            wallpaperUri = wallpaperUri,
                            wallpaperPreset = wallpaperPreset,
                            wallpaperDimPercent = wallpaperDimPercent,
                            wallpaperBlurDp = wallpaperBlurDp,
                            homeGridColumns = homeGridColumns,
                            showContinueCard = showContinueCard,
                            showShortcutsExpanded = showShortcutsExpanded,
                            toolbarPosition = toolbarPosition,
                            showTabStrip = showTabStrip,
                            tabStripIconsOnly = tabStripIconsOnly,
                            swipeToolbarSwitchesTabs = swipeToolbarSwitchesTabs,
                            reverseSuggestions = reverseSuggestions,
                            tabGroupsEnabled = tabGroupsEnabled,
                            extensionManager = extensionManager,
                            downloadHelper = downloadHelper,
                            updateState = updateState,
                            openExtensionsTrigger = openExtensionsTrigger,
                            isSettingsOpen = showSettingsScreen,
                            onTogglePrivateMode = switchMode,
                            onSelectTab = { id ->
                                val picked = tabs.firstOrNull { it.id == id }
                                if (picked != null) {
                                    if (picked.isPrivate) {
                                        if (!isPrivateMode && biometricPrivateLock) {
                                            requestPrivateUnlock(s.privateMode) {
                                                activePrivateTabId = id
                                                isPrivateMode = true
                                            }
                                        } else {
                                            activePrivateTabId = id
                                            isPrivateMode = true
                                        }
                                    } else {
                                        activeNormalTabId = id
                                        isPrivateMode = false
                                        persistNormalTabs()
                                    }
                                }
                            },
                            onNewTab = { priv ->
                                val doCreate: () -> Unit = {
                                    val created = createTab(
                                        priv,
                                        false,
                                        "wolf://home",
                                        if (priv) activeStrings.privateTab else activeStrings.newTab,
                                        defaultDesktopMode,
                                        null,
                                        false
                                    )
                                    if (priv) {
                                        activePrivateTabId = created.id
                                        isPrivateMode = true
                                    } else {
                                        activeNormalTabId = created.id
                                        isPrivateMode = false
                                        persistNormalTabs()
                                    }
                                }
                                if (priv && !isPrivateMode && biometricPrivateLock) {
                                    requestPrivateUnlock(s.privateMode, doCreate)
                                } else {
                                    doCreate()
                                }
                            },
                            onOpenUrlInTab = openUrlInTab,
                            onCloseTab = closeTab,
                            onClearPrivateTabs = {
                                val toRemove = tabs.filter { it.isPrivate }.toList()
                                toRemove.forEach { tab ->
                                    tabs.remove(tab)
                                    tabsRef.remove(tab)
                                    TabPreviewStore.remove(this@MainActivity, tab.id)
                                    tab.close()
                                }
                                activePrivateTabId = ""
                                isPrivateMode = false
                            },
                            onCreateGroup = createGroup,
                            onUpdateGroup = { updated ->
                                updateGroups(tabGroups.map { if (it.id == updated.id) updated else it })
                            },
                            onDeleteGroup = deleteGroup,
                            onAssignTabToGroup = assignTabToGroup,
                            onRestoreClosedTab = restoreClosedTab,
                            onClearRecentlyClosed = {
                                RecentlyClosedStore.clear(this@MainActivity)
                                recentlyClosed = emptyList()
                            },
                            onToggleBookmarkCurrent = toggleBookmarkCurrent,
                            onDeleteBookmark = { item ->
                                val updated = bookmarks.filterNot { it.id == item.id }
                                bookmarks = updated
                                BookmarksStore.save(this@MainActivity, updated)
                            },
                            onImportBookmarksClick = {
                                importBookmarksLauncher.launch(arrayOf("text/html", "application/json", "*/*"))
                            },
                            onExportBookmarksHtmlClick = {
                                exportHtmlLauncher.launch("wolf_bookmarks.html")
                            },
                            onExportBookmarksJsonClick = {
                                exportJsonLauncher.launch("wolf_bookmarks.json")
                            },
                            onDeleteHistoryItem = { item ->
                                history = HistoryStore.deleteById(this@MainActivity, item.id)
                            },
                            onClearHistory = {
                                HistoryStore.clear(this@MainActivity)
                                history = emptyList()
                                showFeedback(s.clearDataDone)
                            },
                            onUpdateShortcuts = { updated ->
                                shortcuts = updated
                                prefs.saveShortcuts(updated)
                                FaviconManager.preloadUrls(this@MainActivity, updated.map { it.url })
                            },
                            onToggleShowShortcutsExpanded = { v ->
                                showShortcutsExpanded = v
                                prefs.showShortcutsExpanded = v
                            },
                            onUpsertSiteOverride = upsertSiteOverride,
                            onBurnData = handleBurnData,
                            onNotify = showFeedback,
                            onOpenSettings = {
                                settingsBanner = null
                                showSettingsScreen = true
                            },
                            onOpenFirefoxStore = openFirefoxStore,
                            onPickLocalXpi = {
                                xpiPicker.launch(arrayOf("application/x-xpinstall", "application/octet-stream", "*/*"))
                            }
                        )

                        if (showSettingsScreen) {
                            WolfSettingsScreen(
                                s = s,
                                currentUrl = currentActiveTab.url.value,
                                currentTitle = currentActiveTab.title.value,
                                language = language,
                                themeId = themeId,
                                customThemeColors = customThemeColors,
                                onUpdateCustomTheme = { updated ->
                                    customThemeColors = updated
                                    prefs.saveCustomTheme(updated)
                                },
                                wallpaperUri = wallpaperUri,
                                wallpaperPreset = wallpaperPreset,
                                wallpaperDimPercent = wallpaperDimPercent,
                                wallpaperBlurDp = wallpaperBlurDp,
                                onPickWallpaper = { wallpaperPickerLauncher.launch(arrayOf("image/*")) },
                                onClearWallpaper = {
                                    deleteInternalWallpaper(wallpaperUri)
                                    wallpaperUri = ""
                                    prefs.wallpaperUri = ""
                                },
                                onSelectWallpaperPreset = { preset ->
                                    wallpaperPreset = preset
                                    prefs.wallpaperPreset = preset
                                },
                                onChangeWallpaperDim = { pct ->
                                    wallpaperDimPercent = pct
                                    prefs.wallpaperDimPercent = pct
                                },
                                onChangeWallpaperBlur = { dp ->
                                    wallpaperBlurDp = dp
                                    prefs.wallpaperBlurDp = dp
                                },
                                homeGridColumns = homeGridColumns,
                                onSelectHomeGridColumns = { cols ->
                                    homeGridColumns = cols
                                    prefs.homeGridColumns = cols
                                },
                                showContinueCard = showContinueCard,
                                onToggleShowContinueCard = { v ->
                                    showContinueCard = v
                                    prefs.showContinueCard = v
                                },
                                toolbarPosition = toolbarPosition,
                                onSelectToolbarPosition = { pos ->
                                    toolbarPosition = pos
                                    prefs.toolbarPosition = pos
                                },
                                showTabStrip = showTabStrip,
                                onToggleShowTabStrip = { v ->
                                    showTabStrip = v
                                    prefs.showTabStrip = v
                                },
                                tabStripIconsOnly = tabStripIconsOnly,
                                onToggleTabStripIconsOnly = { v ->
                                    tabStripIconsOnly = v
                                    prefs.tabStripIconsOnly = v
                                },
                                hideStatusBar = hideStatusBar,
                                onToggleHideStatusBar = { v ->
                                    hideStatusBar = v
                                    prefs.hideStatusBar = v
                                },
                                swipeToolbarSwitchesTabs = swipeToolbarSwitchesTabs,
                                onToggleSwipeToolbarSwitchesTabs = { v ->
                                    swipeToolbarSwitchesTabs = v
                                    prefs.swipeToolbarSwitchesTabs = v
                                },
                                pullToRefreshEnabled = pullToRefreshEnabled,
                                onTogglePullToRefresh = { v ->
                                    pullToRefreshEnabled = v
                                    prefs.pullToRefreshEnabled = v
                                },
                                reverseSuggestions = reverseSuggestions,
                                onToggleReverseSuggestions = { v ->
                                    reverseSuggestions = v
                                    prefs.reverseSuggestions = v
                                },
                                doubleBackToExit = doubleBackToExit,
                                onToggleDoubleBackToExit = { v ->
                                    doubleBackToExit = v
                                    prefs.doubleBackToExit = v
                                },
                                backgroundAudio = backgroundAudio,
                                onToggleBackgroundAudio = { v ->
                                    backgroundAudio = v
                                    prefs.backgroundAudio = v
                                },
                                forceDarkWeb = forceDarkWeb,
                                onToggleForceDarkWeb = { v ->
                                    forceDarkWeb = v
                                    prefs.forceDarkWeb = v
                                    applyExtraRuntimePrefs()
                                },
                                nightFilterPercent = nightFilterPercent,
                                onChangeNightFilter = { v ->
                                    nightFilterPercent = v
                                    prefs.nightFilterPercent = v
                                },
                                biometricPrivateLock = biometricPrivateLock,
                                onToggleBiometricPrivateLock = { v ->
                                    biometricPrivateLock = v
                                    prefs.biometricPrivateLock = v
                                },
                                cookieBannerBlock = cookieBannerBlock,
                                onToggleCookieBannerBlock = { v ->
                                    cookieBannerBlock = v
                                    prefs.cookieBannerBlock = v
                                    applyExtraRuntimePrefs()
                                },
                                thirdPartyCookies = thirdPartyCookies,
                                onToggleThirdPartyCookies = { v ->
                                    thirdPartyCookies = v
                                    prefs.thirdPartyCookies = v
                                    applyExtraRuntimePrefs()
                                },
                                tabGroupsEnabled = tabGroupsEnabled,
                                onToggleTabGroupsEnabled = { v ->
                                    tabGroupsEnabled = v
                                    prefs.tabGroupsEnabled = v
                                },
                                bookmarks = bookmarks,
                                onUpdateBookmarks = { updated ->
                                    bookmarks = updated
                                    BookmarksStore.save(this@MainActivity, updated)
                                    FaviconManager.preloadUrls(this@MainActivity, updated.map { it.url })
                                },
                                onOpenBookmarkUrl = { targetUrl ->
                                    showSettingsScreen = false
                                    openUrlInTab(targetUrl, false, isPrivateMode)
                                },
                                onExportFullBackup = { exportFullBackupLauncher.launch("wolf_full_backup.json") },
                                onImportFullBackup = { importFullBackupLauncher.launch(arrayOf("application/json", "*/*")) },
                                fontSizePercent = fontSizePercent,
                                searchEngine = searchEngine,
                                customSearchEngines = customSearchEngines,
                                activeCustomSearchEngineId = activeCustomSearchEngineId,
                                onSelectCustomSearchEngine = { id ->
                                    activeCustomSearchEngineId = id
                                    prefs.activeCustomSearchEngineId = id
                                },
                                onUpdateCustomSearchEngines = { updated ->
                                    customSearchEngines = updated
                                    prefs.saveCustomSearchEngines(updated)
                                    if (activeCustomSearchEngineId.isNotEmpty() && updated.none { it.id == activeCustomSearchEngineId }) {
                                        activeCustomSearchEngineId = ""
                                        prefs.activeCustomSearchEngineId = ""
                                    }
                                },
                                shortcuts = shortcuts,
                                defaultDesktopMode = defaultDesktopMode,
                                javascriptEnabled = javascriptEnabled,
                                strictTrackingMode = strictTrackingMode,
                                onToggleStrictTracking = { v ->
                                    strictTrackingMode = v
                                    prefs.strictTrackingMode = v
                                    WolfApp.applyRuntimePreferences(runtime, prefs)
                                    applyExtraRuntimePrefs()
                                },
                                httpsOnlyMode = httpsOnlyMode,
                                onToggleHttpsOnly = { v ->
                                    httpsOnlyMode = v
                                    prefs.httpsOnlyMode = v
                                    WolfApp.applyRuntimePreferences(runtime, prefs)
                                },
                                doNotTrack = doNotTrack,
                                onToggleDoNotTrack = { v ->
                                    doNotTrack = v
                                    prefs.doNotTrack = v
                                    WolfApp.applyRuntimePreferences(runtime, prefs)
                                },
                                clearOnExit = clearOnExit,
                                onToggleClearOnExit = { v ->
                                    clearOnExit = v
                                    prefs.clearOnExit = v
                                },
                                blockAutoplay = blockAutoplay,
                                onToggleBlockAutoplay = { v ->
                                    blockAutoplay = v
                                    prefs.blockAutoplay = v
                                    WolfApp.applyRuntimePreferences(runtime, prefs)
                                },
                                tabSleepMinutes = tabSleepMinutes,
                                onSelectTabSleep = { v ->
                                    tabSleepMinutes = v
                                    prefs.tabSleepMinutes = v
                                },
                                downloadMode = downloadMode,
                                showAppLinkIcon = showAppLinkIcon,
                                securePrivateMode = securePrivateMode,
                                trackingProtection = trackingProtection,
                                keepAliveDomains = keepAliveDomains,
                                installedExtensionCount = extensionManager.extensions.size,
                                updateState = updateState,
                                externalBanner = settingsBanner,
                                onClearExternalBanner = { settingsBanner = null },
                                onClose = { showSettingsScreen = false },
                                onSelectLanguage = { chosen ->
                                    language = chosen
                                    prefs.language = chosen
                                },
                                onSelectTheme = { chosen ->
                                    themeId = chosen
                                    prefs.themeId = chosen.id
                                },
                                onChangeFontSize = { pct ->
                                    fontSizePercent = pct
                                    prefs.fontSizePercent = pct
                                    WolfApp.applyRuntimePreferences(runtime, prefs)
                                },
                                onSelectSearchEngine = { engine ->
                                    searchEngine = engine
                                    prefs.searchEngine = engine
                                    activeCustomSearchEngineId = ""
                                    prefs.activeCustomSearchEngineId = ""
                                },
                                onUpdateShortcuts = { updated ->
                                    shortcuts = updated
                                    prefs.saveShortcuts(updated)
                                    FaviconManager.preloadUrls(this@MainActivity, updated.map { it.url })
                                },
                                onToggleDefaultDesktop = { enabled ->
                                    defaultDesktopMode = enabled
                                    prefs.defaultDesktopMode = enabled
                                },
                                onToggleJavascript = { enabled ->
                                    javascriptEnabled = enabled
                                    prefs.javascriptEnabled = enabled
                                    WolfApp.applyRuntimePreferences(runtime, prefs)
                                },
                                onSelectDownloadMode = { mode ->
                                    downloadMode = mode
                                    prefs.downloadMode = mode
                                },
                                onToggleShowAppLink = { enabled ->
                                    showAppLinkIcon = enabled
                                    prefs.showAppLinkIcon = enabled
                                },
                                onToggleSecurePrivate = { enabled ->
                                    securePrivateMode = enabled
                                    prefs.securePrivateMode = enabled
                                },
                                onToggleTrackingProtection = { enabled ->
                                    trackingProtection = enabled
                                    prefs.trackingProtection = enabled
                                    tabs.forEach { it.session.settings.useTrackingProtection = enabled }
                                    WolfApp.applyRuntimePreferences(runtime, prefs)
                                },
                                onUpdateKeepAliveDomains = { updated ->
                                    keepAliveDomains = updated
                                    prefs.keepAliveDomains = updated
                                },
                                onClearBrowsingData = {
                                    runCatching {
                                        runtime.storageController.clearData(StorageController.ClearFlags.ALL)
                                    }
                                    TabPreviewStore.clearAll(this@MainActivity)
                                },
                                onClearHistory = {
                                    HistoryStore.clear(this@MainActivity)
                                    RecentlyClosedStore.clear(this@MainActivity)
                                    VisitCounterStore.clear(this@MainActivity)
                                    history = emptyList()
                                    recentlyClosed = emptyList()
                                    visitStats = emptyList()
                                },
                                onResetSettings = {
                                    deleteInternalWallpaper(wallpaperUri)
                                    prefs.resetSettings()
                                    reloadAllFromPrefs()
                                },
                                onOpenExtensions = {
                                    showSettingsScreen = false
                                    extensionManager.refresh()
                                    openExtensionsTrigger++
                                },
                                onOpenFirefoxStore = openFirefoxStore,
                                onCheckUpdates = {
                                    if (updateState !is UpdateState.Checking && updateState !is UpdateState.Downloading) {
                                        scope.launch {
                                            updateState = UpdateState.Checking
                                            updateState = AppUpdater.checkLatestRelease()
                                        }
                                    }
                                },
                                onDownloadUpdate = { info ->
                                    if (updateState !is UpdateState.Downloading) {
                                        scope.launch {
                                            updateState = UpdateState.Downloading(0, info)
                                            val result = AppUpdater.downloadApk(this@MainActivity, info) { pct ->
                                                updateState = UpdateState.Downloading(pct, info)
                                            }
                                            result.onSuccess { file ->
                                                updateState = UpdateState.ReadyToInstall(file, info)
                                                AppUpdater.installApk(this@MainActivity, file)
                                            }.onFailure { err ->
                                                val fallback = if (activeStrings.isTurkish) "İndirme başarısız" else "Download failed"
                                                updateState = UpdateState.Error(err.localizedMessage ?: fallback)
                                            }
                                        }
                                    }
                                },
                                onInstallUpdate = { ready ->
                                    AppUpdater.installApk(this@MainActivity, ready.apkFile)
                                }
                            )
                        }

                        if (nightFilterPercent > 0) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color(0xFFFF8C00).copy(alpha = (nightFilterPercent / 100f) * 0.42f))
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations && ::prefs.isInitialized) {
            com.wolfbrowser.app.browser.MediaHub.onAppHidden(prefs.backgroundAudio)
        }
    }

    override fun onDestroy() {
        if (isFinishing) {
            com.wolfbrowser.app.browser.MediaHub.stop()
            if (::prefs.isInitialized && ::runtime.isInitialized && prefs.clearOnExit) {
                runCatching {
                    runtime.storageController.clearData(StorageController.ClearFlags.ALL)
                }
            }
            extensionManagerRef?.closePopup()
            tabsRef.toList().forEach { it.close() }
            tabsRef.clear()
        }
        if (com.wolfbrowser.app.browser.SystemBridge.current === systemBridge) {
            com.wolfbrowser.app.browser.SystemBridge.current = null
        }
        super.onDestroy()
    }
}