package com.wolfbrowser.app

import android.app.Application
import android.content.Context
import android.util.Log
import com.wolfbrowser.app.data.PreferencesStore
import org.mozilla.geckoview.GeckoRuntime
import org.mozilla.geckoview.GeckoRuntimeSettings

class WolfApp : Application() {
    override fun onCreate() {
        super.onCreate()
        getRuntime(this)
    }

    companion object {
        @Volatile
        private var runtimeInstance: GeckoRuntime? = null

        fun getRuntime(context: Context): GeckoRuntime {
            runtimeInstance?.let { return it }
            return synchronized(this) {
                runtimeInstance ?: createRuntime(context.applicationContext).also {
                    runtimeInstance = it
                }
            }
        }

        private fun createRuntime(appContext: Context): GeckoRuntime {
            val prefs = PreferencesStore(appContext)
            val builder = GeckoRuntimeSettings.Builder()
                .javaScriptEnabled(prefs.javascriptEnabled)
                .consoleOutput(BuildConfig.DEBUG)

            invokeBoolSetter(builder, "aboutConfigEnabled", true)
            invokeBoolSetter(builder, "extensionsProcessEnabled", true)
            invokeBoolSetter(builder, "extensionsWebAPIEnabled", true)
            invokeBoolSetter(builder, "automaticFontSizeAdjustment", false)
            invokeFloatSetter(builder, "fontSizeFactor", prefs.fontSizePercent / 100f)

            return GeckoRuntime.create(appContext, builder.build())
        }

        fun applyRuntimePreferences(runtime: GeckoRuntime, prefs: PreferencesStore) {
            runCatching { runtime.settings.javaScriptEnabled = prefs.javascriptEnabled }
            runCatching { runtime.settings.fontSizeFactor = prefs.fontSizePercent / 100f }
        }

        private fun invokeBoolSetter(target: Any, name: String, value: Boolean) {
            runCatching {
                target.javaClass.getMethod(name, Boolean::class.javaPrimitiveType).invoke(target, value)
            }.onFailure {
                Log.w("WolfApp", "Ayar uygulanamadı: $name (${it.message})")
            }
        }

        private fun invokeFloatSetter(target: Any, name: String, value: Float) {
            runCatching {
                target.javaClass.getMethod(name, Float::class.javaPrimitiveType).invoke(target, value)
            }.onFailure {
                Log.w("WolfApp", "Ayar uygulanamadı: $name (${it.message})")
            }
        }
    }
}