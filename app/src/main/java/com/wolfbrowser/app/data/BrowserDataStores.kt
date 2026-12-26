package com.wolfbrowser.app.data

import android.content.Context
import android.net.Uri
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class CustomSearchEngine(
    val id: String = UUID.randomUUID().toString(),
    val label: String,
    val queryTemplate: String
) {
    fun buildSearchUrl(query: String): String {
        val encoded = Uri.encode(query)
        return if (queryTemplate.contains("%s")) {
            queryTemplate.replace("%s", encoded)
        } else {
            queryTemplate + encoded
        }
    }
}

data class TabGroup(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val colorHex: Long = 0xFF1DC4E8L,
    val collapsed: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

val DefaultTabGroupColors = listOf(
    0xFF1DC4E8L,
    0xFFE63946L,
    0xFFD9B45AL,
    0xFF8B5CF6L,
    0xFF22C55EL,
    0xFFFF6A00L,
    0xFFEC4899L,
    0xFF38BDF8L
)

object TabGroupStore {
    private const val PREF = "wolf_tab_groups_store"
    private const val KEY = "groups_json"

    fun load(context: Context): List<TabGroup> {
        val raw = context.getSharedPreferences(PREF, Context.MODE_PRIVATE).getString(KEY, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val id = o.optString("id").trim()
                    if (id.isEmpty()) continue
                    add(
                        TabGroup(
                            id = id,
                            name = o.optString("name").ifBlank { "Grup" },
                            colorHex = o.optLong("colorHex", 0xFF1DC4E8L),
                            collapsed = o.optBoolean("collapsed", false),
                            createdAt = o.optLong("createdAt", System.currentTimeMillis())
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun save(context: Context, items: List<TabGroup>) {
        val arr = JSONArray()
        items.forEach { g ->
            arr.put(
                JSONObject().apply {
                    put("id", g.id)
                    put("name", g.name)
                    put("colorHex", g.colorHex)
                    put("collapsed", g.collapsed)
                    put("createdAt", g.createdAt)
                }
            )
        }
        context.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit().putString(KEY, arr.toString()).apply()
    }

    fun clear(context: Context) {
        context.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit().remove(KEY).apply()
    }
}

data class HistoryEntry(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val url: String,
    val visitedAt: Long = System.currentTimeMillis()
)

object HistoryStore {
    private const val PREF = "wolf_history_store"
    private const val KEY = "history_json"
    private const val MAX_ITEMS = 500
    private const val DEDUP_WINDOW_MS = 2 * 60 * 1000L

    fun load(context: Context): List<HistoryEntry> {
        val raw = context.getSharedPreferences(PREF, Context.MODE_PRIVATE).getString(KEY, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val url = o.optString("url").trim()
                    if (url.isBlank()) continue
                    add(
                        HistoryEntry(
                            id = o.optString("id").ifBlank { UUID.randomUUID().toString() },
                            title = o.optString("title").ifBlank { url },
                            url = url,
                            visitedAt = o.optLong("visitedAt", System.currentTimeMillis())
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun save(context: Context, items: List<HistoryEntry>) {
        val arr = JSONArray()
        items.take(MAX_ITEMS).forEach { h ->
            arr.put(
                JSONObject().apply {
                    put("id", h.id)
                    put("title", h.title)
                    put("url", h.url)
                    put("visitedAt", h.visitedAt)
                }
            )
        }
        context.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit().putString(KEY, arr.toString()).apply()
    }

    fun recordVisit(context: Context, url: String, title: String): List<HistoryEntry> {
        if (!url.startsWith("http://", true) && !url.startsWith("https://", true)) return load(context)
        val now = System.currentTimeMillis()
        val current = load(context).toMutableList()
        val cleanTitle = title.trim().ifBlank { extractHostLabel(url, url) }
        val first = current.firstOrNull()
        if (first != null && first.url.equals(url, ignoreCase = true) && now - first.visitedAt < DEDUP_WINDOW_MS) {
            current[0] = first.copy(title = cleanTitle, visitedAt = now)
        } else {
            current.add(0, HistoryEntry(title = cleanTitle, url = url, visitedAt = now))
        }
        val trimmed = current.take(MAX_ITEMS)
        save(context, trimmed)
        return trimmed
    }

    fun deleteById(context: Context, id: String): List<HistoryEntry> {
        val updated = load(context).filterNot { it.id == id }
        save(context, updated)
        return updated
    }

    fun clear(context: Context) {
        context.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit().remove(KEY).apply()
    }
}

data class ClosedTabEntry(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val url: String,
    val desktopMode: Boolean = false,
    val closedAt: Long = System.currentTimeMillis()
)

object RecentlyClosedStore {
    private const val PREF = "wolf_closed_tabs_store"
    private const val KEY = "closed_tabs_json"
    private const val MAX_ITEMS = 30

    fun load(context: Context): List<ClosedTabEntry> {
        val raw = context.getSharedPreferences(PREF, Context.MODE_PRIVATE).getString(KEY, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val url = o.optString("url").trim()
                    if (url.isBlank() || url == "wolf://home") continue
                    add(
                        ClosedTabEntry(
                            id = o.optString("id").ifBlank { UUID.randomUUID().toString() },
                            title = o.optString("title").ifBlank { url },
                            url = url,
                            desktopMode = o.optBoolean("desktopMode", false),
                            closedAt = o.optLong("closedAt", System.currentTimeMillis())
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun save(context: Context, items: List<ClosedTabEntry>) {
        val arr = JSONArray()
        items.take(MAX_ITEMS).forEach { c ->
            arr.put(
                JSONObject().apply {
                    put("id", c.id)
                    put("title", c.title)
                    put("url", c.url)
                    put("desktopMode", c.desktopMode)
                    put("closedAt", c.closedAt)
                }
            )
        }
        context.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit().putString(KEY, arr.toString()).apply()
    }

    fun push(context: Context, title: String, url: String, desktopMode: Boolean): List<ClosedTabEntry> {
        if (url.isBlank() || url == "wolf://home") return load(context)
        val filtered = load(context).filterNot { it.url == url }.toMutableList()
        filtered.add(0, ClosedTabEntry(title = title.ifBlank { url }, url = url, desktopMode = desktopMode))
        val trimmed = filtered.take(MAX_ITEMS)
        save(context, trimmed)
        return trimmed
    }

    fun removeById(context: Context, id: String): List<ClosedTabEntry> {
        val updated = load(context).filterNot { it.id == id }
        save(context, updated)
        return updated
    }

    fun clear(context: Context) {
        context.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit().remove(KEY).apply()
    }
}

data class VisitStat(
    val domain: String,
    val label: String,
    val lastUrl: String,
    val count: Int,
    val lastVisitedAt: Long
)

object VisitCounterStore {
    private const val PREF = "wolf_visit_stats_store"
    private const val KEY = "stats_json"
    private const val MAX_DOMAINS = 120

    fun load(context: Context): List<VisitStat> {
        val raw = context.getSharedPreferences(PREF, Context.MODE_PRIVATE).getString(KEY, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val domain = o.optString("domain").trim()
                    val url = o.optString("lastUrl").trim()
                    if (domain.isBlank() || url.isBlank()) continue
                    add(
                        VisitStat(
                            domain = domain,
                            label = o.optString("label").ifBlank { domain },
                            lastUrl = url,
                            count = o.optInt("count", 1),
                            lastVisitedAt = o.optLong("lastVisitedAt", System.currentTimeMillis())
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun save(context: Context, items: List<VisitStat>) {
        val arr = JSONArray()
        items.take(MAX_DOMAINS).forEach { v ->
            arr.put(
                JSONObject().apply {
                    put("domain", v.domain)
                    put("label", v.label)
                    put("lastUrl", v.lastUrl)
                    put("count", v.count)
                    put("lastVisitedAt", v.lastVisitedAt)
                }
            )
        }
        context.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit().putString(KEY, arr.toString()).apply()
    }

    fun recordVisit(context: Context, url: String, title: String): List<VisitStat> {
        val domain = normalizeDomain(url)
        if (domain.isBlank() || (!url.startsWith("http://", true) && !url.startsWith("https://", true))) {
            return load(context)
        }
        val cleanLabel = title.trim()
            .substringBefore(" - ")
            .substringBefore(" | ")
            .take(24)
            .ifBlank { domain.substringBefore('.').replaceFirstChar { it.uppercase() } }
        val now = System.currentTimeMillis()
        val list = load(context).toMutableList()
        val idx = list.indexOfFirst { it.domain == domain }
        if (idx >= 0) {
            val prev = list[idx]
            list[idx] = prev.copy(
                label = cleanLabel.ifBlank { prev.label },
                lastUrl = "https://$domain",
                count = prev.count + 1,
                lastVisitedAt = now
            )
        } else {
            list.add(VisitStat(domain, cleanLabel, "https://$domain", 1, now))
        }
        val sorted = list.sortedWith(compareByDescending<VisitStat> { it.count }.thenByDescending { it.lastVisitedAt })
            .take(MAX_DOMAINS)
        save(context, sorted)
        return sorted
    }

    fun removeDomain(context: Context, domain: String): List<VisitStat> {
        val updated = load(context).filterNot { it.domain == domain }
        save(context, updated)
        return updated
    }

    fun clear(context: Context) {
        context.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit().remove(KEY).apply()
    }
}

data class SitePermissionOverride(
    val domain: String,
    val desktopMode: Boolean? = null,
    val jsEnabled: Boolean? = null,
    val trackingProtection: Boolean? = null,
    val blockCookies: Boolean? = null
)

object SiteSettingsStore {
    private const val PREF = "wolf_site_settings_store"
    private const val KEY = "site_overrides_json"

    fun load(context: Context): List<SitePermissionOverride> {
        val raw = context.getSharedPreferences(PREF, Context.MODE_PRIVATE).getString(KEY, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val domain = normalizeDomain(o.optString("domain"))
                    if (domain.isBlank()) continue
                    add(
                        SitePermissionOverride(
                            domain = domain,
                            desktopMode = if (o.has("desktopMode") && !o.isNull("desktopMode")) o.optBoolean("desktopMode") else null,
                            jsEnabled = if (o.has("jsEnabled") && !o.isNull("jsEnabled")) o.optBoolean("jsEnabled") else null,
                            trackingProtection = if (o.has("trackingProtection") && !o.isNull("trackingProtection")) o.optBoolean("trackingProtection") else null,
                            blockCookies = if (o.has("blockCookies") && !o.isNull("blockCookies")) o.optBoolean("blockCookies") else null
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun save(context: Context, items: List<SitePermissionOverride>) {
        val arr = JSONArray()
        items.forEach { s ->
            arr.put(
                JSONObject().apply {
                    put("domain", normalizeDomain(s.domain))
                    put("desktopMode", s.desktopMode ?: JSONObject.NULL)
                    put("jsEnabled", s.jsEnabled ?: JSONObject.NULL)
                    put("trackingProtection", s.trackingProtection ?: JSONObject.NULL)
                    put("blockCookies", s.blockCookies ?: JSONObject.NULL)
                }
            )
        }
        context.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit().putString(KEY, arr.toString()).apply()
    }

    fun forUrl(items: List<SitePermissionOverride>, url: String): SitePermissionOverride? {
        val domain = normalizeDomain(url)
        if (domain.isBlank()) return null
        return items.firstOrNull { domain == it.domain || domain.endsWith(".${it.domain}") }
    }

    fun upsert(context: Context, override: SitePermissionOverride): List<SitePermissionOverride> {
        val clean = override.copy(domain = normalizeDomain(override.domain))
        val list = load(context).filterNot { it.domain == clean.domain }.toMutableList()
        val hasValue = clean.desktopMode != null || clean.jsEnabled != null ||
            clean.trackingProtection != null || clean.blockCookies != null
        if (hasValue && clean.domain.isNotBlank()) list.add(0, clean)
        save(context, list)
        return list
    }

    fun clear(context: Context) {
        context.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit().remove(KEY).apply()
    }
}

object BackupManager {
    fun exportFullJson(context: Context, prefs: PreferencesStore): String {
        val bookmarksArr = JSONArray(BookmarksStore.exportJson(BookmarksStore.load(context))).let {
            runCatching { JSONObject(BookmarksStore.exportJson(BookmarksStore.load(context))).optJSONArray("bookmarks") }.getOrNull() ?: JSONArray()
        }
        val groupsArr = JSONArray().apply {
            TabGroupStore.load(context).forEach { g ->
                put(JSONObject().apply {
                    put("id", g.id)
                    put("name", g.name)
                    put("colorHex", g.colorHex)
                    put("collapsed", g.collapsed)
                })
            }
        }
        val siteArr = JSONArray().apply {
            SiteSettingsStore.load(context).forEach { s ->
                put(JSONObject().apply {
                    put("domain", s.domain)
                    put("desktopMode", s.desktopMode ?: JSONObject.NULL)
                    put("jsEnabled", s.jsEnabled ?: JSONObject.NULL)
                    put("trackingProtection", s.trackingProtection ?: JSONObject.NULL)
                    put("blockCookies", s.blockCookies ?: JSONObject.NULL)
                })
            }
        }
        return JSONObject().apply {
            put("app", "Wolf Browser")
            put("backupVersion", 2)
            put("exportedAt", System.currentTimeMillis())
            put("preferences", prefs.exportPrefsToJson())
            put("bookmarks", bookmarksArr)
            put("tabGroups", groupsArr)
            put("siteOverrides", siteArr)
        }.toString(2)
    }

    fun importFullJson(context: Context, prefs: PreferencesStore, raw: String): Result<Int> = runCatching {
        val root = JSONObject(raw)
        var restoredSections = 0
        root.optJSONObject("preferences")?.let {
            prefs.importPrefsFromJson(it)
            restoredSections++
        }
        root.optJSONArray("bookmarks")?.let { arr ->
            val parsed = BookmarksStore.importFromContent(JSONObject().apply { put("bookmarks", arr) }.toString())
            val (merged, _) = BookmarksStore.merge(BookmarksStore.load(context), parsed)
            BookmarksStore.save(context, merged)
            restoredSections++
        }
        root.optJSONArray("tabGroups")?.let { arr ->
            val groups = buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val id = o.optString("id").ifBlank { UUID.randomUUID().toString() }
                    add(
                        TabGroup(
                            id = id,
                            name = o.optString("name").ifBlank { "Grup" },
                            colorHex = o.optLong("colorHex", 0xFF1DC4E8L),
                            collapsed = o.optBoolean("collapsed", false)
                        )
                    )
                }
            }
            if (groups.isNotEmpty()) TabGroupStore.save(context, groups)
            restoredSections++
        }
        root.optJSONArray("siteOverrides")?.let { arr ->
            val list = buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val d = normalizeDomain(o.optString("domain"))
                    if (d.isBlank()) continue
                    add(
                        SitePermissionOverride(
                            domain = d,
                            desktopMode = if (o.has("desktopMode") && !o.isNull("desktopMode")) o.optBoolean("desktopMode") else null,
                            jsEnabled = if (o.has("jsEnabled") && !o.isNull("jsEnabled")) o.optBoolean("jsEnabled") else null,
                            trackingProtection = if (o.has("trackingProtection") && !o.isNull("trackingProtection")) o.optBoolean("trackingProtection") else null,
                            blockCookies = if (o.has("blockCookies") && !o.isNull("blockCookies")) o.optBoolean("blockCookies") else null
                        )
                    )
                }
            }
            SiteSettingsStore.save(context, list)
            restoredSections++
        }
        restoredSections
    }
}
