package com.wolfbrowser.app.browser

import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import com.wolfbrowser.app.data.isUrlKeepAlive
import org.mozilla.geckoview.AllowOrDeny
import org.mozilla.geckoview.GeckoResult
import org.mozilla.geckoview.GeckoRuntime
import org.mozilla.geckoview.GeckoSession
import org.mozilla.geckoview.MediaSession
import org.mozilla.geckoview.WebRequestError
import org.mozilla.geckoview.GeckoSessionSettings
import org.mozilla.geckoview.WebResponse
import java.lang.reflect.Proxy
import java.util.Locale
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
    private val onStateChanged: () -> Unit,
    initialGroupId: String? = null,
    private val onPageVisited: (url: String, title: String) -> Unit = { _, _ -> },
    private val onTitleReady: (url: String, title: String) -> Unit = { _, _ -> },
    private val onTrackerBlocked: (count: Int) -> Unit = {},
    private val isTurkishProvider: () -> Boolean = { true }
) {
    private val mainHandler = Handler(Looper.getMainLooper())

    val url = mutableStateOf(initialUrl)
    val title = mutableStateOf(initialTitle)
    val progress = mutableIntStateOf(0)
    val isLoading = mutableStateOf(false)
    val canGoBack = mutableStateOf(false)
    val canGoForward = mutableStateOf(false)
    val desktopMode = mutableStateOf(initialDesktopMode)
    val hasPainted = mutableStateOf(false)
    val pendingPrompt = mutableStateOf<WebPromptRequest?>(null)
    val isFullScreen = mutableStateOf(false)
    private var failedUrl: String? = null
    private var showingError = false
    var videoIsPortrait = false
    val contextTarget = mutableStateOf<GeckoSession.ContentDelegate.ContextElement?>(null)
    val awaitingGeckoUri = mutableStateOf(openedByGecko)

    val groupId = mutableStateOf<String?>(initialGroupId)
    val lastActiveAt = mutableStateOf(System.currentTimeMillis())
    val blockedTrackerCount = mutableIntStateOf(0)
    val blockedCategories = mutableStateOf<Map<String, Int>>(emptyMap())
    val isSleeping = mutableStateOf(false)
    val isSecurePage = mutableStateOf(initialUrl.startsWith("https://", true))

    private var needsLazyLoad: Boolean = !openedByGecko && initialUrl != "wolf://home"
    private var initialTrackingProtection: Boolean = trackingProtection
    private val _session = mutableStateOf<GeckoSession?>(null)

    val session: GeckoSession
        get() = _session.value ?: error("BrowserTab session not initialized")

    init {
        _session.value = createGeckoSession(initialTrackingProtection)
    }

    private fun createGeckoSession(trackingProtectionEnabled: Boolean): GeckoSession {
        val created = GeckoSession(
            GeckoSessionSettings.Builder()
                .usePrivateMode(isPrivate)
                .useTrackingProtection(trackingProtectionEnabled)
                .userAgentMode(
                    if (desktopMode.value) GeckoSessionSettings.USER_AGENT_MODE_DESKTOP
                    else GeckoSessionSettings.USER_AGENT_MODE_MOBILE
                )
                .build()
        )
        attachDelegates(created)
        attachContentBlockingDelegate(created)
        return created
    }

    private fun attachDelegates(target: GeckoSession) {
        target.navigationDelegate = object : GeckoSession.NavigationDelegate {
            override fun onLoadError(
                session: GeckoSession,
                uri: String?,
                error: WebRequestError
            ): GeckoResult<String>? {
                if (session !== _session.value || uri.isNullOrBlank()) return null
                if (uri.startsWith(ErrorPage.PREFIX)) return null
                failedUrl = uri
                this@BrowserTab.url.value = uri
                isSecurePage.value = false
                return GeckoResult.fromValue(ErrorPage.build(uri, error.code, isTurkishProvider()))
            }

            override fun onLoadRequest(
                cbSession: GeckoSession,
                request: GeckoSession.NavigationDelegate.LoadRequest
            ): GeckoResult<AllowOrDeny>? {
                if (cbSession !== _session.value) return GeckoResult.fromValue(AllowOrDeny.DENY)
                if (isXpiDownloadUrl(request.uri)) {
                    onExtensionDownloadRequested(request.uri)
                    return GeckoResult.fromValue(AllowOrDeny.DENY)
                }
                return null
            }

            override fun onLocationChange(
                cbSession: GeckoSession,
                url: String?,
                perms: MutableList<GeckoSession.PermissionDelegate.ContentPermission>,
                hasUserGesture: Boolean
            ) {
                if (cbSession !== _session.value) return
                if (!url.isNullOrBlank() && url != "about:blank" && !url.startsWith(ErrorPage.PREFIX)) {
                    this@BrowserTab.url.value = url
                    this@BrowserTab.isSecurePage.value = url.startsWith("https://", true)
                    needsLazyLoad = false
                    awaitingGeckoUri.value = false
                    onStateChanged()
                }
            }

            override fun onCanGoBack(cbSession: GeckoSession, canGoBack: Boolean) {
                if (cbSession !== _session.value) return
                if (this@BrowserTab.url.value != "wolf://home") {
                    this@BrowserTab.canGoBack.value = canGoBack
                }
            }

            override fun onCanGoForward(cbSession: GeckoSession, canGoForward: Boolean) {
                if (cbSession !== _session.value) return
                if (this@BrowserTab.url.value != "wolf://home") {
                    this@BrowserTab.canGoForward.value = canGoForward
                }
            }

            override fun onNewSession(cbSession: GeckoSession, uri: String): GeckoResult<GeckoSession>? {
                if (cbSession !== _session.value) return null
                val created = onNewSessionRequested(isPrivate)
                return GeckoResult.fromValue(created.session)
            }
        }

        target.contentDelegate = object : GeckoSession.ContentDelegate {
            override fun onTitleChange(cbSession: GeckoSession, title: String?) {
                if (cbSession !== _session.value) return
                if (!title.isNullOrBlank() && this@BrowserTab.url.value != "wolf://home") {
                    this@BrowserTab.title.value = title
                    if (!isPrivate && this@BrowserTab.url.value.startsWith("http", true)) {
                        onTitleReady(this@BrowserTab.url.value, title)
                    }
                    onStateChanged()
                }
            }

            override fun onFullScreen(session: GeckoSession, fullScreen: Boolean) {
                if (session !== _session.value) return
                isFullScreen.value = fullScreen
            }

            override fun onContextMenu(
                session: GeckoSession,
                screenX: Int,
                screenY: Int,
                element: GeckoSession.ContentDelegate.ContextElement
            ) {
                if (session !== _session.value) return
                val hasLink = !element.linkUri.isNullOrBlank()
                val hasMedia = element.type != GeckoSession.ContentDelegate.ContextElement.TYPE_NONE &&
                    !element.srcUri.isNullOrBlank()
                if (hasLink || hasMedia) contextTarget.value = element
            }

            override fun onCloseRequest(cbSession: GeckoSession) {
                if (cbSession !== _session.value) return
                onCloseRequested(id)
            }

            override fun onFirstComposite(cbSession: GeckoSession) {
                if (cbSession !== _session.value) return
                hasPainted.value = true
                Log.d("WolfTab", "onFirstComposite id=${id.take(6)} url=${this@BrowserTab.url.value}")
            }

            override fun onPaintStatusReset(cbSession: GeckoSession) {
                if (cbSession !== _session.value) return
                hasPainted.value = false
            }

            override fun onCrash(cbSession: GeckoSession) {
                if (cbSession !== _session.value) return
                isFullScreen.value = false
                MediaHub.release(cbSession)
                Log.w("WolfTab", "onCrash id=${id.take(6)} url=${this@BrowserTab.url.value}")
                pendingPrompt.value?.dismiss()
                pendingPrompt.value = null
                hasPainted.value = false
                isLoading.value = false
                if (this@BrowserTab.url.value != "wolf://home") needsLazyLoad = true
                onStateChanged()
            }

            override fun onKill(cbSession: GeckoSession) {
                if (cbSession !== _session.value) return
                isFullScreen.value = false
                MediaHub.release(cbSession)
                Log.w("WolfTab", "onKill id=${id.take(6)} url=${this@BrowserTab.url.value}")
                pendingPrompt.value?.dismiss()
                pendingPrompt.value = null
                hasPainted.value = false
                isLoading.value = false
                if (this@BrowserTab.url.value != "wolf://home") needsLazyLoad = true
                onStateChanged()
            }

            override fun onExternalResponse(cbSession: GeckoSession, response: WebResponse) {
                if (cbSession !== _session.value) return
                val mime = response.headers.entries
                    .firstOrNull { it.key.equals("content-type", ignoreCase = true) }?.value.orEmpty()
                val disp = response.headers.entries
                    .firstOrNull { it.key.equals("content-disposition", ignoreCase = true) }?.value.orEmpty()
                if (mime.contains("xpinstall", ignoreCase = true) ||
                    disp.contains(".xpi", ignoreCase = true) ||
                    isXpiDownloadUrl(response.uri)
                ) {
                    val body = response.body
                    if (body != null) {
                        Thread { runCatching { body.close() } }.start()
                    }
                    onExtensionDownloadRequested(response.uri)
                } else {
                    onDownloadRequested(response, this@BrowserTab.url.value)
                }
            }
        }

        target.progressDelegate = object : GeckoSession.ProgressDelegate {
            override fun onPageStart(cbSession: GeckoSession, url: String) {
                if (cbSession !== _session.value) return
                showingError = url.startsWith(ErrorPage.PREFIX)
                if (url != "about:blank" && !showingError) {
                    failedUrl = null
                    pendingPrompt.value?.dismiss()
                    pendingPrompt.value = null
                    contextTarget.value = null
                    this@BrowserTab.url.value = url
                    this@BrowserTab.isSecurePage.value = url.startsWith("https://", true)
                    progress.intValue = 0
                    blockedTrackerCount.intValue = 0
                    blockedCategories.value = emptyMap()
                    isLoading.value = true
                }
            }

            override fun onPageStop(cbSession: GeckoSession, success: Boolean) {
                if (cbSession !== _session.value) return
                isLoading.value = false
                if (this@BrowserTab.url.value != "wolf://home") {
                    progress.intValue = 100
                }
                if (success && !showingError && !isPrivate && this@BrowserTab.url.value.startsWith("http", true)) {
                    onPageVisited(this@BrowserTab.url.value, this@BrowserTab.title.value)
                }
                onStateChanged()
            }

            override fun onProgressChange(cbSession: GeckoSession, progress: Int) {
                if (cbSession !== _session.value) return
                if (this@BrowserTab.url.value == "wolf://home") return
                this@BrowserTab.progress.intValue = progress
                if (progress >= 100) isLoading.value = false
            }
        }

        target.setPermissionDelegate(SitePermissions(isTurkishProvider))
        ReaderMode.attach(target)

        target.setMediaSessionDelegate(object : MediaSession.Delegate {
            override fun onPlay(session: GeckoSession, mediaSession: MediaSession) {
                val label = if (isPrivate) "Wolf Browser" else this@BrowserTab.title.value
                MediaHub.play(session, mediaSession, label)
            }

            override fun onPause(session: GeckoSession, mediaSession: MediaSession) {
                MediaHub.pause(session)
            }

            override fun onStop(session: GeckoSession, mediaSession: MediaSession) {
                MediaHub.release(session)
            }

            override fun onDeactivated(session: GeckoSession, mediaSession: MediaSession) {
                MediaHub.release(session)
            }

            override fun onMetadata(
                session: GeckoSession,
                mediaSession: MediaSession,
                meta: MediaSession.Metadata
            ) {
                if (!isPrivate) MediaHub.metadata(session, meta.title)
            }

            override fun onFullscreen(
                session: GeckoSession,
                mediaSession: MediaSession,
                enabled: Boolean,
                meta: MediaSession.ElementMetadata?
            ) {
                videoIsPortrait = enabled && meta != null && meta.height > meta.width
            }
        })

        target.promptDelegate = object : GeckoSession.PromptDelegate {
            override fun onFilePrompt(
                cbSession: GeckoSession,
                prompt: GeckoSession.PromptDelegate.FilePrompt
            ): GeckoResult<GeckoSession.PromptDelegate.PromptResponse> {
                val bridge = SystemBridge.current
                if (cbSession !== _session.value || bridge == null) {
                    return GeckoResult.fromValue(prompt.dismiss())
                }
                val result = GeckoResult<GeckoSession.PromptDelegate.PromptResponse>()
                val multiple = prompt.type == GeckoSession.PromptDelegate.FilePrompt.Type.MULTIPLE
                bridge.pickFiles(prompt.mimeTypes?.map { it.toString() }?.toTypedArray(), multiple) { uris ->
                    if (!prompt.isComplete) {
                        val response = when {
                            uris.isEmpty() -> prompt.dismiss()
                            multiple -> prompt.confirm(bridge.activity, uris.toTypedArray())
                            else -> prompt.confirm(bridge.activity, uris.first())
                        }
                        result.complete(response)
                    }
                }
                return result
            }

            override fun onChoicePrompt(
                cbSession: GeckoSession,
                prompt: GeckoSession.PromptDelegate.ChoicePrompt
            ): GeckoResult<GeckoSession.PromptDelegate.PromptResponse> {
                if (cbSession !== _session.value) return GeckoResult.fromValue(prompt.dismiss())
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
                postPrompt(cbSession, request)
                return result
            }

            override fun onAlertPrompt(
                cbSession: GeckoSession,
                prompt: GeckoSession.PromptDelegate.AlertPrompt
            ): GeckoResult<GeckoSession.PromptDelegate.PromptResponse> {
                if (cbSession !== _session.value) return GeckoResult.fromValue(prompt.dismiss())
                val result = GeckoResult<GeckoSession.PromptDelegate.PromptResponse>()
                postPrompt(
                    cbSession,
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
                cbSession: GeckoSession,
                prompt: GeckoSession.PromptDelegate.ButtonPrompt
            ): GeckoResult<GeckoSession.PromptDelegate.PromptResponse> {
                if (cbSession !== _session.value) return GeckoResult.fromValue(prompt.dismiss())
                val result = GeckoResult<GeckoSession.PromptDelegate.PromptResponse>()
                postPrompt(
                    cbSession,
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
                cbSession: GeckoSession,
                prompt: GeckoSession.PromptDelegate.TextPrompt
            ): GeckoResult<GeckoSession.PromptDelegate.PromptResponse> {
                if (cbSession !== _session.value) return GeckoResult.fromValue(prompt.dismiss())
                val result = GeckoResult<GeckoSession.PromptDelegate.PromptResponse>()
                postPrompt(
                    cbSession,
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

    private fun attachContentBlockingDelegate(target: GeckoSession) {
        runCatching {
            val delegateClass = Class.forName("org.mozilla.geckoview.ContentBlocking\$Delegate")
            val setter = target.javaClass.getMethod("setContentBlockingDelegate", delegateClass)
            val proxyRef = arrayOfNulls<Any>(1)
            val proxy = Proxy.newProxyInstance(delegateClass.classLoader, arrayOf(delegateClass)) { _, method, args ->
                when (method.name) {
                    "toString" -> "WolfContentBlockingDelegate"
                    "hashCode" -> System.identityHashCode(proxyRef[0])
                    "equals" -> args?.firstOrNull() === proxyRef[0]
                    "onContentBlocked" -> {
                        val event = args?.getOrNull(1)
                        val category = classifyBlockEvent(event)
                        mainHandler.post {
                            if (target !== _session.value) return@post
                            blockedTrackerCount.intValue += 1
                            val updated = blockedCategories.value.toMutableMap()
                            updated[category] = (updated[category] ?: 0) + 1
                            blockedCategories.value = updated
                            onTrackerBlocked(blockedTrackerCount.intValue)
                        }
                        null
                    }
                    else -> when (method.returnType) {
                        Boolean::class.javaPrimitiveType -> false
                        Int::class.javaPrimitiveType -> 0
                        Long::class.javaPrimitiveType -> 0L
                        else -> null
                    }
                }
            }
            proxyRef[0] = proxy
            setter.invoke(target, proxy)
        }.onFailure {
            Log.w("WolfTab", "ContentBlocking delegate baglanamadi: ${it.message}")
        }
    }

    private fun classifyBlockEvent(event: Any?): String {
        val tr = isTurkishProvider()
        if (event == null) return if (tr) "İzleyici" else "Tracker"
        val anti = readIntProperty(event, "getAntiTrackingCategory", "antiTrackingCategory")
        val cookie = readIntProperty(event, "getCookieBehaviorCategory", "cookieBehaviorCategory")
        val safe = readIntProperty(event, "getSafeBrowsingCategory", "safeBrowsingCategory")
        return when {
            safe != 0 -> if (tr) "Güvenlik" else "Security"
            flagAd != 0 && (anti and flagAd) != 0 -> if (tr) "Reklam" else "Ads"
            flagFingerprinting != 0 && (anti and flagFingerprinting) != 0 -> if (tr) "Parmak izi" else "Fingerprinting"
            flagCryptomining != 0 && (anti and flagCryptomining) != 0 -> if (tr) "Kripto" else "Cryptomining"
            flagSocial != 0 && (anti and flagSocial) != 0 -> if (tr) "Sosyal" else "Social"
            flagAnalytic != 0 && (anti and flagAnalytic) != 0 -> if (tr) "Analitik" else "Analytics"
            anti != 0 -> if (tr) "İzleyici" else "Tracker"
            cookie != 0 -> if (tr) "Çerez" else "Cookies"
            else -> if (tr) "İzleyici" else "Tracker"
        }
    }

    private fun readIntProperty(obj: Any, methodName: String, fieldName: String): Int {
        runCatching {
            val v = obj.javaClass.getMethod(methodName).invoke(obj)
            if (v is Int) return v
        }
        runCatching {
            val v = obj.javaClass.getField(fieldName).get(obj)
            if (v is Int) return v
        }
        return 0
    }

    private fun readBoolProperty(obj: Any?, fieldName: String): Boolean {
        if (obj == null) return false
        runCatching {
            val v = obj.javaClass.getField(fieldName).get(obj)
            if (v is Boolean) return v
        }
        val cap = fieldName.replaceFirstChar { it.uppercase(Locale.ROOT) }
        runCatching {
            val v = obj.javaClass.getMethod("get$cap").invoke(obj)
            if (v is Boolean) return v
        }
        return false
    }

    private fun readIntField(obj: Any?, fieldName: String): Int {
        if (obj == null) return 0
        runCatching {
            val v = obj.javaClass.getField(fieldName).get(obj)
            if (v is Int) return v
        }
        val cap = fieldName.replaceFirstChar { it.uppercase(Locale.ROOT) }
        runCatching {
            val v = obj.javaClass.getMethod("get$cap").invoke(obj)
            if (v is Int) return v
        }
        return 0
    }

    fun findInPage(
        query: String,
        backwards: Boolean = false,
        onResult: ((found: Boolean, current: Int, total: Int) -> Unit)? = null
    ) {
        if (query.isBlank() || url.value == "wolf://home") {
            clearFindInPage()
            return
        }
        runCatching {
            val finder = session.javaClass.getMethod("getFinder").invoke(session) ?: return
            val flags = if (backwards) {
                runCatching {
                    GeckoSession::class.java.getField("FINDER_FIND_BACKWARDS").getInt(null)
                }.getOrDefault(1)
            } else {
                0
            }
            val result = finder.javaClass
                .getMethod("find", String::class.java, Int::class.javaPrimitiveType)
                .invoke(finder, query, flags)
            if (onResult != null && result is GeckoResult<*>) {
                @Suppress("UNCHECKED_CAST")
                (result as GeckoResult<Any?>).accept(
                    { fr ->
                        val found = readBoolProperty(fr, "found")
                        val current = readIntField(fr, "current")
                        val total = readIntField(fr, "total")
                        mainHandler.post { onResult(found, current, total) }
                    },
                    { mainHandler.post { onResult(false, 0, 0) } }
                )
            }
        }
    }

    fun clearFindInPage() {
        runCatching {
            val finder = session.javaClass.getMethod("getFinder").invoke(session) ?: return
            finder.javaClass.getMethod("clear").invoke(finder)
        }
    }

    private fun postPrompt(sourceSession: GeckoSession, request: WebPromptRequest) {
        mainHandler.post {
            if (sourceSession !== _session.value) {
                request.dismiss()
                return@post
            }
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

    fun markActive() {
        lastActiveAt.value = System.currentTimeMillis()
        isSleeping.value = false
    }

    fun ensureOpened(runtime: GeckoRuntime, trackingProtection: Boolean) {
        initialTrackingProtection = trackingProtection
        session.settings.useTrackingProtection = trackingProtection
        if (!session.isOpen && (!awaitingGeckoUri.value || needsLazyLoad)) {
            session.open(runtime)
        }
        if (needsLazyLoad && url.value != "wolf://home") {
            needsLazyLoad = false
            session.loadUri(url.value)
        }
    }

    fun ensureActivated(runtime: GeckoRuntime, trackingProtection: Boolean) {
        markActive()
        ensureOpened(runtime, trackingProtection)
        if (session.isOpen) {
            session.setActive(true)
        }
    }

    fun setBackgroundActive(keepAlive: Boolean) {
        if (session.isOpen) {
            session.setActive(keepAlive)
            isSleeping.value = !keepAlive
        }
    }

    fun sleepIfIdle(timeoutMinutes: Int, keepAliveDomains: Set<String>) {
        if (timeoutMinutes <= 0 || isSleeping.value || !session.isOpen || url.value == "wolf://home") return
        if (isUrlKeepAlive(url.value, keepAliveDomains)) return
        val elapsedMs = System.currentTimeMillis() - lastActiveAt.value
        if (elapsedMs >= timeoutMinutes * 60_000L) {
            session.setActive(false)
            isSleeping.value = true
        }
    }

    fun navigate(targetUrl: String, runtime: GeckoRuntime, trackingProtection: Boolean, homeTitle: String) {
        pendingPrompt.value?.dismiss()
        pendingPrompt.value = null
        initialTrackingProtection = trackingProtection
        failedUrl = null
        showingError = false
        url.value = targetUrl
        isSecurePage.value = targetUrl.startsWith("https://", true)
        awaitingGeckoUri.value = false
        markActive()
        if (targetUrl == "wolf://home") {
            title.value = homeTitle
            isLoading.value = false
            progress.intValue = 0
            canGoBack.value = false
            canGoForward.value = false
            needsLazyLoad = false
            hasPainted.value = false
            blockedTrackerCount.intValue = 0
            blockedCategories.value = emptyMap()
            val oldSession = session
            MediaHub.release(oldSession)
            isFullScreen.value = false
            _session.value = createGeckoSession(trackingProtection)
            if (oldSession.isOpen) {
                runCatching { oldSession.stop() }
                runCatching { oldSession.close() }
            }
            onStateChanged()
            return
        }
        needsLazyLoad = false
        ensureActivated(runtime, trackingProtection)
        session.loadUri(targetUrl)
        onStateChanged()
    }

    fun reloadPage() {
        val failed = failedUrl
        if (failed != null && session.isOpen) session.loadUri(failed) else session.reload()
    }

    fun setDesktopMode(enabled: Boolean, runtime: GeckoRuntime, trackingProtection: Boolean) {
        if (desktopMode.value == enabled) return
        desktopMode.value = enabled
        session.settings.userAgentMode = if (enabled) {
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

    fun toggleDesktopMode(runtime: GeckoRuntime, trackingProtection: Boolean) {
        setDesktopMode(!desktopMode.value, runtime, trackingProtection)
    }

    fun close() {
        pendingPrompt.value?.dismiss()
        pendingPrompt.value = null
        MediaHub.release(session)
        if (session.isOpen) {
            session.close()
        }
    }

    companion object {
        private val antiTrackingClass by lazy {
            runCatching { Class.forName("org.mozilla.geckoview.ContentBlocking\$AntiTracking") }.getOrNull()
        }

        private fun antiTrackingFlag(name: String): Int =
            runCatching { antiTrackingClass?.getField(name)?.getInt(null) ?: 0 }.getOrDefault(0)

        private val flagAd by lazy { antiTrackingFlag("AD") }
        private val flagAnalytic by lazy { antiTrackingFlag("ANALYTIC") }
        private val flagSocial by lazy { antiTrackingFlag("SOCIAL") }
        private val flagCryptomining by lazy { antiTrackingFlag("CRYPTOMINING") }
        private val flagFingerprinting by lazy { antiTrackingFlag("FINGERPRINTING") }
    }
}
