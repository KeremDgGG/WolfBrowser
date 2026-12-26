package com.wolfbrowser.app

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.wolfbrowser.app.browser.BrowserTab
import com.wolfbrowser.app.browser.DownloadHelper
import com.wolfbrowser.app.browser.ExtensionManager
import com.wolfbrowser.app.data.BookmarkEntry
import com.wolfbrowser.app.data.BookmarksStore
import com.wolfbrowser.app.data.PreferencesStore
import com.wolfbrowser.app.theme.CustomThemeColors
import com.wolfbrowser.app.data.SavedTabState
import com.wolfbrowser.app.data.WolfStrings
import com.wolfbrowser.app.data.isUrlKeepAlive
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
import org.mozilla.geckoview.StorageController

class MainActivity : ComponentActivity() {
    private lateinit var runtime: GeckoRuntime
    private lateinit var prefs: PreferencesStore
    private lateinit var downloadHelper: DownloadHelper
    private val tabsRef = mutableListOf<BrowserTab>()
    private var extensionManagerRef: ExtensionManager? = null

    @Volatile
    private lateinit var activeStrings: WolfStrings

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        runtime = WolfApp.getRuntime(this)
        prefs = PreferencesStore(this)
        activeStrings = resolveWolfStrings(prefs.language)
        downloadHelper = DownloadHelper(this) { activeStrings }

