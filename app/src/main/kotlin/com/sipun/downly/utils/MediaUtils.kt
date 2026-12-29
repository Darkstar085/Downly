package com.sipun.downly.utils

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.PowerManager
import android.provider.Settings
import com.sipun.downly.data.AudioOption
import com.sipun.downly.data.MediaMode
import com.sipun.downly.data.MediaOptions
import com.sipun.downly.data.QualityOption
import com.sipun.youtubedl_android.mapper.VideoFormat
import java.io.File
import java.io.FileInputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.Locale
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

private val COMMON_AUDIO_BITRATES = listOf(320, 256, 192, 160, 128, 96, 64, 48, 32)

private val GENERIC_VIDEO_QUALITIES = listOf(4320, 2160, 1440, 1080, 720, 480, 360, 240, 144)

internal fun genericVideoFormatSelector(maxHeight: Int): String =
    "bv*[height<=$maxHeight]+ba/b[height<=$maxHeight]/bv*+ba/b"

fun genericVideoQualityHeights(availableHeights: List<Int>): List<Int> {
    val usableHeights = availableHeights.filter { it >= 144 }
    val maximumHeight = usableHeights.maxOrNull() ?: return emptyList()
    val choices = GENERIC_VIDEO_QUALITIES.filter { it <= maximumHeight } +
            listOfNotNull(maximumHeight.takeIf { it !in GENERIC_VIDEO_QUALITIES })
    return choices.distinct()
        .filter { cap -> usableHeights.any { it <= cap } }
        .sortedDescending()
}

fun downloadQualityTag(mode: MediaMode, quality: String): String {
    val selector = when {
        quality.startsWith("video:") -> quality.removePrefix("video:")
        quality.startsWith("audio:") -> quality.removePrefix("audio:")
        else -> quality
    }
    val safeSelector = selector.lowercase()
        .replace(Regex("[^a-z0-9]+"), "-")
        .trim('-')
        .take(48)
        .trim('-')
        .ifBlank { "default" }
    return "${mode.name.lowercase()}-$safeSelector"
}

fun mediaIdentityKey(mediaId: String, mode: MediaMode, quality: String): String =
    "$mediaId:${downloadQualityTag(mode, quality)}"

fun downloadFilenameQuality(mode: MediaMode, quality: String): String {
    if (mode == MediaMode.AUDIO) {
        val formatId = quality.removePrefix("audio:").takeIf { it.isNotBlank() } ?: "audio"
        return "audio-" + formatId.lowercase().replace(Regex("[^a-z0-9-]+"), "-").trim('-')
            .ifBlank { "audio" }
    }
    val height = Regex("""height\s*<=\s*(\d+)""").find(quality)?.groupValues?.get(1)
        ?: quality.removePrefix("video:").removeSuffix("p").toIntOrNull()?.toString()
    return height?.let { "${it}p" } ?: "video"
}

fun commonAudioBitrate(bitrate: Int): Int? {
    if (bitrate <= 0) return null
    return COMMON_AUDIO_BITRATES.minByOrNull { kotlin.math.abs(it - bitrate) }
}

fun estimateBytesFromBitrate(bitrateKbps: Double, durationSeconds: Int): Long? {
    if (bitrateKbps <= 0.0 || durationSeconds <= 0) return null
    return (bitrateKbps * 1000.0 / 8.0 * durationSeconds)
        .takeIf { it.isFinite() && it > 0.0 && it <= Long.MAX_VALUE.toDouble() }
        ?.toLong()
}

fun vcodecRank(vcodec: String?): Int {
    val codec = vcodec?.lowercase().orEmpty()
    return when {
        codec.startsWith("av01") || codec.startsWith("av1") -> 4
        codec.startsWith("vp09") || codec.startsWith("vp9") -> 3
        codec.startsWith("avc1") || codec.startsWith("h264") -> 2
        codec.isNotBlank() && codec != "none" -> 1
        else -> 0
    }
}

fun fpsRank(fps: Int): Int = fps.takeIf { it > 0 } ?: 0

private fun fallbackVideoBitrateKbps(height: Int): Double = when {
    height >= 4320 -> 25000.0
    height >= 2160 -> 8500.0
    height >= 1440 -> 4800.0
    height >= 1080 -> 2400.0
    height >= 720 -> 1200.0
    height >= 480 -> 600.0
    height >= 360 -> 350.0
    else -> 200.0
}

