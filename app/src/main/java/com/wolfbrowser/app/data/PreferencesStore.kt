package com.wolfbrowser.app.data

import android.content.Context
import android.net.Uri
import com.wolfbrowser.app.theme.CustomThemeColors
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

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
    val accentHex: Long = 0xFF1DBFE0,
    val pinned: Boolean = true
)

data class SavedTabState(
    val url: String,
    val title: String,
    val desktopMode: Boolean,
    val groupId: String? = null,
    val lastActiveAt: Long = System.currentTimeMillis()
)

data class SavedTabsPayload(
    val tabs: List<SavedTabState>,
    val activeIndex: Int
)

val DefaultShortcuts = listOf(
    QuickShortcut("Google", "https://www.google.com", 0xFF4285F4, true),
    QuickShortcut("YouTube", "https://m.youtube.com", 0xFFFF3B30, true),
    QuickShortcut("Pixiv", "https://www.pixiv.net", 0xFF0096FA, true),
    QuickShortcut("GitHub", "https://github.com", 0xFF8B949E, true),
    QuickShortcut("Reddit", "https://www.reddit.com", 0xFFFF6A00, true)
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

    var customToolbarHex: Long
        get() = prefs.getLong("custom_toolbar_hex", 0xFF101922)
        set(value) { prefs.edit().putLong("custom_toolbar_hex", value).apply() }

    var customSecondaryAccentHex: Long
        get() = prefs.getLong("custom_secondary_accent_hex", 0xFFD9B45A)
        set(value) { prefs.edit().putLong("custom_secondary_accent_hex", value).apply() }

    var customBorderHex: Long
        get() = prefs.getLong("custom_border_hex", 0xFF2D4356)
        set(value) { prefs.edit().putLong("custom_border_hex", value).apply() }

    var customCornerRadiusDp: Int
        get() = prefs.getInt("custom_corner_radius_dp", 18).coerceIn(6, 28)
        set(value) { prefs.edit().putInt("custom_corner_radius_dp", value.coerceIn(6, 28)).apply() }

    var customDockAlphaPercent: Int
        get() = prefs.getInt("custom_dock_alpha_percent", 96).coerceIn(60, 100)
        set(value) { prefs.edit().putInt("custom_dock_alpha_percent", value.coerceIn(60, 100)).apply() }

    fun loadCustomTheme(): CustomThemeColors = CustomThemeColors(
        bgHex = customBgHex,
        surfaceHex = customSurfaceHex,
        accentHex = customAccentHex,
        textHex = customTextHex,
        toolbarHex = customToolbarHex,
        secondaryAccentHex = customSecondaryAccentHex,
        borderHex = customBorderHex,
        cornerRadiusDp = customCornerRadiusDp,
        dockAlphaPercent = customDockAlphaPercent
    )

    fun saveCustomTheme(colors: CustomThemeColors) {
        prefs.edit()
            .putLong("custom_bg_hex", colors.bgHex)
            .putLong("custom_surface_hex", colors.surfaceHex)
            .putLong("custom_accent_hex", colors.accentHex)
            .putLong("custom_text_hex", colors.textHex)
            .putLong("custom_toolbar_hex", colors.toolbarHex)
            .putLong("custom_secondary_accent_hex", colors.secondaryAccentHex)
            .putLong("custom_border_hex", colors.borderHex)
            .putInt("custom_corner_radius_dp", colors.cornerRadiusDp.coerceIn(6, 28))
            .putInt("custom_dock_alpha_percent", colors.dockAlphaPercent.coerceIn(60, 100))
            .apply()
    }

    var wallpaperUri: String
        get() = prefs.getString("wallpaper_uri", "") ?: ""
        set(value) { prefs.edit().putString("wallpaper_uri", value).apply() }

    var wallpaperPreset: String
        get() = prefs.getString("wallpaper_preset", "none") ?: "none"
        set(value) { prefs.edit().putString("wallpaper_preset", value).apply() }

    var wallpaperDimPercent: Int
        get() = prefs.getInt("wallpaper_dim_percent", 45).coerceIn(0, 90)
        set(value) { prefs.edit().putInt("wallpaper_dim_percent", value.coerceIn(0, 90)).apply() }

    var wallpaperBlurDp: Int
        get() = prefs.getInt("wallpaper_blur_dp", 0).coerceIn(0, 24)
        set(value) { prefs.edit().putInt("wallpaper_blur_dp", value.coerceIn(0, 24)).apply() }

    var language: AppLanguage
        get() = AppLanguage.fromId(prefs.getString("app_language", AppLanguage.SYSTEM.id))
        set(value) { prefs.edit().putString("app_language", value.id).apply() }

    var searchEngine: SearchEngine
        get() = SearchEngine.fromId(prefs.getString("search_engine", SearchEngine.GOOGLE.id))
        set(value) { prefs.edit().putString("search_engine", value.id).apply() }

    var activeCustomSearchEngineId: String
        get() = prefs.getString("active_custom_search_engine_id", "") ?: ""
        set(value) { prefs.edit().putString("active_custom_search_engine_id", value).apply() }

    var downloadMode: DownloadMode
        get() = DownloadMode.fromId(prefs.getString("download_mode", DownloadMode.ASK.id))
        set(value) { prefs.edit().putString("download_mode", value.id).apply() }

    var homeGridColumns: Int
        get() = prefs.getInt("home_grid_columns", 4).coerceIn(4, 5)
        set(value) { prefs.edit().putInt("home_grid_columns", value.coerceIn(4, 5)).apply() }

    var showContinueCard: Boolean
        get() = prefs.getBoolean("show_continue_card", true)
        set(value) { prefs.edit().putBoolean("show_continue_card", value).apply() }

    var showShortcutsExpanded: Boolean
        get() = prefs.getBoolean("show_shortcuts_expanded", false)
        set(value) { prefs.edit().putBoolean("show_shortcuts_expanded", value).apply() }

    var toolbarPosition: String
        get() = prefs.getString("toolbar_position", "bottom") ?: "bottom"
        set(value) { prefs.edit().putString("toolbar_position", if (value == "top") "top" else "bottom").apply() }

    var showTabStrip: Boolean
        get() = prefs.getBoolean("show_tab_strip", true)
        set(value) { prefs.edit().putBoolean("show_tab_strip", value).apply() }

    var tabStripIconsOnly: Boolean
        get() = prefs.getBoolean("tab_strip_icons_only", false)
        set(value) { prefs.edit().putBoolean("tab_strip_icons_only", value).apply() }

    var hideStatusBar: Boolean
        get() = prefs.getBoolean("hide_status_bar", false)
        set(value) { prefs.edit().putBoolean("hide_status_bar", value).apply() }

    var swipeToolbarSwitchesTabs: Boolean
        get() = prefs.getBoolean("swipe_toolbar_switches_tabs", true)
        set(value) { prefs.edit().putBoolean("swipe_toolbar_switches_tabs", value).apply() }

    var forceZoom: Boolean
        get() = prefs.getBoolean("force_zoom", false)
        set(value) = prefs.edit().putBoolean("force_zoom", value).apply()

    var smoothScrolling: Boolean
        get() = prefs.getBoolean("smooth_scrolling", false)
        set(value) = prefs.edit().putBoolean("smooth_scrolling", value).apply()

    var pullToRefreshEnabled: Boolean
        get() = prefs.getBoolean("pull_to_refresh_enabled", true)
        set(value) { prefs.edit().putBoolean("pull_to_refresh_enabled", value).apply() }

    var reverseSuggestions: Boolean
        get() = prefs.getBoolean("reverse_suggestions", true)
        set(value) { prefs.edit().putBoolean("reverse_suggestions", value).apply() }

    var doubleBackToExit: Boolean
        get() = prefs.getBoolean("double_back_to_exit", false)
        set(value) { prefs.edit().putBoolean("double_back_to_exit", value).apply() }

    var backgroundAudio: Boolean
        get() = prefs.getBoolean("background_audio", true)
        set(value) { prefs.edit().putBoolean("background_audio", value).apply() }

    var forceDarkWeb: Boolean
        get() = prefs.getBoolean("force_dark_web", false)
        set(value) { prefs.edit().putBoolean("force_dark_web", value).apply() }

    var nightFilterPercent: Int
        get() = prefs.getInt("night_filter_percent", 0).coerceIn(0, 65)
        set(value) { prefs.edit().putInt("night_filter_percent", value.coerceIn(0, 65)).apply() }

    var biometricPrivateLock: Boolean
        get() = prefs.getBoolean("biometric_private_lock", false)
        set(value) { prefs.edit().putBoolean("biometric_private_lock", value).apply() }

    var cookieBannerBlock: Boolean
        get() = prefs.getBoolean("cookie_banner_block", true)
        set(value) { prefs.edit().putBoolean("cookie_banner_block", value).apply() }

    var thirdPartyCookies: Boolean
        get() = prefs.getBoolean("third_party_cookies", true)
        set(value) { prefs.edit().putBoolean("third_party_cookies", value).apply() }

    var tabGroupsEnabled: Boolean
        get() = prefs.getBoolean("tab_groups_enabled", true)
        set(value) { prefs.edit().putBoolean("tab_groups_enabled", value).apply() }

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
        get() = prefs.getInt("tab_sleep_minutes", 0).coerceAtLeast(0)
        set(value) { prefs.edit().putInt("tab_sleep_minutes", value.coerceAtLeast(0)).apply() }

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

    fun saveCustomSearchEngines(items: List<CustomSearchEngine>) {
        val arr = JSONArray()
        items.forEach {
            arr.put(
                JSONObject().apply {
                    put("id", it.id)
                    put("label", it.label)
                    put("queryTemplate", it.queryTemplate)
                }
            )
        }
        prefs.edit().putString("custom_search_engines_json", arr.toString()).apply()
    }

    fun loadCustomSearchEngines(): List<CustomSearchEngine> {
        val raw = prefs.getString("custom_search_engines_json", null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val label = optNonNullString(o, "label").trim()
                    val tmpl = optNonNullString(o, "queryTemplate").trim()
                        .ifBlank { optNonNullString(o, "queryPrefix").trim() }
                    if (label.isNotEmpty() && tmpl.isNotEmpty()) {
                        val id = optNonNullString(o, "id").trim().ifBlank { label.lowercase(Locale.ROOT) }
                        add(CustomSearchEngine(id, label, tmpl))
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    fun saveShortcuts(items: List<QuickShortcut>) {
        val arr = JSONArray()
        items.forEach {
            arr.put(
                JSONObject().apply {
                    put("label", it.label)
                    put("url", it.url)
                    put("accent", it.accentHex)
                    put("pinned", it.pinned)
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
                val label = optNonNullString(obj, "label").trim()
                val url = optNonNullString(obj, "url").trim()
                if (label.isNotEmpty() && url.isNotEmpty()) {
                    list.add(
                        QuickShortcut(
                            label = label,
                            url = url,
                            accentHex = obj.optLong("accent", 0xFF1DBFE0),
                            pinned = obj.optBoolean("pinned", true)
                        )
                    )
                }
            }
            if (list.isEmpty()) DefaultShortcuts else list
        }.getOrDefault(DefaultShortcuts)
    }

    fun resetSettings() {
        val savedTabs = prefs.getString("saved_tabs_json", null)
        val editor = prefs.edit().clear()
        if (savedTabs != null) {
            editor.putString("saved_tabs_json", savedTabs)
        }
        editor.apply()
    }

    fun saveNormalTabs(tabs: List<SavedTabState>, activeIndex: Int) {
        val arr = JSONArray()
        tabs.forEach { tab ->
            arr.put(
                JSONObject().apply {
                    put("url", tab.url)
                    put("title", tab.title)
                    put("desktop", tab.desktopMode)
                    put("groupId", tab.groupId ?: "")
                    put("lastActiveAt", tab.lastActiveAt)
                }
            )
        }
        val root = JSONObject().apply {
            put("activeIndex", activeIndex.coerceAtLeast(0))
            put("tabs", arr)
        }
        prefs.edit().putString("saved_tabs_json", root.toString()).apply()
    }

    fun loadNormalTabs(defaultTitle: String = "Yeni Sekme"): SavedTabsPayload {
        val raw = prefs.getString("saved_tabs_json", null) ?: return SavedTabsPayload(emptyList(), 0)
        return runCatching {
            val root = JSONObject(raw)
            val arr = root.optJSONArray("tabs") ?: JSONArray()
            val list = mutableListOf<SavedTabState>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val url = optNonNullString(obj, "url").trim().ifBlank { "wolf://home" }
                val title = optNonNullString(obj, "title").trim().ifBlank { defaultTitle }
                val desktop = obj.optBoolean("desktop", false)
                val gid = optNonNullString(obj, "groupId").trim().takeIf { it.isNotBlank() }
                val ts = obj.optLong("lastActiveAt", System.currentTimeMillis())
                list.add(SavedTabState(url, title, desktop, gid, ts))
            }
            val active = root.optInt("activeIndex", 0).coerceIn(0, (list.size - 1).coerceAtLeast(0))
            SavedTabsPayload(list, active)
        }.getOrDefault(SavedTabsPayload(emptyList(), 0))
    }

    fun exportPrefsToJson(): JSONObject = JSONObject().apply {
        put("theme_id", themeId)
        put("custom_bg_hex", customBgHex)
        put("custom_surface_hex", customSurfaceHex)
        put("custom_accent_hex", customAccentHex)
        put("custom_text_hex", customTextHex)
        put("custom_toolbar_hex", customToolbarHex)
        put("custom_secondary_accent_hex", customSecondaryAccentHex)
        put("custom_border_hex", customBorderHex)
        put("custom_corner_radius_dp", customCornerRadiusDp)
        put("custom_dock_alpha_percent", customDockAlphaPercent)
        put("wallpaper_preset", wallpaperPreset)
        put("wallpaper_dim_percent", wallpaperDimPercent)
        put("wallpaper_blur_dp", wallpaperBlurDp)
        put("app_language", language.id)
        put("search_engine", searchEngine.id)
        put("active_custom_search_engine_id", activeCustomSearchEngineId)
        put("download_mode", downloadMode.id)
        put("home_grid_columns", homeGridColumns)
        put("show_continue_card", showContinueCard)
        put("show_shortcuts_expanded", showShortcutsExpanded)
        put("toolbar_position", toolbarPosition)
        put("show_tab_strip", showTabStrip)
        put("tab_strip_icons_only", tabStripIconsOnly)
        put("hide_status_bar", hideStatusBar)
        put("swipe_toolbar_switches_tabs", swipeToolbarSwitchesTabs)
        put("pull_to_refresh_enabled", pullToRefreshEnabled)
        put("reverse_suggestions", reverseSuggestions)
        put("double_back_to_exit", doubleBackToExit)
        put("background_audio", backgroundAudio)
        put("force_dark_web", forceDarkWeb)
        put("night_filter_percent", nightFilterPercent)
        put("biometric_private_lock", biometricPrivateLock)
        put("cookie_banner_block", cookieBannerBlock)
        put("third_party_cookies", thirdPartyCookies)
        put("tab_groups_enabled", tabGroupsEnabled)
        put("secure_private_mode", securePrivateMode)
        put("tracking_protection", trackingProtection)
        put("strict_tracking_mode", strictTrackingMode)
        put("https_only_mode", httpsOnlyMode)
        put("do_not_track", doNotTrack)
        put("clear_on_exit", clearOnExit)
        put("block_autoplay", blockAutoplay)
        put("tab_sleep_minutes", tabSleepMinutes)
        put("default_desktop_mode", defaultDesktopMode)
        put("javascript_enabled", javascriptEnabled)
        put("font_size_percent", fontSizePercent)
        put("show_app_link_icon", showAppLinkIcon)
        put("keep_alive_domains", JSONArray(keepAliveDomains.toList()))
        put("quick_shortcuts", JSONArray().apply {
            loadShortcuts().forEach {
                put(JSONObject().apply {
                    put("label", it.label)
                    put("url", it.url)
                    put("accent", it.accentHex)
                    put("pinned", it.pinned)
                })
            }
        })
        put("custom_search_engines", JSONArray().apply {
            loadCustomSearchEngines().forEach {
                put(JSONObject().apply {
                    put("id", it.id)
                    put("label", it.label)
                    put("queryTemplate", it.queryTemplate)
                })
            }
        })
    }

    fun importPrefsFromJson(o: JSONObject) {
        if (o.has("theme_id") && !o.isNull("theme_id")) themeId = o.optString("theme_id", "bozkurt").ifBlank { "bozkurt" }
        if (o.has("custom_bg_hex")) customBgHex = o.optLong("custom_bg_hex", 0xFF0A0F14)
        if (o.has("custom_surface_hex")) customSurfaceHex = o.optLong("custom_surface_hex", 0xFF141E28)
        if (o.has("custom_accent_hex")) customAccentHex = o.optLong("custom_accent_hex", 0xFFE63946)
        if (o.has("custom_text_hex")) customTextHex = o.optLong("custom_text_hex", 0xFFF1F5F9)
        if (o.has("custom_toolbar_hex")) customToolbarHex = o.optLong("custom_toolbar_hex", 0xFF101922)
        if (o.has("custom_secondary_accent_hex")) customSecondaryAccentHex = o.optLong("custom_secondary_accent_hex", 0xFFD9B45A)
        if (o.has("custom_border_hex")) customBorderHex = o.optLong("custom_border_hex", 0xFF2D4356)
        if (o.has("custom_corner_radius_dp")) customCornerRadiusDp = o.optInt("custom_corner_radius_dp", 18)
        if (o.has("custom_dock_alpha_percent")) customDockAlphaPercent = o.optInt("custom_dock_alpha_percent", 96)
        if (o.has("wallpaper_preset") && !o.isNull("wallpaper_preset")) wallpaperPreset = o.optString("wallpaper_preset", "none").ifBlank { "none" }
        if (o.has("wallpaper_dim_percent")) wallpaperDimPercent = o.optInt("wallpaper_dim_percent", 45)
        if (o.has("wallpaper_blur_dp")) wallpaperBlurDp = o.optInt("wallpaper_blur_dp", 0)
        if (o.has("app_language") && !o.isNull("app_language")) language = AppLanguage.fromId(o.optString("app_language"))
        if (o.has("search_engine") && !o.isNull("search_engine")) searchEngine = SearchEngine.fromId(o.optString("search_engine"))
        if (o.has("active_custom_search_engine_id") && !o.isNull("active_custom_search_engine_id")) {
            activeCustomSearchEngineId = o.optString("active_custom_search_engine_id", "")
        }
        if (o.has("download_mode") && !o.isNull("download_mode")) downloadMode = DownloadMode.fromId(o.optString("download_mode"))
        if (o.has("home_grid_columns")) homeGridColumns = o.optInt("home_grid_columns", 4)
        if (o.has("show_continue_card")) showContinueCard = o.optBoolean("show_continue_card", true)
        if (o.has("show_shortcuts_expanded")) showShortcutsExpanded = o.optBoolean("show_shortcuts_expanded", false)
        if (o.has("toolbar_position") && !o.isNull("toolbar_position")) toolbarPosition = o.optString("toolbar_position", "bottom")
        if (o.has("show_tab_strip")) showTabStrip = o.optBoolean("show_tab_strip", true)
        if (o.has("tab_strip_icons_only")) tabStripIconsOnly = o.optBoolean("tab_strip_icons_only", false)
        if (o.has("hide_status_bar")) hideStatusBar = o.optBoolean("hide_status_bar", false)
        if (o.has("swipe_toolbar_switches_tabs")) swipeToolbarSwitchesTabs = o.optBoolean("swipe_toolbar_switches_tabs", true)
        if (o.has("pull_to_refresh_enabled")) pullToRefreshEnabled = o.optBoolean("pull_to_refresh_enabled", true)
        if (o.has("reverse_suggestions")) reverseSuggestions = o.optBoolean("reverse_suggestions", true)
        if (o.has("double_back_to_exit")) doubleBackToExit = o.optBoolean("double_back_to_exit", false)
        if (o.has("background_audio")) backgroundAudio = o.optBoolean("background_audio", true)
        if (o.has("force_dark_web")) forceDarkWeb = o.optBoolean("force_dark_web", false)
        if (o.has("night_filter_percent")) nightFilterPercent = o.optInt("night_filter_percent", 0)
        if (o.has("biometric_private_lock")) biometricPrivateLock = o.optBoolean("biometric_private_lock", false)
        if (o.has("cookie_banner_block")) cookieBannerBlock = o.optBoolean("cookie_banner_block", true)
        if (o.has("third_party_cookies")) thirdPartyCookies = o.optBoolean("third_party_cookies", true)
        if (o.has("tab_groups_enabled")) tabGroupsEnabled = o.optBoolean("tab_groups_enabled", true)
        if (o.has("secure_private_mode")) securePrivateMode = o.optBoolean("secure_private_mode", true)
        if (o.has("tracking_protection")) trackingProtection = o.optBoolean("tracking_protection", true)
        if (o.has("strict_tracking_mode")) strictTrackingMode = o.optBoolean("strict_tracking_mode", false)
        if (o.has("https_only_mode")) httpsOnlyMode = o.optBoolean("https_only_mode", true)
        if (o.has("do_not_track")) doNotTrack = o.optBoolean("do_not_track", true)
        if (o.has("clear_on_exit")) clearOnExit = o.optBoolean("clear_on_exit", false)
        if (o.has("block_autoplay")) blockAutoplay = o.optBoolean("block_autoplay", false)
        if (o.has("tab_sleep_minutes")) tabSleepMinutes = o.optInt("tab_sleep_minutes", 0)
        if (o.has("default_desktop_mode")) defaultDesktopMode = o.optBoolean("default_desktop_mode", false)
        if (o.has("javascript_enabled")) javascriptEnabled = o.optBoolean("javascript_enabled", true)
        if (o.has("font_size_percent")) fontSizePercent = o.optInt("font_size_percent", 100)
        if (o.has("show_app_link_icon")) showAppLinkIcon = o.optBoolean("show_app_link_icon", true)
        o.optJSONArray("keep_alive_domains")?.let { arr ->
            keepAliveDomains = buildSet {
                for (i in 0 until arr.length()) {
                    if (!arr.isNull(i)) add(arr.optString(i))
                }
            }
        }
        o.optJSONArray("quick_shortcuts")?.let { arr ->
            val list = buildList {
                for (i in 0 until arr.length()) {
                    val item = arr.optJSONObject(i) ?: continue
                    val l = optNonNullString(item, "label").trim()
                    val u = optNonNullString(item, "url").trim()
                    if (l.isNotEmpty() && u.isNotEmpty()) {
                        add(QuickShortcut(l, u, item.optLong("accent", 0xFF1DBFE0), item.optBoolean("pinned", true)))
                    }
                }
            }
            if (list.isNotEmpty()) saveShortcuts(list)
        }
        o.optJSONArray("custom_search_engines")?.let { arr ->
            val list = buildList {
                for (i in 0 until arr.length()) {
                    val item = arr.optJSONObject(i) ?: continue
                    val l = optNonNullString(item, "label").trim()
                    val q = optNonNullString(item, "queryTemplate").trim()
                        .ifBlank { optNonNullString(item, "queryPrefix").trim() }
                    if (l.isNotEmpty() && q.isNotEmpty()) {
                        val id = optNonNullString(item, "id").trim().ifBlank { l.lowercase(Locale.ROOT) }
                        add(CustomSearchEngine(id, l, q))
                    }
                }
            }
            saveCustomSearchEngines(list)
        }
    }

    private fun optNonNullString(obj: JSONObject, key: String): String =
        if (!obj.has(key) || obj.isNull(key)) "" else obj.optString(key, "")
}

fun normalizeAddressInput(raw: String, engine: SearchEngine): String =
    normalizeAddressWithCustom(raw, engine, null)

fun normalizeAddressWithCustom(
    raw: String,
    engine: SearchEngine,
    customEngine: CustomSearchEngine?
): String {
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
    val isLocalHost = text.equals("localhost", ignoreCase = true) ||
        text.startsWith("localhost:", ignoreCase = true) ||
        text.startsWith("localhost/", ignoreCase = true) ||
        text.equals("127.0.0.1", ignoreCase = true) ||
        text.startsWith("127.0.0.1:") ||
        text.startsWith("127.0.0.1/")
    val isIpv4Host = Regex("""^\d{1,3}(\.\d{1,3}){3}(:\d{1,5})?(/.*)?$""").matches(text)
    val authority = text.substringBefore('/').substringBefore('?').substringBefore('#')
    val looksLikeHost = text.none { it.isWhitespace() } && (
        isLocalHost ||
        isIpv4Host ||
        (authority.contains('.') &&
            !authority.startsWith('.') &&
            !authority.endsWith('.') &&
            !authority.contains("..") &&
            !authority.contains('@') &&
            authority.any { it.isLetter() })
    )
    return if (looksLikeHost) {
        val scheme = if (isLocalHost || isIpv4Host) "http://" else "https://"
        "$scheme$text"
    } else if (customEngine != null) {
        customEngine.buildSearchUrl(text)
    } else {
        engine.queryPrefix + Uri.encode(text)
    }
}

fun extractHostLabel(url: String, placeholder: String = "Ara veya site adresi yaz"): String {
    if (url == "wolf://home") return placeholder
    return runCatching {
        val uri = Uri.parse(url)
        val rawHost = uri.host
        val host = rawHost?.let {
            if (it.startsWith("www.", ignoreCase = true)) it.substring(4) else it
        }
        if (!host.isNullOrBlank()) host else url
    }.getOrDefault(url)
}

fun normalizeDomain(input: String): String {
    val trimmed = input.trim().lowercase(Locale.ROOT)
    if (trimmed.isBlank()) return ""
    val candidate = if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
        runCatching { Uri.parse(trimmed).host.orEmpty() }.getOrDefault(trimmed)
    } else {
        trimmed
            .substringBefore('/')
            .substringBefore('?')
            .substringBefore('#')
            .substringAfterLast('@')
            .substringBefore(':')
    }
    return candidate.removePrefix("www.").trim('.')
}

fun isUrlKeepAlive(url: String, domains: Set<String>): Boolean {
    if (domains.isEmpty() || url == "wolf://home") return false
    val host = normalizeDomain(url)
    if (host.isBlank()) return false
    return domains.any { d -> host == d || host.endsWith(".$d") }
}
