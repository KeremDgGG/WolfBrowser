package com.wolfbrowser.app.data

import android.content.Context
import android.net.Uri
import org.json.JSONArray
import org.json.JSONObject

enum class SearchEngine(
    val id: String,
    val label: String,
    val queryPrefix: String
) {
    GOOGLE("google", "Google", "https://www.google.com/search?q="),
    DUCKDUCKGO("duckduckgo", "DuckDuckGo", "https://duckduckgo.com/?q="),
    BRAVE("brave", "Brave", "https://search.brave.com/search?q="),
    BING("bing", "Bing", "https://www.bing.com/search?q="),
    YANDEX("yandex", "Yandex", "https://yandex.com.tr/search/?text=");

    companion object {
        fun fromId(id: String?): SearchEngine =
            entries.firstOrNull { it.id == id } ?: GOOGLE
    }
}

enum class DownloadMode(val id: String, val label: String) {
    ASK("ask", "Her Zaman Sor"),
    INTERNAL("internal", "Dahili"),
    ONEDM("1dm", "1DM"),
    ADM("adm", "ADM"),
    SYSTEM("system", "Sistem Secici");

    companion object {
        fun fromId(id: String?): DownloadMode =
            entries.firstOrNull { it.id == id } ?: ASK
    }
}

data class SavedTabState(
    val url: String,
    val title: String,
    val desktopMode: Boolean
)

data class SavedTabsPayload(
    val tabs: List<SavedTabState>,
    val activeIndex: Int
)

class PreferencesStore(context: Context) {
    private val prefs = context.getSharedPreferences("wolf_prefs", Context.MODE_PRIVATE)

    var themeId: String
        get() = prefs.getString("theme_id", "bozkurt") ?: "bozkurt"
        set(value) { prefs.edit().putString("theme_id", value).apply() }

    var searchEngine: SearchEngine
        get() = SearchEngine.fromId(prefs.getString("search_engine", SearchEngine.GOOGLE.id))
        set(value) { prefs.edit().putString("search_engine", value.id).apply() }

    var downloadMode: DownloadMode
        get() = DownloadMode.fromId(prefs.getString("download_mode", DownloadMode.ASK.id))
        set(value) { prefs.edit().putString("download_mode", value.id).apply() }

    var securePrivateMode: Boolean
        get() = prefs.getBoolean("secure_private_mode", true)
        set(value) { prefs.edit().putBoolean("secure_private_mode", value).apply() }

    var trackingProtection: Boolean
        get() = prefs.getBoolean("tracking_protection", true)
        set(value) { prefs.edit().putBoolean("tracking_protection", value).apply() }

    var keepAliveDomains: Set<String>
        get() = prefs.getStringSet("keep_alive_domains", emptySet())?.toSet().orEmpty()
        set(value) {
            val cleaned = value.map { normalizeDomain(it) }.filter { it.isNotBlank() }.toSet()
            prefs.edit().putStringSet("keep_alive_domains", cleaned).apply()
        }

    fun saveNormalTabs(tabs: List<SavedTabState>, activeIndex: Int) {
        val arr = JSONArray()
        tabs.forEach { tab ->
            arr.put(
                JSONObject().apply {
                    put("url", tab.url)
                    put("title", tab.title)
                    put("desktop", tab.desktopMode)
                }
            )
        }
        val root = JSONObject().apply {
            put("activeIndex", activeIndex.coerceAtLeast(0))
            put("tabs", arr)
        }
        prefs.edit().putString("saved_tabs_json", root.toString()).apply()
    }

    fun loadNormalTabs(): SavedTabsPayload {
        val raw = prefs.getString("saved_tabs_json", null) ?: return SavedTabsPayload(emptyList(), 0)
        return runCatching {
            val root = JSONObject(raw)
            val arr = root.optJSONArray("tabs") ?: JSONArray()
            val list = mutableListOf<SavedTabState>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val url = obj.optString("url", "wolf://home").ifBlank { "wolf://home" }
                val title = obj.optString("title", "Yeni Sekme").ifBlank { "Yeni Sekme" }
                val desktop = obj.optBoolean("desktop", false)
                list.add(SavedTabState(url, title, desktop))
            }
            val active = root.optInt("activeIndex", 0).coerceIn(0, (list.size - 1).coerceAtLeast(0))
            SavedTabsPayload(list, active)
        }.getOrDefault(SavedTabsPayload(emptyList(), 0))
    }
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

fun normalizeDomain(input: String): String {
    val trimmed = input.trim().lowercase()
    if (trimmed.isBlank()) return ""
    val candidate = if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
        runCatching { Uri.parse(trimmed).host.orEmpty() }.getOrDefault(trimmed)
    } else {
        trimmed.substringBefore('/').substringBefore('?').substringBefore(':')
    }
    return candidate.removePrefix("www.").trim('.')
}

fun isUrlKeepAlive(url: String, domains: Set<String>): Boolean {
    if (domains.isEmpty() || url == "wolf://home") return false
    val host = normalizeDomain(url)
    if (host.isBlank()) return false
    return domains.any { d -> host == d || host.endsWith(".$d") }
}