internal data class ResolvedFormatSize(val bytes: Long?, val approximate: Boolean)

internal fun resolveSizeValue(
    fileSize: Long,
    remoteSize: Long?,
    approximateSize: Long,
    bitrateKbps: Double,
    durationSeconds: Int
): ResolvedFormatSize {
    if (fileSize > 0L) return ResolvedFormatSize(fileSize, false)
    if (remoteSize != null && remoteSize > 0L) return ResolvedFormatSize(remoteSize, false)
    if (approximateSize > 0L) return ResolvedFormatSize(approximateSize, true)
    return ResolvedFormatSize(estimateBytesFromBitrate(bitrateKbps, durationSeconds), true)
}

internal fun estimateFormatBytes(
    size: ResolvedFormatSize?,
    bitrateKbps: Double,
    durationSeconds: Int
): Long? {
    if (size?.bytes != null && size.bytes > 0L) return size.bytes
    return estimateBytesFromBitrate(bitrateKbps, durationSeconds)
}

private fun probeRemoteFileSize(format: VideoFormat): Long? {
    val rawUrl =
        format.url?.takeIf { it.startsWith("https://") || it.startsWith("http://") } ?: return null
    val urlPath = runCatching { URL(rawUrl).path.lowercase() }.getOrNull().orEmpty()
    if (format.manifestUrl != null || format.ext?.lowercase() in setOf("m3u8", "mpd") ||
        urlPath.endsWith(".m3u8") || urlPath.endsWith(".mpd")
    ) return null

    fun connection(method: String): HttpURLConnection? = runCatching {
        (URL(rawUrl).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            instanceFollowRedirects = true
            connectTimeout = 700
            readTimeout = 700
            format.httpHeaders.orEmpty()
                .forEach { (name, value) -> setRequestProperty(name, value) }
            if (method == "GET") setRequestProperty("Range", "bytes=0-0")
        }
    }.getOrNull()

    fun readLength(method: String): Long? {
        val response = connection(method) ?: return null
        return try {
            if (method == "HEAD") {
                if (response.responseCode in 200..299) {
                    response.getHeaderFieldLong("Content-Length", -1L).takeIf { it > 0L }
                } else null
            } else {
                val code = response.responseCode
                val rangeTotal = response.getHeaderField("Content-Range")
                    ?.substringAfterLast("/", "")
                    ?.toLongOrNull()
                when {
                    rangeTotal != null && rangeTotal > 0L -> rangeTotal
                    code == HttpURLConnection.HTTP_OK ->
                        response.getHeaderFieldLong("Content-Length", -1L).takeIf { it > 0L }

                    else -> null
                }
            }
        } finally {
            response.disconnect()
        }
    }

    return readLength("HEAD") ?: readLength("GET")
}

private fun resolveFormatSizes(
    formats: List<VideoFormat>,
    durationSeconds: Int
): Map<String, ResolvedFormatSize> {
    val identified = formats.mapNotNull { format ->
        format.formatId?.takeIf { it.isNotBlank() }?.let { it to format }
    }.distinctBy { it.first }
    val results = identified.associate { (id, format) ->
        val bitrate = (format.abr.takeIf { it > 0 }
            ?: format.tbr.takeIf { it > 0 }
            ?: fallbackVideoBitrateKbps(format.height)).toDouble()
        id to resolveSizeValue(
            fileSize = format.fileSize,
            remoteSize = null,
            approximateSize = format.fileSizeApproximate,
            bitrateKbps = bitrate,
            durationSeconds = durationSeconds
        )
    }.toMutableMap()
    val needsProbe = identified.filter { (_, format) ->
        format.fileSize <= 0L && format.fileSizeApproximate <= 0L &&
                format.url?.startsWith("http") == true
    }
    if (needsProbe.isNotEmpty()) {
        val executor = Executors.newFixedThreadPool(minOf(4, needsProbe.size))
        try {
            val pending = needsProbe.map { (id, format) ->
                id to executor.submit<Long?> {
                    probeRemoteFileSize(format)
                }
            }
            val deadline = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(1800)
            pending.forEach { (id, future) ->
                val remaining = deadline - System.nanoTime()
                val remoteSize = if (remaining > 0L) runCatching {
                    future.get(remaining, TimeUnit.NANOSECONDS)
                }.getOrNull() else null
                if (remoteSize != null && remoteSize > 0L) {
                    val format = identified.first { it.first == id }.second
                    val bitrate = (format.abr.takeIf { it > 0 }
                        ?: format.tbr.takeIf { it > 0 }
                        ?: fallbackVideoBitrateKbps(format.height)).toDouble()
                    results[id] = resolveSizeValue(
                        fileSize = format.fileSize,
                        remoteSize = remoteSize,
                        approximateSize = format.fileSizeApproximate,
                        bitrateKbps = bitrate,
                        durationSeconds = durationSeconds
                    )
                } else {
                    future.cancel(true)
                }
            }
        } finally {
            executor.shutdownNow()
        }
    }
    identified.forEach { (id, format) ->
        val current = results[id]
        if (current == null || current.bytes == null) {
            val bitrate = (format.abr.takeIf { it > 0 }
                ?: format.tbr.takeIf { it > 0 }
                ?: fallbackVideoBitrateKbps(format.height)).toDouble()
            results[id] = resolveSizeValue(
                fileSize = format.fileSize,
                remoteSize = null,
                approximateSize = format.fileSizeApproximate,
                bitrateKbps = bitrate,
                durationSeconds = durationSeconds
            )
        }
    }
    return results
}

