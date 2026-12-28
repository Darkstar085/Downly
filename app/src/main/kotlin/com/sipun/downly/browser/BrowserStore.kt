package com.sipun.downly.browser

import android.content.Context
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

internal object BrowserStore {
    private const val PREFS = "downly-browser"
    private const val KEY_BOOKMARKS = "bookmarks_json"
    private const val KEY_HISTORY = "history_json"
    private const val KEY_ADBLOCK = "adblock_enabled"
    private const val KEY_ALLOWLIST = "adblock_allowlist"
    private const val MAX_HISTORY = 150

    private val json = Json { ignoreUnknownKeys = true }

    val defaultBookmarks = listOf(
        BrowserBookmark(id = "bm-yt", title = "YouTube", url = "https://m.youtube.com"),
        BrowserBookmark(id = "bm-archive", title = "Archive.org", url = "https://archive.org"),
        BrowserBookmark(id = "bm-github", title = "GitHub", url = "https://github.com"),
        BrowserBookmark(id = "bm-vimeo", title = "Vimeo", url = "https://vimeo.com")
    )

    fun encodeBookmarks(items: List<BrowserBookmark>): String = json.encodeToString(items)
    fun decodeBookmarks(raw: String): List<BrowserBookmark> =
        runCatching { json.decodeFromString<List<BrowserBookmark>>(raw) }.getOrDefault(emptyList())

    fun encodeHistory(items: List<BrowserHistoryEntry>): String = json.encodeToString(items)
    fun decodeHistory(raw: String): List<BrowserHistoryEntry> =
        runCatching { json.decodeFromString<List<BrowserHistoryEntry>>(raw) }.getOrDefault(emptyList())

    fun readBookmarks(context: Context): List<BrowserBookmark> {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_BOOKMARKS, null) ?: return defaultBookmarks
        return decodeBookmarks(raw)
    }

    fun writeBookmarks(context: Context, items: List<BrowserBookmark>) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY_BOOKMARKS, encodeBookmarks(items))
            .apply()
    }

    fun readHistory(context: Context): List<BrowserHistoryEntry> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_HISTORY, null) ?: return emptyList()
        return decodeHistory(raw)
    }

    fun addHistory(context: Context, title: String, url: String) {
        if (!url.startsWith("http://") && !url.startsWith("https://")) return
        val current = readHistory(context).filterNot { it.url == url }
        val entry = BrowserHistoryEntry(title = title.ifBlank { url }, url = url)
        val next = (listOf(entry) + current).take(MAX_HISTORY)
        writeHistory(context, next)
    }

    fun writeHistory(context: Context, items: List<BrowserHistoryEntry>) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY_HISTORY, encodeHistory(items))
            .apply()
    }

    fun clearHistory(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .remove(KEY_HISTORY)
            .apply()
    }

    fun readAdBlockEnabled(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_ADBLOCK, true)

    fun writeAdBlockEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putBoolean(KEY_ADBLOCK, enabled)
            .apply()
    }

    fun readAllowlist(context: Context): Set<String> =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getStringSet(KEY_ALLOWLIST, emptySet())
            .orEmpty()
            .toSet()

    fun writeAllowlist(context: Context, hosts: Set<String>) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putStringSet(KEY_ALLOWLIST, hosts)
            .apply()
    }
}
