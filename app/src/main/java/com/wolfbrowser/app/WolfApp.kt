package com.wolfbrowser.app

import android.app.ActivityManager
import android.app.Application
import android.content.Context
import android.os.Build
import android.os.Process
import android.util.Log
import com.wolfbrowser.app.data.PreferencesStore
import org.mozilla.geckoview.GeckoRuntime
import org.mozilla.geckoview.GeckoRuntimeSettings

class WolfApp : Application() {
    companion object {
        @Volatile
        private var runtimeInstance: GeckoRuntime? = null

        fun isMainProcess(context: Context): Boolean {
            val processName = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                Application.getProcessName()
            } else {
                val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
                am?.runningAppProcesses?.firstOrNull { it.pid == Process.myPid() }?.processName
            }
            return processName == null || processName == context.packageName
        }

        fun getRuntime(context: Context): GeckoRuntime {
            val appContext = context.applicationContext
            check(isMainProcess(appContext)) {
                "GeckoRuntime yalnizca ana surecte olusturulabilir"
            }
            runtimeInstance?.let { return it }
            return synchronized(this) {
                runtimeInstance ?: createRuntime(appContext).also {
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
            invokeBoolSetter(builder, "extensionsWebAPIEnabled", true)
            invokeBoolSetter(builder, "automaticFontSizeAdjustment", false)
            invokeFloatSetter(builder, "fontSizeFactor", prefs.fontSizePercent / 100f)

            val runtime = GeckoRuntime.create(appContext, builder.build())
            applyRuntimePreferences(runtime, prefs)
            return runtime
        }

        fun applyRuntimePreferences(runtime: GeckoRuntime, prefs: PreferencesStore) {
            val settings = runtime.settings
            runCatching { settings.javaScriptEnabled = prefs.javascriptEnabled }
            runCatching { settings.fontSizeFactor = prefs.fontSizePercent / 100f }

            val httpsVal = if (prefs.httpsOnlyMode) {
                resolveStaticInt(
                    GeckoRuntimeSettings::class.java,
                    listOf("HTTPS_ONLY"),
                    2
                )
            } else {
                resolveStaticInt(
                    GeckoRuntimeSettings::class.java,
                    listOf("ALLOW_ALL"),
                    0
                )
            }
            invokeAnyIntSetter(settings, listOf("setAllowInsecureConnections", "allowInsecureConnections"), httpsVal)

            val colorSchemeVal = if (prefs.forceDarkWeb) {
                resolveStaticInt(
                    GeckoRuntimeSettings::class.java,
                    listOf("COLOR_SCHEME_DARK"),
                    1
                )
            } else {
                resolveStaticInt(
                    GeckoRuntimeSettings::class.java,
                    listOf("COLOR_SCHEME_SYSTEM"),
                    -1
                )
            }
            invokeAnyIntSetter(settings, listOf("setPreferredColorScheme", "preferredColorScheme"), colorSchemeVal)

            invokeAnyBoolSetter(settings, listOf("setGlobalPrivacyControl", "globalPrivacyControl"), prefs.doNotTrack)
            val cookieBannerMode = if (prefs.cookieBannerBlock) {
                resolveStaticInt(
                    GeckoRuntimeSettings::class.java,
                    listOf("COOKIE_BANNER_MODE_REJECT", "COOKIE_BANNER_MODE_REJECT_OR_ACCEPT"),
                    1
                )
            } else {
                resolveStaticInt(
                    GeckoRuntimeSettings::class.java,
                    listOf("COOKIE_BANNER_MODE_DISABLED"),
                    0
                )
            }
            invokeAnyIntSetter(settings, listOf("setCookieBannerMode", "cookieBannerMode"), cookieBannerMode)

            runCatching {
                val cbSettings = settings.javaClass.getMethod("getContentBlocking").invoke(settings) ?: return@runCatching
                val etpClass = runCatching { Class.forName("org.mozilla.geckoview.ContentBlocking\$EtpLevel") }.getOrNull()
                val cookieClass = runCatching { Class.forName("org.mozilla.geckoview.ContentBlocking\$CookieBehavior") }.getOrNull()

                val etpLevel = when {
                    !prefs.trackingProtection -> resolveStaticInt(etpClass, listOf("NONE"), 0)
                    prefs.strictTrackingMode -> resolveStaticInt(etpClass, listOf("STRICT"), 2)
                    else -> resolveStaticInt(etpClass, listOf("DEFAULT"), 1)
                }
                invokeAnyIntSetter(cbSettings, listOf("setEnhancedTrackingProtectionLevel", "enhancedTrackingProtectionLevel"), etpLevel)

                val cookieBehavior = when {
                    prefs.trackingProtection && prefs.strictTrackingMode -> resolveStaticInt(cookieClass, listOf("ACCEPT_FIRST_PARTY_AND_ISOLATE_OTHERS", "ACCEPT_NON_TRACKERS", "ACCEPT_FIRST_PARTY"), 3)
                    !prefs.thirdPartyCookies -> resolveStaticInt(cookieClass, listOf("ACCEPT_FIRST_PARTY", "ACCEPT_NON_TRACKERS"), 1)
                    else -> resolveStaticInt(cookieClass, listOf("ACCEPT_ALL"), 0)
                }
                invokeAnyIntSetter(cbSettings, listOf("setCookieBehavior", "cookieBehavior"), cookieBehavior)
            }.onFailure {
                Log.w("WolfApp", "ContentBlocking ayari uygulanamadi: ${it.message}")
            }

            val autoplayClasses = listOfNotNull(
                GeckoRuntimeSettings::class.java,
                runCatching { Class.forName("org.mozilla.geckoview.GeckoSessionSettings") }.getOrNull()
            )
            val autoplayVal = if (prefs.blockAutoplay) {
                resolveStaticIntAcross(autoplayClasses, listOf("AUTOPLAY_DEFAULT_BLOCKED"), 1)
            } else {
                resolveStaticIntAcross(autoplayClasses, listOf("AUTOPLAY_DEFAULT_ALLOWED"), 0)
            }
            invokeAnyIntSetter(settings, listOf("setAutoplayDefault", "autoplayDefault"), autoplayVal)
        }

        private fun resolveStaticInt(clazz: Class<*>?, names: List<String>, fallback: Int): Int {
            if (clazz != null) {
                for (name in names) {
                    runCatching {
                        return clazz.getField(name).getInt(null)
                    }
                }
            }
            Log.w("WolfApp", "Sabit bulunamadi: ${clazz?.name} $names (fallback=$fallback)")
            return fallback
        }

        private fun resolveStaticIntAcross(classes: List<Class<*>>, names: List<String>, fallback: Int): Int {
            for (clazz in classes) {
                for (name in names) {
                    runCatching {
                        return clazz.getField(name).getInt(null)
                    }
                }
            }
            Log.w("WolfApp", "Sabit bulunamadi: ${classes.map { it.name }} $names (fallback=$fallback)")
            return fallback
        }

        private fun invokeBoolSetter(target: Any, name: String, value: Boolean) {
            runCatching {
                target.javaClass.getMethod(name, Boolean::class.javaPrimitiveType).invoke(target, value)
            }.onFailure {
                Log.w("WolfApp", "Ayar uygulanamadi: $name (${it.message})")
            }
        }

        private fun invokeFloatSetter(target: Any, name: String, value: Float) {
            runCatching {
                target.javaClass.getMethod(name, Float::class.javaPrimitiveType).invoke(target, value)
            }.onFailure {
                Log.w("WolfApp", "Ayar uygulanamadi: $name (${it.message})")
            }
        }

        private fun invokeAnyBoolSetter(target: Any, names: List<String>, value: Boolean) {
            for (name in names) {
                val ok = runCatching {
                    target.javaClass.getMethod(name, Boolean::class.javaPrimitiveType).invoke(target, value)
                    true
                }.getOrDefault(false)
                if (ok) return
            }
            Log.w("WolfApp", "Ayar metodu bulunamadi: $names (deger=$value)")
        }

        private fun invokeAnyIntSetter(target: Any, names: List<String>, value: Int) {
            for (name in names) {
                val ok = runCatching {
                    target.javaClass.getMethod(name, Int::class.javaPrimitiveType).invoke(target, value)
                    true
                }.getOrDefault(false)
                if (ok) return
            }
            Log.w("WolfApp", "Ayar metodu bulunamadi: $names (deger=$value)")
        }
    }
}
