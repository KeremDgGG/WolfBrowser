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
import java.lang.reflect.Constructor
import java.lang.reflect.Modifier
import java.lang.reflect.ParameterizedType
import java.lang.reflect.Proxy
import java.lang.reflect.Type
import java.lang.reflect.WildcardType
import java.net.HttpURLConnection
import java.net.URL
import java.util.ArrayDeque
import java.util.Locale
import java.util.WeakHashMap
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong

data class ExtensionActionState(
    val extensionId: String,
    val title: String,
    val badgeText: String?,
    val enabled: Boolean,
    val action: WebExtension.Action
)

enum class ExtensionPromptKind { INSTALL, UPDATE, OPTIONAL, DATA_COLLECTION }

data class InstallPromptRequest(
    val extension: WebExtension,
    val kind: ExtensionPromptKind,
    val permissions: List<String>,
    val origins: List<String>,
    val dataPermissions: List<String>,
    val onDecision: (allow: Boolean, allowPrivate: Boolean, allowDataCollection: Boolean) -> Unit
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
    private val activeSessionProvider: () -> GeckoSession? = { null },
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

    private val installSeq = AtomicLong(0L)
    private val currentInstallId = AtomicLong(0L)
    private val canceledInstallIds = ConcurrentHashMap.newKeySet<Long>()
    private val activeInstallOps = AtomicInteger(0)
    private val promptQueue = ArrayDeque<InstallPromptRequest>()
    private val defaultActions = mutableMapOf<String, WebExtension.Action>()
    private val sessionActions = WeakHashMap<GeckoSession, MutableMap<String, WebExtension.Action>>()
    private val defaultIcons = mutableMapOf<String, ImageBitmap>()

    init {
        installVersionSafePromptDelegate()
        refresh()
    }

    private fun beginInstallOp(): Long {
        val opId = installSeq.incrementAndGet()
        currentInstallId.set(opId)
        activeInstallOps.incrementAndGet()
        mainHandler.post { isBusy.value = true }
        return opId
    }

    private fun endInstallOp(opId: Long) {
        currentInstallId.compareAndSet(opId, 0L)
        val remaining = activeInstallOps.decrementAndGet().coerceAtLeast(0)
        mainHandler.post {
            if (remaining == 0) isBusy.value = false
        }
    }

    private fun enqueuePrompt(request: InstallPromptRequest) {
        mainHandler.post {
            if (pendingInstallPrompt.value == null) {
                pendingInstallPrompt.value = request
            } else {
                promptQueue.addLast(request)
            }
        }
    }

    private fun advancePromptQueue() {
        pendingInstallPrompt.value = if (promptQueue.isNotEmpty()) promptQueue.removeFirst() else null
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
                    "onInstallPrompt", "onInstallPromptRequest", "onUpdatePrompt", "onOptionalPrompt" -> {
                        val ext = args?.firstOrNull() as? WebExtension ?: return@newProxyInstance null
                        val kind = when (method.name) {
                            "onUpdatePrompt" -> ExtensionPromptKind.UPDATE
                            "onOptionalPrompt" -> ExtensionPromptKind.OPTIONAL
                            else -> ExtensionPromptKind.INSTALL
                        }
                        val perms = extractStringList(args, 1)
                        val origins = extractStringList(args, 2)
                        val dataPerms = extractStringList(args, 3)
                        val boundOpId = if (kind == ExtensionPromptKind.INSTALL) currentInstallId.get() else 0L
                        val result = GeckoResult<Any>()
                        val decided = AtomicBoolean(false)
                        enqueuePrompt(
                            InstallPromptRequest(
                                extension = ext,
                                kind = kind,
                                permissions = perms,
                                origins = origins,
                                dataPermissions = dataPerms,
                                onDecision = { allow, allowPrivate, allowData ->
                                    if (!decided.compareAndSet(false, true)) return@InstallPromptRequest
                                    advancePromptQueue()
                                    if (!allow && boundOpId > 0L) {
                                        canceledInstallIds.add(boundOpId)
                                        message.value = null
                                    }
                                    val grantedData = if (allow && allowData) dataPerms else emptyList()
                                    val targetClass = resolvePromptTargetClass(method.name, method.genericReturnType)
                                    val value = buildPromptResponse(
                                        target = targetClass,
                                        allow = allow,
                                        allowPrivate = if (allow) allowPrivate else false,
                                        dataPerms = grantedData,
                                        allowData = allow && allowData
                                    )
                                    Log.d(
                                        "WolfExt",
                                        "Prompt karar: method=${method.name} allow=$allow allowPrivate=$allowPrivate allowData=$allowData target=${targetClass?.name} result=${value?.javaClass?.name}"
                                    )
                                    if (value != null) {
                                        result.complete(value)
                                    } else {
                                        message.value = stringsProvider().extensionFailed
                                        result.completeExceptionally(IllegalStateException(stringsProvider().extensionFailed))
                                    }
                                }
                            )
                        )
                        result
                    }
                    "onDataCollectionPermissionPrompt", "onDataCollectionPermissionsPrompt" -> {
                        val ext = args?.firstOrNull() as? WebExtension ?: return@newProxyInstance null
                        val dataPerms = extractStringList(args, 1)
                        val result = GeckoResult<Any>()
                        val decided = AtomicBoolean(false)
                        enqueuePrompt(
                            InstallPromptRequest(
                                extension = ext,
                                kind = ExtensionPromptKind.DATA_COLLECTION,
                                permissions = emptyList(),
                                origins = emptyList(),
                                dataPermissions = dataPerms,
                                onDecision = { allow, _, _ ->
                                    if (!decided.compareAndSet(false, true)) return@InstallPromptRequest
                                    advancePromptQueue()
                                    val targetClass = resolvePromptTargetClass(method.name, method.genericReturnType)
                                    val value = buildPromptResponse(
                                        target = targetClass,
                                        allow = allow,
                                        allowPrivate = false,
                                        dataPerms = if (allow) dataPerms else emptyList(),
                                        allowData = allow
                                    )
                                    if (value != null) {
                                        result.complete(value)
                                    } else {
                                        result.completeExceptionally(IllegalStateException(stringsProvider().extensionFailed))
                                    }
                                }
                            )
                        )
                        result
                    }
                    else -> defaultPrimitiveValue(method.returnType)
                }
            }
            proxyRef[0] = proxy
            controller.promptDelegate = proxy as WebExtensionController.PromptDelegate
        }.onFailure { err ->
            Log.e("WolfExt", "PromptDelegate baglanamadi: ${err.message}", err)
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

    private fun extractGeckoResultTypeArg(genericReturn: Type?): Class<*>? {
        val rawArg = (genericReturn as? ParameterizedType)?.actualTypeArguments?.firstOrNull() ?: return null
        return when (rawArg) {
            is Class<*> -> rawArg
            is ParameterizedType -> rawArg.rawType as? Class<*>
            is WildcardType -> rawArg.upperBounds.firstOrNull() as? Class<*>
            else -> null
        }
    }

    private fun resolvePromptTargetClass(methodName: String, genericReturn: Type?): Class<*>? {
        val fromGeneric = extractGeckoResultTypeArg(genericReturn)
        if (fromGeneric != null && fromGeneric != Any::class.java) {
            return fromGeneric
        }
        if (methodName == "onInstallPromptRequest") {
            return runCatching {
                Class.forName("org.mozilla.geckoview.WebExtension\$PermissionPromptResponse")
            }.getOrNull()
        }
        return AllowOrDeny::class.java
    }

    private fun buildArgsForParams(
        params: Array<Class<*>>,
        allow: Boolean,
        allowPrivate: Boolean,
        dataPerms: List<String>,
        allowData: Boolean = allow
    ): Array<Any?>? {
        var boolIdx = 0
        return Array(params.size) { idx ->
            val p = params[idx]
            when {
                p == Boolean::class.javaPrimitiveType || p == Boolean::class.javaObjectType -> {
                    when (boolIdx++) {
                        0 -> allow
                        1 -> allowPrivate
                        else -> allowData
                    }
                }
                p == Array<String>::class.java -> {
                    if (allowData) dataPerms.toTypedArray() else emptyArray<String>()
                }
                Set::class.java.isAssignableFrom(p) -> {
                    if (allowData) dataPerms.toSet() else emptySet<String>()
                }
                List::class.java.isAssignableFrom(p) || Collection::class.java.isAssignableFrom(p) -> {
                    if (allowData) dataPerms else emptyList<String>()
                }
                p == Int::class.javaPrimitiveType || p == Int::class.javaObjectType -> 0
                p == Long::class.javaPrimitiveType || p == Long::class.javaObjectType -> 0L
                p == String::class.java -> null
                else -> return null
            }
        }
    }

    private fun tryBuilderResponse(
        target: Class<*>,
        allow: Boolean,
        allowPrivate: Boolean,
        dataPerms: List<String>,
        allowData: Boolean = allow
    ): Any? {
        val builderClass = target.declaredClasses.firstOrNull { it.simpleName == "Builder" } ?: return null
        var builder: Any? = builderClass.declaredConstructors
            .firstOrNull { it.parameterTypes.isEmpty() }
            ?.apply { isAccessible = true }
            ?.let { runCatching { it.newInstance() }.getOrNull() }

        if (builder == null) {
            builder = builderClass.declaredConstructors
                .sortedByDescending { it.parameterTypes.size }
                .firstNotNullOfOrNull { c ->
                    val args = buildArgsForParams(c.parameterTypes, allow, allowPrivate, dataPerms, allowData) ?: return@firstNotNullOfOrNull null
                    c.isAccessible = true
                    runCatching { c.newInstance(*args) }.getOrNull()
                }
        }
        if (builder == null) {
            builder = target.declaredMethods
                .firstOrNull { Modifier.isStatic(it.modifiers) && it.returnType == builderClass && it.parameterTypes.isEmpty() }
                ?.apply { isAccessible = true }
                ?.let { runCatching { it.invoke(null) }.getOrNull() }
        }
        if (builder == null) return null

        for (m in builderClass.methods) {
            if (!Modifier.isPublic(m.modifiers) || Modifier.isStatic(m.modifiers) || m.parameterTypes.size != 1) continue
            val lower = m.name.lowercase(Locale.ROOT)
            val param = m.parameterTypes[0]
            val argValue: Any? = when {
                param == Boolean::class.javaPrimitiveType || param == Boolean::class.javaObjectType -> when {
                    lower.contains("private") -> allowPrivate
                    lower.contains("data") || lower.contains("tech") || lower.contains("interact") -> allowData
                    lower.contains("perm") || lower.contains("allow") || lower.contains("grant") -> allow
                    else -> continue
                }
                param == Array<String>::class.java && lower.contains("data") ->
                    if (allowData) dataPerms.toTypedArray() else emptyArray<String>()
                Set::class.java.isAssignableFrom(param) && lower.contains("data") ->
                    if (allowData) dataPerms.toSet() else emptySet<String>()
                (List::class.java.isAssignableFrom(param) || Collection::class.java.isAssignableFrom(param)) && lower.contains("data") ->
                    if (allowData) dataPerms else emptyList<String>()
                else -> continue
            }
            val updated = runCatching { m.invoke(builder, argValue) }.getOrNull()
            if (updated != null && builderClass.isInstance(updated)) {
                builder = updated
            }
        }

        val buildMethod = builderClass.methods.firstOrNull {
            it.name == "build" && it.parameterTypes.isEmpty() && target.isAssignableFrom(it.returnType)
        } ?: return null
        return runCatching { buildMethod.invoke(builder) }.getOrNull()
    }

    private fun buildPromptResponse(
        target: Class<*>?,
        allow: Boolean,
        allowPrivate: Boolean,
        dataPerms: List<String>,
        allowData: Boolean = allow
    ): Any? {
        if (target == null) return if (allow) AllowOrDeny.ALLOW else AllowOrDeny.DENY
        if (target == AllowOrDeny::class.java || target.simpleName == "AllowOrDeny") {
            return if (allow) AllowOrDeny.ALLOW else AllowOrDeny.DENY
        }

        if (target.isEnum) {
            val wanted = if (allow) listOf("ALLOW", "GRANT", "ACCEPT") else listOf("DENY", "REJECT", "CANCEL")
            return target.enumConstants?.firstOrNull { c ->
                wanted.any { (c as? Enum<*>)?.name.equals(it, ignoreCase = true) }
            }
        }

        val staticMatch = target.declaredFields.firstOrNull { f ->
            Modifier.isStatic(f.modifiers) &&
                target.isAssignableFrom(f.type) &&
                f.name.equals(if (allow) "ALLOW" else "DENY", ignoreCase = true)
        }?.let { f ->
            f.isAccessible = true
            runCatching { f.get(null) }.getOrNull()
        }
        if (staticMatch != null) return staticMatch

        tryBuilderResponse(target, allow, allowPrivate, dataPerms, allowData)?.let {
            if (target.isInstance(it)) return it
        }

        val ctors = target.declaredConstructors
            .filter { it.parameterTypes.isNotEmpty() }
            .sortedWith(
                compareByDescending<Constructor<*>> { c -> c.parameterTypes.none { p -> p == String::class.java } }
                    .thenByDescending { it.parameterTypes.size }
            )
        for (c in ctors) {
            val args = buildArgsForParams(c.parameterTypes, allow, allowPrivate, dataPerms, allowData) ?: continue
            c.isAccessible = true
            val instance = runCatching { c.newInstance(*args) }.getOrNull()
            if (instance != null && target.isInstance(instance)) return instance
        }

        for (m in target.declaredMethods) {
            if (!Modifier.isStatic(m.modifiers) || !target.isAssignableFrom(m.returnType)) continue
            val lower = m.name.lowercase(Locale.ROOT)
            if (allow && (lower.contains("deny") || lower.contains("reject") || lower.contains("cancel"))) continue
            if (!allow && (lower.contains("allow") || lower.contains("grant") || lower.contains("accept"))) continue
            val args = buildArgsForParams(m.parameterTypes, allow, allowPrivate, dataPerms, allowData) ?: continue
            m.isAccessible = true
            val instance = runCatching { m.invoke(null, *args) }.getOrNull()
            if (instance != null && target.isInstance(instance)) return instance
        }

        val zeroCtor = target.declaredConstructors.firstOrNull { it.parameterTypes.isEmpty() }
        if (zeroCtor != null) {
            zeroCtor.isAccessible = true
            val instance = runCatching { zeroCtor.newInstance() }.getOrNull()
            if (instance != null && target.isInstance(instance)) {
                for (f in target.declaredFields) {
                    if (Modifier.isStatic(f.modifiers)) continue
                    val lower = f.name.lowercase(Locale.ROOT)
                    if (f.type == Boolean::class.javaPrimitiveType || f.type == Boolean::class.javaObjectType) {
                        val v = when {
                            lower.contains("private") -> allowPrivate
                            lower.contains("data") || lower.contains("tech") || lower.contains("interact") -> allowData
                            lower.contains("perm") || lower.contains("allow") || lower.contains("grant") -> allow
                            else -> continue
                        }
                        f.isAccessible = true
                        runCatching { f.set(instance, v) }
                    } else if (lower.contains("data")) {
                        f.isAccessible = true
                        when {
                            f.type == Array<String>::class.java ->
                                runCatching { f.set(instance, if (allowData) dataPerms.toTypedArray() else emptyArray<String>()) }
                            Set::class.java.isAssignableFrom(f.type) ->
                                runCatching { f.set(instance, if (allowData) dataPerms.toSet() else emptySet<String>()) }
                            List::class.java.isAssignableFrom(f.type) || Collection::class.java.isAssignableFrom(f.type) ->
                                runCatching { f.set(instance, if (allowData) dataPerms else emptyList<String>()) }
                        }
                    }
                }
                return instance
            }
        }

        Log.e(
            "WolfExt",
            "Response olusturulamadi: ${target.name} ctors=${target.declaredConstructors.map { it.parameterTypes.map { p -> p.simpleName } }} " +
                "fields=${target.declaredFields.map { "${it.name}:${it.type.simpleName}" }} " +
                "methods=${target.declaredMethods.map { "${it.name}(${it.parameterTypes.joinToString { p -> p.simpleName }}):${it.returnType.simpleName}" }}"
        )
        return null
    }

    fun refresh() {
        isBusy.value = true
        mainHandler.post {
            runCatching {
                controller.list().accept(
                    { list ->
                        extensions.clear()
                        val safeList = list.orEmpty().filter { !it.isBuiltIn }
                        extensions.addAll(safeList)
                        safeList.forEach { attachExtension(it) }
                        onActiveSessionChanged(activeSessionProvider())
                        if (activeInstallOps.get() == 0) isBusy.value = false
                    },
                    { err ->
                        if (activeInstallOps.get() == 0) isBusy.value = false
                        message.value = "${stringsProvider().extensionListError}: ${formatError(err)}"
                    }
                )
            }.onFailure { err ->
                if (activeInstallOps.get() == 0) isBusy.value = false
                message.value = "${stringsProvider().extensionListError}: ${formatError(err)}"
            }
        }
    }

    private fun attachExtension(ext: WebExtension) {
        val id = ext.id
        runCatching {
            ext.metaData.icon.getBitmap(96).accept({ bmp ->
                if (bmp != null) {
                    mainHandler.post {
                        val img = bmp.asImageBitmap()
                        defaultIcons[id] = img
                        if (actionStates[id]?.action?.icon == null) {
                            icons[id] = img
                        }
                    }
                }
            }, {})
        }

        ext.setActionDelegate(object : WebExtension.ActionDelegate {
            override fun onBrowserAction(
                extension: WebExtension,
                session: GeckoSession?,
                action: WebExtension.Action
            ) {
                handleActionUpdate(extension, session, action)
            }

            override fun onPageAction(
                extension: WebExtension,
                session: GeckoSession?,
                action: WebExtension.Action
            ) {
                handleActionUpdate(extension, session, action)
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
                val url = createDetails.url?.takeIf { it.isNotBlank() } ?: "wolf://home"
                val active = createDetails.active ?: true
                return GeckoResult.fromValue(onOpenTabUrl(url, active))
            }
        })
    }

    private fun handleActionUpdate(
        extension: WebExtension,
        session: GeckoSession?,
        action: WebExtension.Action
    ) {
        mainHandler.post {
            val id = extension.id
            if (session == null) {
                defaultActions[id] = action
                val active = activeSessionProvider()
                val hasActiveOverride = active != null && sessionActions[active]?.containsKey(id) == true
                if (!hasActiveOverride) {
                    updateActionState(extension, action)
                }
            } else {
                sessionActions.getOrPut(session) { mutableMapOf() }[id] = action
                if (session === activeSessionProvider()) {
                    updateActionState(extension, action)
                }
            }
        }
    }

    fun onActiveSessionChanged(session: GeckoSession?) {
        mainHandler.post {
            val overrides = if (session != null) sessionActions[session] else null
            extensions.forEach { ext ->
                val id = ext.id
                val resolved = overrides?.get(id) ?: defaultActions[id]
                if (resolved != null) {
                    updateActionState(ext, resolved)
                } else {
                    actionStates.remove(id)
                    defaultIcons[id]?.let { icons[id] = it }
                }
            }
        }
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
        val iconAsset = action.icon
        if (iconAsset != null) {
            runCatching {
                iconAsset.getBitmap(96).accept({ bmp ->
                    if (bmp != null && actionStates[id]?.action === action) {
                        icons[id] = bmp.asImageBitmap()
                    }
                }, {})
            }
        } else {
            defaultIcons[id]?.let { icons[id] = it }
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
        val opId = beginInstallOp()
        if (normalized.startsWith("file://", true)) {
            installFileUri(normalized, null, opId)
            return
        }

        message.value = s.extensionDownloading

        scope.launch {
            val tempDir = File(context.cacheDir, "xpi_imports").apply { mkdirs() }
            val dest = File(tempDir, "dl_${System.currentTimeMillis()}.xpi")
            val downloaded = runCatching { downloadXpiWithRedirects(normalized, dest) }
            withContext(Dispatchers.Main) {
                downloaded.onSuccess {
                    installFileUri(Uri.fromFile(dest).toString(), dest, opId)
                }.onFailure { err ->
                    dest.delete()
                    Log.e("WolfExt", "XPI indirilemedi ($normalized): ${err.message}", err)
                    installRemoteDirectFallback(normalized, err, opId)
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
            var nextUrl: String? = null
            try {
                val code = conn.responseCode
                if (code in 300..399) {
                    val loc = conn.getHeaderField("Location")
                    if (loc.isNullOrBlank()) error("HTTP $code")
                    nextUrl = URL(URL(current), loc).toString()
                } else {
                    if (code !in 200..299) {
                        error("HTTP $code")
                    }
                    conn.inputStream.use { input ->
                        FileOutputStream(dest).use { out -> input.copyTo(out) }
                    }
                }
            } finally {
                conn.disconnect()
            }
            if (nextUrl != null) {
                current = nextUrl
                hops++
                continue
            }
            if (dest.length() < 4) {
                dest.delete()
                error("Dosya bos dondu / Empty file")
            }
            val header = dest.inputStream().use { inp ->
                val buf = ByteArray(2)
                inp.read(buf)
                buf
            }
            if (header[0] != 0x50.toByte() || header[1] != 0x4B.toByte()) {
                dest.delete()
                error("Gecersiz .xpi paketi / Invalid .xpi archive")
            }
            return
        }
        error("Cok fazla yonlendirme / Too many redirects")
    }

    private fun installRemoteDirectFallback(url: String, priorError: Throwable, opId: Long) {
        runCatching {
            controller.install(url).accept(
                { ext ->
                    canceledInstallIds.remove(opId)
                    endInstallOp(opId)
                    if (ext != null) {
                        message.value = "${stringsProvider().extensionInstalled}: ${ext.metaData.name ?: ext.id}"
                    }
                    refresh()
                },
                { err ->
                    endInstallOp(opId)
                    if (canceledInstallIds.remove(opId)) {
                        message.value = null
                    } else {
                        message.value = "${stringsProvider().extensionFailed}: ${formatError(err)} (${formatError(priorError)})"
                    }
                }
            )
        }.onFailure { err ->
            endInstallOp(opId)
            canceledInstallIds.remove(opId)
            message.value = "${stringsProvider().extensionFailed}: ${formatError(err)}"
        }
    }

    private fun installFileUri(fileUri: String, tempFile: File?, opId: Long) {
        mainHandler.post {
            runCatching {
                controller.install(fileUri).accept(
                    { ext ->
                        tempFile?.delete()
                        canceledInstallIds.remove(opId)
                        endInstallOp(opId)
                        if (ext != null) {
                            message.value = "${stringsProvider().extensionInstalled}: ${ext.metaData.name ?: ext.id}"
                        }
                        refresh()
                    },
                    { err ->
                        tempFile?.delete()
                        endInstallOp(opId)
                        if (canceledInstallIds.remove(opId)) {
                            message.value = null
                        } else {
                            message.value = "${stringsProvider().extensionFailed}: ${formatError(err)}"
                        }
                    }
                )
            }.onFailure { err ->
                tempFile?.delete()
                endInstallOp(opId)
                canceledInstallIds.remove(opId)
                message.value = "${stringsProvider().extensionFailed}: ${formatError(err)}"
            }
        }
    }

    fun installFromLocalUri(uri: Uri) {
        val s = stringsProvider()
        val opId = beginInstallOp()
        message.value = s.extensionDownloading
        scope.launch {
            val cacheDir = File(context.cacheDir, "xpi_imports").apply { mkdirs() }
            val dest = File(cacheDir, "import_${System.currentTimeMillis()}.xpi")
            val copied = runCatching {
                context.contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(dest).use { out -> input.copyTo(out) }
                } ?: error("Dosya okunamadi / Cannot read file")
            }
            withContext(Dispatchers.Main) {
                copied.onSuccess {
                    installFileUri(Uri.fromFile(dest).toString(), dest, opId)
                }.onFailure { err ->
                    dest.delete()
                    endInstallOp(opId)
                    message.value = "${stringsProvider().extensionFailed}: ${formatError(err)}"
                }
            }
        }
    }

    fun toggleEnabled(ext: WebExtension, enable: Boolean) {
        isBusy.value = true
        mainHandler.post {
            runCatching {
                val op = if (enable) {
                    controller.enable(ext, WebExtensionController.EnableSource.USER)
                } else {
                    controller.disable(ext, WebExtensionController.EnableSource.USER)
                }
                op.accept(
                    {
                        if (activeInstallOps.get() == 0) isBusy.value = false
                        refresh()
                    },
                    { err ->
                        if (activeInstallOps.get() == 0) isBusy.value = false
                        message.value = "${stringsProvider().extensionToggleError}: ${formatError(err)}"
                    }
                )
            }.onFailure { err ->
                if (activeInstallOps.get() == 0) isBusy.value = false
                message.value = "${stringsProvider().extensionToggleError}: ${formatError(err)}"
            }
        }
    }

    fun uninstall(ext: WebExtension) {
        val name = ext.metaData.name ?: ext.id
        isBusy.value = true
        mainHandler.post {
            runCatching {
                controller.uninstall(ext).accept(
                    {
                        if (activeInstallOps.get() == 0) isBusy.value = false
                        actionStates.remove(ext.id)
                        icons.remove(ext.id)
                        defaultActions.remove(ext.id)
                        defaultIcons.remove(ext.id)
                        sessionActions.values.forEach { it.remove(ext.id) }
                        message.value = "${stringsProvider().extensionRemoved}: $name"
                        refresh()
                    },
                    { err ->
                        if (activeInstallOps.get() == 0) isBusy.value = false
                        message.value = "${stringsProvider().extensionRemoveError}: ${formatError(err)}"
                    }
                )
            }.onFailure { err ->
                if (activeInstallOps.get() == 0) isBusy.value = false
                message.value = "${stringsProvider().extensionRemoveError}: ${formatError(err)}"
            }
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
    val lower = url.lowercase(Locale.ROOT)
    if (lower.startsWith("moz-extension:") || lower.startsWith("about:")) return false
    val path = runCatching { Uri.parse(url).path.orEmpty().lowercase(Locale.ROOT) }.getOrDefault(lower)
    return path.endsWith(".xpi") ||
        (lower.contains("addons.mozilla.org") && lower.contains("/downloads/file/")) ||
        (lower.contains("addons.mozilla.org") && lower.contains("/downloads/latest/"))
}
