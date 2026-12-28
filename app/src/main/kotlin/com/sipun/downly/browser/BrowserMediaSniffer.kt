package com.sipun.downly.browser

import java.net.URI
import java.net.URLDecoder
import java.net.URLEncoder
import java.util.Locale

object BrowserMediaSniffer {
    private val mediaExtensions = mapOf(
        "mp4" to "Video",
        "mkv" to "Video",
        "webm" to "Video",
        "mov" to "Video",
        "avi" to "Video",
        "m4v" to "Video",
        "flv" to "Video",
        "3gp" to "Video",
        "ts" to "Video",
        "m3u8" to "Stream",
        "mpd" to "Stream",
        "mp3" to "Audio",
        "m4a" to "Audio",
        "aac" to "Audio",
        "flac" to "Audio",
        "wav" to "Audio",
        "ogg" to "Audio",
        "opus" to "Audio",
        "zip" to "Archive",
        "rar" to "Archive",
        "7z" to "Archive",
        "tar" to "Archive",
        "gz" to "Archive",
        "apk" to "App",
        "xapk" to "App",
        "pdf" to "Document",
        "epub" to "Book"
    )

    private val ignoredExtensions = setOf(
        "js", "mjs", "css", "json", "xml", "html", "htm", "php",
        "png", "jpg", "jpeg", "gif", "webp", "svg", "ico", "woff", "woff2", "ttf", "map"
    )

    fun resolveBrowserInput(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isBlank()) return ""
        if (trimmed.startsWith("magnet:?", ignoreCase = true)) return trimmed
        if (trimmed.startsWith("https://", ignoreCase = true) ||
            trimmed.startsWith("http://", ignoreCase = true)
        ) return trimmed
        val looksLikeDomain = !trimmed.contains(' ') &&
            trimmed.contains('.') &&
            !trimmed.startsWith('.') &&
            !trimmed.endsWith('.')
        if (looksLikeDomain) return "https://$trimmed"
        return "https://www.google.com/search?q=${URLEncoder.encode(trimmed, "UTF-8")}"
    }

    fun faviconUrlFor(url: String): String? {
        val host = BrowserAdBlocker.extractHost(url) ?: return null
        return "https://www.google.com/s2/favicons?domain=$host&sz=128"
    }

    fun inspectUrl(
        url: String,
        mimeType: String = "",
        contentLength: Long? = null,
        fallbackTitle: String = ""
    ): DetectedMedia? {
        val clean = url.trim()
        if (clean.isBlank()) return null
        if (clean.startsWith("magnet:?", ignoreCase = true)) {
            return DetectedMedia(
                url = clean,
                title = fallbackTitle.ifBlank { "Magnet link" },
                extension = "TORR",
                kind = "Torrent",
                sizeBytes = null,
                mimeType = "application/x-bittorrent"
            )
        }
        if (!clean.startsWith("http://", ignoreCase = true) &&
            !clean.startsWith("https://", ignoreCase = true)
        ) return null
        val path = runCatching { URI(clean).path.orEmpty() }.getOrDefault(clean.substringBefore('?'))
        val rawFile = path.substringAfterLast('/').let {
            runCatching { URLDecoder.decode(it, "UTF-8") }.getOrDefault(it)
        }.trim()
        val ext = rawFile.substringAfterLast('.', "").lowercase(Locale.ROOT)
        if (ext in ignoredExtensions) return null
        val lowerMime = mimeType.lowercase(Locale.ROOT)
        val kindByExt = mediaExtensions[ext]
        val (resolvedExt, kind) = when {
            kindByExt != null -> ext to kindByExt
            lowerMime.contains("mpegurl") -> "m3u8" to "Stream"
            lowerMime.contains("dash+xml") -> "mpd" to "Stream"
            lowerMime.startsWith("video/") -> (ext.ifBlank { lowerMime.substringAfter('/').substringBefore(';') }) to "Video"
            lowerMime.startsWith("audio/") -> (ext.ifBlank { lowerMime.substringAfter('/').substringBefore(';') }) to "Audio"
            lowerMime == "application/pdf" -> "pdf" to "Document"
            lowerMime.contains("android.package-archive") -> "apk" to "App"
            lowerMime.contains("zip") || lowerMime.contains("x-rar") || lowerMime.contains("7z") ->
                (ext.ifBlank { "zip" }) to "Archive"
            else -> return null
        }
        if (contentLength != null && contentLength in 1L..50_000L && kind != "Stream") return null
        val title = rawFile.takeIf { it.isNotBlank() && it.length > 2 }
            ?: fallbackTitle.ifBlank { "Media file.$resolvedExt" }
        return DetectedMedia(
            url = clean,
            title = title,
            extension = resolvedExt.uppercase(Locale.ROOT).take(4),
            kind = kind,
            sizeBytes = contentLength?.takeIf { it > 0L },
            mimeType = mimeType
        )
    }

    fun mergeDetected(existing: List<DetectedMedia>, candidate: DetectedMedia): List<DetectedMedia> {
        val idx = existing.indexOfFirst { it.url == candidate.url }
        val updated = if (idx < 0) {
            listOf(candidate) + existing.take(49)
        } else {
            val prev = existing[idx]
            if (prev.sizeBytes == null && candidate.sizeBytes != null) {
                existing.toMutableList().apply { set(idx, candidate) }
            } else {
                existing
            }
        }
        return updated.sortedBy {
            when (it.kind) {
                "Video" -> 0
                "Stream" -> 1
                "Torrent" -> 2
                "Audio" -> 3
                else -> 4
            }
        }
    }
}
