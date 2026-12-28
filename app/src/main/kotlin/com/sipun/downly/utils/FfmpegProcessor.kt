package com.sipun.downly.utils

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.sipun.downly.data.DownloadSettings
import com.sipun.downly.data.MediaDefaults
import com.sipun.downly.data.MediaMode
import com.sipun.downly.data.MediaPreview
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

private val VIDEO_EXTENSIONS = setOf("mp4", "mkv", "webm", "avi", "mov", "flv", "wmv", "3gp", "m4v", "ts")
private val AUDIO_EXTENSIONS = setOf("mp3", "m4a", "wav", "flac", "aac", "ogg", "opus", "wma", "m4b")

fun isLockedDefault(value: String): Boolean = value != "ASK"

fun resolveEffectiveSettings(
    settings: DownloadSettings,
    defaults: MediaDefaults
): DownloadSettings {
    val thumbBool = when (defaults.embedThumbnail) {
        "On" -> true
        "Off" -> false
        else -> null
    }
    val metaBool = when (defaults.embedMetadata) {
        "On" -> true
        "Off" -> false
        else -> null
    }
    return settings.copy(
        videoFormat = if (isLockedDefault(defaults.videoFormat)) defaults.videoFormat else settings.videoFormat,
        videoCodec = if (isLockedDefault(defaults.videoCodec)) defaults.videoCodec else settings.videoCodec,
        videoFps = if (isLockedDefault(defaults.videoFps)) defaults.videoFps else settings.videoFps,
        videoAudioCodec = if (isLockedDefault(defaults.videoAudioCodec)) defaults.videoAudioCodec else settings.videoAudioCodec,
        audioFormat = if (isLockedDefault(defaults.audioFormat)) defaults.audioFormat else settings.audioFormat,
        audioBitrate = if (isLockedDefault(defaults.audioBitrate)) defaults.audioBitrate else settings.audioBitrate,
        normalizeAudio = when (defaults.normalizeAudio) {
            "On" -> true
            "Off" -> false
            else -> settings.normalizeAudio
        },
        videoThumbnail = thumbBool ?: settings.videoThumbnail,
        audioThumbnail = thumbBool ?: settings.audioThumbnail,
        videoMetadata = metaBool ?: settings.videoMetadata,
        audioMetadata = metaBool ?: settings.audioMetadata
    )
}

fun lockedDefaultCount(defaults: MediaDefaults, mode: MediaMode): Int {
    val keys = if (mode == MediaMode.AUDIO) {
        listOf(
            defaults.audioFormat,
            defaults.audioBitrate,
            defaults.normalizeAudio,
            defaults.embedThumbnail,
            defaults.embedMetadata
        )
    } else {
        listOf(
            defaults.videoFormat,
            defaults.videoCodec,
            defaults.videoFps,
            defaults.videoAudioCodec,
            defaults.audioBitrate,
            defaults.normalizeAudio,
            defaults.embedThumbnail,
            defaults.embedMetadata
        )
    }
    return keys.count(::isLockedDefault)
}

fun isDirectMediaCustomizable(preview: MediaPreview): Boolean {
    if (!preview.isDirectFile) return false
    val ext = preview.fileExtension.lowercase(Locale.ROOT)
    val mime = preview.mimeType.lowercase(Locale.ROOT)
    return preview.fileCategory in setOf("Video", "Audio") ||
        mime.startsWith("video/") || mime.startsWith("audio/") ||
        ext in VIDEO_EXTENSIONS || ext in AUDIO_EXTENSIONS
}

fun isDirectAudioFile(preview: MediaPreview): Boolean {
    val ext = preview.fileExtension.lowercase(Locale.ROOT)
    val mime = preview.mimeType.lowercase(Locale.ROOT)
    return preview.fileCategory == "Audio" || mime.startsWith("audio/") || ext in AUDIO_EXTENSIONS
}

fun hasCustomThumbnail(
    settings: DownloadSettings,
    mode: MediaMode = MediaMode.VIDEO
): Boolean {
    val toggleEnabled = if (mode == MediaMode.AUDIO) settings.audioThumbnail else settings.videoThumbnail
    if (!toggleEnabled) return false
    return when (settings.customThumbnailSource) {
        "URL" -> settings.customThumbnailUrl.isNotBlank()
        "FILE" -> settings.customThumbnailUri.isNotBlank()
        else -> false
    }
}

