package com.sipun.downly.browser

import android.content.Context
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

internal object BrowserStore {
    private const val PREFS = "downly-browser"
    private const val KEY_BOOKMARKS = "bookmarks_json"
    private const val KEY_FOLDERS = "bookmark_folders_json"
    private const val KEY_HISTORY = "history_json"
    private const val KEY_ADBLOCK = "adblock_enabled"
    private const val KEY_ALLOWLIST = "adblock_allowlist"
    private const val KEY_FILTER_LISTS = "adblock_filter_lists_json"
    private const val KEY_MANUAL_FILTERS = "adblock_manual_filters"
    private const val MAX_HISTORY = 150

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    fun encodeBookmarks(items: List<BrowserBookmark>): String = json.encodeToString(items)
    fun decodeBookmarks(raw: String): List<BrowserBookmark> =
        runCatching { json.decodeFromString<List<BrowserBookmark>>(raw) }.getOrDefault(emptyList())

    fun encodeFolders(items: List<BookmarkFolder>): String = json.encodeToString(items)
    fun decodeFolders(raw: String): List<BookmarkFolder> =
        runCatching { json.decodeFromString<List<BookmarkFolder>>(raw) }.getOrDefault(emptyList())

    fun addFolder(folders: List<BookmarkFolder>, name: String): List<BookmarkFolder> {
        val clean = name.trim()
        if (clean.isBlank() || folders.any { it.name.equals(clean, ignoreCase = true) }) return folders
        return folders + BookmarkFolder(name = clean)
    }

    fun renameFolder(folders: List<BookmarkFolder>, id: String, newName: String): List<BookmarkFolder> {
        val clean = newName.trim()
        if (clean.isBlank()) return folders
        if (folders.any { it.id != id && it.name.equals(clean, ignoreCase = true) }) return folders
        return folders.map { if (it.id == id) it.copy(name = clean) else it }
    }

    fun deleteFolderAndUnfile(
        folders: List<BookmarkFolder>,
        bookmarks: List<BrowserBookmark>,
        folderId: String
    ): Pair<List<BookmarkFolder>, List<BrowserBookmark>> {
        val nextFolders = folders.filterNot { it.id == folderId }
        val nextBookmarks = bookmarks.map { if (it.folderId == folderId) it.copy(folderId = null) else it }
        return nextFolders to nextBookmarks
    }

    fun moveBookmarkToFolder(
        bookmarks: List<BrowserBookmark>,
        bookmarkId: String,
        folderId: String?
    ): List<BrowserBookmark> = bookmarks.map { if (it.id == bookmarkId) it.copy(folderId = folderId) else it }

    fun encodeHistory(items: List<BrowserHistoryEntry>): String = json.encodeToString(items)
    fun decodeHistory(raw: String): List<BrowserHistoryEntry> =
        runCatching { json.decodeFromString<List<BrowserHistoryEntry>>(raw) }.getOrDefault(emptyList())

    fun readBookmarks(context: Context): List<BrowserBookmark> {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_BOOKMARKS, null) ?: return emptyList()
        return decodeBookmarks(raw)
    }

    fun writeBookmarks(context: Context, items: List<BrowserBookmark>) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY_BOOKMARKS, encodeBookmarks(items))
            .apply()
    }

    fun readFolders(context: Context): List<BookmarkFolder> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_FOLDERS, null) ?: return emptyList()
        return decodeFolders(raw)
    }

    fun writeFolders(context: Context, items: List<BookmarkFolder>) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY_FOLDERS, encodeFolders(items))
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

    fun encodeFilterLists(items: List<FilterListSource>): String = json.encodeToString(items)
    fun decodeFilterLists(raw: String): List<FilterListSource> =
        runCatching { json.decodeFromString<List<FilterListSource>>(raw) }.getOrDefault(emptyList())

    fun readFilterLists(context: Context): List<FilterListSource> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_FILTER_LISTS, null)
            ?: return AdBlockEngine.defaultFilterLists()
        val decoded = decodeFilterLists(raw)
        if (decoded.isEmpty()) return AdBlockEngine.defaultFilterLists()
        val existingIds = decoded.map { it.id }.toSet()
        return decoded + AdBlockEngine.defaultFilterLists().filter { it.id !in existingIds }
    }

    fun writeFilterLists(context: Context, items: List<FilterListSource>) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY_FILTER_LISTS, encodeFilterLists(items))
            .apply()
    }

    fun readManualFilters(context: Context): String =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_MANUAL_FILTERS, "")
            .orEmpty()

    fun writeManualFilters(context: Context, raw: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY_MANUAL_FILTERS, raw)
            .apply()
    }

    fun filterListFile(context: Context, id: String): java.io.File {
        val dir = java.io.File(context.noBackupFilesDir, "adblock")
        if (!dir.exists()) dir.mkdirs()
        val safeId = id.replace(Regex("[^A-Za-z0-9._-]"), "_")
        return java.io.File(dir, "$safeId.txt")
    }
}
