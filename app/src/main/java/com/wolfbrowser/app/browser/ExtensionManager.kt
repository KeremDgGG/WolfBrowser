package com.wolfbrowser.app.browser

import android.content.Context
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.wolfbrowser.app.data.WolfStrings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.mozilla.geckoview.AllowOrDeny
import org.mozilla.geckoview.GeckoResult
import org.mozilla.geckoview.GeckoRuntime
import org.mozilla.geckoview.GeckoSession
import org.mozilla.geckoview.GeckoSessionSettings
import org.mozilla.geckoview.WebExtension
import org.mozilla.geckoview.WebExtensionController
import java.io.File
import java.io.FileOutputStream
import java.lang.reflect.ParameterizedType
import java.lang.reflect.Proxy
import java.lang.reflect.Type
import java.net.HttpURLConnection
import java.net.URL

data class ExtensionActionState(
    val extensionId: String,
    val title: String,
    val badgeText: String?,
    val enabled: Boolean,
    val action: WebExtension.Action
)

data class InstallPromptRequest(
    val extension: WebExtension,
    val permissions: List<String>,
    val origins: List<String>,
    val onDecision: (allow: Boolean, allowPrivate: Boolean) -> Unit
)

data class ExtensionPopupState(
    val title: String,
    val session: GeckoSession
)