fun requiresReencode(settings: DownloadSettings, mode: MediaMode): Boolean {
    if (mode == MediaMode.AUDIO) {
        return settings.normalizeAudio ||
            settings.audioBitrate != "Original" ||
            settings.audioFormat !in setOf("Auto", "Original")
    }
    return settings.videoCodec != "Auto" ||
        settings.videoFps != "Original" ||
        settings.videoAudioCodec != "Original" ||
        settings.normalizeAudio ||
        settings.dropSubtitles
}

fun targetOutputExtension(
    inputExt: String,
    mode: MediaMode,
    settings: DownloadSettings
): String {
    val cleanInput = inputExt.lowercase(Locale.ROOT).ifBlank { if (mode == MediaMode.AUDIO) "mp3" else "mp4" }
    return if (mode == MediaMode.AUDIO) {
        when (settings.audioFormat.lowercase(Locale.ROOT)) {
            "mp3", "m4a", "flac", "opus", "ogg", "wav" -> settings.audioFormat.lowercase(Locale.ROOT)
            else -> cleanInput
        }
    } else {
        when (settings.videoFormat.lowercase(Locale.ROOT)) {
            "mp4", "mkv", "mov", "webm", "avi" -> settings.videoFormat.lowercase(Locale.ROOT)
            else -> cleanInput
        }
    }
}

fun needsFfmpegPostProcess(
    inputExt: String,
    mode: MediaMode,
    settings: DownloadSettings,
    isDirectFile: Boolean
): Boolean {
    val hasCustomThumb = hasCustomThumbnail(settings, mode)
    val hasCustomMeta = if (mode == MediaMode.AUDIO) {
        settings.audioMetadata && settings.customMetadata.hasAnyValue()
    } else {
        settings.videoMetadata
    }
    if (hasCustomThumb || (hasCustomMeta && isDirectFile) || (hasCustomMeta && settings.customMetadata.hasAnyValue())) return true
    if (!isDirectFile) return false
    val targetExt = targetOutputExtension(inputExt, mode, settings)
    return targetExt != inputExt.lowercase(Locale.ROOT) || requiresReencode(settings, mode)
}

