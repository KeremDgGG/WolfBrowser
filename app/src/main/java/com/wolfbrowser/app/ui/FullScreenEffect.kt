package com.wolfbrowser.app.ui

import android.app.Activity
import android.content.pm.ActivityInfo
import android.view.WindowManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalContext
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.wolfbrowser.app.browser.BrowserTab
import com.wolfbrowser.app.data.PreferencesStore

@Composable
fun FullScreenEffect(tab: BrowserTab) {
    val context = LocalContext.current
    val fullScreen = tab.isFullScreen.value
    DisposableEffect(tab.id, fullScreen) {
        val activity = context as? Activity
        if (!fullScreen || activity == null) {
            onDispose { }
        } else {
            val window = activity.window
            val controller = WindowCompat.getInsetsController(window, window.decorView)
            controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.systemBars())
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            activity.requestedOrientation = if (tab.videoIsPortrait) {
                ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
            } else {
                ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            }
            onDispose {
                activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                controller.show(WindowInsetsCompat.Type.systemBars())
                if (PreferencesStore(activity).hideStatusBar) {
                    controller.hide(WindowInsetsCompat.Type.statusBars())
                }
                if (tab.isFullScreen.value) {
                    tab.isFullScreen.value = false
                    runCatching { tab.session.exitFullScreen() }
                }
            }
        }
    }
}
