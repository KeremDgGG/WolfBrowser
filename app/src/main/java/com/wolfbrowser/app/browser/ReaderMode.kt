package com.wolfbrowser.app.browser

import android.util.Log
import org.json.JSONObject
import org.mozilla.geckoview.GeckoRuntime
import org.mozilla.geckoview.GeckoSession
import org.mozilla.geckoview.WebExtension
import java.lang.ref.WeakReference
import java.util.WeakHashMap

/** Dahili eklenti üzerinden okuma görünümü. */
object ReaderMode {
    private const val APP = "wolfreader"
    private var extension: WebExtension? = null
    private val waiting = mutableListOf<WeakReference<GeckoSession>>()
    private val ports = WeakHashMap<GeckoSession, WebExtension.Port>()
    var onFailed: (() -> Unit)? = null
    private var onText: ((String) -> Unit)? = null

    fun readText(session: GeckoSession, result: (String) -> Unit): Boolean {
        val port = ports[session] ?: return false
        onText = result
        port.postMessage(JSONObject().put("type", "text"))
        return true
    }

    fun init(runtime: GeckoRuntime) {
        runtime.webExtensionController
            .ensureBuiltIn("resource://android/assets/reader/", "reader@wolfbrowser")
            .accept(
                { installed ->
                    if (installed != null) {
                        extension = installed
                        runtime.webExtensionController.setAllowedInPrivateBrowsing(installed, true)
                        waiting.forEach { ref -> ref.get()?.let { attach(it) } }
                        waiting.clear()
                    }
                },
                { error -> Log.w("WolfReader", "Yuklenemedi: ${error?.message}") }
            )
    }

    fun attach(session: GeckoSession) {
        val installed = extension
        if (installed == null) {
            waiting.add(WeakReference(session))
            return
        }
        session.webExtensionController.setMessageDelegate(
            installed,
            object : WebExtension.MessageDelegate {
                override fun onConnect(port: WebExtension.Port) {
                    ports[session] = port
                    port.setDelegate(object : WebExtension.PortDelegate {
                        override fun onPortMessage(message: Any, port: WebExtension.Port) {
                            val json = message as? JSONObject ?: return
                            if (json.optBoolean("failed")) onFailed?.invoke()
                            if (json.has("text") && ports[session] === port) {
                                onText?.invoke(json.optString("text"))
                                onText = null
                            }
                        }

                        override fun onDisconnect(port: WebExtension.Port) {
                            ports.entries.removeAll { it.value === port }
                        }
                    })
                }
            },
            APP
        )
    }

    fun toggle(session: GeckoSession) {
        val port = ports[session]
        if (port == null) onFailed?.invoke() else port.postMessage(JSONObject())
    }
}
