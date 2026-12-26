package com.wolfbrowser.app

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.wolfbrowser.app.browser.BrowserTab
import com.wolfbrowser.app.browser.DownloadHelper
import com.wolfbrowser.app.browser.ExtensionManager
import com.wolfbrowser.app.data.PreferencesStore
import com.wolfbrowser.app.data.SavedTabState
import com.wolfbrowser.app.data.isUrlKeepAlive
import com.wolfbrowser.app.theme.WolfTheme
import com.wolfbrowser.app.theme.WolfThemeId
import com.wolfbrowser.app.ui.WolfBrowserScreen
import com.wolfbrowser.app.update.AppUpdater
import com.wolfbrowser.app.update.UpdateState
import kotlinx.coroutines.launch
import org.mozilla.geckoview.GeckoRuntime

class MainActivity : ComponentActivity() {
    private lateinit var runtime: GeckoRuntime
    private lateinit var prefs: PreferencesStore
    private lateinit var downloadHelper: DownloadHelper
    private val tabsRef = mutableListOf<BrowserTab>()
    private var extensionManagerRef: ExtensionManager? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        runtime = WolfApp.getRuntime(this)
        prefs = PreferencesStore(this)
        downloadHelper = DownloadHelper(this)

        setContent {
            val scope = rememberCoroutineScope()
            var themeId by remember { mutableStateOf(WolfThemeId.fromId(prefs.themeId)) }
            var searchEngine by remember { mutableStateOf(prefs.searchEngine) }
            var downloadMode by remember { mutableStateOf(prefs.downloadMode) }
            var securePrivateMode by remember { mutableStateOf(prefs.securePrivateMode) }
            var trackingProtection by remember { mutableStateOf(prefs.trackingProtection) }
            var keepAliveDomains by remember { mutableStateOf(prefs.keepAliveDomains) }
            var isPrivateMode by remember { mutableStateOf(false) }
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
                            val fresh = createTab(false, false, "wolf://home", "Yeni Sekme", false)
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
                        val child = createTab(priv, true, "wolf://home", if (priv) "Gizli Sekme" else "Yeni Sekme", false)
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
                    onDownloadRequested = { response, referer ->
                        runOnUiThread {
                            downloadHelper.handleIncoming(response, referer, downloadMode)
                        }
                    },
                    onStateChanged = {
                        if (!isPriv) persistNormalTabs()
                    }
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
                    val fresh = createTab(false, false, "wolf://home", "Yeni Sekme", false)
                    activeNormalTabId = fresh.id
                }
            }

            val switchMode: (Boolean) -> Unit = { targetPrivate ->
                if (targetPrivate) {
                    val existingPriv = tabs.filter { it.isPrivate }
                    if (existingPriv.isEmpty()) {
                        val freshPriv = createTab(true, false, "wolf://home", "Gizli Sekme", false)
                        activePrivateTabId = freshPriv.id
                    } else if (existingPriv.none { it.id == activePrivateTabId }) {
                        activePrivateTabId = existingPriv.last().id
                    }
                    isPrivateMode = true
                } else {
                    val existingNormal = tabs.filter { !it.isPrivate }
                    if (existingNormal.isEmpty()) {
                        val freshNormal = createTab(false, false, "wolf://home", "Yeni Sekme", false)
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
                    isPrivateProvider = { isPrivateMode },
                    onOpenTabUrl = { extUrl, makeActive ->
                        val created = createTab(isPrivateMode, false, extUrl, "Eklenti", false)
                        created.ensureActivated(runtime, trackingProtection)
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

            LaunchedEffect(isPrivateMode, securePrivateMode) {
                if (isPrivateMode && securePrivateMode) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                }
            }

            LaunchedEffect(activeTab.id, keepAliveDomains, tabs.size) {
                tabs.forEach { tab ->
                    if (tab.id == activeTab.id) {
                        tab.session.setActive(true)
                    } else {
                        tab.setBackgroundActive(isUrlKeepAlive(tab.url.value, keepAliveDomains))
                    }
                }
                if (!isPrivateMode) persistNormalTabs()
            }

            LaunchedEffect(Unit) {
                val check = AppUpdater.checkLatestRelease()
                if (check is UpdateState.Available) {
                    updateState = check
                }
            }

            WolfTheme(themeId = themeId, isPrivateMode = isPrivateMode) {
                WolfBrowserScreen(
                    runtime = runtime,
                    allTabs = tabs,
                    visibleTabs = visibleTabs,
                    activeTab = activeTab,
                    isPrivateMode = isPrivateMode,
                    themeId = themeId,
                    searchEngine = searchEngine,
                    downloadMode = downloadMode,
                    securePrivateMode = securePrivateMode,
                    trackingProtection = trackingProtection,
                    keepAliveDomains = keepAliveDomains,
                    extensionManager = extensionManager,
                    downloadHelper = downloadHelper,
                    updateState = updateState,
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
                        val created = createTab(priv, false, "wolf://home", if (priv) "Gizli Sekme" else "Yeni Sekme", false)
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
                    onSelectTheme = { chosen ->
                        themeId = chosen
                        prefs.themeId = chosen.id
                    },
                    onSelectSearchEngine = { engine ->
                        searchEngine = engine
                        prefs.searchEngine = engine
                    },
                    onSelectDownloadMode = { mode ->
                        downloadMode = mode
                        prefs.downloadMode = mode
                    },
                    onToggleSecurePrivate = { enabled ->
                        securePrivateMode = enabled
                        prefs.securePrivateMode = enabled
                    },
                    onToggleTrackingProtection = { enabled ->
                        trackingProtection = enabled
                        prefs.trackingProtection = enabled
                        tabs.forEach { it.session.settings.useTrackingProtection = enabled }
                    },
                    onUpdateKeepAliveDomains = { updated ->
                        keepAliveDomains = updated
                        prefs.keepAliveDomains = updated
                    },
                    onPickLocalXpi = {
                        xpiPicker.launch(arrayOf("application/x-xpinstall", "application/octet-stream", "*/*"))
                    },
                    onCheckUpdates = {
                        scope.launch {
                            updateState = UpdateState.Checking
                            updateState = AppUpdater.checkLatestRelease()
                        }
                    },
                    onDownloadUpdate = { info ->
                        scope.launch {
                            updateState = UpdateState.Downloading(0, info)
                            val result = AppUpdater.downloadApk(this@MainActivity, info) { pct ->
                                updateState = UpdateState.Downloading(pct, info)
                            }
                            result.onSuccess { file ->
                                updateState = UpdateState.ReadyToInstall(file, info)
                                AppUpdater.installApk(this@MainActivity, file)
                            }.onFailure { err ->
                                updateState = UpdateState.Error(err.localizedMessage ?: "Indirme basarisiz")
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

    override fun onDestroy() {
        if (isFinishing) {
            extensionManagerRef?.closePopup()
            tabsRef.toList().forEach { it.close() }
            tabsRef.clear()
        }
        super.onDestroy()
    }
}