fun buildFfmpegArgs(
    inputPath: String,
    outputPath: String,
    thumbnailPath: String?,
    mode: MediaMode,
    settings: DownloadSettings,
    existingAttachmentCount: Int = 0
): List<String> {
    val args = mutableListOf("-y", "-i", inputPath)
    val outputExt = outputPath.substringAfterLast('.', "").lowercase(Locale.ROOT)
    val attachThumb = hasCustomThumbnail(settings, mode) && !thumbnailPath.isNullOrBlank() && outputExt != "webm"

    if (attachThumb && outputExt != "mkv") {
        args += listOf("-i", thumbnailPath)
    }

    if (mode == MediaMode.AUDIO) {
        args += listOf("-vn")
        if (attachThumb && outputExt != "mkv") {
            args += listOf("-map", "0:a:0", "-map", "1:0")
        }
        val audioCodec = when (outputExt) {
            "mp3" -> "libmp3lame"
            "m4a" -> "aac"
            "flac" -> "flac"
            "opus" -> "libopus"
            "ogg" -> "libvorbis"
            "wav" -> "pcm_s16le"
            else -> null
        }
        if (audioCodec != null) {
            args += listOf("-c:a", audioCodec)
            val bitrateNum = settings.audioBitrate.removeSuffix(" kbps").toIntOrNull()
            if (bitrateNum != null && outputExt in setOf("mp3", "m4a", "opus", "ogg")) {
                args += listOf("-b:a", "${bitrateNum}k")
            }
        } else if (settings.normalizeAudio) {
            args += listOf("-c:a", "aac")
        } else {
            args += listOf("-c:a", "copy")
        }
        if (settings.normalizeAudio) {
            args += listOf("-af", "loudnorm")
        }
        if (attachThumb && outputExt == "mp3") {
            args += listOf(
                "-id3v2_version", "3",
                "-metadata:s:v", "title=Album cover",
                "-metadata:s:v", "comment=Cover (front)"
            )
        } else if (attachThumb && outputExt == "m4a") {
            args += listOf("-c:v", "mjpeg", "-disposition:v:0", "attached_pic")
        }
    } else {
        if (attachThumb && outputExt != "mkv") {
            args += listOf("-map", "0:v:0", "-map", "0:a?", "-map", "0:s?", "-map", "1:0")
        } else {
            args += listOf("-map", "0")
        }
        val vCodec = when (settings.videoCodec) {
            "H.264" -> "libx264"
            "H.265" -> "libx265"
            "VP9" -> "libvpx-vp9"
            "AV1", "AV1 (SVT)" -> "libsvtav1"
            else -> null
        }
        val fpsNum = settings.videoFps.removeSuffix(" fps").toIntOrNull()
        if (vCodec != null || fpsNum != null) {
            val encoder = vCodec ?: "libx264"
            args += listOf("-c:v:0", encoder)
            val crf = when (settings.videoQuality) {
                "High (18)" -> "18"
                "Small (28)" -> "28"
                else -> "23"
            }
            when (encoder) {
                "libvpx-vp9" -> args += listOf("-crf", crf, "-b:v", "0")
                "libsvtav1" -> args += listOf("-crf", crf)
                else -> args += listOf("-preset", settings.videoPreset.lowercase(Locale.ROOT), "-crf", crf)
            }
            if (fpsNum != null) {
                args += listOf("-r", fpsNum.toString())
            }
        } else {
            args += listOf("-c:v:0", "copy")
        }
        if (attachThumb && outputExt in setOf("mp4", "mov", "m4v")) {
            args += listOf("-c:v:1", "mjpeg", "-disposition:v:1", "attached_pic")
        }
        val aCodec = when {
            settings.videoAudioCodec == "AAC" -> "aac"
            settings.videoAudioCodec == "Opus" -> "libopus"
            settings.videoAudioCodec == "MP3" -> "libmp3lame"
            settings.videoAudioCodec == "FLAC" -> "flac"
            settings.normalizeAudio -> "aac"
            else -> null
        }
        if (aCodec != null) {
            args += listOf("-c:a", aCodec)
        } else {
            args += listOf("-c:a", "copy")
        }
        if (settings.dropSubtitles) {
            args += listOf("-sn")
        } else if (outputExt == "mkv") {
            args += listOf("-c:s", "copy")
        }
        if (outputExt in setOf("mp4", "mov", "m4v")) {
            args += listOf("-movflags", "+faststart")
        }
        if (settings.normalizeAudio) {
            args += listOf("-af", "loudnorm")
        }
    }

    if (attachThumb && outputExt == "mkv") {
        val attachIndex = existingAttachmentCount.coerceAtLeast(0)
        args += listOf(
            "-attach", thumbnailPath,
            "-metadata:s:t:$attachIndex", "mimetype=image/jpeg",
            "-metadata:s:t:$attachIndex", "filename=cover.jpg"
        )
    }

    val meta = settings.customMetadata
    if (mode == MediaMode.AUDIO) {
        if (settings.audioMetadata) {
            if (meta.title.isNotBlank()) args += listOf("-metadata", "title=${meta.title.trim()}")
            if (meta.artist.isNotBlank()) args += listOf("-metadata", "artist=${meta.artist.trim()}")
            if (meta.album.isNotBlank()) args += listOf("-metadata", "album=${meta.album.trim()}")
            if (meta.year.isNotBlank()) args += listOf("-metadata", "date=${meta.year.trim()}")
            if (meta.genre.isNotBlank()) args += listOf("-metadata", "genre=${meta.genre.trim()}")
            if (meta.comment.isNotBlank()) args += listOf("-metadata", "comment=${meta.comment.trim()}")
        }
    } else if (settings.videoMetadata) {
        args += listOf("-map_metadata:g", "-1")
        args += listOf("-metadata", "title=${meta.title.trim()}")
        args += listOf("-metadata:s:v:0", "title=${meta.videoTitle.trim()}")
        args += listOf("-metadata:s:a", "title=${meta.audioTitle.trim()}")
        args += listOf("-metadata:s:s", "title=${meta.subtitleTitle.trim()}")
    }

    args += outputPath
    return args
}

fun savePickedThumbnailToAppStorage(context: Context, uri: Uri): String? {
    return runCatching {
        val bitmap = context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
            ?: return null
        val outFile = File(context.filesDir, "custom_cover.jpg")
        FileOutputStream(outFile).use { out ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 92, out)
        }
        bitmap.recycle()
        outFile.takeIf { it.isFile && it.length() > 0L }?.absolutePath
    }.onFailure {
        android.util.Log.e("DownlyFFmpeg", "Failed to copy picked thumbnail", it)
    }.getOrNull()
}

