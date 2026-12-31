package com.wolfbrowser.app.browser

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.util.Log
import com.wolfbrowser.app.MainActivity
import com.wolfbrowser.app.R
import com.wolfbrowser.app.data.PreferencesStore
import org.mozilla.geckoview.GeckoSession
import org.mozilla.geckoview.MediaSession

object MediaHub {
    private var owner: GeckoSession? = null
    var media: MediaSession? = null
        private set
    var playing = false
        private set
    var title = ""
        private set
    var serviceRunning = false

    fun play(session: GeckoSession, mediaSession: MediaSession, pageTitle: String) {
        if (owner !== session) title = pageTitle
        owner = session
        media = mediaSession
        playing = true
        refresh()
    }

    fun pause(session: GeckoSession) {
        if (owner !== session) return
        playing = false
        refresh()
    }

    fun metadata(session: GeckoSession, newTitle: String?) {
        if (owner !== session || newTitle.isNullOrBlank()) return
        title = newTitle
        refresh()
    }

    fun release(session: GeckoSession) {
        if (owner !== session) return
        stop()
    }

    fun stop() {
        owner = null
        media = null
        playing = false
        // Servis henüz açılıyorsa onStartCommand medya olmadığını görüp kendini kapatır.
        MediaPlaybackService.context?.stopSelf()
    }

    /** Arka planda ses kapalıysa uygulamadan çıkınca duraklatır. */
    fun onAppHidden(backgroundAudio: Boolean) {
        if (!backgroundAudio && playing) media?.pause()
    }

    private fun refresh() {
        val running = MediaPlaybackService.context
        if (running != null) {
            running.getSystemService(NotificationManager::class.java)
                ?.notify(MediaPlaybackService.ID, running.buildNotification())
            return
        }
        val activity = SystemBridge.current?.activity ?: return
        if (!playing || serviceRunning || !PreferencesStore(activity).backgroundAudio) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            SystemBridge.current?.requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS)) { }
        }
        runCatching {
            activity.startForegroundService(Intent(activity, MediaPlaybackService::class.java))
            serviceRunning = true
        }.onFailure { Log.w("WolfMedia", "Servis baslatilamadi: ${it.message}") }
    }
}

class MediaPlaybackService : Service() {

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        context = this
        getSystemService(NotificationManager::class.java)?.createNotificationChannel(
            NotificationChannel(CHANNEL, "Medya / Media", NotificationManager.IMPORTANCE_LOW)
        )
        val notification = buildNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
        } else {
            startForeground(ID, notification)
        }
        when (intent?.action) {
            TOGGLE -> if (MediaHub.playing) MediaHub.media?.pause() else MediaHub.media?.play()
            STOP -> {
                MediaHub.media?.pause()
                stopSelf()
            }
        }
        if (MediaHub.media == null) stopSelf()
        return START_NOT_STICKY
    }

    fun buildNotification(): Notification {
        val open = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE
        )
        fun action(code: Int, name: String, icon: Int, label: String): Notification.Action {
            val pending = PendingIntent.getService(
                this, code, Intent(this, MediaPlaybackService::class.java).setAction(name),
                PendingIntent.FLAG_IMMUTABLE
            )
            return Notification.Action.Builder(
                android.graphics.drawable.Icon.createWithResource(this, icon), label, pending
            ).build()
        }
        val toggleIcon = if (MediaHub.playing) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play
        return Notification.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(MediaHub.title.ifBlank { "Wolf Browser" })
            .setContentIntent(open)
            .setOnlyAlertOnce(true)
            .addAction(action(1, TOGGLE, toggleIcon, if (MediaHub.playing) "Pause" else "Play"))
            .addAction(action(2, STOP, android.R.drawable.ic_menu_close_clear_cancel, "Stop"))
            .setStyle(Notification.MediaStyle().setShowActionsInCompactView(0, 1))
            .build()
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        MediaHub.media?.pause()
        stopSelf()
    }

    override fun onDestroy() {
        context = null
        MediaHub.serviceRunning = false
        super.onDestroy()
    }

    companion object {
        const val ID = 42
        private const val CHANNEL = "wolf_media"
        private const val TOGGLE = "com.wolfbrowser.app.MEDIA_TOGGLE"
        private const val STOP = "com.wolfbrowser.app.MEDIA_STOP"
        var context: MediaPlaybackService? = null
            private set
    }
}