fun buildMediaOptions(formats: List<VideoFormat>, durationSeconds: Int = 0): MediaOptions {
    val sizes = resolveFormatSizes(formats, durationSeconds)
    val videoFormats = formats.filter { it.height > 0 && it.vcodec?.lowercase() != "none" }
    val audioFormats =
        formats.filter { it.vcodec?.lowercase() == "none" && it.acodec?.lowercase() != "none" }
    val bestAudio = audioFormats.maxWithOrNull(
        compareBy<VideoFormat> { it.abr.takeIf { bitrate -> bitrate > 0 } ?: it.tbr }
            .thenBy { it.fileSize.takeIf { size -> size > 0L } ?: it.fileSizeApproximate }
    )
    val bestAudioSize = bestAudio?.formatId?.let { sizes[it] }
    val bestAudioBitrate =
        bestAudio?.let { (it.abr.takeIf { bitrate -> bitrate > 0 } ?: it.tbr).toDouble() } ?: 0.0
    val bestAudioBytes = bestAudioSize?.bytes ?: 0L

    val videoCandidates = videoFormats.mapNotNull { format ->
        val formatId = format.formatId?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
        val resolution = minOf(format.width.takeIf { it > 0 } ?: format.height, format.height)
            .takeIf { it >= 144 } ?: return@mapNotNull null
        Triple(format, resolution, sizes[formatId])
    }

    val qualityOptions =
        genericVideoQualityHeights(videoCandidates.map { it.second }).mapNotNull { maxHeight ->
            val selected = videoCandidates
                .filter { it.second <= maxHeight }
                .maxWithOrNull(
                    compareBy<Triple<VideoFormat, Int, ResolvedFormatSize?>> { it.second }
                        .thenBy { vcodecRank(it.first.vcodec) }
                        .thenBy { fpsRank(it.first.fps) }
                        .thenBy { it.third?.bytes ?: 0L }
                        .thenBy { it.first.tbr }
                ) ?: return@mapNotNull null
            val format = selected.first
            val isVideoOnly = format.acodec?.lowercase() == "none"
            val videoBytes =
                estimateFormatBytes(selected.third, format.tbr.toDouble(), durationSeconds)
            val audioBytes = estimateFormatBytes(bestAudioSize, bestAudioBitrate, durationSeconds)
                ?: bestAudioBytes.takeIf { it > 0L }
            val totalBytes = if (isVideoOnly) {
                listOfNotNull(videoBytes, audioBytes).takeIf { it.isNotEmpty() }?.sum()
            } else videoBytes

            QualityOption(
                quality = "${maxHeight}p",
                height = maxHeight,
                estimatedBytes = totalBytes?.takeIf { it > 0L },
                formatSelector = genericVideoFormatSelector(maxHeight),
                sizeIsApproximate = selected.third?.approximate == true || (isVideoOnly && bestAudioSize?.approximate == true)
            )
        }

    val audioOptions = audioFormats.mapNotNull { format ->
        val formatId = format.formatId?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
        val bitrate = (format.abr.takeIf { it > 0 } ?: format.tbr)
        val commonBitrate = commonAudioBitrate(bitrate) ?: return@mapNotNull null
        val size = sizes[formatId]
        val extension = format.ext?.uppercase() ?: "SOURCE"
        AudioOption(
            formatId = formatId,
            quality = "$commonBitrate kbps · $extension",
            bitrate = commonBitrate,
            estimatedBytes = size?.bytes?.takeIf { it > 0L }
                ?: estimateBytesFromBitrate(bitrate.toDouble(), durationSeconds),
            sizeIsApproximate = size?.approximate ?: true
        ) to bitrate
    }.groupBy { it.first.bitrate }.mapNotNull { (_, options) ->
        options.maxWithOrNull(
            compareBy<Pair<AudioOption, Int>> { it.second }
                .thenBy { it.first.estimatedBytes ?: 0L }
                .thenBy { if (it.first.quality.endsWith("M4A")) 1 else 0 }
        )?.first
    }.sortedByDescending { it.bitrate }

    return MediaOptions(qualityOptions, audioOptions)
}

