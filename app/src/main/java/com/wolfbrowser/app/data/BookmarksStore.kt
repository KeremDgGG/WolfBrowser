package com.wolfbrowser.app.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import java.util.UUID

data class BookmarkEntry(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val url: String,
    val folder: String = "",
    val addedAt: Long = System.currentTimeMillis()
)

object BookmarksStore {
    private const val PREF_NAME = "wolf_bookmarks_store"
    private const val KEY_LIST = "bookmarks_json"

    fun load(context: Context): List<BookmarkEntry> {
        val raw = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getString(KEY_LIST, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val url = o.optString("url").trim()
                    if (url.isBlank()) continue
                    val title = o.optString("title").trim().ifBlank { url }
                    add(
                        BookmarkEntry(
                            id = o.optString("id").ifBlank { UUID.randomUUID().toString() },
                            title = title,
                            url = url,
                            folder = o.optString("folder").trim(),
                            addedAt = o.optLong("addedAt", System.currentTimeMillis())
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun save(context: Context, items: List<BookmarkEntry>) {
        val arr = JSONArray()
        items.forEach { b ->
            arr.put(
                JSONObject().apply {
                    put("id", b.id)
                    put("title", b.title)
                    put("url", b.url)
                    put("folder", b.folder)
                    put("addedAt", b.addedAt)
                }
            )
        }
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_LIST, arr.toString())
            .apply()
    }

    fun merge(existing: List<BookmarkEntry>, incoming: List<BookmarkEntry>): Pair<List<BookmarkEntry>, Int> {
        val seen = existing.mapTo(mutableSetOf()) { it.url.trim().lowercase(Locale.ROOT) }
        val result = existing.toMutableList()
        var added = 0
        for (b in incoming) {
            val key = b.url.trim().lowercase(Locale.ROOT)
            if (key.isBlank() || (!key.startsWith("http://") && !key.startsWith("https://"))) continue
            if (seen.add(key)) {
                result.add(b)
                added++
            }
        }
        return result to added
    }

    fun importFromContent(raw: String): List<BookmarkEntry> {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return emptyList()
        return if (trimmed.startsWith("{") || trimmed.startsWith("[")) {
            parseJsonBookmarks(trimmed)
        } else {
            parseNetscapeHtml(trimmed)
        }
    }

    private fun parseJsonBookmarks(raw: String): List<BookmarkEntry> {
        val out = mutableListOf<BookmarkEntry>()
        fun walk(node: Any?, folder: String) {
            when (node) {
                is JSONObject -> {
                    // Chromium / Wolf JSON
                    val url = node.optString("url").trim().ifBlank { node.optString("uri").trim() }
                    val name = node.optString("name").trim().ifBlank { node.optString("title").trim() }
                    val type = node.optString("type").lowercase(Locale.ROOT)
                    if (url.startsWith("http://", true) || url.startsWith("https://", true)) {
                        if (type != "folder") {
                            out.add(BookmarkEntry(title = name.ifBlank { url }, url = url, folder = folder))
                        }
                    }
                    val nextFolder = if (name.isNotBlank() && (type == "folder" || node.has("children"))) {
                        if (folder.isBlank()) name else "$folder / $name"
                    } else folder

                    node.optJSONArray("children")?.let { walk(it, nextFolder) }
                    node.optJSONObject("roots")?.let { roots ->
                        roots.keys().forEach { k -> walk(roots.opt(k), "") }
                    }
                    node.optJSONArray("bookmarks")?.let { walk(it, folder) }
                }
                is JSONArray -> {
                    for (i in 0 until node.length()) {
                        walk(node.opt(i), folder)
                    }
                }
            }
        }
        runCatching {
            if (raw.startsWith("{")) walk(JSONObject(raw), "") else walk(JSONArray(raw), "")
        }
        return out
    }

    private fun parseNetscapeHtml(html: String): List<BookmarkEntry> {
        val out = mutableListOf<BookmarkEntry>()
        val folderStack = mutableListOf<String>()
        val lines = html.replace("\r\n", "\n").split("\n")
        val h3Regex = Regex("<H3[^>]*>(.*?)</H3>", RegexOption.IGNORE_CASE)
        val aRegex = Regex("<A[^>]*HREF=\"([^\"]+)\"[^>]*>(.*?)</A>", RegexOption.IGNORE_CASE)
        val aRegexSingle = Regex("<A[^>]*HREF='([^']+)'[^>]*>(.*?)</A>", RegexOption.IGNORE_CASE)

        for (line in lines) {
            val h3 = h3Regex.find(line)
            if (h3 != null) {
                folderStack.add(unescapeHtml(h3.groupValues[1].trim()))
                continue
            }
            val aMatch = aRegex.find(line) ?: aRegexSingle.find(line)
            if (aMatch != null) {
                val url = unescapeHtml(aMatch.groupValues[1].trim())
                val title = unescapeHtml(aMatch.groupValues[2].trim()).ifBlank { url }
                if (url.startsWith("http://", true) || url.startsWith("https://", true)) {
                    out.add(
                        BookmarkEntry(
                            title = title,
                            url = url,
                            folder = folderStack.joinToString(" / ")
                        )
                    )
                }
            }
            if (line.contains("</DL>", ignoreCase = true) && folderStack.isNotEmpty()) {
                folderStack.removeAt(folderStack.lastIndex)
            }
        }
        return out
    }

    fun exportNetscapeHtml(items: List<BookmarkEntry>): String {
        val sb = StringBuilder()
        sb.appendLine("<!DOCTYPE NETSCAPE-Bookmark-file-1>")
        sb.appendLine("<!-- Wolf Browser Export -->")
        sb.appendLine("<META HTTP-EQUIV=\"Content-Type\" CONTENT=\"text/html; charset=UTF-8\">")
        sb.appendLine("<TITLE>Wolf Browser Bookmarks</TITLE>")
        sb.appendLine("<H1>Wolf Browser Bookmarks</H1>")
        sb.appendLine("<DL><p>")
        val grouped = items.groupBy { it.folder }
        grouped.forEach { (folder, list) ->
            if (folder.isNotBlank()) {
                sb.appendLine("    <DT><H3>${escapeHtml(folder)}</H3>")
                sb.appendLine("    <DL><p>")
            }
            list.forEach { b ->
                val indent = if (folder.isNotBlank()) "        " else "    "
                val sec = b.addedAt / 1000L
                sb.appendLine("$indent<DT><A HREF=\"${escapeHtml(b.url)}\" ADD_DATE=\"$sec\">${escapeHtml(b.title)}</A>")
            }
            if (folder.isNotBlank()) {
                sb.appendLine("    </DL><p>")
            }
        }
        sb.appendLine("</DL><p>")
        return sb.toString()
    }

    fun exportJson(items: List<BookmarkEntry>): String {
        val arr = JSONArray()
        items.forEach { b ->
            arr.put(
                JSONObject().apply {
                    put("title", b.title)
                    put("url", b.url)
                    put("folder", b.folder)
                    put("addedAt", b.addedAt)
                }
            )
        }
        return JSONObject().apply {
            put("app", "Wolf Browser")
            put("version", 1)
            put("bookmarks", arr)
        }.toString(2)
    }

    private fun escapeHtml(text: String): String = text
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")

    private fun unescapeHtml(text: String): String = text
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&quot;", "\"")
        .replace("&#39;", "'")
        .replace("&#x27;", "'")
        .replace("&apos;", "'")
        .replace("&amp;", "&")
}
