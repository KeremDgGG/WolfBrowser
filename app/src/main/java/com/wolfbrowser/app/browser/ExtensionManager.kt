package com.wolfbrowser.app.browser

import android.content.Context
import android.net.Uri
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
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
    private val isPrivateProvider: () -> Boolean,
    private val onOpenTabUrl: (String, Boolean) -> GeckoSession
) {
    private val controller: WebExtensionController = runtime.webExtensionController
    private val mainHandler = Handler(Looper.getMainLooper())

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
                        val result = GeckoResult<Any>()
                        mainHandler.post {
                            pendingInstallPrompt.value = InstallPromptRequest(
                                extension = ext,
                                permissions = perms,
                                origins = origins,
                                onDecision = { allow, allowPrivate ->
                                    pendingInstallPrompt.value = null
                                    val value = buildPromptReturnValue(method.genericReturnType, allow, allowPrivate)
                                    if (value != null) {
                                        result.complete(value)
                                    } else {
                                        result.completeExceptionally(IllegalStateException("Izin yaniti olusturulamadi"))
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
                    else -> null
                }
            }
            proxyRef[0] = proxy
            controller.promptDelegate = proxy as WebExtensionController.PromptDelegate
        }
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
                    else -> false
                }
            }
            return runCatching { ctor.newInstance(*boolArgs) }.getOrNull()
        }
        return if (allow) AllowOrDeny.ALLOW else AllowOrDeny.DENY
    }

    fun refresh() {
        isBusy.value = true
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
                message.value = "Eklentiler listelenemedi: ${err?.localizedMessage ?: "Bilinmeyen hata"}"
            }
        )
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
            message.value = "${ext.metaData.name ?: ext.id} icin acilir pencere yok"
        }
    }

    fun installFromUrl(rawInput: String) {
        val normalized = normalizeExtensionInstallUrl(rawInput)
        if (normalized == null) {
            message.value = "Gecerli bir Mozilla eklenti sayfasi veya .xpi baglantisi gir"
            return
        }
        isBusy.value = true
        message.value = "Eklenti indiriliyor ve kuruluyor..."
        controller.install(normalized).accept(
            { ext ->
                isBusy.value = false
                if (ext != null) {
                    message.value = "Kuruldu: ${ext.metaData.name ?: ext.id}"
                }
                refresh()
            },
            { err ->
                isBusy.value = false
                message.value = "Kurulum basarisiz: ${err?.localizedMessage ?: "Imza veya baglanti hatasi"}"
            }
        )
    }

    fun installFromLocalUri(uri: Uri) {
        isBusy.value = true
        message.value = "Yerel .xpi dosyasi hazirlaniyor..."
        runCatching {
            val cacheDir = File(context.cacheDir, "xpi_imports").apply { mkdirs() }
            val dest = File(cacheDir, "import_${System.currentTimeMillis()}.xpi")
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(dest).use { out -> input.copyTo(out) }
            } ?: error("Dosya okunamadi")
            controller.install(Uri.fromFile(dest).toString()).accept(
                { ext ->
                    dest.delete()
                    isBusy.value = false
                    if (ext != null) {
                        message.value = "Kuruldu: ${ext.metaData.name ?: ext.id}"
                    }
                    refresh()
                },
                { err ->
                    dest.delete()
                    isBusy.value = false
                    message.value = "Kurulum basarisiz: ${err?.localizedMessage ?: "Imzasiz veya gecersiz .xpi"}"
                }
            )
        }.onFailure { err ->
            isBusy.value = false
            message.value = err.localizedMessage ?: "Dosya acilamadi"
        }
    }

    fun toggleEnabled(ext: WebExtension, enable: Boolean) {
        isBusy.value = true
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
                message.value = "Durum degistirilemedi: ${err?.localizedMessage ?: "Hata"}"
            }
        )
    }

    fun uninstall(ext: WebExtension) {
        val name = ext.metaData.name ?: ext.id
        isBusy.value = true
        controller.uninstall(ext).accept(
            {
                isBusy.value = false
                actionStates.remove(ext.id)
                icons.remove(ext.id)
                message.value = "Kaldirildi: $name"
                refresh()
            },
            { err ->
                isBusy.value = false
                message.value = "Kaldirilamadi: ${err?.localizedMessage ?: "Hata"}"
            }
        )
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