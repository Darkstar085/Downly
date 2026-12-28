package com.sipun.downly.browser

import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
data class BookmarkFolder(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Serializable
data class BrowserBookmark(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val url: String,
    val folderId: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Serializable
data class BrowserHistoryEntry(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val url: String,
    val visitedAt: Long = System.currentTimeMillis()
)

data class DetectedMedia(
    val url: String,
    val title: String,
    val extension: String,
    val kind: String,
    val sizeBytes: Long? = null,
    val mimeType: String = ""
)

data class BrowserTab(
    val id: String = UUID.randomUUID().toString(),
    val url: String = "",
    val title: String = "New tab",
    val incognito: Boolean = false,
    val desktopMode: Boolean = false,
    val loading: Boolean = false,
    val progress: Int = 0,
    val canGoBack: Boolean = false,
    val canGoForward: Boolean = false,
    val blockedCount: Int = 0,
    val detectedMedia: List<DetectedMedia> = emptyList()
)