fun recommendAudioOption(options: List<AudioOption>): AudioOption? =
    options.maxWithOrNull(compareBy<AudioOption> { it.bitrate }.thenBy { it.estimatedBytes ?: 0L })

fun defaultQualityFor(connectionType: String): String = when (connectionType) {
    "Wi-Fi", "Ethernet" -> "1080p"
    "Mobile data" -> "480p"
    else -> "360p"
}

fun recommendQuality(options: List<QualityOption>, connectionType: String): String {
    if (options.isEmpty()) return defaultQualityFor(connectionType)
    return options.maxByOrNull { it.height }?.quality ?: defaultQualityFor(connectionType)
}

internal fun monotonicProgressFraction(currentFraction: Float, reportedPercent: Float): Float {
    if (!reportedPercent.isFinite() || reportedPercent < 0f) return currentFraction.coerceIn(0f, 1f)
    return maxOf(currentFraction, (reportedPercent / 100f).coerceIn(0f, 1f)).coerceIn(0f, 1f)
}

fun downloadTotalSize(detail: String): String? {
    val match = Regex(
        """\bof\s+~?\s*(\d+(?:\.\d+)?)\s*(B|KB|MB|GB|TB|KiB|MiB|GiB|TiB)\b""",
        RegexOption.IGNORE_CASE
    )
        .find(detail) ?: return null
    val amount = match.groupValues[1]
    val unit = when (match.groupValues[2].lowercase(Locale.ROOT)) {
        "kib" -> "KB"
        "mib" -> "MB"
        "gib" -> "GB"
        "tib" -> "TB"
        else -> match.groupValues[2].uppercase(Locale.ROOT)
    }
    return "$amount $unit"
}

fun formatBytes(bytes: Long): String = when {
    bytes >= 1_073_741_824L -> {
        val gb = bytes / 1_073_741_824.0
        if (gb >= 10.0) String.format(Locale.US, "%.1f GB", gb)
        else String.format(Locale.US, "%.2f GB", gb)
    }

    bytes >= 1_048_576L -> String.format(Locale.US, "%.1f MB", bytes / 1_048_576.0)
    bytes >= 1024L -> String.format(Locale.US, "%.0f KB", bytes / 1024.0)
    else -> "$bytes B"
}

fun sanitizeFileName(name: String, fallback: String = "download"): String {
    val base = name.substringAfterLast('/').substringAfterLast('\\')
        .replace(Regex("[\\p{Cntrl}<>:\"/\\\\|?*]"), "_")
        .trim()
        .trim('.')
        .replace("..", "_")
        .trim('.')
    return base.ifBlank { fallback }
}

fun sha256Hex(file: File): String {
    val digest = MessageDigest.getInstance("SHA-256")
    FileInputStream(file).use { input ->
        val buffer = ByteArray(64 * 1024)
        while (true) {
            val count = input.read(buffer)
            if (count < 0) break
            digest.update(buffer, 0, count)
        }
    }
    return digest.digest().joinToString("") { "%02x".format(it) }
}

fun isMagnetLink(value: String): Boolean {
    val trimmed = value.trim()
    return trimmed.startsWith("magnet:?", ignoreCase = true) &&
        (trimmed.contains("xt=urn:btih:", ignoreCase = true) ||
            trimmed.contains("xt=urn:btmh:", ignoreCase = true))
}