class ExtensionManager(
    private val context: Context,
    private val runtime: GeckoRuntime,
    private val stringsProvider: () -> WolfStrings,
    private val isPrivateProvider: () -> Boolean,
    private val onOpenTabUrl: (String, Boolean) -> GeckoSession
) {
    private val controller: WebExtensionController = runtime.webExtensionController
    private val mainHandler = Handler(Looper.getMainLooper())
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val extensions = mutableStateListOf<WebExtension>()
    val icons = mutableStateMapOf<String, ImageBitmap>()
    val actionStates = mutableStateMapOf<String, ExtensionActionState>()
    val isBusy = mutableStateOf(false)
    val message = mutableStateOf<String?>(null)
    val pendingInstallPrompt = mutableStateOf<InstallPromptRequest?>(null)
    val activePopup = mutableStateOf<ExtensionPopupState?>(null)

    init {
        installVersionSafePromptDelegate()
        refresh()
    }

    private fun installVersionSafePromptDelegate() {
        runCatching {
            val delegateClass = WebExtensionController.PromptDelegate::class.java
            val proxyRef = arrayOfNulls<Any>(1)
            val proxy = Proxy.newProxyInstance(
                delegateClass.classLoader,
                arrayOf(delegateClass)
            ) { _, method, args ->
                when (method.name) {
                    "toString" -> "WolfExtensionPromptDelegate"
                    "hashCode" -> System.identityHashCode(proxyRef[0])
                    "equals" -> args?.firstOrNull() === proxyRef[0]
                    "onInstallPrompt", "onInstallPromptRequest" -> {
                        val ext = args?.firstOrNull() as? WebExtension ?: return@newProxyInstance null
                        val perms = extractStringList(args, 1)
                        val origins = extractStringList(args, 2)
                        val dataPerms = extractStringList(args, 3)
                        val allPerms = (perms + dataPerms).distinct()
                        val result = GeckoResult<Any>()
                        mainHandler.post {
                            pendingInstallPrompt.value = InstallPromptRequest(
                                extension = ext,
                                permissions = allPerms,
                                origins = origins,
                                onDecision = { allow, allowPrivate ->
                                    pendingInstallPrompt.value = null
                                    val value = buildPromptReturnValue(method.genericReturnType, allow, allowPrivate)
                                    if (value != null) {
                                        result.complete(value)
                                    } else {
                                        Log.e("WolfExt", "Prompt dönüş tipi oluşturulamadı: ${method.genericReturnType}")
                                        result.completeExceptionally(IllegalStateException(stringsProvider().extensionFailed))
                                    }
                                }
                            )
                        }
                        result
                    }
                    "onUpdatePrompt" -> {
                        val value = buildPromptReturnValue(method.genericReturnType, allow = true, allowPrivate = true)
                        if (value != null) GeckoResult.fromValue(value) else null
                    }
                    "onOptionalPrompt" -> {
                        val value = buildPromptReturnValue(method.genericReturnType, allow = true, allowPrivate = true)
                        if (value != null) GeckoResult.fromValue(value) else null
                    }
                    else -> defaultPrimitiveValue(method.returnType)
                }
            }
            proxyRef[0] = proxy
            controller.promptDelegate = proxy as WebExtensionController.PromptDelegate
        }.onFailure { err ->
            Log.e("WolfExt", "PromptDelegate bağlanamadı: ${err.message}", err)
        }
    }

    private fun defaultPrimitiveValue(type: Class<*>): Any? = when (type) {
        Boolean::class.javaPrimitiveType -> false
        Int::class.javaPrimitiveType -> 0
        Long::class.javaPrimitiveType -> 0L
        Float::class.javaPrimitiveType -> 0f
        Double::class.javaPrimitiveType -> 0.0
        Short::class.javaPrimitiveType -> 0.toShort()
        Byte::class.javaPrimitiveType -> 0.toByte()
        Char::class.javaPrimitiveType -> '\u0000'
        else -> null
    }

    private fun extractStringList(args: Array<out Any?>?, index: Int): List<String> {
        if (args == null || index >= args.size) return emptyList()
        return when (val item = args[index]) {
            is Array<*> -> item.filterIsInstance<String>()
            is Collection<*> -> item.filterIsInstance<String>()
            else -> emptyList()
        }
    }

    private fun buildPromptReturnValue(genericReturn: Type?, allow: Boolean, allowPrivate: Boolean): Any? {
        val target = (genericReturn as? ParameterizedType)
            ?.actualTypeArguments
            ?.firstOrNull() as? Class<*>
            ?: return if (allow) AllowOrDeny.ALLOW else AllowOrDeny.DENY

        if (target == AllowOrDeny::class.java || target.simpleName == "AllowOrDeny") {
            return if (allow) AllowOrDeny.ALLOW else AllowOrDeny.DENY
        }

        val ctor = target.declaredConstructors
            .filter { c -> c.parameterTypes.isNotEmpty() && c.parameterTypes.all { it == Boolean::class.javaPrimitiveType } }
            .maxByOrNull { it.parameterTypes.size }

        if (ctor != null) {
            ctor.isAccessible = true
            val boolArgs = Array(ctor.parameterTypes.size) { idx ->
                when (idx) {
                    0 -> allow
                    1 -> allowPrivate
                    else -> allow
                }
            }
            return runCatching { ctor.newInstance(*boolArgs) }.getOrNull()
        }

        return runCatching {
            val allowField = target.declaredFields.firstOrNull {
                it.name.equals(if (allow) "ALLOW" else "DENY", ignoreCase = true)
            }
            allowField?.isAccessible = true
            allowField?.get(null)
        }.getOrNull() ?: if (allow) AllowOrDeny.ALLOW else AllowOrDeny.DENY
    }

    fun refresh() {
        isBusy.value = true
        mainHandler.post {
            runCatching {
                controller.list().accept(
                    { list ->
                        extensions.clear()
                        val safeList = list.orEmpty()
                        extensions.addAll(safeList)
                        safeList.forEach { attachExtension(it) }
                        isBusy.value = false
                    },
                    { err ->
                        isBusy.value = false
                        message.value = "${stringsProvider().extensionListError}: ${formatError(err)}"
                    }
                )
            }.onFailure { err ->
                isBusy.value = false
                message.value = "${stringsProvider().extensionListError}: ${formatError(err)}"
            }
        }
    }

    private fun attachExtension(ext: WebExtension) {
        val id = ext.id
        runCatching {
            ext.metaData.icon.getBitmap(96).accept({ bmp ->
                if (bmp != null) icons[id] = bmp.asImageBitmap()
            }, {})
        }

        ext.setActionDelegate(object : WebExtension.ActionDelegate {
            override fun onBrowserAction(
                extension: WebExtension,
                session: GeckoSession?,
                action: WebExtension.Action
            ) {
                if (session == null || actionStates[id] == null) {
                    updateActionState(extension, action)
                }
            }

            override fun onPageAction(
                extension: WebExtension,
                session: GeckoSession?,
                action: WebExtension.Action
            ) {
                if (session == null || actionStates[id] == null) {
                    updateActionState(extension, action)
                }
            }

            override fun onTogglePopup(
                extension: WebExtension,
                action: WebExtension.Action
            ): GeckoResult<GeckoSession>? = openPopupFor(extension)

            override fun onOpenPopup(
                extension: WebExtension,
                action: WebExtension.Action
            ): GeckoResult<GeckoSession>? = openPopupFor(extension)
        })

        ext.setTabDelegate(object : WebExtension.TabDelegate {
            override fun onNewTab(
                source: WebExtension,
                createDetails: WebExtension.CreateTabDetails
            ): GeckoResult<GeckoSession>? {
                val url = createDetails.url ?: "wolf://home"
                val active = createDetails.active ?: true
                return GeckoResult.fromValue(onOpenTabUrl(url, active))
            }
        })
    }

    private fun updateActionState(ext: WebExtension, action: WebExtension.Action) {
        val id = ext.id
        val title = action.title?.takeIf { it.isNotBlank() } ?: ext.metaData.name ?: id
        actionStates[id] = ExtensionActionState(
            extensionId = id,
            title = title,
            badgeText = action.badgeText?.takeIf { it.isNotBlank() },
            enabled = action.enabled ?: true,
            action = action
        )
        runCatching {
            action.icon?.getBitmap(96)?.accept({ bmp ->
                if (bmp != null) icons[id] = bmp.asImageBitmap()
            }, {})
        }
    }

    private fun openPopupFor(ext: WebExtension): GeckoResult<GeckoSession> {
        closePopup()
        val popupSession = GeckoSession(
            GeckoSessionSettings.Builder()
                .usePrivateMode(isPrivateProvider())
                .build()
        )
        popupSession.contentDelegate = object : GeckoSession.ContentDelegate {
            override fun onCloseRequest(session: GeckoSession) {
                mainHandler.post { closePopup() }
            }
        }
        popupSession.open(runtime)
        activePopup.value = ExtensionPopupState(
            title = ext.metaData.name ?: ext.id,
            session = popupSession
        )
        return GeckoResult.fromValue(popupSession)
    }

    fun closePopup() {
        val current = activePopup.value ?: return
        activePopup.value = null
        if (current.session.isOpen) {
            current.session.close()
        }
    }

    fun triggerAction(ext: WebExtension) {
        val state = actionStates[ext.id]
        if (state != null) {
            state.action.click()
        } else {
            message.value = "${ext.metaData.name ?: ext.id} ${stringsProvider().extensionNoPopup}"
        }
    }

    fun installFromUrl(rawInput: String) {
        val s = stringsProvider()
        val normalized = normalizeExtensionInstallUrl(rawInput)
        if (normalized == null) {
            message.value = s.extensionInvalidUrl
            return
        }
        if (normalized.startsWith("file://", true)) {
            installFileUri(normalized, null)
            return
        }

        isBusy.value = true
        message.value = s.extensionDownloading

        scope.launch {
            val tempDir = File(context.cacheDir, "xpi_imports").apply { mkdirs() }
            val dest = File(tempDir, "dl_${System.currentTimeMillis()}.xpi")
            val downloaded = runCatching { downloadXpiWithRedirects(normalized, dest) }
            withContext(Dispatchers.Main) {
                downloaded.onSuccess {
                    installFileUri(Uri.fromFile(dest).toString(), dest)
                }.onFailure { err ->
                    dest.delete()
                    Log.e("WolfExt", "XPI indirilemedi ($normalized): ${err.message}", err)
                    installRemoteDirectFallback(normalized, err)
                }
            }
        }
    }

    private fun downloadXpiWithRedirects(startUrl: String, dest: File) {
        var current = startUrl
        var hops = 0
        while (hops < 8) {
            val conn = (URL(current).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = false
                connectTimeout = 20000
                readTimeout = 30000
                requestMethod = "GET"
                setRequestProperty(
                    "User-Agent",
                    "Mozilla/5.0 (Android 17; Mobile; rv:140.0) Gecko/140.0 Firefox/140.0"
                )
                setRequestProperty("Accept", "application/x-xpinstall,*/*")
            }
            val code = conn.responseCode
            if (code in 300..399) {
                val loc = conn.getHeaderField("Location")
                conn.disconnect()
                if (loc.isNullOrBlank()) error("HTTP $code")
                current = URL(URL(current), loc).toString()
                hops++
                continue
            }
            if (code !in 200..299) {
                conn.disconnect()
                error("HTTP $code")
            }
            conn.inputStream.use { input ->
                FileOutputStream(dest).use { out -> input.copyTo(out) }
            }
            conn.disconnect()
            if (dest.length() < 4) {
                dest.delete()
                error("Dosya boş döndü / Empty file")
            }
            val header = dest.inputStream().use { inp ->
                val buf = ByteArray(2)
                inp.read(buf)
                buf
            }
            if (header[0] != 0x50.toByte() || header[1] != 0x4B.toByte()) {
                dest.delete()
                error("Geçersiz .xpi paketi / Invalid .xpi archive")
            }
            return
        }
        error("Çok fazla yönlendirme / Too many redirects")
    }

    private fun installRemoteDirectFallback(url: String, priorError: Throwable) {
        runCatching {
            controller.install(url).accept(
                { ext ->
                    isBusy.value = false
                    if (ext != null) {
                        message.value = "${stringsProvider().extensionInstalled}: ${ext.metaData.name ?: ext.id}"
                    }
                    refresh()
                },
                { err ->
                    isBusy.value = false
                    message.value = "${stringsProvider().extensionFailed}: ${formatError(err)} (${formatError(priorError)})"
                }
            )
        }.onFailure { err ->
            isBusy.value = false
            message.value = "${stringsProvider().extensionFailed}: ${formatError(err)}"
        }
    }

    private fun installFileUri(fileUri: String, tempFile: File?) {
        mainHandler.post {
            runCatching {
                controller.install(fileUri).accept(
                    { ext ->
                        tempFile?.delete()
                        isBusy.value = false
                        if (ext != null) {
                            message.value = "${stringsProvider().extensionInstalled}: ${ext.metaData.name ?: ext.id}"
                        }
                        refresh()
                    },
                    { err ->
                        tempFile?.delete()
                        isBusy.value = false
                        message.value = "${stringsProvider().extensionFailed}: ${formatError(err)}"
                    }
                )
            }.onFailure { err ->
                tempFile?.delete()
                isBusy.value = false
                message.value = "${stringsProvider().extensionFailed}: ${formatError(err)}"
            }
        }
    }

    fun installFromLocalUri(uri: Uri) {
        val s = stringsProvider()
        isBusy.value = true
        message.value = s.extensionDownloading
        scope.launch {
            val cacheDir = File(context.cacheDir, "xpi_imports").apply { mkdirs() }
            val dest = File(cacheDir, "import_${System.currentTimeMillis()}.xpi")
            val copied = runCatching {
                context.contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(dest).use { out -> input.copyTo(out) }
                } ?: error("Dosya okunamadı / Cannot read file")
            }
            withContext(Dispatchers.Main) {
                copied.onSuccess {
                    installFileUri(Uri.fromFile(dest).toString(), dest)
                }.onFailure { err ->
                    dest.delete()
                    isBusy.value = false
                    message.value = "${stringsProvider().extensionFailed}: ${formatError(err)}"
                }
            }
        }
    }

    fun toggleEnabled(ext: WebExtension, enable: Boolean) {
        isBusy.value = true
        mainHandler.post {
            val op = if (enable) {
                controller.enable(ext, WebExtensionController.EnableSource.USER)
            } else {
                controller.disable(ext, WebExtensionController.EnableSource.USER)
            }
            op.accept(
                {
                    isBusy.value = false
                    refresh()
                },
                { err ->
                    isBusy.value = false
                    message.value = "${stringsProvider().extensionToggleError}: ${formatError(err)}"
                }
            )
        }
    }

    fun uninstall(ext: WebExtension) {
        val name = ext.metaData.name ?: ext.id
        isBusy.value = true
        mainHandler.post {
            controller.uninstall(ext).accept(
                {
                    isBusy.value = false
                    actionStates.remove(ext.id)
                    icons.remove(ext.id)
                    message.value = "${stringsProvider().extensionRemoved}: $name"
                    refresh()
                },
                { err ->
                    isBusy.value = false
                    message.value = "${stringsProvider().extensionRemoveError}: ${formatError(err)}"
                }
            )
        }
    }

    private fun formatError(err: Throwable?): String {
        if (err == null) return "?"
        val code = runCatching {
            err.javaClass.getField("code").get(err)?.toString()
        }.getOrNull()
        val msg = err.localizedMessage?.takeIf { it.isNotBlank() } ?: err.javaClass.simpleName
        return if (!code.isNullOrBlank()) "$msg (kod: $code)" else msg
    }
}

fun normalizeExtensionInstallUrl(raw: String): String? {
    val text = raw.trim()
    if (text.isEmpty()) return null
    val amoSlug = Regex("addons\\.mozilla\\.org/(?:[^/]+/)?(?:firefox|android)/addon/([^/?#]+)", RegexOption.IGNORE_CASE)
        .find(text)?.groupValues?.getOrNull(1)
    if (!amoSlug.isNullOrBlank()) {
        return "https://addons.mozilla.org/firefox/downloads/latest/$amoSlug/latest.xpi"
    }
    if (text.startsWith("https://", true) || text.startsWith("http://", true) || text.startsWith("file://", true)) {
        return text
    }
    return null
}

fun isXpiDownloadUrl(url: String): Boolean {
    val lower = url.lowercase()
    if (lower.startsWith("moz-extension:") || lower.startsWith("about:")) return false
    val path = runCatching { Uri.parse(url).path.orEmpty().lowercase() }.getOrDefault(lower)
    return path.endsWith(".xpi") ||
        (lower.contains("addons.mozilla.org") && lower.contains("/downloads/file/")) ||
        (lower.contains("addons.mozilla.org") && lower.contains("/downloads/latest/"))
}