fun prepareThumbnailJpg(
    context: Context,
    settings: DownloadSettings,
    workDir: File
): File? {
    val target = File(workDir, "custom_cover.jpg")
    return runCatching {
        when (settings.customThumbnailSource) {
            "FILE" -> {
                val raw = settings.customThumbnailUri.trim()
                if (raw.isBlank()) return null
                val localFile = when {
                    raw.startsWith("file://") -> File(Uri.parse(raw).path.orEmpty())
                    raw.startsWith("/") -> File(raw)
                    else -> null
                }
                if (localFile != null && localFile.isFile && localFile.length() > 0L) {
                    localFile.copyTo(target, overwrite = true)
                    return target.takeIf { it.isFile && it.length() > 0L }
                }
                val uri = Uri.parse(raw)
                val bitmap = context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
                    ?: return null
                FileOutputStream(target).use { out ->
                    bitmap.compress(Bitmap.CompressFormat.JPEG, 92, out)
                }
                bitmap.recycle()
                target.takeIf { it.isFile && it.length() > 0L }
            }
            "URL" -> {
                val conn = (URL(settings.customThumbnailUrl.trim()).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 8_000
                    readTimeout = 8_000
                    setRequestProperty("User-Agent", "Mozilla/5.0 (Android) Downly")
                }
                val bitmap = try {
                    conn.inputStream.use { BitmapFactory.decodeStream(it) }
                } finally {
                    conn.disconnect()
                } ?: return null
                FileOutputStream(target).use { out ->
                    bitmap.compress(Bitmap.CompressFormat.JPEG, 92, out)
                }
                bitmap.recycle()
                target.takeIf { it.isFile && it.length() > 0L }
            }
            else -> null
        }
    }.onFailure {
        android.util.Log.e("DownlyFFmpeg", "prepareThumbnailJpg failed for source=${settings.customThumbnailSource}", it)
    }.getOrNull()
}

internal fun runtimeLibraryPathEnvEntry(
    libraryPath: String,
    supportedAbis: Array<String> = android.os.Build.SUPPORTED_ABIS
): Pair<String, String> =
    if (supportedAbis.any { it == "x86_64" || it == "x86" }) {
        "BERBERIS_GUEST_LD_LIBRARY_PATH" to libraryPath
    } else {
        "LD_LIBRARY_PATH" to libraryPath
    }

internal fun runtimeLdLibraryPath(context: Context): String {
    val packagesDir = File(context.noBackupFilesDir, "youtubedl-android/packages")
    return listOf(
        File(packagesDir, "python/usr/lib").absolutePath,
        File(packagesDir, "ffmpeg/usr/lib").absolutePath,
        File(packagesDir, "aria2c/usr/lib").absolutePath
    ).joinToString(":")
}

fun countAttachmentStreams(context: Context, inputPath: String): Int {
    val binary = File(context.applicationInfo.nativeLibraryDir, "libffprobe.so")
    if (!binary.isFile) return 0
    val (libPathKey, libPathValue) = runtimeLibraryPathEnvEntry(runtimeLdLibraryPath(context))
    return runCatching {
        val pb = ProcessBuilder(
            binary.absolutePath,
            "-v", "error",
            "-select_streams", "t",
            "-show_entries", "stream=index",
            "-of", "csv=p=0",
            inputPath
        ).redirectErrorStream(true)
        pb.environment()[libPathKey] = libPathValue
        val process = pb.start()
        val output = process.inputStream.bufferedReader().use { it.readText() }
        process.waitFor()
        output.lineSequence().count { it.trim().isNotEmpty() }
    }.getOrDefault(0)
}

fun runFfmpeg(context: Context, args: List<String>): Boolean {
    val binary = File(context.applicationInfo.nativeLibraryDir, "libffmpeg.so")
    if (!binary.isFile) {
        android.util.Log.e("DownlyFFmpeg", "libffmpeg.so not found at ${binary.absolutePath}")
        return false
    }
    val (libPathKey, libPathValue) = runtimeLibraryPathEnvEntry(runtimeLdLibraryPath(context))
    return runCatching {
        val command = listOf(binary.absolutePath) + args
        val pb = ProcessBuilder(command).redirectErrorStream(true)
        pb.environment()[libPathKey] = libPathValue
        val process = pb.start()
        val output = process.inputStream.bufferedReader().use { it.readText() }
        val exitCode = process.waitFor()
        if (exitCode != 0) {
            android.util.Log.e("DownlyFFmpeg", "FFmpeg exited with $exitCode: ${output.takeLast(1200)}")
        }
        exitCode == 0
    }.onFailure {
        android.util.Log.e("DownlyFFmpeg", "FFmpeg execution failed", it)
    }.getOrDefault(false)
}