fun normalizeUrl(value: String): String {
    var trimmed = value.trim()
    if (trimmed.isBlank()) return ""
    if (trimmed.startsWith("magnet:", ignoreCase = true)) return trimmed
    if (trimmed.startsWith("https//")) trimmed = "https://" + trimmed.removePrefix("https//")
    else if (trimmed.startsWith("http//")) trimmed = "http://" + trimmed.removePrefix("http//")
    else if (trimmed.startsWith("ttps://")) trimmed = "https://" + trimmed.removePrefix("ttps://")
    else if (!trimmed.startsWith("http://") && !trimmed.startsWith("https://")) {
        trimmed = "https://" + trimmed
    }
    return trimmed
}

fun isValidUrl(value: String): Boolean {
    val normalized = normalizeUrl(value)
    if (isMagnetLink(normalized)) return true
    val uri = runCatching { Uri.parse(normalized) }.getOrNull() ?: return false
    return uri.scheme in setOf("http", "https") && !uri.host.isNullOrBlank() && uri.host!!.contains(
        "."
    )
}

fun formatDuration(seconds: Int): String {
    if (seconds <= 0) return ""
    val hours = seconds / 3600
    val minutes = (seconds % 3600) / 60
    val remaining = seconds % 60
    return if (hours > 0) String.format(Locale.US, "%d:%02d:%02d", hours, minutes, remaining)
    else String.format(Locale.US, "%d:%02d", minutes, remaining)
}

fun friendlyError(error: Throwable): String {
    val message = error.message?.lineSequence()?.firstOrNull()?.trim().orEmpty()
    return when {
        message.isBlank() -> "Something went wrong. Check your connection and try again."
        message.contains("unsupported url", true) -> "This link is not supported by yt-dlp."
        message.contains("private", true) || message.contains(
            "sign in",
            true
        ) -> "This media may require sign-in or may be private."

        message.contains("network", true) || message.contains(
            "resolve host",
            true
        ) || message.contains(
            "connection",
            true
        ) -> "Network problem. Check your connection and retry."

        else -> message.take(220)
    }
}

fun encodeText(value: String): String =
    android.util.Base64.encodeToString(
        value.toByteArray(Charsets.UTF_8),
        android.util.Base64.NO_WRAP
    )

fun decodeText(value: String): String =
    String(android.util.Base64.decode(value, android.util.Base64.DEFAULT), Charsets.UTF_8)

fun isIgnoringBatteryOptimizations(context: Context): Boolean {
    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
        val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        return powerManager?.isIgnoringBatteryOptimizations(context.packageName) == true
    }
    return true
}

fun requestIgnoreBatteryOptimizations(context: Context) {
    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
        try {
            val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                data = Uri.parse("package:${context.packageName}")
            }
            context.startActivity(intent)
        } catch (_: Exception) {
            try {
                val intent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                context.startActivity(intent)
            } catch (_: Exception) {
            }
        }
    }
}

fun cleanYtDlpLine(line: String): String {
    return line
        .replace(Regex("^\\[download\\]\\s*"), "")
        .replace("KiB", "KB")
        .replace("MiB", "MB")
        .replace("GiB", "GB")
        .replace("TiB", "TB")
        .replace(Regex("\\s+"), " ")
        .trim()
}

data class DirectFileProbe(
    val fileName: String,
    val mimeType: String,
    val fileSize: Long?,
    val extension: String,
    val category: String,
    val folderPath: String,
    val relativeDir: String,
    val sourceHost: String = "",
    val resumable: Boolean? = null,
    val lastModified: String = ""
)

data class FileCategoryInfo(
    val categoryName: String,
    val folderPath: String,
    val relativeDir: String,
    val badgeLabel: String
)

