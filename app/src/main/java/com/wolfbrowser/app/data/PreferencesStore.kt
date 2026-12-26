package com.wolfbrowser.app.data

import android.content.Context
import android.net.Uri

enum class SearchEngine(
    val id: String,
    val label: String,
    val queryPrefix: String
) {
    GOOGLE("google", "Google", "https://www.google.com/search?q="),
    DUCKDUCKGO("duckduckgo", "DuckDuckGo", "https://duckduckgo.com/?q="),
    BRAVE("brave", "Brave", "https://search.brave.com/search?q=");

    companion object {
        fun fromId(id: String?): SearchEngine =
            entries.firstOrNull { it.id == id } ?: GOOGLE
    }
}

class PreferencesStore(context: Context) {
    private val prefs = context.getSharedPreferences("wolf_prefs", Context.MODE_PRIVATE)

    var themeId: String
        get() = prefs.getString("theme_id", "oled_night") ?: "oled_night"
        set(value) { prefs.edit().putString("theme_id", value).apply() }

    var searchEngine: SearchEngine
        get() = SearchEngine.fromId(prefs.getString("search_engine", SearchEngine.GOOGLE.id))
        set(value) { prefs.edit().putString("search_engine", value.id).apply() }
}

fun normalizeAddressInput(raw: String, engine: SearchEngine): String {
    val text = raw.trim()
    if (text.isEmpty()) return "wolf://home"
    if (text.equals("wolf://home", ignoreCase = true)) return "wolf://home"
    if (text.startsWith("http://", true) ||
        text.startsWith("https://", true) ||
        text.startsWith("about:", true) ||
        text.startsWith("moz-extension:", true)
    ) {
        return text
    }
    val looksLikeHost = !text.contains(' ') && (
        text.contains('.') || text.equals("localhost", true) || text.startsWith("localhost:")
    )
    return if (looksLikeHost) {
        "https://$text"
    } else {
        engine.queryPrefix + Uri.encode(text)
    }
}

fun extractHostLabel(url: String): String {
    if (url == "wolf://home") return "Ara veya site adresi yaz"
    return runCatching {
        val uri = Uri.parse(url)
        val host = uri.host?.removePrefix("www.")
        if (!host.isNullOrBlank()) host else url
    }.getOrDefault(url)
}