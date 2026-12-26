package com.wolfbrowser.app

import android.app.Application
import android.content.Context
import org.mozilla.geckoview.GeckoRuntime
import org.mozilla.geckoview.GeckoRuntimeSettings

class WolfApp : Application() {
    companion object {
        @Volatile
        private var runtimeInstance: GeckoRuntime? = null

        fun getRuntime(context: Context): GeckoRuntime {
            val existing = runtimeInstance
            if (existing != null) return existing
            return synchronized(this) {
                runtimeInstance ?: run {
                    val settings = GeckoRuntimeSettings.Builder()
                        .javaScriptEnabled(true)
                        .aboutConfigEnabled(true)
                        .consoleOutput(false)
                        .build()
                    GeckoRuntime.create(context.applicationContext, settings).also {
                        runtimeInstance = it
                    }
                }
            }
        }
    }
}