fun resolveFileCategory(ext: String, mime: String, mode: MediaMode): FileCategoryInfo {
    val cleanExt = ext.lowercase(Locale.ROOT)
    val cleanMime = mime.lowercase(Locale.ROOT)

    if (mode == MediaMode.VIDEO || cleanMime.startsWith("video/") || cleanExt in setOf(
            "mp4",
            "mkv",
            "webm",
            "avi",
            "mov",
            "flv",
            "wmv",
            "3gp",
            "m4v",
            "ts"
        )
    ) {
        return FileCategoryInfo(
            "Video",
            "Downloads/Downly/Videos",
            "Download/Downly/Videos/",
            cleanExt.uppercase(Locale.ROOT).ifBlank { "VIDEO" })
    }
    if (mode == MediaMode.AUDIO || cleanMime.startsWith("audio/") || cleanExt in setOf(
            "mp3",
            "m4a",
            "wav",
            "flac",
            "aac",
            "ogg",
            "opus",
            "wma",
            "m4b"
        )
    ) {
        return FileCategoryInfo(
            "Audio",
            "Downloads/Downly/Music",
            "Download/Downly/Music/",
            cleanExt.uppercase(Locale.ROOT).ifBlank { "AUDIO" })
    }
    if (cleanMime.startsWith("image/") || cleanExt in setOf(
            "jpg",
            "jpeg",
            "png",
            "webp",
            "gif",
            "svg",
            "bmp",
            "ico",
            "heic",
            "tiff"
        )
    ) {
        return FileCategoryInfo(
            "Photos",
            "Downloads/Downly/Photos",
            "Download/Downly/Photos/",
            cleanExt.uppercase(Locale.ROOT).ifBlank { "PHOTO" })
    }
    if (cleanExt in setOf(
            "pdf",
            "doc",
            "docx",
            "xls",
            "xlsx",
            "ppt",
            "pptx",
            "txt",
            "csv",
            "epub",
            "rtf"
        ) ||
        cleanMime.contains("pdf") || cleanMime.contains("document") || cleanMime.contains("sheet") || cleanMime.contains(
            "presentation"
        ) || cleanMime.contains("text/")
    ) {
        return FileCategoryInfo(
            "Documents",
            "Downloads/Downly/Documents",
            "Download/Downly/Documents/",
            cleanExt.uppercase(Locale.ROOT).ifBlank { "DOC" })
    }
    if (cleanExt in setOf("apk", "exe", "msi", "deb", "dmg", "sh", "appimage") ||
        cleanMime.contains("vnd.android.package-archive") || cleanMime.contains("executable")
    ) {
        return FileCategoryInfo(
            "Programs",
            "Downloads/Downly/Programs",
            "Download/Downly/Programs/",
            cleanExt.uppercase(Locale.ROOT).ifBlank { "APP" })
    }
    if (cleanExt in setOf("zip", "rar", "7z", "tar", "gz", "bz2", "iso", "xz", "cbr", "cbz", "cb7") ||
        cleanMime.contains("zip") || cleanMime.contains("compressed") || cleanMime.contains("archive")
    ) {
        return FileCategoryInfo(
            "Compressed",
            "Downloads/Downly/Compressed",
            "Download/Downly/Compressed/",
            cleanExt.uppercase(Locale.ROOT).ifBlank { "ZIP" })
    }
    if (cleanExt == "torrent" || cleanMime.contains("torrent")) {
        return FileCategoryInfo(
            "Torrents",
            "Downloads/Downly/Torrents",
            "Download/Downly/Torrents/",
            "TORRENT"
        )
    }
    return FileCategoryInfo(
        "Files",
        "Downloads/Downly",
        "Download/Downly/",
        cleanExt.uppercase(Locale.ROOT).ifBlank { "FILE" })
}

internal fun parseContentDispositionFileName(disposition: String): String? {
    val utf8Match = Regex("""filename\*\s*=\s*UTF-8''([^;]+)""", RegexOption.IGNORE_CASE)
        .find(disposition)?.groupValues?.getOrNull(1)?.trim()
    if (!utf8Match.isNullOrBlank()) {
        return runCatching { java.net.URLDecoder.decode(utf8Match, "UTF-8") }.getOrNull()
    }
    return Regex("""filename\s*=\s*"?([^";]+)"?""", RegexOption.IGNORE_CASE)
        .find(disposition)?.groupValues?.getOrNull(1)?.trim()?.takeIf { it.isNotBlank() }
}

internal fun parseContentRangeTotal(header: String?): Long? =
    header?.substringAfterLast("/", "")?.trim()?.toLongOrNull()?.takeIf { it > 0L }

internal fun formatHttpDate(raw: String?): String {
    val value = raw?.trim().orEmpty()
    if (value.isBlank()) return ""
    return runCatching {
        val parsed = java.time.ZonedDateTime.parse(
            value,
            java.time.format.DateTimeFormatter.RFC_1123_DATE_TIME
        )
        parsed.format(java.time.format.DateTimeFormatter.ofPattern("d MMM yyyy", Locale.US))
    }.getOrDefault(value.substringBefore(" GMT").take(24))
}

