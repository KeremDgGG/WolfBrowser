package com.wolfbrowser.app.browser

import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import org.mozilla.geckoview.AllowOrDeny
import org.mozilla.geckoview.GeckoResult
import org.mozilla.geckoview.GeckoRuntime
import org.mozilla.geckoview.GeckoSession
import org.mozilla.geckoview.GeckoSessionSettings
import org.mozilla.geckoview.WebResponse
import java.util.UUID

class BrowserTab(
    val id: String = UUID.randomUUID().toString(),
    val isPrivate: Boolean = false,
    initialUrl: String = "wolf://home",
    initialTitle: String = if (isPrivate) "Gizli Sekme" else "Yeni Sekme",
    initialDesktopMode: Boolean = false,
    val openedByGecko: Boolean = false,
    trackingProtection: Boolean = true,
    private val onNewSessionRequested: (isPrivate: Boolean) -> BrowserTab,
    private val onCloseRequested: (tabId: String) -> Unit,
    private val onExtensionDownloadRequested: (url: String) -> Unit,
    private val onDownloadRequested: (response: WebResponse, referer: String) -> Unit,
    private val onStateChanged: () -> Unit
) {
    val session: GeckoSession = GeckoSession(
        GeckoSessionSettings.Builder()
            .usePrivateMode(isPrivate)
            .useTrackingProtection(trackingProtection)
            .userAgentMode(
                if (initialDesktopMode) GeckoSessionSettings.USER_AGENT_MODE_DESKTOP
                else GeckoSessionSettings.USER_AGENT_MODE_MOBILE
            )
            .build()
    )

    val url = mutableStateOf(initialUrl)
    val title = mutableStateOf(initialTitle)
    val progress = mutableIntStateOf(0)
    val isLoading = mutableStateOf(false)
    val canGoBack = mutableStateOf(false)
    val canGoForward = mutableStateOf(false)
    val desktopMode = mutableStateOf(initialDesktopMode)

    private var needsLazyLoad: Boolean = !openedByGecko && initialUrl != "wolf://home"

    init {
        session.navigationDelegate = object : GeckoSession.NavigationDelegate {
            override fun onLoadRequest(
                session: GeckoSession,
                request: GeckoSession.NavigationDelegate.LoadRequest
            ): GeckoResult<AllowOrDeny>? {
                if (isXpiDownloadUrl(request.uri)) {
                    onExtensionDownloadRequested(request.uri)
                    return GeckoResult.fromValue(AllowOrDeny.DENY)
                }
                return null
            }

            override fun onLocationChange(
                session: GeckoSession,
                url: String?,
                perms: MutableList<GeckoSession.PermissionDelegate.ContentPermission>,
                hasUserGesture: Boolean
            ) {
                if (!url.isNullOrBlank() && url != "about:blank") {
                    this@BrowserTab.url.value = url
                    needsLazyLoad = false
                    onStateChanged()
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
                    onStateChanged()
                }
            }

            override fun onCloseRequest(session: GeckoSession) {
                onCloseRequested(id)
            }

            override fun onExternalResponse(session: GeckoSession, response: WebResponse) {
                val mime = response.headers.entries
                    .firstOrNull { it.key.equals("content-type", ignoreCase = true) }?.value.orEmpty()
                val disp = response.headers.entries
                    .firstOrNull { it.key.equals("content-disposition", ignoreCase = true) }?.value.orEmpty()
                if (mime.contains("xpinstall", ignoreCase = true) ||
                    disp.contains(".xpi", ignoreCase = true) ||
                    isXpiDownloadUrl(response.uri)
                ) {
                    runCatching { response.body?.close() }
                    onExtensionDownloadRequested(response.uri)
                } else {
                    onDownloadRequested(response, this@BrowserTab.url.value)
                }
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
                onStateChanged()
            }

            override fun onProgressChange(session: GeckoSession, progress: Int) {
                this@BrowserTab.progress.intValue = progress
                if (progress >= 100) isLoading.value = false
            }
        }
    }

    fun ensureOpened(runtime: GeckoRuntime, trackingProtection: Boolean) {
        session.settings.useTrackingProtection = trackingProtection
        if (!openedByGecko && !session.isOpen) {
            session.open(runtime)
        }
        if (needsLazyLoad && url.value != "wolf://home") {
            needsLazyLoad = false
            session.loadUri(url.value)
        }
    }

    fun ensureActivated(runtime: GeckoRuntime, trackingProtection: Boolean) {
        ensureOpened(runtime, trackingProtection)
        if (session.isOpen) {
            session.setActive(true)
        }
    }

    fun setBackgroundActive(keepAlive: Boolean) {
        if (session.isOpen) {
            session.setActive(keepAlive)
        }
    }

    fun navigate(targetUrl: String, runtime: GeckoRuntime, trackingProtection: Boolean, homeTitle: String) {
        url.value = targetUrl
        if (targetUrl == "wolf://home") {
            title.value = homeTitle
            isLoading.value = false
            canGoBack.value = false
            needsLazyLoad = false
            onStateChanged()
            return
        }
        needsLazyLoad = false
        ensureActivated(runtime, trackingProtection)
        session.loadUri(targetUrl)
        onStateChanged()
    }

    fun toggleDesktopMode(runtime: GeckoRuntime, trackingProtection: Boolean) {
        desktopMode.value = !desktopMode.value
        session.settings.userAgentMode = if (desktopMode.value) {
            GeckoSessionSettings.USER_AGENT_MODE_DESKTOP
        } else {
            GeckoSessionSettings.USER_AGENT_MODE_MOBILE
        }
        if (url.value != "wolf://home") {
            ensureActivated(runtime, trackingProtection)
            session.reload()
        }
        onStateChanged()
    }

    fun close() {
        if (session.isOpen) {
            session.close()
        }
    }
}
