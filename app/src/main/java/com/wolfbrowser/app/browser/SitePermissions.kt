package com.wolfbrowser.app.browser

import android.net.Uri
import org.mozilla.geckoview.GeckoResult
import org.mozilla.geckoview.GeckoSession
import org.mozilla.geckoview.GeckoSession.PermissionDelegate
import org.mozilla.geckoview.GeckoSession.PermissionDelegate.ContentPermission

class SitePermissions(private val isTurkish: () -> Boolean) : PermissionDelegate {

    override fun onAndroidPermissionsRequest(
        session: GeckoSession,
        permissions: Array<String>?,
        callback: PermissionDelegate.Callback
    ) {
        val bridge = SystemBridge.current
        if (bridge == null || permissions == null) {
            callback.reject()
            return
        }
        bridge.requestPermissions(permissions) { granted ->
            if (granted) callback.grant() else callback.reject()
        }
    }

    override fun onContentPermissionRequest(
        session: GeckoSession,
        perm: ContentPermission
    ): GeckoResult<Int>? {
        if (perm.permission == PermissionDelegate.PERMISSION_DESKTOP_NOTIFICATION) {
            return GeckoResult.fromValue(ContentPermission.VALUE_DENY)
        }
        val bridge = SystemBridge.current
        if (perm.permission != PermissionDelegate.PERMISSION_GEOLOCATION || bridge == null) {
            return GeckoResult.fromValue(ContentPermission.VALUE_PROMPT)
        }
        val result = GeckoResult<Int>()
        val tr = isTurkish()
        val host = Uri.parse(perm.uri).host ?: perm.uri
        bridge.ask(
            if (tr) "$host konumunuza erişmek istiyor." else "$host wants to use your location.",
            if (tr) "İzin ver" else "Allow",
            if (tr) "Engelle" else "Block"
        ) { allowed ->
            result.complete(if (allowed) ContentPermission.VALUE_ALLOW else ContentPermission.VALUE_DENY)
        }
        return result
    }

    override fun onMediaPermissionRequest(
        session: GeckoSession,
        uri: String,
        video: Array<PermissionDelegate.MediaSource>?,
        audio: Array<PermissionDelegate.MediaSource>?,
        callback: PermissionDelegate.MediaCallback
    ) {
        val bridge = SystemBridge.current
        val camera = video?.firstOrNull()
        val microphone = audio?.firstOrNull()
        if (bridge == null || (camera == null && microphone == null)) {
            callback.reject()
            return
        }
        val tr = isTurkish()
        val host = Uri.parse(uri).host ?: uri
        val wanted = listOfNotNull(
            camera?.let { if (tr) "kamera" else "camera" },
            microphone?.let { if (tr) "mikrofon" else "microphone" }
        ).joinToString(if (tr) " ve " else " and ")
        bridge.ask(
            if (tr) "$host şunlara erişmek istiyor: $wanted" else "$host wants to use: $wanted",
            if (tr) "İzin ver" else "Allow",
            if (tr) "Engelle" else "Block"
        ) { allowed ->
            if (allowed) callback.grant(camera, microphone) else callback.reject()
        }
    }
}
