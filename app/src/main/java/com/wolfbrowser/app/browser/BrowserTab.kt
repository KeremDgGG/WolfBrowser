package com.wolfbrowser.app.browser

import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import org.mozilla.geckoview.AllowOrDeny
import org.mozilla.geckoview.GeckoResult
import org.mozilla.geckoview.GeckoRuntime
import org.mozilla.geckoview.GeckoSession
import org.mozilla.geckoview.GeckoSessionSettings
import org.mozilla.geckoview.WebResponse
import java.util.UUID
import java.util.concurrent.atomic.AtomicBoolean

data class FlatChoiceOption(
    val id: String?,
    val label: String,
    val selected: Boolean,
    val disabled: Boolean,
    val isGroupHeader: Boolean = false,
    val isSeparator: Boolean = false
)

sealed class WebPromptRequest(
    private val dismissAction: () -> Unit
) {
    private val resolved = AtomicBoolean(false)

    protected fun tryResolve(action: () -> Unit) {
        if (resolved.compareAndSet(false, true)) {
            action()
        }
    }

    fun dismiss() = tryResolve(dismissAction)

    class Choice(
        val title: String?,
        val message: String?,
        val multiple: Boolean,
        val options: List<FlatChoiceOption>,
        private val confirmSingleAction: (String) -> Unit,
        private val confirmMultipleAction: (List<String>) -> Unit,
        dismissAction: () -> Unit
    ) : WebPromptRequest(dismissAction) {
        fun confirmSingle(id: String) = tryResolve { confirmSingleAction(id) }
        fun confirmMultiple(ids: List<String>) = tryResolve { confirmMultipleAction(ids) }
    }

    class Alert(
        val title: String?,
        val message: String?,
        dismissAction: () -> Unit
    ) : WebPromptRequest(dismissAction)

    class Confirm(
        val title: String?,
        val message: String?,
        private val confirmAction: (Boolean) -> Unit,
        dismissAction: () -> Unit
    ) : WebPromptRequest(dismissAction) {
        fun answer(accepted: Boolean) = tryResolve { confirmAction(accepted) }
    }

    class Text(
        val title: String?,
        val message: String?,
        val defaultValue: String,
        private val confirmAction: (String) -> Unit,
        dismissAction: () -> Unit
    ) : WebPromptRequest(dismissAction) {
        fun submit(text: String) = tryResolve { confirmAction(text) }
    }
}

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
    private val mainHandler = Handler(Looper.getMainLooper())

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
    val hasPainted = mutableStateOf(false)
    val pendingPrompt = mutableStateOf<WebPromptRequest?>(null)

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

            override fun onFirstComposite(session: GeckoSession) {
                hasPainted.value = true
                Log.d("WolfTab", "onFirstComposite id=${id.take(6)} url=${this@BrowserTab.url.value}")
            }

            override fun onPaintStatusReset(session: GeckoSession) {
                hasPainted.value = false
            }

            override fun onCrash(session: GeckoSession) {
                Log.w("WolfTab", "onCrash id=${id.take(6)} url=${this@BrowserTab.url.value}")
                hasPainted.value = false
                isLoading.value = false
                if (this@BrowserTab.url.value != "wolf://home") needsLazyLoad = true
            }

            override fun onKill(session: GeckoSession) {
                Log.w("WolfTab", "onKill id=${id.take(6)} url=${this@BrowserTab.url.value}")
                hasPainted.value = false
                isLoading.value = false
                if (this@BrowserTab.url.value != "wolf://home") needsLazyLoad = true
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

        session.promptDelegate = object : GeckoSession.PromptDelegate {
            override fun onChoicePrompt(
                session: GeckoSession,
                prompt: GeckoSession.PromptDelegate.ChoicePrompt
            ): GeckoResult<GeckoSession.PromptDelegate.PromptResponse> {
                val result = GeckoResult<GeckoSession.PromptDelegate.PromptResponse>()
                val request = WebPromptRequest.Choice(
                    title = prompt.title?.takeIf { it.isNotBlank() },
                    message = prompt.message?.takeIf { it.isNotBlank() },
                    multiple = prompt.type == GeckoSession.PromptDelegate.ChoicePrompt.Type.MULTIPLE,
                    options = flattenChoices(prompt.choices),
                    confirmSingleAction = { chosenId ->
                        if (!prompt.isComplete) result.complete(prompt.confirm(chosenId))
                    },
                    confirmMultipleAction = { chosenIds ->
                        if (!prompt.isComplete) result.complete(prompt.confirm(chosenIds.toTypedArray()))
                    },
                    dismissAction = {
                        if (!prompt.isComplete) result.complete(prompt.dismiss())
                    }
                )
                postPrompt(request)
                return result
            }

            override fun onAlertPrompt(
                session: GeckoSession,
                prompt: GeckoSession.PromptDelegate.AlertPrompt
            ): GeckoResult<GeckoSession.PromptDelegate.PromptResponse> {
                val result = GeckoResult<GeckoSession.PromptDelegate.PromptResponse>()
                postPrompt(
                    WebPromptRequest.Alert(
                        title = prompt.title?.takeIf { it.isNotBlank() },
                        message = prompt.message?.takeIf { it.isNotBlank() },
                        dismissAction = {
                            if (!prompt.isComplete) result.complete(prompt.dismiss())
                        }
                    )
                )
                return result
            }

            override fun onButtonPrompt(
                session: GeckoSession,
                prompt: GeckoSession.PromptDelegate.ButtonPrompt
            ): GeckoResult<GeckoSession.PromptDelegate.PromptResponse> {
                val result = GeckoResult<GeckoSession.PromptDelegate.PromptResponse>()
                postPrompt(
                    WebPromptRequest.Confirm(
                        title = prompt.title?.takeIf { it.isNotBlank() },
                        message = prompt.message?.takeIf { it.isNotBlank() },
                        confirmAction = { accepted ->
                            if (!prompt.isComplete) {
                                val btn = if (accepted) {
                                    GeckoSession.PromptDelegate.ButtonPrompt.Type.POSITIVE
                                } else {
                                    GeckoSession.PromptDelegate.ButtonPrompt.Type.NEGATIVE
                                }
                                result.complete(prompt.confirm(btn))
                            }
                        },
                        dismissAction = {
                            if (!prompt.isComplete) result.complete(prompt.dismiss())
                        }
                    )
                )
                return result
            }

            override fun onTextPrompt(
                session: GeckoSession,
                prompt: GeckoSession.PromptDelegate.TextPrompt
            ): GeckoResult<GeckoSession.PromptDelegate.PromptResponse> {
                val result = GeckoResult<GeckoSession.PromptDelegate.PromptResponse>()
                postPrompt(
                    WebPromptRequest.Text(
                        title = prompt.title?.takeIf { it.isNotBlank() },
                        message = prompt.message?.takeIf { it.isNotBlank() },
                        defaultValue = prompt.defaultValue.orEmpty(),
                        confirmAction = { value ->
                            if (!prompt.isComplete) result.complete(prompt.confirm(value))
                        },
                        dismissAction = {
                            if (!prompt.isComplete) result.complete(prompt.dismiss())
                        }
                    )
                )
                return result
            }
        }
    }

    private fun postPrompt(request: WebPromptRequest) {
        mainHandler.post {
            pendingPrompt.value?.dismiss()
            pendingPrompt.value = request
        }
    }

    private fun flattenChoices(
        choices: Array<GeckoSession.PromptDelegate.ChoicePrompt.Choice>
    ): List<FlatChoiceOption> {
        val out = mutableListOf<FlatChoiceOption>()
        fun walk(list: Array<GeckoSession.PromptDelegate.ChoicePrompt.Choice>) {
            for (item in list) {
                if (item.separator) {
                    out.add(FlatChoiceOption(id = null, label = "", selected = false, disabled = true, isSeparator = true))
                } else if (!item.items.isNullOrEmpty()) {
                    out.add(
                        FlatChoiceOption(
                            id = null,
                            label = item.label.orEmpty(),
                            selected = false,
                            disabled = true,
                            isGroupHeader = true
                        )
                    )
                    walk(item.items!!)
                } else {
                    out.add(
                        FlatChoiceOption(
                            id = item.id,
                            label = item.label.orEmpty(),
                            selected = item.selected,
                            disabled = item.disabled
                        )
                    )
                }
            }
        }
        walk(choices)
        return out
    }

    fun ensureOpened(runtime: GeckoRuntime, trackingProtection: Boolean) {
        session.settings.useTrackingProtection = trackingProtection
        if (!session.isOpen && (!openedByGecko || needsLazyLoad)) {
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
            hasPainted.value = false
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
        pendingPrompt.value?.dismiss()
        pendingPrompt.value = null
        if (session.isOpen) {
            session.close()
        }
    }
}
