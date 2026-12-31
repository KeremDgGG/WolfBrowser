package com.wolfbrowser.app.browser

import android.text.TextUtils
import android.util.Base64
import org.mozilla.geckoview.WebRequestError

object ErrorPage {
    const val PREFIX = "data:text/html;charset=utf-8;base64,"

    fun build(url: String, code: Int, tr: Boolean): String {
        val reason = when (code) {
            WebRequestError.ERROR_OFFLINE ->
                if (tr) "İnternet bağlantısı yok." else "You are offline."
            WebRequestError.ERROR_UNKNOWN_HOST ->
                if (tr) "Sunucu bulunamadı. Adresi kontrol edin." else "Server not found. Check the address."
            WebRequestError.ERROR_NET_TIMEOUT ->
                if (tr) "Bağlantı zaman aşımına uğradı." else "The connection timed out."
            WebRequestError.ERROR_CONNECTION_REFUSED ->
                if (tr) "Sunucu bağlantıyı reddetti." else "The server refused the connection."
            WebRequestError.ERROR_SECURITY_BAD_CERT ->
                if (tr) "Sitenin güvenlik sertifikası geçersiz." else "The site's security certificate is invalid."
            WebRequestError.ERROR_HTTPS_ONLY ->
                if (tr) "Site güvenli bağlantı desteklemiyor ve yalnızca HTTPS modu açık."
                else "The site has no secure connection and HTTPS-only mode is on."
            else -> if (tr) "Sayfa yüklenemedi." else "The page could not be loaded."
        }
        val heading = if (tr) "Sayfa açılamadı" else "Cannot open page"
        val retry = if (tr) "Tekrar dene" else "Try again"
        val safeUrl = TextUtils.htmlEncode(url)
        val html = "<!doctype html><html><head><meta charset='utf-8'>" +
            "<meta name='viewport' content='width=device-width,initial-scale=1'>" +
            "<title>$heading</title><style>:root{color-scheme:light dark}" +
            "body{font-family:sans-serif;padding:48px 24px;text-align:center;word-break:break-word}" +
            "a{display:inline-block;margin-top:24px;padding:12px 28px;border-radius:24px;border:1px solid}" +
            "</style></head><body><h2>$heading</h2><p>$reason</p><p><small>$safeUrl</small></p>" +
            "<a href=\"$safeUrl\">$retry</a></body></html>"
        return PREFIX + Base64.encodeToString(html.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
    }
}
