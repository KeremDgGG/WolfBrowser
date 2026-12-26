package com.wolfbrowser.app.data

import android.content.Context
import android.net.Uri
import com.wolfbrowser.app.theme.CustomThemeColors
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

enum class DownloadMode(val id: String) {
    ASK("ask"),
    INTERNAL("internal"),
    ONEDM("1dm"),
    ADM("adm"),
    SYSTEM("system");

    fun label(s: WolfStrings): String = when (this) {
        ASK -> s.downloadModeAsk
        INTERNAL -> s.downloadModeInternal
        ONEDM -> "1DM"
        ADM -> "ADM"
        SYSTEM -> s.downloadModeSystem
    }

    companion object {
        fun fromId(id: String?): DownloadMode =
            entries.firstOrNull { it.id == id } ?: ASK
    }
}

data class QuickShortcut(
    val label: String,
    val url: String,
    val accentHex: Long = 0xFF1DBFE0
)

data class SavedTabState(
    val url: String,
    val title: String,
    val desktopMode: Boolean
)

data class SavedTabsPayload(
    val tabs: List<SavedTabState>,
    val activeIndex: Int
)

val DefaultShortcuts = listOf(
    QuickShortcut("Google", "https://www.google.com", 0xFF4285F4),
    QuickShortcut("YouTube", "https://m.youtube.com", 0xFFFF3B30),
    QuickShortcut("Pixiv", "https://www.pixiv.net", 0xFF0096FA),
    QuickShortcut("GitHub", "https://github.com", 0xFF8B949E),
    QuickShortcut("Reddit", "https://www.reddit.com", 0xFFFF6A00)
)

class PreferencesStore(context: Context) {
    private val prefs = context.getSharedPreferences("wolf_prefs", Context.MODE_PRIVATE)

    var themeId: String
        get() = prefs.getString("theme_id", "bozkurt") ?: "bozkurt"
        set(value) { prefs.edit().putString("theme_id", value).apply() }

    var customBgHex: Long
        get() = prefs.getLong("custom_bg_hex", 0xFF0A0F14)
        set(value) { prefs.edit().putLong("custom_bg_hex", value).apply() }

    var customSurfaceHex: Long
        get() = prefs.getLong("custom_surface_hex", 0xFF141E28)
        set(value) { prefs.edit().putLong("custom_surface_hex", value).apply() }

    var customAccentHex: Long
        get() = prefs.getLong("custom_accent_hex", 0xFFE63946)
        set(value) { prefs.edit().putLong("custom_accent_hex", value).apply() }

    var customTextHex: Long
        get() = prefs.getLong("custom_text_hex", 0xFFF1F5F9)
        set(value) { prefs.edit().putLong("custom_text_hex", value).apply() }

    fun loadCustomTheme(): CustomThemeColors = CustomThemeColors(
        bgHex = customBgHex,
        surfaceHex = customSurfaceHex,
        accentHex = customAccentHex,
        textHex = customTextHex
    )

    fun saveCustomTheme(colors: CustomThemeColors) {
        prefs.edit()
            .putLong("custom_bg_hex", colors.bgHex)
            .putLong("custom_surface_hex", colors.surfaceHex)
            .putLong("custom_accent_hex", colors.accentHex)
            .putLong("custom_text_hex", colors.textHex)
            .apply()
    }

    var language: AppLanguage
        get() = AppLanguage.fromId(prefs.getString("app_language", AppLanguage.SYSTEM.id))
        set(value) { prefs.edit().putString("app_language", value.id).apply() }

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

    var strictTrackingMode: Boolean
        get() = prefs.getBoolean("strict_tracking_mode", false)
        set(value) { prefs.edit().putBoolean("strict_tracking_mode", value).apply() }

    var httpsOnlyMode: Boolean
        get() = prefs.getBoolean("https_only_mode", true)
        set(value) { prefs.edit().putBoolean("https_only_mode", value).apply() }

    var doNotTrack: Boolean
        get() = prefs.getBoolean("do_not_track", true)
        set(value) { prefs.edit().putBoolean("do_not_track", value).apply() }

    var clearOnExit: Boolean
        get() = prefs.getBoolean("clear_on_exit", false)
        set(value) { prefs.edit().putBoolean("clear_on_exit", value).apply() }

    var blockAutoplay: Boolean
        get() = prefs.getBoolean("block_autoplay", false)
        set(value) { prefs.edit().putBoolean("block_autoplay", value).apply() }

    var tabSleepMinutes: Int
        get() = prefs.getInt("tab_sleep_minutes", 0)
        set(value) { prefs.edit().putInt("tab_sleep_minutes", value).apply() }

    var defaultDesktopMode: Boolean
        get() = prefs.getBoolean("default_desktop_mode", false)
        set(value) { prefs.edit().putBoolean("default_desktop_mode", value).apply() }

    var javascriptEnabled: Boolean
        get() = prefs.getBoolean("javascript_enabled", true)
        set(value) { prefs.edit().putBoolean("javascript_enabled", value).apply() }

    var fontSizePercent: Int
        get() = prefs.getInt("font_size_percent", 100).coerceIn(75, 150)
        set(value) { prefs.edit().putInt("font_size_percent", value.coerceIn(75, 150)).apply() }

    var showAppLinkIcon: Boolean
        get() = prefs.getBoolean("show_app_link_icon", true)
        set(value) { prefs.edit().putBoolean("show_app_link_icon", value).apply() }

    var keepAliveDomains: Set<String>
        get() = prefs.getStringSet("keep_alive_domains", emptySet())?.toSet().orEmpty()
        set(value) {
            val cleaned = value.map { normalizeDomain(it) }.filter { it.isNotBlank() }.toSet()
            prefs.edit().putStringSet("keep_alive_domains", cleaned).apply()
        }

    fun saveShortcuts(items: List<QuickShortcut>) {
        val arr = JSONArray()
        items.forEach {
            arr.put(
                JSONObject().apply {
                    put("label", it.label)
                    put("url", it.url)
                    put("accent", it.accentHex)
                }
            )
        }
        prefs.edit().putString("quick_shortcuts_json", arr.toString()).apply()
    }

    fun loadShortcuts(): List<QuickShortcut> {
        val raw = prefs.getString("quick_shortcuts_json", null) ?: return DefaultShortcuts
        return runCatching {
            val arr = JSONArray(raw)
            val list = mutableListOf<QuickShortcut>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val label = obj.optString("label").trim()
                val url = obj.optString("url").trim()
                if (label.isNotEmpty() && url.isNotEmpty()) {
                    list.add(QuickShortcut(label, url, obj.optLong("accent", 0xFF1DBFE0)))
                }
            }
            if (list.isEmpty()) DefaultShortcuts else list
        }.getOrDefault(DefaultShortcuts)
    }

    fun resetSettings() {
        val savedTabs = prefs.getString("saved_tabs_json", null)
        prefs.edit().clear().apply()
        if (savedTabs != null) {
            prefs.edit().putString("saved_tabs_json", savedTabs).apply()
        }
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

fun extractHostLabel(url: String, placeholder: String = "Ara veya site adresi yaz"): String {
    if (url == "wolf://home") return placeholder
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
