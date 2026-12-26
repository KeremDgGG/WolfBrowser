package com.wolfbrowser.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.wolfbrowser.app.browser.BrowserTab
import com.wolfbrowser.app.data.PreferencesStore
import com.wolfbrowser.app.data.SearchEngine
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
    private val tabsRef = mutableListOf<BrowserTab>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        runtime = WolfApp.getRuntime(this)
        prefs = PreferencesStore(this)

        setContent {
            val scope = rememberCoroutineScope()
            var themeId by remember { mutableStateOf(WolfThemeId.fromId(prefs.themeId)) }
            var searchEngine by remember { mutableStateOf(prefs.searchEngine) }
            var updateState by remember { mutableStateOf<UpdateState>(UpdateState.Idle) }

            val tabs = remember { mutableStateListOf<BrowserTab>() }
            var activeTabId by remember { mutableStateOf("") }

            lateinit var createTab: (Boolean, Boolean) -> BrowserTab
            val closeTab: (String) -> Unit = { targetId ->
                val idx = tabs.indexOfFirst { it.id == targetId }
                if (idx >= 0) {
                    val removed = tabs.removeAt(idx)
                    tabsRef.remove(removed)
                    removed.close()
                    if (tabs.isEmpty()) {
                        val fresh = createTab(false, false)
                        activeTabId = fresh.id
                    } else if (activeTabId == targetId) {
                        activeTabId = tabs[(idx - 1).coerceAtLeast(0)].id
                    }
                }
            }

            createTab = { isPrivate, openedByGecko ->
                val created = BrowserTab(
                    isPrivate = isPrivate,
                    openedByGecko = openedByGecko,
                    onNewSessionRequested = { priv ->
                        val child = createTab(priv, true)
                        activeTabId = child.id
                        child
                    },
                    onCloseRequested = closeTab
                )
                tabs.add(created)
                tabsRef.add(created)
                created
            }

            if (tabs.isEmpty()) {
                val initial = createTab(false, false)
                activeTabId = initial.id
            }

            val activeTab = tabs.firstOrNull { it.id == activeTabId } ?: tabs.first()

            LaunchedEffect(Unit) {
                val check = AppUpdater.checkLatestRelease()
                if (check is UpdateState.Available) {
                    updateState = check
                }
            }

            WolfTheme(themeId = themeId) {
                WolfBrowserScreen(
                    runtime = runtime,
                    tabs = tabs,
                    activeTab = activeTab,
                    themeId = themeId,
                    searchEngine = searchEngine,
                    updateState = updateState,
                    onSelectTab = { activeTabId = it },
                    onNewTab = { isPriv ->
                        val created = createTab(isPriv, false)
                        activeTabId = created.id
                    },
                    onCloseTab = closeTab,
                    onSelectTheme = { chosen ->
                        themeId = chosen
                        prefs.themeId = chosen.id
                    },
                    onSelectSearchEngine = { engine ->
                        searchEngine = engine
                        prefs.searchEngine = engine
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
            tabsRef.toList().forEach { it.close() }
            tabsRef.clear()
        }
        super.onDestroy()
    }
}