fun probeDirectFile(urlStr: String): DirectFileProbe? {
    return runCatching {
        val parsedUrl = URL(urlStr)
        val sourceHost = parsedUrl.host.orEmpty().removePrefix("www.")
        val rawFileName =
            parsedUrl.path.substringAfterLast('/').takeIf { it.isNotBlank() } ?: "file"
        val ext = rawFileName.substringAfterLast('.', "").lowercase(Locale.ROOT)

        val knownDirectExtensions = setOf(
            "apk", "exe", "msi", "deb", "dmg", "sh", "appimage",
            "zip", "rar", "7z", "tar", "gz", "bz2", "iso", "xz",
            "pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx", "txt", "csv", "epub", "rtf",
            "png", "jpg", "jpeg", "webp", "gif", "svg", "bmp", "ico", "heic", "tiff",
            "mp4", "mkv", "avi", "mov", "webm", "flv", "wmv", "3gp", "m4v", "ts",
            "mp3", "wav", "aac", "flac", "ogg", "m4a", "opus", "wma", "torrent"
        )

        val isExtensionMatch = ext in knownDirectExtensions

        var mimeType = ""
        var contentLength: Long? = null
        var finalFileName = rawFileName
        var resumable: Boolean? = null
        var lastModified = ""

        fun probeWith(method: String): Boolean {
            var conn: HttpURLConnection? = null
            return try {
                conn = (parsedUrl.openConnection() as HttpURLConnection).apply {
                    requestMethod = method
                    connectTimeout = 4000
                    readTimeout = 4000
                    instanceFollowRedirects = true
                    setRequestProperty("User-Agent", "Mozilla/5.0 (Android) Downly")
                    setRequestProperty("Accept", "*/*")
                    if (method == "GET") setRequestProperty("Range", "bytes=0-0")
                }
                val code = conn.responseCode
                if (code !in 200..399) return false
                mimeType = conn.contentType.orEmpty().substringBefore(";").trim()
                val rangeHeader = conn.getHeaderField("Content-Range")
                val rangeTotal = parseContentRangeTotal(rangeHeader)
                val len = rangeTotal ?: conn.contentLengthLong.takeIf { it > 0L }
                if (len != null && len > 0L) contentLength = len
                val acceptRanges = conn.getHeaderField("Accept-Ranges").orEmpty()
                if (code == HttpURLConnection.HTTP_PARTIAL || acceptRanges.equals("bytes", true)) {
                    resumable = true
                } else if (acceptRanges.equals("none", true) && resumable == null) {
                    resumable = false
                }
                if (lastModified.isBlank()) {
                    lastModified = formatHttpDate(conn.getHeaderField("Last-Modified"))
                }
                val extracted = parseContentDispositionFileName(
                    conn.getHeaderField("Content-Disposition").orEmpty()
                )
                if (!extracted.isNullOrBlank()) {
                    finalFileName = sanitizeFileName(extracted, rawFileName)
                }
                true
            } catch (_: Exception) {
                false
            } finally {
                conn?.disconnect()
            }
        }

        if (!probeWith("HEAD") || contentLength == null) {
            probeWith("GET")
        }

        val effectiveExt = finalFileName.substringAfterLast('.', ext).lowercase(Locale.ROOT)
        val isHtmlOrJson = mimeType.contains("html") || mimeType.contains("json")
        if (isHtmlOrJson) return null
        val isMimeDirect = mimeType.isNotBlank() && (
                mimeType.startsWith("application/") ||
                        mimeType.startsWith("image/") ||
                        mimeType.startsWith("audio/") ||
                        mimeType.startsWith("video/") ||
                        mimeType.startsWith("text/")
                )

        if (!isExtensionMatch && !isMimeDirect) return null

        val catInfo = resolveFileCategory(effectiveExt, mimeType, MediaMode.FILE)

        DirectFileProbe(
            fileName = finalFileName,
            mimeType = mimeType.ifBlank { "application/octet-stream" },
            fileSize = contentLength,
            extension = effectiveExt,
            category = catInfo.badgeLabel,
            folderPath = catInfo.folderPath,
            relativeDir = catInfo.relativeDir,
            sourceHost = sourceHost,
            resumable = resumable,
            lastModified = lastModified
        )
    }.getOrNull()
}



