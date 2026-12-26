package com.wolfbrowser.app.browser

import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import org.mozilla.geckoview.GeckoResult
import org.mozilla.geckoview.GeckoRuntime
import org.mozilla.geckoview.GeckoSession
import org.mozilla.geckoview.GeckoSessionSettings
import java.util.UUID

class BrowserTab(
    val id: String = UUID.randomUUID().toString(),
    val isPrivate: Boolean = false,
    initialUrl: String = "wolf://home",
    private val openedByGecko: Boolean = false,
    private val onNewSessionRequested: (isPrivate: Boolean) -> BrowserTab,
    private val onCloseRequested: (tabId: String) -> Unit
) {
    val session: GeckoSession = GeckoSession(
        GeckoSessionSettings.Builder()
            .usePrivateMode(isPrivate)
            .build()
    )

    val url = mutableStateOf(initialUrl)
    val title = mutableStateOf(if (isPrivate) "Gizli Sekme" else "Yeni Sekme")
    val progress = mutableIntStateOf(0)
    val isLoading = mutableStateOf(false)
    val canGoBack = mutableStateOf(false)
    val canGoForward = mutableStateOf(false)
    val desktopMode = mutableStateOf(false)

    init {
        session.navigationDelegate = object : GeckoSession.NavigationDelegate {
            override fun onLocationChange(
                session: GeckoSession,
                url: String?,
                perms: MutableList<GeckoSession.PermissionDelegate.ContentPermission>,
                hasUserGesture: Boolean
            ) {
                if (!url.isNullOrBlank() && url != "about:blank") {
                    this@BrowserTab.url.value = url
                }
            }

            override fun onCanGoBack(session: GeckoSession, canGoBack: Boolean) {
                this@BrowserTab.canGoBack.value = canGoBack
            }

            override fun onCanGoForward(session: GeckoSession, canGoForward: Boolean) {
                this@BrowserTab.canGoForward.value = canGoForward
            }

            override fun onNewSession(session: GeckoSession, uri: String): GeckoResult<GeckoSession>? {
                val created = onNewSessionRequested(isPrivate)
                return GeckoResult.fromValue(created.session)
            }
        }

        session.contentDelegate = object : GeckoSession.ContentDelegate {
            override fun onTitleChange(session: GeckoSession, title: String?) {
                if (!title.isNullOrBlank()) {
                    this@BrowserTab.title.value = title
                }
            }

            override fun onCloseRequest(session: GeckoSession) {
                onCloseRequested(id)
            }
        }

        session.progressDelegate = object : GeckoSession.ProgressDelegate {
            override fun onPageStart(session: GeckoSession, url: String) {
                if (url != "about:blank") {
                    this@BrowserTab.url.value = url
                    isLoading.value = true
                }
            }

            override fun onPageStop(session: GeckoSession, success: Boolean) {
                isLoading.value = false
                progress.intValue = 100
            }

            override fun onProgressChange(session: GeckoSession, progress: Int) {
                this@BrowserTab.progress.intValue = progress
                if (progress >= 100) isLoading.value = false
            }
        }
    }

    fun ensureOpen(runtime: GeckoRuntime) {
        if (!openedByGecko && !session.isOpen) {
            session.open(runtime)
        }
    }

    fun navigate(targetUrl: String, runtime: GeckoRuntime) {
        url.value = targetUrl
        if (targetUrl == "wolf://home") {
            title.value = if (isPrivate) "Gizli Sekme" else "Yeni Sekme"
            isLoading.value = false
            canGoBack.value = false
            return
        }
        ensureOpen(runtime)
        session.loadUri(targetUrl)
    }

    fun toggleDesktopMode(runtime: GeckoRuntime) {
        desktopMode.value = !desktopMode.value
        session.settings.userAgentMode = if (desktopMode.value) {
            GeckoSessionSettings.USER_AGENT_MODE_DESKTOP
        } else {
            GeckoSessionSettings.USER_AGENT_MODE_MOBILE
        }
        if (url.value != "wolf://home") {
            ensureOpen(runtime)
            session.reload()
        }
    }

    fun close() {
        if (session.isOpen) {
            session.close()
        }
    }
}