        setContent {
            val scope = rememberCoroutineScope()
            var language by remember { mutableStateOf(prefs.language) }
            val s = remember(language) {
                resolveWolfStrings(language).also { activeStrings = it }
            }

            var themeId by remember { mutableStateOf(WolfThemeId.fromId(prefs.themeId)) }
            var customThemeColors by remember { mutableStateOf(prefs.loadCustomTheme()) }
            var bookmarks by remember { mutableStateOf(BookmarksStore.load(this@MainActivity)) }
            var strictTrackingMode by remember { mutableStateOf(prefs.strictTrackingMode) }
            var httpsOnlyMode by remember { mutableStateOf(prefs.httpsOnlyMode) }
            var doNotTrack by remember { mutableStateOf(prefs.doNotTrack) }
            var clearOnExit by remember { mutableStateOf(prefs.clearOnExit) }
            var blockAutoplay by remember { mutableStateOf(prefs.blockAutoplay) }
            var tabSleepMinutes by remember { mutableIntStateOf(prefs.tabSleepMinutes) }
            var fontSizePercent by remember { mutableIntStateOf(prefs.fontSizePercent) }
            var searchEngine by remember { mutableStateOf(prefs.searchEngine) }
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

            val tabs = remember { mutableStateListOf<BrowserTab>() }
            var activeNormalTabId by remember { mutableStateOf("") }
            var activePrivateTabId by remember { mutableStateOf("") }

            val persistNormalTabs: () -> Unit = {
                val normal = tabs.filter { !it.isPrivate }
                val idx = normal.indexOfFirst { it.id == activeNormalTabId }.coerceAtLeast(0)
                prefs.saveNormalTabs(
                    tabs = normal.map { SavedTabState(it.url.value, it.title.value, it.desktopMode.value) },
                    activeIndex = idx
                )
            }

            lateinit var createTab: (Boolean, Boolean, String, String, Boolean) -> BrowserTab
            val closeTab: (String) -> Unit = { targetId ->
                val idx = tabs.indexOfFirst { it.id == targetId }
                if (idx >= 0) {
                    val removed = tabs[idx]
                    val wasPrivate = removed.isPrivate
                    tabs.removeAt(idx)
                    tabsRef.remove(removed)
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
                            val fresh = createTab(false, false, "wolf://home", activeStrings.newTab, defaultDesktopMode)
                            activeNormalTabId = fresh.id
                        } else if (activeNormalTabId == targetId) {
                            activeNormalTabId = sameMode.last().id
                        }
                        persistNormalTabs()
                    }
                }
            }

            createTab = { isPriv, openedByGecko, initUrl, initTitle, desktop ->
                val created = BrowserTab(
                    isPrivate = isPriv,
                    initialUrl = initUrl,
                    initialTitle = initTitle,
                    initialDesktopMode = desktop,
                    openedByGecko = openedByGecko,
                    trackingProtection = trackingProtection,
                    onNewSessionRequested = { priv ->
                        val child = createTab(
                            priv,
                            true,
                            "wolf://home",
                            if (priv) activeStrings.privateTab else activeStrings.newTab,
                            defaultDesktopMode
                        )
                        if (priv) {
                            activePrivateTabId = child.id
                            isPrivateMode = true
                        } else {
                            activeNormalTabId = child.id
                            isPrivateMode = false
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
                    isTurkishProvider = { activeStrings.isTurkish }
                )
                tabs.add(created)
                tabsRef.add(created)
                if (!isPriv) persistNormalTabs()
                created
            }

            if (tabs.isEmpty()) {
                val restored = prefs.loadNormalTabs()
                if (restored.tabs.isNotEmpty()) {
                    restored.tabs.forEach { st ->
                        createTab(false, false, st.url, st.title, st.desktopMode)
                    }
                    activeNormalTabId = tabs.getOrNull(restored.activeIndex)?.id ?: tabs.first().id
                } else {
                    val fresh = createTab(false, false, "wolf://home", activeStrings.newTab, defaultDesktopMode)
                    activeNormalTabId = fresh.id
                }
            }

            val switchMode: (Boolean) -> Unit = { targetPrivate ->
                if (targetPrivate) {
                    val existingPriv = tabs.filter { it.isPrivate }
                    if (existingPriv.isEmpty()) {
                        val freshPriv = createTab(true, false, "wolf://home", activeStrings.privateTab, defaultDesktopMode)
                        activePrivateTabId = freshPriv.id
                    } else if (existingPriv.none { it.id == activePrivateTabId }) {
                        activePrivateTabId = existingPriv.last().id
                    }
                    isPrivateMode = true
                } else {
                    val existingNormal = tabs.filter { !it.isPrivate }
                    if (existingNormal.isEmpty()) {
                        val freshNormal = createTab(false, false, "wolf://home", activeStrings.newTab, defaultDesktopMode)
                        activeNormalTabId = freshNormal.id
                    } else if (existingNormal.none { it.id == activeNormalTabId }) {
                        activeNormalTabId = existingNormal.last().id
                    }
                    isPrivateMode = false
                }
            }

            val extensionManager = remember {
                ExtensionManager(
                    context = this@MainActivity,
                    runtime = runtime,
                    stringsProvider = { activeStrings },
                    isPrivateProvider = { isPrivateMode },
                    onOpenTabUrl = { extUrl, makeActive ->
                        val created = createTab(isPrivateMode, false, extUrl, activeStrings.extensions, defaultDesktopMode)
                        created.ensureOpened(runtime, trackingProtection)
                        if (makeActive) {
                            if (isPrivateMode) activePrivateTabId = created.id
                            else activeNormalTabId = created.id
                        }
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
                ?: tabs.first()

            val openFirefoxStore: () -> Unit = {
                showSettingsScreen = false
                val storeUrl = if (s.isTurkish) {
                    "https://addons.mozilla.org/tr/android/"
                } else {
                    "https://addons.mozilla.org/en-US/android/"
                }
                if (activeTab.url.value == "wolf://home") {
                    activeTab.navigate(storeUrl, runtime, trackingProtection, if (isPrivateMode) s.privateTab else s.newTab)
                } else {
                    val created = createTab(isPrivateMode, false, storeUrl, "Firefox Add-ons", false)
                    created.ensureOpened(runtime, trackingProtection)
                    if (isPrivateMode) activePrivateTabId = created.id
                    else {
                        activeNormalTabId = created.id
                        persistNormalTabs()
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
            LaunchedEffect(activeTab.id, keepAliveDomains, tabSleepMinutes, tabs.size) {
                val prevId = previousActiveTabId
                if (prevId.isNotEmpty() && prevId != activeTab.id) {
                    tabs.firstOrNull { it.id == prevId }?.markActive()
                }
                previousActiveTabId = activeTab.id
                activeTab.markActive()
                if (!isPrivateMode) persistNormalTabs()

                if (tabSleepMinutes <= 0) {
                    tabs.forEach { tab ->
                        if (tab.id != activeTab.id && tab.isSleeping.value && tab.url.value != "wolf://home") {
                            tab.setBackgroundActive(true)
                        }
                    }
                    return@LaunchedEffect
                }

                while (true) {
                    tabs.forEach { tab ->
                        if (tab.id != activeTab.id && tab.url.value != "wolf://home") {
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

            WolfTheme(themeId = themeId, isPrivateMode = isPrivateMode, customColors = customThemeColors) {
                Box(modifier = Modifier.fillMaxSize()) {
                    WolfBrowserScreen(
                        s = s,
                        runtime = runtime,
                        allTabs = tabs,
                        visibleTabs = visibleTabs,
                        activeTab = activeTab,
                        isPrivateMode = isPrivateMode,
                        searchEngine = searchEngine,
                        shortcuts = shortcuts,
                        showAppLinkIcon = showAppLinkIcon,
                        trackingProtection = trackingProtection,
                        keepAliveDomains = keepAliveDomains,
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
                                    activePrivateTabId = id
                                    isPrivateMode = true
                                } else {
                                    activeNormalTabId = id
                                    isPrivateMode = false
                                    persistNormalTabs()
                                }
                            }
                        },
                        onNewTab = { priv ->
                            val created = createTab(
                                priv,
                                false,
                                "wolf://home",
                                if (priv) activeStrings.privateTab else activeStrings.newTab,
                                defaultDesktopMode
                            )
                            if (priv) {
                                activePrivateTabId = created.id
                                isPrivateMode = true
                            } else {
                                activeNormalTabId = created.id
                                isPrivateMode = false
                                persistNormalTabs()
                            }
                        },
                        onCloseTab = closeTab,
                        onClearPrivateTabs = {
                            val toRemove = tabs.filter { it.isPrivate }.toList()
                            toRemove.forEach { tab ->
                                tabs.remove(tab)
                                tabsRef.remove(tab)
                                tab.close()
                            }
                            activePrivateTabId = ""
                            isPrivateMode = false
                        },
                        onOpenSettings = { showSettingsScreen = true },
                        onOpenFirefoxStore = openFirefoxStore,
                        onPickLocalXpi = {
                            xpiPicker.launch(arrayOf("application/x-xpinstall", "application/octet-stream", "*/*"))
                        }
                    )

                    if (showSettingsScreen) {
                        WolfSettingsScreen(
                        s = s,
                        currentUrl = activeTab.url.value,
                        language = language,
                        themeId = themeId,
                        fontSizePercent = fontSizePercent,
                        searchEngine = searchEngine,
                        shortcuts = shortcuts,
                        defaultDesktopMode = defaultDesktopMode,
                        javascriptEnabled = javascriptEnabled,
                        downloadMode = downloadMode,
                        showAppLinkIcon = showAppLinkIcon,
                        securePrivateMode = securePrivateMode,
                        trackingProtection = trackingProtection,
                        keepAliveDomains = keepAliveDomains,
                        installedExtensionCount = extensionManager.extensions.size,
                        updateState = updateState,
                        onClose = { showSettingsScreen = false },
                        onSelectLanguage = { chosen ->
                            language = chosen
                            prefs.language = chosen
                        },
                        customThemeColors = customThemeColors,
                        onUpdateCustomTheme = { updated ->
                            customThemeColors = updated
                            prefs.saveCustomTheme(updated)
                        },
                        bookmarks = bookmarks,
                        onUpdateBookmarks = { updated ->
                            bookmarks = updated
                            BookmarksStore.save(this@MainActivity, updated)
                        },
                        onOpenBookmarkUrl = { targetUrl ->
                            showSettingsScreen = false
                            activeTab.navigate(targetUrl, runtime, trackingProtection, if (isPrivateMode) s.privateTab else s.newTab)
                        },
                        strictTrackingMode = strictTrackingMode,
                        onToggleStrictTracking = { v ->
                            strictTrackingMode = v
                            prefs.strictTrackingMode = v
                            WolfApp.applyRuntimePreferences(runtime, prefs)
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
                        },
                        onUpdateShortcuts = { updated ->
                            shortcuts = updated
                            prefs.saveShortcuts(updated)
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
                        },
                        onResetSettings = {
                            prefs.resetSettings()
                            language = prefs.language
                            themeId = WolfThemeId.fromId(prefs.themeId)
                            customThemeColors = prefs.loadCustomTheme()
                            fontSizePercent = prefs.fontSizePercent
                            searchEngine = prefs.searchEngine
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
                            tabs.forEach { it.session.settings.useTrackingProtection = trackingProtection }
                            WolfApp.applyRuntimePreferences(runtime, prefs)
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
                }
            }
        }
    }

    override fun onDestroy() {
        if (isFinishing) {
            if (::prefs.isInitialized && ::runtime.isInitialized && prefs.clearOnExit) {
                runCatching {
                    runtime.storageController.clearData(StorageController.ClearFlags.ALL)
                }
            }
            extensionManagerRef?.closePopup()
            tabsRef.toList().forEach { it.close() }
            tabsRef.clear()
        }
        super.onDestroy()
    }
}
