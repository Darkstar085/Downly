package com.sipun.downly.data

import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
enum class MediaMode { VIDEO, AUDIO, FILE }
@Serializable
enum class DownloadStatus { QUEUED, DOWNLOADING, PAUSED, COMPLETE, FAILED, CANCELLED }

@Serializable
data class DownloadRecord(
    val id: String = UUID.randomUUID().toString(),
    val url: String,
    val title: String,
    val status: DownloadStatus,
    val progress: Float = 0f,
    val detail: String = "Queued",
    val filePath: String? = null,
    val timestamp: Long = System.currentTimeMillis(),
    val mode: MediaMode = MediaMode.VIDEO,
    val quality: String = "Best",
    val totalBytes: Long? = null,
    val thumbnailUrl: String? = null
)

data class QualityOption(
    val quality: String,
    val height: Int,
    val estimatedBytes: Long?,
    val formatSelector: String = "",
    val sizeIsApproximate: Boolean = true
)

data class AudioOption(
    val formatId: String,
    val quality: String,
    val bitrate: Int,
    val estimatedBytes: Long?,
    val sizeIsApproximate: Boolean = true
)

data class MediaOptions(
    val qualityOptions: List<QualityOption>,
    val audioOptions: List<AudioOption>
)

data class TorrentFileItem(
    val index: Int,
    val name: String,
    val sizeBytes: Long,
    val relativePath: String = name
)

data class MediaPreview(
    val title: String,
    val uploader: String = "",
    val duration: String = "",
    val url: String,
    val thumbnailUrl: String? = null,
    val durationSeconds: Int = 0,
    val qualityOptions: List<QualityOption> = emptyList(),
    val audioOptions: List<AudioOption> = emptyList(),
    val isDirectFile: Boolean = false,
    val mimeType: String = "",
    val fileSize: Long? = null,
    val fileExtension: String = "",
    val directFileName: String = "",
    val fileCategory: String = "FILE",
    val sourceHost: String = "",
    val resumable: Boolean? = null,
    val lastModified: String = "",
    val torrentFiles: List<TorrentFileItem> = emptyList(),
    val torrentSeeds: Int? = null,
    val torrentPeers: Int? = null
)

@Serializable
data class DuplicateDownloadPrompt(
    val recordId: String,
    val sourcePath: String,
    val existingUri: String,
    val existingPath: String,
    val mode: MediaMode,
    val fileName: String
)

data class CustomMediaMetadata(
    val title: String = "",
    val artist: String = "",
    val album: String = "",
    val year: String = "",
    val genre: String = "",
    val comment: String = "",
    val videoTitle: String = "",
    val audioTitle: String = "",
    val subtitleTitle: String = ""
) {
    fun hasAnyValue(): Boolean =
        title.isNotBlank() || artist.isNotBlank() || album.isNotBlank() ||
            year.isNotBlank() || genre.isNotBlank() || comment.isNotBlank() ||
            videoTitle.isNotBlank() || audioTitle.isNotBlank() || subtitleTitle.isNotBlank()
}

data class MediaDefaults(
    val videoFormat: String = "ASK",
    val videoCodec: String = "ASK",
    val videoFps: String = "ASK",
    val videoAudioCodec: String = "ASK",
    val audioFormat: String = "ASK",
    val audioBitrate: String = "ASK",
    val normalizeAudio: String = "ASK",
    val embedThumbnail: String = "ASK",
    val embedMetadata: String = "ASK"
)

data class DownloadSettings(
    val videoFormat: String = "Auto",
    val videoCodec: String = "Auto",
    val videoFps: String = "Original",
    val videoAudioCodec: String = "Original",
    val videoQuality: String = "Balanced (23)",
    val videoPreset: String = "Fast",
    val dropSubtitles: Boolean = false,
    val subtitles: Boolean = false,
    val videoThumbnail: Boolean = true,
    val videoMetadata: Boolean = true,
    val audioFormat: String = "MP3",
    val audioBitrate: String = "320 kbps",
    val audioSampleRate: String = "Original",
    val audioChannels: String = "Original",
    val normalizeAudio: Boolean = false,
    val audioThumbnail: Boolean = true,
    val audioMetadata: Boolean = true,
    val customThumbnailSource: String = "DEFAULT",
    val customThumbnailUrl: String = "",
    val customThumbnailUri: String = "",
    val customMetadata: CustomMediaMetadata = CustomMediaMetadata()
)

data class ScreenState(
    val url: String = "",
    val initialized: Boolean = false,
    val busy: Boolean = false,
    val libraryProgress: Float? = null,
    val message: String = "Starting downloader…",
    val preview: MediaPreview? = null,
    val mode: MediaMode = MediaMode.VIDEO,
    val quality: String = "Smart",
    val connectionType: String = "Checking connection…",
    val recommendedQuality: String = "480p",
    val tab: Int = 0,
    val history: List<DownloadRecord> = emptyList(),
    val duplicatePrompt: DuplicateDownloadPrompt? = null,
    val duplicateReplacementInProgress: Boolean = false,
    val themeMode: String = "System",
    val pureBlack: Boolean = false,
    val liquidGlass: Boolean = true,
    val dynamicColor: Boolean = false,
    val accentColorHex: String = "#22C55E",
    val customFileName: String = "",
    val downloadLocation: String = "Downloads/Downly",
    val advancedExpanded: Boolean = false,
    val qualityDropdownExpanded: Boolean = false,
    val historySearchQuery: String = "",
    val isSearchActive: Boolean = false,
    val downloadSettings: DownloadSettings = DownloadSettings(),
    val mediaDefaults: MediaDefaults = MediaDefaults(),
    val torrentSequential: Boolean = false,
    val torrentSeed: Boolean = false,
    val selectedTorrentFileIndices: Set<Int> = emptySet()
)

