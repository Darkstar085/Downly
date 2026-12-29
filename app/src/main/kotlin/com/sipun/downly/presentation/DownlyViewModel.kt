package com.sipun.downly.presentation

import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import androidx.lifecycle.ViewModel
import com.sipun.downly.core.notification.DownloadNotificationHelper
import com.sipun.downly.core.service.DownloadWorkManager
import com.sipun.downly.data.DownloadRecord
import com.sipun.downly.data.DownloadSettings
import com.sipun.downly.data.MediaDefaults
import com.sipun.downly.data.DownloadStatus
import com.sipun.downly.data.DuplicateDownloadPrompt
import com.sipun.downly.data.HistoryStore
import com.sipun.downly.data.MediaMode
import com.sipun.downly.data.MediaPreview
import com.sipun.downly.data.ScreenState
import com.sipun.downly.runtime.RuntimeBundleInstaller
import com.sipun.downly.utils.buildMediaOptions
import com.sipun.downly.utils.defaultQualityFor
import com.sipun.downly.utils.downloadFilenameQuality
import com.sipun.downly.utils.formatDuration
import com.sipun.downly.utils.friendlyError
import com.sipun.downly.utils.isValidUrl
import com.sipun.downly.utils.mediaIdentityKey
import com.sipun.downly.utils.normalizeUrl
import com.sipun.downly.utils.recommendAudioOption
import com.sipun.downly.utils.recommendQuality
import com.sipun.youtubedl_android.YoutubeDL
import com.sipun.youtubedl_android.YoutubeDLRequest
import com.sipun.youtubedl_android.mapper.VideoInfo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.io.IOException
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.withLock

private fun com.sipun.downly.utils.DirectFileProbe.toPreview(url: String) = MediaPreview(
    title = fileName,
    url = url,
    isDirectFile = true,
    mimeType = mimeType,
    fileSize = fileSize,
    fileExtension = extension,
    directFileName = fileName,
    fileCategory = category,
    sourceHost = sourceHost,
    resumable = resumable,
    lastModified = lastModified
)

private object RuntimeLibraryDirectoryConfiguration {
    private var ffmpegDirectory: String? = null
    private var aria2cDirectory: String? = null
    private var youtubeDlDirectory: String? = null
    private val lock = ReentrantLock()

    fun configure(directory: File) {
        lock.withLock {
            val path = directory.canonicalPath

            check(ffmpegDirectory == null || ffmpegDirectory == path) {
                "Runtime libraries changed during this process. Restart Downly to apply the update."
            }
            check(aria2cDirectory == null || aria2cDirectory == path) {
                "Runtime libraries changed during this process. Restart Downly to apply the update."
            }
            check(youtubeDlDirectory == null || youtubeDlDirectory == path) {
                "Runtime libraries changed during this process. Restart Downly to apply the update."
            }

            if (ffmpegDirectory == null) {
                com.sipun.ffmpeg.FFmpeg.setRuntimeArchiveDirectory(directory)
                ffmpegDirectory = path
            }
            if (aria2cDirectory == null) {
                com.sipun.aria2c.Aria2c.setRuntimeArchiveDirectory(directory)
                aria2cDirectory = path
            }
            if (youtubeDlDirectory == null) {
                YoutubeDL.setRuntimeArchiveDirectory(directory)
                youtubeDlDirectory = path
            }
        }
    }
}

class DownlyViewModel : ViewModel() {
    companion object {
        private val cancelledIds = ConcurrentHashMap.newKeySet<String>()
        private val pausedIds = ConcurrentHashMap.newKeySet<String>()
        private val activeTorrentProcesses = ConcurrentHashMap<String, Process>()
        private val runtimeInitLock = ReentrantLock()
        @Volatile
        private var runtimeInitialized = false
    }

    private val worker = Executors.newSingleThreadExecutor()
    private val fetchExecutor = Executors.newFixedThreadPool(4)
    private val quickWorker = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())
    private val persistenceWorker = Executors.newSingleThreadExecutor()
    @Volatile
    private var lastHistoryPersistAt = 0L
    @Volatile
    private var latestFetchToken = 0L
    @Volatile
    private var workerDownloadId: String? = null
    private var isWorkerInstance = false
    private val _state = MutableStateFlow(ScreenState())
    val state: StateFlow<ScreenState> = _state.asStateFlow()
    private var appContext: Context? = null
    private var unregisterWorkerListener: (() -> Unit)? = null
    private var unregisterProgressListener: (() -> Unit)? = null
    private val initializationLock = ReentrantLock()
    @Volatile
    private var initializationInFlight = false
    @Volatile
    private var initializationComplete = false
    @Volatile
    private var historyLoaded = false
    @Volatile
    private var cleared = false
    private var connectivityManager: ConnectivityManager? = null
    private var networkCallback: ConnectivityManager.NetworkCallback? = null

    fun attach(
        context: Context,
        observeDownloadCompletion: Boolean = true,
        markActiveFailed: Boolean = true
    ) {
        if (appContext == null) {
            appContext = context.applicationContext
            isWorkerInstance = !observeDownloadCompletion
            if (observeDownloadCompletion) {
                unregisterWorkerListener = DownloadWorkManager.addCompletionListener { id ->
                    reloadRecordFromWorker(id)
                }
                unregisterProgressListener =
                    DownloadWorkManager.addProgressListener { notificationId, percent, detail ->
                        val id =
                            _state.value.history.firstOrNull { it.id.hashCode() == notificationId }?.id
                                ?: return@addProgressListener
                        setRecord(id) {
                            if (status in setOf(
                                    DownloadStatus.COMPLETE,
                                    DownloadStatus.FAILED,
                                    DownloadStatus.CANCELLED,
                                    DownloadStatus.PAUSED
                                )
                            ) return@setRecord this
                            val nextStatus = statusForWorkerProgress(percent, detail)
                            if (nextStatus == DownloadStatus.QUEUED) {
                                return@setRecord copy(status = DownloadStatus.QUEUED, detail = detail)
                            }
                            val isTorrent = com.sipun.downly.utils.isMagnetLink(url) ||
                                quality.startsWith("torrent:")
                            val nextProgress = if (isTorrent && percent >= 0) {
                                (percent / 100f).coerceIn(0f, 1f)
                            } else {
                                com.sipun.downly.utils.monotonicProgressFraction(
                                    progress,
                                    percent.toFloat()
                                )
                            }
                            val nextDetail = if (percent >= 0 || !detail.contains("Downloading…")) detail else this.detail
                            copy(
                                status = nextStatus,
                                progress = nextProgress,
                                detail = nextDetail
                            )
                        }
                    }
            }
            val settings =
                appContext!!.getSharedPreferences("downly-settings", Context.MODE_PRIVATE)
            val rawSavedTheme = settings.getString("theme_mode", "System") ?: "System"
            val migratedPureBlack = rawSavedTheme == "Pure Black"
            val savedTheme = if (migratedPureBlack) "Dark" else rawSavedTheme
            val pureBlack = settings.getBoolean("pure_black", migratedPureBlack)
            val liquidGlass = settings.getBoolean("liquid_glass", true)
            val dynamicColor = settings.getBoolean("dynamic_color", false)
            val accentColorHex = settings.getString("accent_color_hex", "#22C55E")
                ?.takeIf { it.matches(Regex("^#[0-9A-Fa-f]{6}$")) }
                ?.uppercase(Locale.ROOT)
                ?: "#22C55E"
            val downloadSettings = readDownloadSettings(settings)
            val mediaDefaults = readMediaDefaults(settings)
            val restoredHistory = filterCancelled(
                HistoryStore.readHistory(appContext!!, markActiveFailed = markActiveFailed)
            )
            val rawPrompt = HistoryStore.readDuplicatePrompt(appContext!!)
            val restoredDuplicatePrompt = duplicatePromptForHistory(restoredHistory, rawPrompt)
            if (restoredDuplicatePrompt == null && rawPrompt != null) {
                HistoryStore.clearDuplicatePrompt(appContext!!)
            }
            _state.value = _state.value.copy(
                themeMode = savedTheme,
                pureBlack = pureBlack,
                liquidGlass = liquidGlass,
                dynamicColor = dynamicColor,
                accentColorHex = accentColorHex,
                downloadSettings = downloadSettings,
                mediaDefaults = mediaDefaults,
                history = restoredHistory,
                duplicatePrompt = restoredDuplicatePrompt
            )
            historyLoaded = true
            connectivityManager =
                appContext!!.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
            val callback = object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) = updateConnectionType()
                override fun onLost(network: Network) = updateConnectionType()
                override fun onCapabilitiesChanged(
                    network: Network,
                    capabilities: NetworkCapabilities
                ) = updateConnectionType()
            }
            networkCallback = callback
            try {
                connectivityManager?.registerDefaultNetworkCallback(callback)
            } catch (_: Exception) {
            }
            updateConnectionType()
        }
        initialize()
    }

    fun setUrl(value: String) {
        latestFetchToken++
        mutate {
            copy(
                url = value,
                preview = null,
                busy = if (initialized) false else busy,
                message = ""
            )
        }
    }
    fun setMode(value: MediaMode) = mutate {
        val location = when (value) {
            MediaMode.VIDEO -> "Downloads/Downly/Videos"
            MediaMode.AUDIO -> "Downloads/Downly/Music"
            MediaMode.FILE -> {
                val ext = preview?.fileExtension.orEmpty()
                val catInfo = com.sipun.downly.utils.resolveFileCategory(
                    ext,
                    preview?.mimeType.orEmpty(),
                    MediaMode.FILE
                )
                catInfo.folderPath
            }
        }
        copy(mode = value, downloadLocation = location)
    }

    fun setQuality(value: String) = mutate { copy(quality = value) }
    fun setTab(value: Int) = mutate { copy(tab = value) }
    fun openUrlInHome(url: String) {
        mainHandler.post {
            _state.value = _state.value.copy(url = url, preview = null, tab = 0, message = "")
            fetchInfo()
        }
    }
    fun queueMediaFromBrowser(items: List<com.sipun.downly.browser.DetectedMedia>) {
        if (items.isEmpty()) return
        val context = appContext ?: return
        var added = 0
        var nextHistory = _state.value.history
        val queuedRecords = mutableListOf<DownloadRecord>()
        items.forEach { item ->
            val url = normalizeUrl(item.url)
            if (!isValidUrl(url)) return@forEach
            if (nextHistory.any {
                    it.url == url && it.status in setOf(DownloadStatus.QUEUED, DownloadStatus.DOWNLOADING)
                }
            ) return@forEach
            val mode = when (item.kind) {
                "Video", "Stream" -> MediaMode.VIDEO
                "Audio" -> MediaMode.AUDIO
                else -> MediaMode.FILE
            }
            val record = DownloadRecord(
                url = url,
                title = item.title,
                status = DownloadStatus.QUEUED,
                mode = mode,
                quality = if (mode == MediaMode.VIDEO) _state.value.recommendedQuality else "Best",
                totalBytes = item.sizeBytes
            )
            cancelledIds.remove(record.id)
            pausedIds.remove(record.id)
            nextHistory = enqueueDownloadRecord(nextHistory, record)
            queuedRecords += record
            added++
        }
        if (added == 0) {
            mutate { copy(tab = 1, message = "Selected links are already active.") }
            return
        }
        _state.value = _state.value.copy(
            history = nextHistory,
            tab = 1,
            message = if (added == 1) "Added to download queue" else "Added $added to download queue"
        )
        persistHistoryImmediately(context, nextHistory)
        queuedRecords.forEach { rec -> scheduleDownload(rec, rec.mode, rec.quality) }
    }
    fun setCustomFileName(value: String) = mutate { copy(customFileName = value) }
    fun setDownloadSettings(value: DownloadSettings) {
        mutate { copy(downloadSettings = value) }
        appContext?.getSharedPreferences("downly-settings", Context.MODE_PRIVATE)?.edit()
            ?.putString("video_format", value.videoFormat)
            ?.putString("video_codec", value.videoCodec)
            ?.putString("video_fps", value.videoFps)
            ?.putString("video_audio_codec", value.videoAudioCodec)
            ?.putString("video_quality", value.videoQuality)
            ?.putString("video_preset", value.videoPreset)
            ?.putBoolean("video_drop_subtitles", value.dropSubtitles)
            ?.putBoolean("video_subtitles", value.subtitles)
            ?.putBoolean("video_thumbnail", value.videoThumbnail)
            ?.putBoolean("video_metadata", value.videoMetadata)
            ?.putString("audio_format", value.audioFormat)
            ?.putString("audio_bitrate", value.audioBitrate)
            ?.putString("audio_sample_rate", value.audioSampleRate)
            ?.putString("audio_channels", value.audioChannels)
            ?.putBoolean("audio_normalize", value.normalizeAudio)
            ?.putBoolean("audio_thumbnail", value.audioThumbnail)
            ?.putBoolean("audio_metadata", value.audioMetadata)
            ?.putString("custom_thumb_source", value.customThumbnailSource)
            ?.putString("custom_thumb_url", value.customThumbnailUrl)
            ?.putString("custom_thumb_uri", value.customThumbnailUri)
            ?.putString("custom_meta_title", value.customMetadata.title)
            ?.putString("custom_meta_artist", value.customMetadata.artist)
            ?.putString("custom_meta_album", value.customMetadata.album)
            ?.putString("custom_meta_year", value.customMetadata.year)
            ?.putString("custom_meta_genre", value.customMetadata.genre)
            ?.putString("custom_meta_comment", value.customMetadata.comment)
            ?.putString("custom_meta_video_title", value.customMetadata.videoTitle)
            ?.putString("custom_meta_audio_title", value.customMetadata.audioTitle)
            ?.putString("custom_meta_subtitle_title", value.customMetadata.subtitleTitle)
            ?.apply()
    }

    private fun readDownloadSettings(p: android.content.SharedPreferences) = DownloadSettings(
        videoFormat = p.getString("video_format", "Auto") ?: "Auto",
        videoCodec = p.getString("video_codec", "Auto") ?: "Auto",
        videoFps = p.getString("video_fps", "Original") ?: "Original",
        videoAudioCodec = p.getString("video_audio_codec", "Original") ?: "Original",
        videoQuality = p.getString("video_quality", "Balanced (23)") ?: "Balanced (23)",
        videoPreset = p.getString("video_preset", "Fast") ?: "Fast",
        dropSubtitles = p.getBoolean("video_drop_subtitles", false),
        subtitles = p.getBoolean("video_subtitles", false),
        videoThumbnail = p.getBoolean("video_thumbnail", true),
        videoMetadata = p.getBoolean("video_metadata", true),
        audioFormat = p.getString("audio_format", "MP3") ?: "MP3",
        audioBitrate = p.getString("audio_bitrate", "320 kbps") ?: "320 kbps",
        audioSampleRate = p.getString("audio_sample_rate", "Original") ?: "Original",
        audioChannels = p.getString("audio_channels", "Original") ?: "Original",
        normalizeAudio = p.getBoolean("audio_normalize", false),
        audioThumbnail = p.getBoolean("audio_thumbnail", true),
        audioMetadata = p.getBoolean("audio_metadata", true),
        customThumbnailSource = p.getString("custom_thumb_source", "DEFAULT") ?: "DEFAULT",
        customThumbnailUrl = p.getString("custom_thumb_url", "") ?: "",
        customThumbnailUri = p.getString("custom_thumb_uri", "") ?: "",
        customMetadata = com.sipun.downly.data.CustomMediaMetadata(
            title = p.getString("custom_meta_title", "") ?: "",
            artist = p.getString("custom_meta_artist", "") ?: "",
            album = p.getString("custom_meta_album", "") ?: "",
            year = p.getString("custom_meta_year", "") ?: "",
            genre = p.getString("custom_meta_genre", "") ?: "",
            comment = p.getString("custom_meta_comment", "") ?: "",
            videoTitle = p.getString("custom_meta_video_title", "") ?: "",
            audioTitle = p.getString("custom_meta_audio_title", "") ?: "",
            subtitleTitle = p.getString("custom_meta_subtitle_title", "") ?: ""
        )
    )

    fun setMediaDefaults(value: MediaDefaults) {
        mutate { copy(mediaDefaults = value) }
        appContext?.getSharedPreferences("downly-settings", Context.MODE_PRIVATE)?.edit()
            ?.putString("def_video_format", value.videoFormat)
            ?.putString("def_video_codec", value.videoCodec)
            ?.putString("def_video_fps", value.videoFps)
            ?.putString("def_video_audio_codec", value.videoAudioCodec)
            ?.putString("def_audio_format", value.audioFormat)
            ?.putString("def_audio_bitrate", value.audioBitrate)
            ?.putString("def_normalize_audio", value.normalizeAudio)
            ?.putString("def_embed_thumbnail", value.embedThumbnail)
            ?.putString("def_embed_metadata", value.embedMetadata)
            ?.apply()
    }

    fun resetMediaDefaults() = setMediaDefaults(MediaDefaults())

    private fun readMediaDefaults(p: android.content.SharedPreferences) = MediaDefaults(
        videoFormat = p.getString("def_video_format", "ASK") ?: "ASK",
        videoCodec = p.getString("def_video_codec", "ASK") ?: "ASK",
        videoFps = p.getString("def_video_fps", "ASK") ?: "ASK",
        videoAudioCodec = p.getString("def_video_audio_codec", "ASK") ?: "ASK",
        audioFormat = p.getString("def_audio_format", "ASK") ?: "ASK",
        audioBitrate = p.getString("def_audio_bitrate", "ASK") ?: "ASK",
        normalizeAudio = p.getString("def_normalize_audio", "ASK") ?: "ASK",
        embedThumbnail = p.getString("def_embed_thumbnail", "ASK") ?: "ASK",
        embedMetadata = p.getString("def_embed_metadata", "ASK") ?: "ASK"
    )

    fun setTorrentSequential(value: Boolean) = mutate { copy(torrentSequential = value) }
    fun setTorrentSeed(value: Boolean) = mutate { copy(torrentSeed = value) }
    fun toggleTorrentFile(index: Int) = mutate {
        val next = if (selectedTorrentFileIndices.contains(index)) {
            selectedTorrentFileIndices - index
        } else {
            selectedTorrentFileIndices + index
        }
        copy(selectedTorrentFileIndices = next)
    }
    fun setAllTorrentFilesSelected(selected: Boolean) = mutate {
        val next = if (selected) preview?.torrentFiles?.map { it.index }?.toSet().orEmpty() else emptySet()
        copy(selectedTorrentFileIndices = next)
    }
    fun setTorrentFilesSelected(indices: Set<Int>, selected: Boolean) = mutate {
        val next = if (selected) selectedTorrentFileIndices + indices else selectedTorrentFileIndices - indices
        copy(selectedTorrentFileIndices = next)
    }

    fun setAdvancedExpanded(value: Boolean) = mutate { copy(advancedExpanded = value) }
    fun setQualityDropdownExpanded(value: Boolean) =
        mutate { copy(qualityDropdownExpanded = value) }

    fun setHistorySearchQuery(value: String) = mutate { copy(historySearchQuery = value) }
    fun setIsSearchActive(value: Boolean) = mutate { copy(isSearchActive = value) }

    fun setThemeMode(value: String) {
        val normalized = if (value == "Pure Black") "Dark" else value
        mutate { copy(themeMode = normalized) }
        appContext?.getSharedPreferences("downly-settings", Context.MODE_PRIVATE)
            ?.edit()
            ?.putString("theme_mode", normalized)
            ?.putBoolean("pure_black", _state.value.pureBlack)
            ?.putBoolean("dynamic_color", _state.value.dynamicColor)
            ?.putString("accent_color_hex", _state.value.accentColorHex)
            ?.apply()
    }

    fun setPureBlack(value: Boolean) {
        mutate { copy(pureBlack = value) }
        appContext?.getSharedPreferences("downly-settings", Context.MODE_PRIVATE)
            ?.edit()?.putBoolean("pure_black", value)?.apply()
    }

    fun setLiquidGlass(value: Boolean) {
        mutate { copy(liquidGlass = value) }
        appContext?.getSharedPreferences("downly-settings", Context.MODE_PRIVATE)
            ?.edit()?.putBoolean("liquid_glass", value)?.apply()
    }

    fun setDynamicColor(value: Boolean) {
        mutate { copy(dynamicColor = value) }
        appContext?.getSharedPreferences("downly-settings", Context.MODE_PRIVATE)
            ?.edit()?.putBoolean("dynamic_color", value)?.apply()
    }

    fun setAccentColorHex(value: String) {
        val normalized = value.trim().uppercase(Locale.ROOT).let {
            if (it.matches(Regex("^#[0-9A-F]{6}$"))) it else "#22C55E"
        }
        mutate { copy(accentColorHex = normalized) }
        appContext?.getSharedPreferences("downly-settings", Context.MODE_PRIVATE)
            ?.edit()?.putString("accent_color_hex", normalized)?.apply()
    }

    fun initialize() {
        initializationLock.withLock {
            if (initializationComplete || initializationInFlight || _state.value.initialized) return
            initializationInFlight = true
        }
        mutate { copy(busy = true, libraryProgress = null, message = "Preparing Libraries…") }
        worker.execute {
            val context = appContext
            if (context == null) {
                initializationLock.withLock { initializationInFlight = false }
                return@execute
            }
            try {
                runtimeInitLock.withLock {
                    val baseDir = File(context.noBackupFilesDir, "youtubedl-android")
                    val packagesDir = File(baseDir, "packages")
                    val alreadyReady = runtimeInitialized &&
                        File(packagesDir, "python/usr/lib").isDirectory &&
                        File(packagesDir, "ffmpeg/usr/lib").isDirectory &&
                        File(packagesDir, "aria2c/usr/lib").isDirectory
                    if (!alreadyReady) {
                        mutate { copy(message = "Downloading Libraries archive…", libraryProgress = null) }
                        val runtimeDir = RuntimeBundleInstaller.ensureInstalled(context) { progress ->
                            mutate { copy(libraryProgress = progress) }
                        }
                        RuntimeLibraryDirectoryConfiguration.configure(runtimeDir)

                        installRuntimeArchiveIfNeeded(
                            context = context,
                            archive = File(runtimeDir, "libpython.zip.so"),
                            targetDir = File(packagesDir, "python"),
                            prefsKey = "pythonLibVersion",
                            isInstalledValid = { dir ->
                                File(dir, "usr/lib").listFiles()?.any {
                                    it.isDirectory && it.name.matches(Regex("python3\\.\\d+")) &&
                                        File(it, "encodings/__init__.py").isFile
                                } == true
                            },
                            invalidMessage = "Python runtime archive is missing its standard library"
                        )
                        installRuntimeArchiveIfNeeded(
                            context = context,
                            archive = File(runtimeDir, "libffmpeg.zip.so"),
                            targetDir = File(packagesDir, "ffmpeg"),
                            prefsKey = "ffmpegLibVersion",
                            isInstalledValid = { dir ->
                                File(dir, "usr/lib").let { it.isDirectory && it.list()?.isEmpty() == false }
                            },
                            invalidMessage = "FFmpeg archive contains no runtime libraries"
                        )
                        installRuntimeArchiveIfNeeded(
                            context = context,
                            archive = File(runtimeDir, "libaria2c.zip.so"),
                            targetDir = File(packagesDir, "aria2c"),
                            prefsKey = "aria2cLibVersion",
                            isInstalledValid = { dir ->
                                File(dir, "usr/lib").let { it.isDirectory && it.list()?.isEmpty() == false }
                            },
                            invalidMessage = "aria2 archive contains no runtime libraries"
                        )

                        com.sipun.ffmpeg.FFmpeg.init(context)
                        try {
                            com.sipun.aria2c.Aria2c.init(context)
                        } catch (_: Exception) {
                        }
                        YoutubeDL.init(context)
                        runtimeInitialized = true
                    }
                }
                initializationLock.withLock {
                    initializationComplete = true
                    initializationInFlight = false
                }
                mutate {
                    copy(
                        initialized = true,
                        busy = false,
                        libraryProgress = 1f,
                        message = "Downloader ready"
                    )
                }
            } catch (error: Exception) {
                initializationLock.withLock {
                    initializationInFlight = false
                    initializationComplete = false
                }
                mutate {
                    copy(
                        initialized = false,
                        busy = false,
                        libraryProgress = null,
                        message = friendlyError(error)
                    )
                }
            }
        }
    }

    fun fetchInfo() {
        val current = _state.value
        val rawUrl = current.url.trim()
        val url = com.sipun.downly.utils.normalizeUrl(rawUrl)
        if (!isValidUrl(url)) {
            mutate { copy(message = "Paste a valid http/https URL or magnet link.") }
            return
        }
        mutate { copy(url = url) }
        if (!current.initialized) {
            initialize()
            mutate { copy(message = "Downloader is starting. Please tap Fetch info again shortly.") }
            return
        }
        val fetchToken = ++latestFetchToken
        if (com.sipun.downly.utils.isMagnetLink(url)) {
            val torrentName = com.sipun.downly.utils.parseMagnetDisplayName(url)
            val preview = MediaPreview(
                title = torrentName,
                url = url,
                isDirectFile = true,
                fileExtension = "torrent",
                directFileName = torrentName,
                fileCategory = "Torrents",
                sourceHost = "Magnet",
                resumable = true
            )
            mutate {
                copy(
                    busy = false,
                    preview = preview,
                    mode = MediaMode.FILE,
                    customFileName = torrentName,
                    downloadLocation = "Downloads/Downly/Torrents",
                    selectedTorrentFileIndices = emptySet(),
                    message = "Finding files…"
                )
            }
            appContext?.let { ctx ->
                fetchExecutor.execute {
                    val meta = com.sipun.downly.utils.fetchTorrentMetadata(
                        context = ctx,
                        magnet = url,
                        onPeersUpdate = { seeds, peers ->
                            if (fetchToken == latestFetchToken && _state.value.preview?.url == url) {
                                mutate {
                                    copy(
                                        preview = this.preview?.copy(
                                            torrentSeeds = seeds,
                                            torrentPeers = peers
                                        )
                                    )
                                }
                            }
                        }
                    )
                    if (fetchToken != latestFetchToken || _state.value.preview?.url != url) return@execute
                    if (meta.files.isNotEmpty()) {
                        val totalBytes = meta.files.sumOf { it.sizeBytes }.takeIf { it > 0L }
                        mutate {
                            copy(
                                preview = this.preview?.copy(
                                    torrentFiles = meta.files,
                                    fileSize = totalBytes,
                                    torrentSeeds = meta.seeds ?: this.preview.torrentSeeds,
                                    torrentPeers = meta.peers ?: this.preview.torrentPeers
                                ),
                                selectedTorrentFileIndices = meta.files.map { it.index }.toSet(),
                                message = "Magnet ready"
                            )
                        }
                    } else {
                        mutate {
                            copy(
                                preview = this.preview?.copy(
                                    torrentSeeds = meta.seeds ?: this.preview.torrentSeeds,
                                    torrentPeers = meta.peers ?: this.preview.torrentPeers
                                ),
                                message = "Magnet ready"
                            )
                        }
                    }
                }
            }
            return
        }
        mutate {
            copy(
                busy = true,
                message = "Analyzing link and getting download options…",
                preview = null
            )
        }
        fetchExecutor.execute {
            try {
                val directProbe = com.sipun.downly.utils.probeDirectFile(url)
                if (fetchToken != latestFetchToken) return@execute
                if (directProbe != null) {
                    val preview = directProbe.toPreview(url)
                    mutate {
                        if (fetchToken != latestFetchToken) return@mutate this
                        copy(
                            busy = false,
                            preview = preview,
                            mode = MediaMode.FILE,
                            customFileName = directProbe.fileName,
                            downloadLocation = directProbe.folderPath,
                            message = "Direct file link ready"
                        )
                    }
                    return@execute
                }

                val info: VideoInfo = YoutubeDL.getInfo(url)
                if (fetchToken != latestFetchToken) return@execute
                val mediaOptions = buildMediaOptions(info.formats.orEmpty(), info.duration)
                val preview = MediaPreview(
                    title = info.title?.takeIf { it.isNotBlank() } ?: url,
                    uploader = info.uploader.orEmpty(),
                    duration = formatDuration(info.duration),
                    url = info.webpageUrl ?: url,
                    thumbnailUrl = info.thumbnail?.takeIf {
                        it.startsWith("https://") || it.startsWith(
                            "http://"
                        )
                    },
                    durationSeconds = info.duration,
                    qualityOptions = mediaOptions.qualityOptions,
                    audioOptions = mediaOptions.audioOptions,
                    isDirectFile = false
                )
                val nextMode = if (current.mode == MediaMode.FILE) MediaMode.VIDEO else current.mode
                val location =
                    if (nextMode == MediaMode.AUDIO) "Downloads/Downly/Music" else "Downloads/Downly/Videos"
                mutate {
                    if (fetchToken != latestFetchToken) return@mutate this
                    copy(
                        busy = false,
                        preview = preview,
                        mode = nextMode,
                        downloadLocation = location,
                        recommendedQuality = recommendQuality(
                            preview.qualityOptions,
                            connectionType
                        ),
                        message = "Media details ready"
                    )
                }
            } catch (error: Exception) {
                if (fetchToken != latestFetchToken) return@execute
                val fallbackProbe = com.sipun.downly.utils.probeDirectFile(url)
                if (fetchToken != latestFetchToken) return@execute
                if (fallbackProbe != null) {
                    val preview = fallbackProbe.toPreview(url)
                    mutate {
                        if (fetchToken != latestFetchToken) return@mutate this
                        copy(
                            busy = false,
                            preview = preview,
                            mode = MediaMode.FILE,
                            customFileName = fallbackProbe.fileName,
                            downloadLocation = fallbackProbe.folderPath,
                            message = "Direct file link ready"
                        )
                    }
                } else {
                    mutate {
                        if (fetchToken != latestFetchToken) return@mutate this
                        copy(busy = false, message = friendlyError(error))
                    }
                }
            }
        }
    }

    fun startBestDownload() {
        val current = _state.value
        if (current.preview?.isDirectFile == true) {
            startDownload()
            return
        }
        val selectedQuality = when (current.mode) {
            MediaMode.VIDEO -> current.preview?.qualityOptions
                ?.maxByOrNull { it.height }
                ?.let { "video:${it.formatSelector}" }
                ?: current.recommendedQuality

            MediaMode.AUDIO -> current.preview?.audioOptions
                ?.let { recommendAudioOption(it) }
                ?.let { "audio:${it.formatId}" }

            MediaMode.FILE -> "Best"
        }
        startDownload(selectedQuality)
    }

    fun startDownload(qualityOverride: String? = null) {
        val current = _state.value
        val url = normalizeUrl(current.url)
        if (!isValidUrl(url)) {
            mutate { copy(message = "Paste a valid http/https URL first.") }
            return
        }
        if (!current.initialized) {
            initialize()
            mutate { copy(message = "Downloader is starting. Retry in a moment.") }
            return
        }
        if (current.history.any {
                it.url == url && it.status in setOf(
                    DownloadStatus.QUEUED,
                    DownloadStatus.DOWNLOADING
                )
            }) {
            mutate { copy(message = "This link is already active.") }
            return
        }
        val customMetaTitle = current.downloadSettings.customMetadata.title.trim()
        val selectedTitle = if (customMetaTitle.isNotBlank()) {
            customMetaTitle
        } else if (current.preview?.isDirectFile == true) {
            current.customFileName.ifBlank { current.preview.title }
        } else {
            current.preview?.title ?: Uri.parse(url).host.orEmpty()
        }
        val thumbEnabled = if (current.mode == MediaMode.AUDIO) current.downloadSettings.audioThumbnail else current.downloadSettings.videoThumbnail
        val customThumb = if (thumbEnabled) {
            when (current.downloadSettings.customThumbnailSource) {
                "URL" -> current.downloadSettings.customThumbnailUrl.trim().takeIf { it.isNotBlank() }
                "FILE" -> current.downloadSettings.customThumbnailUri.trim().takeIf { it.isNotBlank() }?.let { raw ->
                    if (raw.startsWith("/")) "file://$raw" else raw
                }
                else -> null
            }
        } else null
        val selectedQuality = if (com.sipun.downly.utils.isMagnetLink(url) &&
            current.preview?.torrentFiles?.isNotEmpty() == true &&
            current.selectedTorrentFileIndices.isNotEmpty()
        ) {
            "torrent:" + current.selectedTorrentFileIndices.sorted().joinToString(",")
        } else {
            qualityOverride
                ?: if (current.mode == MediaMode.VIDEO && current.quality == "Smart") current.recommendedQuality else current.quality
        }
        val knownTotalBytes = when {
            com.sipun.downly.utils.isMagnetLink(url) &&
                current.preview?.torrentFiles?.isNotEmpty() == true &&
                current.selectedTorrentFileIndices.isNotEmpty() ->
                current.preview.torrentFiles
                    .filter { current.selectedTorrentFileIndices.contains(it.index) }
                    .sumOf { it.sizeBytes }
            current.preview?.isDirectFile == true -> current.preview.fileSize
            current.mode == MediaMode.AUDIO -> {
                val audioId = selectedQuality.removePrefix("audio:")
                current.preview?.audioOptions?.firstOrNull { it.formatId == audioId }?.estimatedBytes
            }
            current.mode == MediaMode.VIDEO -> {
                val maxHeight = Regex("""height\s*<=\s*(\d+)""").find(selectedQuality)?.groupValues?.get(1)?.toIntOrNull()
                    ?: selectedQuality.removeSuffix("p").toIntOrNull()
                current.preview?.qualityOptions?.firstOrNull { it.height == maxHeight }?.estimatedBytes
            }
            else -> null
        }
        val record = DownloadRecord(
            url = url,
            title = selectedTitle,
            status = DownloadStatus.QUEUED,
            mode = current.mode,
            quality = selectedQuality,
            totalBytes = knownTotalBytes?.takeIf { it > 0L },
            thumbnailUrl = customThumb ?: current.preview?.thumbnailUrl
        )
        queueDownloadRecord(record)
        scheduleDownload(record, current.mode, selectedQuality)
    }

    private fun queueDownloadRecord(record: DownloadRecord) {
        cancelledIds.remove(record.id)
        pausedIds.remove(record.id)
        val context = appContext ?: return
        val queue = {
            val current = _state.value
            val next = current.copy(
                history = enqueueDownloadRecord(current.history, record),
                url = "",
                preview = null,
                tab = 1,
                message = "Added to download queue"
            )
            _state.value = next
            persistHistoryImmediately(context, next.history)
        }
        if (Looper.myLooper() == Looper.getMainLooper()) {
            queue()
        } else {
            val queued = java.util.concurrent.CountDownLatch(1)
            mainHandler.post {
                queue()
                queued.countDown()
            }
            queued.await()
        }
    }

    private fun removeDownloadRecord(id: String) {
        cancelledIds.add(id)
        pausedIds.remove(id)
        val context = appContext ?: return
        val remove = {
            val current = _state.value
            val nextHistory = current.history.filterNot { it.id == id }
            val currentPrompt = current.duplicatePrompt
            val shouldClearPrompt =
                currentPrompt != null && (currentPrompt.recordId == id || nextHistory.none { it.id == currentPrompt.recordId })
            val nextPrompt = if (shouldClearPrompt) null else currentPrompt

            val next = current.copy(
                history = nextHistory,
                duplicatePrompt = nextPrompt,
                message = "Download cancelled"
            )
            _state.value = next
            if (shouldClearPrompt) HistoryStore.clearDuplicatePrompt(context)
            persistHistoryImmediately(context, next.history)
        }
        if (Looper.myLooper() == Looper.getMainLooper()) {
            remove()
        } else {
            val removed = java.util.concurrent.CountDownLatch(1)
            mainHandler.post {
                remove()
                removed.countDown()
            }
            removed.await()
        }
    }

    private fun scheduleDownload(record: DownloadRecord, mode: MediaMode, quality: String) {
        appContext?.let { context ->
            DownloadWorkManager.enqueue(context, record.copy(mode = mode, quality = quality))
        }
    }

    private fun installRuntimeArchiveIfNeeded(
        context: Context,
        archive: File,
        targetDir: File,
        prefsKey: String,
        isInstalledValid: (File) -> Boolean,
        invalidMessage: String
    ) {
        if (!archive.isFile) return
        val version = com.sipun.youtubedl_common.utils.RuntimeArchiveUtils.sha256(archive)
        if (isInstalledValid(targetDir) &&
            version == com.sipun.youtubedl_common.SharedPrefsHelper[context, prefsKey]
        ) return
        com.sipun.youtubedl_common.utils.RuntimeArchiveUtils.installArchive(
            archive,
            targetDir
        ) { staged ->
            if (!isInstalledValid(staged)) throw IOException(invalidMessage)
        }
        com.sipun.youtubedl_common.SharedPrefsHelper.update(context, prefsKey, version)
    }

    fun executeDownloadFromWorker(
        record: DownloadRecord,
        mode: MediaMode,
        quality: String
    ): DownloadStatus {
        workerDownloadId = record.id
        return executeDownload(
            record,
            mode,
            quality,
            com.sipun.downly.utils.resolveEffectiveSettings(
                _state.value.downloadSettings,
                _state.value.mediaDefaults
            )
        )
    }

    fun flushHistoryForWorker(id: String) {
        val latch = java.util.concurrent.CountDownLatch(1)
        mainHandler.post { latch.countDown() }
        latch.await()
        val context = appContext ?: return
        if (cancelledIds.contains(id)) {
            HistoryStore.removeRecordById(context, id)
            return
        }
        val workerRecord = filterCancelled(_state.value.history).firstOrNull { it.id == id }
        HistoryStore.mergeWorkerRecord(context, id, workerRecord)
    }

    private fun buildDownloadRequest(
        record: DownloadRecord,
        mode: MediaMode,
        quality: String,
        settings: DownloadSettings,
        folder: File,
        includeOptionalToggles: Boolean
    ): YoutubeDLRequest {
        val request = YoutubeDLRequest(record.url)
            .addOption("--newline")
            .addOption("--continue")

        if (mode == MediaMode.FILE) {
            val outputFileName = com.sipun.downly.utils.sanitizeFileName(
                record.title,
                "download-${System.currentTimeMillis()}"
            )
            val outputFile = File(folder, outputFileName)
            check(outputFile.canonicalPath.startsWith(folder.canonicalPath + File.separator)) {
                "Invalid download filename."
            }
            request.addOption("-o", outputFile.absolutePath)
        } else {
            request.addOption("-o", File(folder, "%(title).140B - %(id)s.%(ext)s").absolutePath)
                .addOption("--no-playlist")
            if (mode == MediaMode.AUDIO) {
                val audioFormatId =
                    quality.takeIf { it.startsWith("audio:") }?.removePrefix("audio:")
                val formatSpec =
                    if (!audioFormatId.isNullOrBlank()) "$audioFormatId/ba/b" else "ba/b"
                request.addOption("-f", formatSpec).addOption("-x")
                    .addOption("--audio-format", settings.audioFormat.lowercase())
                if (settings.audioFormat !in setOf("FLAC", "WAV")) {
                    settings.audioBitrate.removeSuffix(" kbps").toIntOrNull()?.let {
                        request.addOption("--audio-quality", it.toString() + "K")
                    }
                }
                val audioPostArgs = buildList {
                    settings.audioSampleRate.removeSuffix(" kHz").toDoubleOrNull()
                        ?.let { add("-ar " + (it * 1000).toInt()) }
                    when (settings.audioChannels) {
                        "Mono" -> add("-ac 1")
                        "Stereo" -> add("-ac 2")
                    }
                    if (includeOptionalToggles && settings.normalizeAudio) add("-af loudnorm")
                }
                if (audioPostArgs.isNotEmpty()) request.addOption(
                    "--postprocessor-args",
                    "ExtractAudio+ffmpeg_o:" + audioPostArgs.joinToString(" ")
                )
                if (includeOptionalToggles && settings.audioThumbnail && !com.sipun.downly.utils.hasCustomThumbnail(settings, MediaMode.AUDIO)) {
                    request.addOption("--embed-thumbnail").addOption("--convert-thumbnails", "jpg")
                }
                if (includeOptionalToggles && settings.audioMetadata) request.addOption("--embed-metadata")
            } else {
                val explicitSelector =
                    quality.takeIf { it.startsWith("video:") }?.removePrefix("video:")
                val maxHeight = quality.removeSuffix("p").toIntOrNull()
                val format = explicitSelector?.takeIf { it.isNotBlank() }
                    ?: if (maxHeight != null) "bv*[height<=$maxHeight]+ba/b[height<=$maxHeight]/bv*+ba/b" else "bv*+ba/b"
                request.addOption("-f", format)
                val sort = buildList {
                    add("res")
                    if (settings.videoFps != "Original") add(
                        "fps:" + settings.videoFps.removeSuffix(
                            " fps"
                        )
                    )
                    when (settings.videoCodec) {
                        "H.264" -> add("vcodec:h264")
                        "H.265" -> add("vcodec:hevc")
                        "AV1" -> add("vcodec:av01")
                    }
                    when (settings.videoAudioCodec) {
                        "AAC" -> add("acodec:aac")
                        "Opus" -> add("acodec:opus")
                    }
                }
                request.addOption("-S", sort.joinToString(","))
                if (settings.videoFormat != "Auto") request.addOption(
                    "--merge-output-format",
                    settings.videoFormat.lowercase()
                )
                if (includeOptionalToggles && settings.subtitles) {
                    request.addOption("--write-subs").addOption("--write-auto-subs")
                        .addOption("--sub-langs", "all")
                }
                if (includeOptionalToggles && settings.videoThumbnail && !com.sipun.downly.utils.hasCustomThumbnail(settings, MediaMode.VIDEO)) {
                    request.addOption("--embed-thumbnail").addOption("--convert-thumbnails", "jpg")
                }
                if (includeOptionalToggles && settings.videoMetadata) request.addOption("--embed-metadata")
            }
        }
        return request
    }

    private fun executeTorrentDownload(record: DownloadRecord): DownloadStatus {
        val context = appContext ?: return DownloadStatus.FAILED
        val notifId = record.id.hashCode()
        val safeName = com.sipun.downly.utils.sanitizeFileName(record.title, "torrent")
        val targetDir = File(
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
            "Downly/Torrents/$safeName"
        )
        val stageRoot = File(context.getExternalFilesDir(null) ?: context.filesDir, "Downly")
        val stageDir = File(stageRoot, "torrent-${record.id}")
        if (!stageDir.exists()) stageDir.mkdirs()
        val dhtFile = File(context.cacheDir, "dht.dat")
        val selectedIndices = record.quality
            .takeIf { it.startsWith("torrent:") }
            ?.removePrefix("torrent:")
            ?.split(",")
            ?.mapNotNull { it.trim().toIntOrNull() }
            ?.toSet()
            .orEmpty()
        val args = com.sipun.downly.utils.buildAria2cArgs(
            source = record.url,
            outputDir = stageDir.absolutePath,
            dhtFilePath = dhtFile.absolutePath,
            seedAfterComplete = _state.value.torrentSeed,
            sequential = _state.value.torrentSequential,
            selectedFileIndices = selectedIndices
        )
        setRecord(record.id) {
            copy(status = DownloadStatus.DOWNLOADING, detail = "Finding torrent info…")
        }
        DownloadNotificationHelper.showProgress(context, notifId, record.title, 0, "Finding torrent info…", record.id)
        var lastUiUpdateAt = 0L
        val exitCode = try {
            com.sipun.downly.utils.runAria2c(
                context = context,
                args = args,
                onProcessStarted = { activeTorrentProcesses[record.id] = it },
                onLine = { line ->
                    if (cancelledIds.contains(record.id) || pausedIds.contains(record.id)) return@runAria2c
                    val p = com.sipun.downly.utils.parseAria2cProgress(line) ?: return@runAria2c
                    val totalBytesFromLine = com.sipun.downly.utils.parseAria2cSizeToBytes(p.total) ?: 0L
                    val isMetadataProgress = p.eta.isBlank() && p.speed.isBlank() && totalBytesFromLine in 1L..2_097_151L
                    if (isMetadataProgress) {
                        val nowMeta = System.currentTimeMillis()
                        if (nowMeta - lastUiUpdateAt >= 500L) {
                            lastUiUpdateAt = nowMeta
                            val metaDetail = "Finding torrent info…"
                            DownloadNotificationHelper.showProgress(context, notifId, record.title, 0, metaDetail, record.id)
                            setRecord(record.id) {
                                copy(status = DownloadStatus.DOWNLOADING, progress = 0f, detail = metaDetail)
                            }
                        }
                        return@runAria2c
                    }
                    val expectedTotal = record.totalBytes?.takeIf { it > 0L }
                        ?: totalBytesFromLine.takeIf { it > 0L }
                    val downloadedBytes = com.sipun.downly.utils.parseAria2cSizeToBytes(p.downloaded)
                    val computedFraction = when {
                        downloadedBytes != null && expectedTotal != null && expectedTotal > 0L ->
                            (downloadedBytes.toDouble() / expectedTotal.toDouble()).toFloat()
                        else -> p.percent / 100f
                    }
                    val fraction = if (p.eta.isNotBlank()) {
                        computedFraction.coerceIn(0f, 0.99f)
                    } else {
                        computedFraction.coerceIn(0f, 1f)
                    }
                    val now = System.currentTimeMillis()
                    if (fraction < 1f && now - lastUiUpdateAt < 250L) return@runAria2c
                    lastUiUpdateAt = now
                    val detail = com.sipun.downly.utils.formatTorrentDetail(
                        p.copy(percent = (fraction * 100f).coerceIn(0f, 100f))
                    )
                    val pct = (fraction * 100f).toInt().coerceIn(0, 100)
                    DownloadNotificationHelper.showProgress(context, notifId, record.title, pct, detail, record.id)
                    setRecord(record.id) {
                        copy(status = DownloadStatus.DOWNLOADING, progress = fraction, detail = detail)
                    }
                }
            )
        } finally {
            activeTorrentProcesses.remove(record.id)
        }
        return when {
            cancelledIds.contains(record.id) -> DownloadStatus.CANCELLED
            pausedIds.contains(record.id) -> DownloadStatus.PAUSED
            exitCode == 0 -> {
                if (selectedIndices.isNotEmpty()) {
                    val savedTorrent = stageDir.listFiles()?.firstOrNull {
                        it.extension.equals("torrent", ignoreCase = true)
                    }
                    if (savedTorrent != null) {
                        val allFiles = com.sipun.downly.utils.showFilesFromTorrent(context, savedTorrent)
                        val keepNames = allFiles
                            .filter { selectedIndices.contains(it.index) }
                            .map { it.name }
                            .toSet()
                        if (keepNames.isNotEmpty()) {
                            stageDir.walkTopDown().forEach { f ->
                                if (f.isFile && !f.extension.equals("torrent", ignoreCase = true) && f.name !in keepNames) {
                                    f.delete()
                                }
                            }
                        }
                    }
                }
                stageDir.walkTopDown()
                    .filter { it.isFile && it.extension.equals("torrent", ignoreCase = true) }
                    .forEach { it.delete() }
                stageDir.walkBottomUp().forEach { dir ->
                    if (dir.isDirectory && dir != stageDir && dir.list().isNullOrEmpty()) {
                        dir.delete()
                    }
                }
                val effective = com.sipun.downly.utils.resolveEffectiveSettings(
                    _state.value.downloadSettings,
                    _state.value.mediaDefaults
                )
                val wantsThumb = com.sipun.downly.utils.hasCustomThumbnail(effective, MediaMode.VIDEO)
                val wantsMeta = effective.videoMetadata || effective.customMetadata.hasAnyValue()
                val videoExts = setOf("mp4", "mkv", "webm", "mov", "m4v", "avi")
                val stagedMediaFiles = stageDir.walkTopDown()
                    .filter { it.isFile && it.extension.lowercase(Locale.ROOT) in videoExts }
                    .toList()
                if ((wantsThumb || wantsMeta) && stagedMediaFiles.isNotEmpty()) {
                    val thumbFile = if (wantsThumb) {
                        com.sipun.downly.utils.prepareThumbnailJpg(context, effective, stageDir)
                    } else null
                    val copySettings = effective.copy(
                        videoFormat = "Auto",
                        videoCodec = "Auto",
                        videoFps = "Original",
                        videoAudioCodec = "Original",
                        dropSubtitles = false,
                        normalizeAudio = false
                    )
                    stagedMediaFiles.forEachIndexed { idx, file ->
                        setRecord(record.id) {
                            copy(detail = "Updating tags/thumb (${idx + 1}/${stagedMediaFiles.size})…")
                        }
                        val inputExt = file.extension.lowercase(Locale.ROOT)
                        val targetExt = if (inputExt == "webm" && wantsThumb) "mkv" else inputExt
                        val tmpOut = File(file.parentFile, "${file.nameWithoutExtension}_meta.$targetExt")
                        val attachCount = if (targetExt == "mkv" && thumbFile != null) {
                            com.sipun.downly.utils.countAttachmentStreams(context, file.absolutePath)
                        } else 0
                        val ffArgs = com.sipun.downly.utils.buildFfmpegArgs(
                            inputPath = file.absolutePath,
                            outputPath = tmpOut.absolutePath,
                            thumbnailPath = thumbFile?.absolutePath,
                            mode = MediaMode.VIDEO,
                            settings = copySettings,
                            existingAttachmentCount = attachCount
                        )
                        val ok = com.sipun.downly.utils.runFfmpeg(context, ffArgs)
                        if (ok && tmpOut.isFile && tmpOut.length() > 0L) {
                            val finalOut = File(file.parentFile, "${file.nameWithoutExtension}.$targetExt")
                            if (file.absolutePath != finalOut.absolutePath) file.delete()
                            if (finalOut.exists()) finalOut.delete()
                            tmpOut.renameTo(finalOut)
                        } else {
                            tmpOut.delete()
                        }
                    }
                    thumbFile?.delete()
                }
                val torrentsRoot = File(
                    Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                    "Downly/Torrents"
                )
                val finalStagedFiles = stageDir.walkTopDown().filter { it.isFile }.toList()
                val isSingleFile = finalStagedFiles.size == 1
                val publishedPaths = mutableListOf<String>()
                var anyCopyFailed = false
                if (isSingleFile) {
                    if (!torrentsRoot.exists()) torrentsRoot.mkdirs()
                    val file = finalStagedFiles.first()
                    val dest = File(torrentsRoot, file.name)
                    if (dest.exists()) dest.delete()
                    val moved = runCatching { file.copyTo(dest, overwrite = true); file.delete(); true }.getOrDefault(false)
                    if (moved) publishedPaths += dest.absolutePath else anyCopyFailed = true
                } else {
                    if (!targetDir.exists()) targetDir.mkdirs()
                    finalStagedFiles.forEach { file ->
                        val rel = file.relativeTo(stageDir).path
                        val dest = File(targetDir, rel)
                        dest.parentFile?.mkdirs()
                        if (dest.exists()) dest.delete()
                        val moved = runCatching { file.copyTo(dest, overwrite = true); file.delete(); true }.getOrDefault(false)
                        if (moved) publishedPaths += dest.absolutePath else anyCopyFailed = true
                    }
                }
                if (publishedPaths.isEmpty() || anyCopyFailed) {
                    val err = "Could not save torrent files to Downloads"
                    DownloadNotificationHelper.showFailed(context, notifId, record.title, err)
                    setRecord(record.id) { copy(status = DownloadStatus.FAILED, detail = err) }
                    return DownloadStatus.FAILED
                }
                val publishedRelPath = if (isSingleFile && publishedPaths.isNotEmpty()) {
                    "Download/Downly/Torrents/${File(publishedPaths.first()).name}"
                } else {
                    "Download/Downly/Torrents/$safeName"
                }
                stageDir.deleteRecursively()
                if (publishedPaths.isNotEmpty()) {
                    android.media.MediaScannerConnection.scanFile(
                        context,
                        publishedPaths.toTypedArray(),
                        null,
                        null
                    )
                }
                DownloadNotificationHelper.showComplete(context, notifId, record.title)
                setRecord(record.id) {
                    copy(
                        status = DownloadStatus.COMPLETE,
                        progress = 1f,
                        detail = "Download complete",
                        filePath = publishedRelPath
                    )
                }
                DownloadStatus.COMPLETE
            }
            else -> {
                val err = "Download failed (code $exitCode)"
                DownloadNotificationHelper.showFailed(context, notifId, record.title, err)
                setRecord(record.id) { copy(status = DownloadStatus.FAILED, detail = err) }
                DownloadStatus.FAILED
            }
        }
    }

    private fun executeDownload(
        record: DownloadRecord,
        mode: MediaMode,
        quality: String,
        settings: DownloadSettings
    ): DownloadStatus {
        if (cancelledIds.contains(record.id)) return DownloadStatus.CANCELLED
        if (com.sipun.downly.utils.isMagnetLink(record.url)) {
            return executeTorrentDownload(record)
        }
        try {
            setRecord(record.id) {
                copy(
                    status = DownloadStatus.DOWNLOADING,
                    detail = "Starting download…"
                )
            }
            val context = appContext ?: error("Application context is unavailable.")
            val root = File(context.getExternalFilesDir(null) ?: context.filesDir, "Downly")
            val folder = File(root, record.id)
            if (!folder.exists() && !folder.mkdirs()) error("Unable to create download folder.")
            if (cancelledIds.contains(record.id)) return DownloadStatus.CANCELLED
            val notifId = record.id.hashCode()
            DownloadNotificationHelper.showProgress(
                context,
                notifId,
                record.title,
                0,
                "Starting download…",
                record.id
            )
            var optionalSettingsSkipped = false
            fun executeRequest(request: YoutubeDLRequest) {
                var maxFraction = 0f
                var lastUiUpdateAt = 0L
                YoutubeDL.execute(request, record.id) { percent, eta, line ->
                    if (cancelledIds.contains(record.id)) return@execute
                    maxFraction = com.sipun.downly.utils.monotonicProgressFraction(maxFraction, percent)
                    val now = System.currentTimeMillis()
                    if (percent in 0f..99.9f && now - lastUiUpdateAt < 250L) return@execute
                    lastUiUpdateAt = now
                    val cleanedLine = com.sipun.downly.utils.cleanYtDlpLine(line)
                    val detailText = cleanedLine.take(150)
                        .ifBlank { if (eta > 0) "About ${eta}s left" else "Downloading…" }
                    val displayPercent = (maxFraction * 100f).toInt().coerceIn(0, 100)
                    DownloadNotificationHelper.showProgress(
                        context,
                        notifId,
                        record.title,
                        displayPercent,
                        detailText,
                        record.id
                    )
                    setRecord(record.id) {
                        copy(
                            status = DownloadStatus.DOWNLOADING,
                            progress = maxFraction,
                            detail = detailText
                        )
                    }
                }
            }

            val hasOptionalToggles = when (mode) {
                MediaMode.VIDEO -> settings.subtitles || settings.videoThumbnail || settings.videoMetadata
                MediaMode.AUDIO -> settings.normalizeAudio || settings.audioThumbnail || settings.audioMetadata
                MediaMode.FILE -> false
            }
            try {
                executeRequest(
                    buildDownloadRequest(
                        record,
                        mode,
                        quality,
                        settings,
                        folder,
                        includeOptionalToggles = true
                    )
                )
            } catch (error: Exception) {
                if (cancelledIds.contains(record.id)) return DownloadStatus.CANCELLED
                if (!hasOptionalToggles || error is YoutubeDL.CanceledException || pausedIds.contains(
                        record.id
                    )
                ) throw error
                executeRequest(
                    buildDownloadRequest(
                        record,
                        mode,
                        quality,
                        settings,
                        folder,
                        includeOptionalToggles = false
                    )
                )
                optionalSettingsSkipped = true
            }
            if (cancelledIds.contains(record.id)) return DownloadStatus.CANCELLED
            val completionDetail = if (optionalSettingsSkipped) {
                "Download complete · optional settings skipped after an error"
            } else {
                "Download complete"
            }
            val saved = folder.listFiles()?.filter { file ->
                val extension = file.extension.lowercase(Locale.ROOT)
                val isExpectedMedia = when (mode) {
                    MediaMode.VIDEO -> extension in setOf(
                        "mp4",
                        "mkv",
                        "webm",
                        "mov",
                        "avi",
                        "flv",
                        "wmv",
                        "3gp",
                        "m4v",
                        "ts"
                    )

                    MediaMode.AUDIO -> extension in setOf(
                        "mp3",
                        "m4a",
                        "aac",
                        "flac",
                        "wav",
                        "opus",
                        "ogg",
                        "wma",
                        "m4b"
                    )

                    MediaMode.FILE -> true
                }
                file.isFile && file.length() > 0L && isExpectedMedia &&
                        !file.name.endsWith(".part") && !file.name.endsWith(".ytdl") && !file.name.endsWith(
                    ".temp"
                )
            }?.maxByOrNull { it.lastModified() }
                ?: throw IOException("Download finished, but output file was not found.")
            val mediaId = extractMediaId(saved.name)
            val mediaIdentity = mediaId?.let { mediaIdentityKey(it, mode, quality) }
            val normalized =
                if (mode == MediaMode.FILE) saved.name else normalizeDownloadedFileName(
                    saved,
                    record.title,
                    mode,
                    quality
                )
            val rawOutputFile = if (normalized != saved.name) {
                val renamed = File(saved.parentFile, normalized)
                if (saved.renameTo(renamed)) renamed else saved
            } else saved
            var ffmpegFailed = false
            val outputFile = run {
                val inputExt = rawOutputFile.extension.lowercase(Locale.ROOT)
                val shouldRunFfmpeg = com.sipun.downly.utils.needsFfmpegPostProcess(
                    inputExt = inputExt,
                    mode = mode,
                    settings = settings,
                    isDirectFile = mode == MediaMode.FILE
                )
                val isMediaInput = inputExt in setOf(
                    "mp4", "mkv", "webm", "avi", "mov", "flv", "wmv", "3gp", "m4v", "ts",
                    "mp3", "m4a", "wav", "flac", "aac", "ogg", "opus", "wma", "m4b"
                )
                if (shouldRunFfmpeg && isMediaInput) {
                    setRecord(record.id) { copy(detail = "Processing with FFmpeg…") }
                    val rawTargetExt = com.sipun.downly.utils.targetOutputExtension(inputExt, mode, settings)
                    val targetExt = if (rawTargetExt == "webm" && com.sipun.downly.utils.hasCustomThumbnail(settings, mode)) {
                        "mkv"
                    } else {
                        rawTargetExt
                    }
                    val baseTitle = (if (mode == MediaMode.AUDIO) settings.audioMetadata else settings.videoMetadata)
                        .let { enabled -> if (enabled) settings.customMetadata.title.trim().takeIf { it.isNotBlank() } else null }
                        ?.let { com.sipun.downly.utils.sanitizeFileName(it) }
                        ?: rawOutputFile.nameWithoutExtension
                    val processedFile = File(rawOutputFile.parentFile, "${baseTitle}_processed.$targetExt")
                    val thumbFile = if (com.sipun.downly.utils.hasCustomThumbnail(settings, mode)) {
                        com.sipun.downly.utils.prepareThumbnailJpg(context, settings, folder)
                    } else null
                    val attachCount = if (targetExt == "mkv" && thumbFile != null) {
                        com.sipun.downly.utils.countAttachmentStreams(context, rawOutputFile.absolutePath)
                    } else 0
                    val args = com.sipun.downly.utils.buildFfmpegArgs(
                        inputPath = rawOutputFile.absolutePath,
                        outputPath = processedFile.absolutePath,
                        thumbnailPath = thumbFile?.absolutePath,
                        mode = mode,
                        settings = settings,
                        existingAttachmentCount = attachCount
                    )
                    android.util.Log.i("DownlyFFmpeg", "Running FFmpeg for ${rawOutputFile.name} -> ${processedFile.name} (thumb=${thumbFile != null}, meta=${settings.customMetadata.hasAnyValue()})")
                    val ok = com.sipun.downly.utils.runFfmpeg(context, args)
                    android.util.Log.i("DownlyFFmpeg", "FFmpeg finished ok=$ok size=${processedFile.length()}")
                    thumbFile?.delete()
                    if (ok && processedFile.isFile && processedFile.length() > 0L) {
                        val finalFile = File(rawOutputFile.parentFile, "$baseTitle.$targetExt")
                        if (finalFile.absolutePath != processedFile.absolutePath) {
                            if (finalFile.exists()) finalFile.delete()
                            if (processedFile.renameTo(finalFile)) {
                                if (rawOutputFile.absolutePath != finalFile.absolutePath && rawOutputFile.exists()) {
                                    rawOutputFile.delete()
                                }
                                finalFile
                            } else processedFile
                        } else processedFile
                    } else {
                        ffmpegFailed = true
                        processedFile.delete()
                        rawOutputFile
                    }
                } else {
                    rawOutputFile
                }
            }
            val finalCompletionDetail = if (ffmpegFailed) {
                "Download complete · optional settings skipped after an error"
            } else completionDetail
            val duplicate = findExistingMedia(context, outputFile.name, mode, mediaIdentity)
            if (duplicate != null) {
                if (cancelledIds.contains(record.id)) {
                    outputFile.delete()
                    return DownloadStatus.CANCELLED
                }
                val prompt = DuplicateDownloadPrompt(
                    recordId = record.id,
                    sourcePath = outputFile.absolutePath,
                    existingUri = duplicate.first.toString(),
                    existingPath = duplicate.second,
                    mode = mode,
                    fileName = outputFile.name
                )
                mutate {
                    copy(
                        duplicatePrompt = prompt,
                        message = "This file is already downloaded. Choose whether to replace it."
                    )
                }
                HistoryStore.writeDuplicatePrompt(context, prompt)
                if (mediaIdentity != null) saveMediaIdMapping(
                    context,
                    mediaIdentity,
                    duplicate.first
                )
                setRecord(record.id) { copy(detail = "Waiting for duplicate choice…") }
                return DownloadStatus.DOWNLOADING
            }
            if (cancelledIds.contains(record.id)) {
                outputFile.delete()
                return DownloadStatus.CANCELLED
            }
            val publicPath = publishToMediaStore(context, outputFile, mode, mediaIdentity)
            outputFile.delete()
            DownloadNotificationHelper.showComplete(context, notifId, record.title)
            setRecord(record.id) {
                copy(
                    status = DownloadStatus.COMPLETE, progress = 1f, detail = finalCompletionDetail,
                    filePath = publicPath
                )
            }
            return DownloadStatus.COMPLETE
        } catch (error: Exception) {
            if (cancelledIds.contains(record.id)) {
                val notifId = record.id.hashCode()
                appContext?.let { ctx -> DownloadNotificationHelper.cancel(ctx, notifId) }
                return DownloadStatus.CANCELLED
            }
            val latest = _state.value.history.firstOrNull { it.id == record.id }
            val consumedWorkPause = DownloadWorkManager.consumePauseRequest(record.id)
            val consumedLocalPause = pausedIds.remove(record.id)
            val status = when {
                consumedWorkPause || consumedLocalPause || latest?.status == DownloadStatus.PAUSED -> DownloadStatus.PAUSED

                cancelledIds.contains(record.id) || latest?.status == DownloadStatus.CANCELLED ||
                        error is YoutubeDL.CanceledException -> DownloadStatus.CANCELLED

                else -> DownloadStatus.FAILED
            }
            val notifId = record.id.hashCode()
            appContext?.let { ctx ->
                if (status == DownloadStatus.PAUSED) {
                    DownloadNotificationHelper.showPaused(ctx, notifId, record.title, record.id)
                } else if (status == DownloadStatus.CANCELLED) {
                    DownloadNotificationHelper.cancel(ctx, notifId)
                } else {
                    DownloadNotificationHelper.showFailed(
                        ctx,
                        notifId,
                        record.title,
                        friendlyError(error)
                    )
                }
            }
            if (status != DownloadStatus.CANCELLED) {
                setRecord(record.id) {
                    copy(
                        status = status,
                        detail = if (status == DownloadStatus.PAUSED) "Paused · tap Resume to continue" else friendlyError(
                            error
                        )
                    )
                }
            }
            return status
        } finally {
            appContext?.let { persistHistory(it, force = true) }
        }
    }

    private fun normalizeDownloadedFileName(
        file: File,
        title: String,
        mode: MediaMode,
        quality: String
    ): String {
        val cleanTitle = title
            .replace(Regex("#[\\p{L}\\p{N}_-]+"), " ")
            .replace('_', ' ')
            .replace(Regex("[\\p{Cntrl}<>:\"/\\\\|?*]"), " ")
            .replace(Regex("[^\\p{L}\\p{N} .()'-]"), " ")
            .replace(Regex("\\s+"), " ")
            .replace(Regex("^[\\s._-]+|[\\s._-]+$"), "")
            .take(100)
            .trimEnd()
            .ifBlank { "Downly download" }
            .let { value ->
                val letters = value.filter { it.isLetter() }
                if (letters.isNotEmpty() && letters.all { it.isUpperCase() }) {
                    value.lowercase().split(' ').joinToString(" ") { word ->
                        word.replaceFirstChar { char ->
                            if (char.isLowerCase()) char.titlecase() else char.toString()
                        }
                    }
                } else value
            }
        return "$cleanTitle-${downloadFilenameQuality(mode, quality)}." + file.extension.lowercase()
            .ifBlank { "mp4" }
    }

    private fun findExistingMedia(
        context: Context,
        fileName: String,
        mode: MediaMode,
        identityKey: String?
    ): Pair<Uri, String>? {
        val ext = fileName.substringAfterLast('.', "").lowercase(Locale.ROOT)
        val catInfo = com.sipun.downly.utils.resolveFileCategory(ext, "", mode)
        val relativeDirectory = catInfo.relativeDir

        val folderSubPath = catInfo.folderPath.removePrefix("Downloads/").removePrefix("Download/")
        val publicDir = File(
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
            folderSubPath
        )
        val existingLocalFile = File(publicDir, fileName)

        val collection = MediaStore.Downloads.EXTERNAL_CONTENT_URI
        val knownUri = identityKey?.let { readMediaIdMapping(context, it) }
        val projection = arrayOf(
            MediaStore.MediaColumns._ID,
            MediaStore.MediaColumns.DISPLAY_NAME,
            MediaStore.MediaColumns.RELATIVE_PATH
        )
        val selection = "${MediaStore.MediaColumns.DISPLAY_NAME} = ? AND ${MediaStore.MediaColumns.RELATIVE_PATH} = ?"

        context.contentResolver.query(
            collection, projection, selection, arrayOf(fileName, relativeDirectory), null
        )?.use { cursor ->
            while (cursor.moveToNext()) {
                val name =
                    cursor.getString(cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DISPLAY_NAME))
                val relPath =
                    cursor.getString(cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.RELATIVE_PATH))
                        ?: relativeDirectory
                val id = cursor.getLong(cursor.getColumnIndexOrThrow(MediaStore.MediaColumns._ID))
                val uri = ContentUris.withAppendedId(collection, id)
                val matchesStoredId = knownUri != null && knownUri == uri.toString()
                if (name.equals(fileName, ignoreCase = true) || matchesStoredId) {
                    return uri to (relPath + name)
                }
            }
        }

        if (existingLocalFile.exists() && existingLocalFile.isFile) {
            val fileUri = Uri.fromFile(existingLocalFile)
            return fileUri to (relativeDirectory + fileName)
        }

        return null
    }

    private fun saveMediaIdMapping(context: Context, mediaId: String, uri: Uri) {
        context.getSharedPreferences("downly-media-ids", Context.MODE_PRIVATE)
            .edit().putString(mediaId, uri.toString()).apply()
    }

    private fun readMediaIdMapping(context: Context, mediaId: String): String? {
        return context.getSharedPreferences("downly-media-ids", Context.MODE_PRIVATE)
            .getString(mediaId, null)
    }

    private fun extractMediaId(fileName: String): String? {
        val baseName = fileName.substringBeforeLast('.', fileName)
            .replace(Regex("\\s+\\(\\d+\\)$"), "")
            .trim()
        val bracketedId = Regex("\\[([^]]+)]").find(baseName)?.groupValues?.getOrNull(1)
        if (!bracketedId.isNullOrBlank()) return bracketedId.trim()

        val separator = " - "
        if (!baseName.contains(separator)) return null
        return baseName.substringAfterLast(separator).trim()
            .replace(Regex("\\s+\\(\\d+\\)$"), "")
            .takeIf { it.isNotBlank() }
    }

    fun resolveDuplicate(replaceExisting: Boolean) {
        val prompt = _state.value.duplicatePrompt ?: return
        val context = appContext ?: return
        quickWorker.execute {
            try {
                val source = File(prompt.sourcePath)
                if (replaceExisting) {
                    mutate {
                        copy(
                            duplicateReplacementInProgress = true,
                            message = "Replacing existing file…"
                        )
                    }
                    val publicPath = replaceMediaStoreItem(
                        context,
                        prompt.existingUri,
                        source,
                        prompt.existingPath,
                        prompt.mode
                    )
                    if (source.exists()) source.delete()

                    val replacement = buildReplacementRecord(_state.value.history, prompt, publicPath)

                    mutate {
                        copy(
                            history = reconcileReplacedHistory(history.filterNot { it.id == prompt.recordId } + replacement,
                                replacement,
                                publicPath),
                            duplicatePrompt = null,
                            duplicateReplacementInProgress = false,
                            message = "Existing file replaced"
                        )
                    }
                    clearDuplicatePrompt(context)
                } else {
                    if (source.exists()) source.delete()
                    setRecord(prompt.recordId) {
                        copy(
                            status = DownloadStatus.COMPLETE,
                            progress = 1f,
                            detail = "Already downloaded · kept existing file",
                            filePath = prompt.existingPath
                        )
                    }
                    mutate {
                        copy(
                            duplicatePrompt = null,
                            duplicateReplacementInProgress = false,
                            message = "Kept the existing download"
                        )
                    }
                    clearDuplicatePrompt(context)
                }
            } catch (error: Exception) {
                mutate {
                    copy(
                        duplicatePrompt = null,
                        duplicateReplacementInProgress = false,
                        message = friendlyError(error)
                    )
                }
                setRecord(prompt.recordId) {
                    copy(
                        status = DownloadStatus.FAILED,
                        detail = friendlyError(error)
                    )
                }
                clearDuplicatePrompt(context)
            } finally {
                appContext?.let { persistHistory(it) }
            }
        }
    }

    private fun replaceMediaStoreItem(
        context: Context,
        existingUriString: String,
        source: File,
        existingPath: String,
        mode: MediaMode
    ): String {
        val resolver = context.contentResolver
        val uri = runCatching { Uri.parse(existingUriString) }.getOrNull()

        val ext = source.extension.lowercase(Locale.ROOT)
        val catInfo = com.sipun.downly.utils.resolveFileCategory(ext, "", mode)
        val folderSubPath = catInfo.folderPath.removePrefix("Downloads/").removePrefix("Download/")
        val publicDir = File(
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
            folderSubPath
        )
        if (!publicDir.exists()) publicDir.mkdirs()

        if (uri != null && uri.scheme == "content") {
            val stream = runCatching { resolver.openOutputStream(uri, "wt") }.getOrNull()
            if (stream != null) {
                stream.use { output ->
                    source.inputStream().use { input -> input.copyTo(output) }
                }
                return existingPath.ifBlank { catInfo.relativeDir + source.name }
            }
        }

        val localTargetFile = File(publicDir, source.name)

        try {
            if (localTargetFile.exists()) localTargetFile.delete()
            source.copyTo(localTargetFile, overwrite = true)
            return catInfo.relativeDir + source.name
        } catch (_: Exception) {
        }

        return publishToMediaStore(context, source, mode, null)
    }

    private fun publishToMediaStore(
        context: Context,
        source: File,
        mode: MediaMode,
        identityKey: String?
    ): String {
        val resolver = context.contentResolver
        val ext = source.extension.lowercase(Locale.ROOT)
        val catInfo = com.sipun.downly.utils.resolveFileCategory(ext, "", mode)
        val relativeDirectory = catInfo.relativeDir

        try {
            val subPath = catInfo.folderPath.removePrefix("Downloads/")
            val fullPublicDir = File(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                subPath
            )
            if (!fullPublicDir.exists()) fullPublicDir.mkdirs()
        } catch (_: Exception) {
        }

        val mimeType = when (catInfo.categoryName) {
            "Video" -> when (ext) {
                "webm" -> "video/webm"
                "mkv" -> "video/x-matroska"
                "mov" -> "video/quicktime"
                else -> "video/mp4"
            }

            "Audio" -> "audio/mpeg"
            "Photos" -> when (ext) {
                "png" -> "image/png"
                "jpg", "jpeg" -> "image/jpeg"
                "webp" -> "image/webp"
                "gif" -> "image/gif"
                else -> "image/jpeg"
            }

            "Documents" -> when (ext) {
                "pdf" -> "application/pdf"
                "txt" -> "text/plain"
                "doc", "docx" -> "application/msword"
                "xls", "xlsx" -> "application/vnd.ms-excel"
                else -> "application/octet-stream"
            }

            "Compressed" -> "application/zip"
            "Programs" -> "application/vnd.android.package-archive"
            else -> "application/octet-stream"
        }
        val collection = MediaStore.Downloads.EXTERNAL_CONTENT_URI
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, source.name)
            put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
            put(MediaStore.MediaColumns.RELATIVE_PATH, relativeDirectory)
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }
        val uri = resolver.insert(collection, values)
            ?: throw IOException("Could not create the file in $relativeDirectory")
        try {
            resolver.openOutputStream(uri, "w")?.use { output ->
                source.inputStream().use { input -> input.copyTo(output) }
            } ?: throw IOException("Could not write the downloaded file.")
            val publishedValues = ContentValues().apply {
                put(MediaStore.MediaColumns.IS_PENDING, 0)
            }
            if (resolver.update(uri, publishedValues, null, null) <= 0) {
                throw IOException("Could not publish the downloaded file.")
            }
            if (!identityKey.isNullOrBlank()) saveMediaIdMapping(context, identityKey, uri)
            return relativeDirectory + source.name
        } catch (error: Exception) {
            resolver.delete(uri, null, null)
            throw error
        }
    }

    fun pause(record: DownloadRecord) {
        DownloadWorkManager.requestPause(record.id)
        appContext?.let { DownloadWorkManager.cancel(it, record.id) }
        val current = _state.value.history.firstOrNull { it.id == record.id } ?: return
        if (current.status == DownloadStatus.QUEUED) {
            pausedIds.add(record.id)
            appContext?.let { DownloadNotificationHelper.showPaused(it, record.id.hashCode(), record.title, record.id) }
            setRecord(record.id) {
                copy(
                    status = DownloadStatus.PAUSED,
                    detail = "Paused · tap Resume to continue"
                )
            }
            return
        }
        if (current.status == DownloadStatus.DOWNLOADING) {
            pausedIds.add(record.id)
            appContext?.let { DownloadNotificationHelper.showPaused(it, record.id.hashCode(), record.title, record.id) }
            setRecord(record.id) { copy(status = DownloadStatus.PAUSED, detail = "Paused · tap Resume to continue") }
            activeTorrentProcesses.remove(record.id)?.destroy()
            YoutubeDL.destroyProcessById(record.id)
        }
    }

    fun resume(record: DownloadRecord) {
        val current = _state.value.history.firstOrNull { it.id == record.id } ?: return
        if (current.status != DownloadStatus.PAUSED) return
        DownloadWorkManager.consumePauseRequest(record.id)
        cancelledIds.remove(record.id)
        pausedIds.remove(record.id)
        val mode = current.mode
        val quality = current.quality
        setRecord(record.id) { copy(status = DownloadStatus.QUEUED, detail = "Resuming download…") }
        scheduleDownload(current.copy(status = DownloadStatus.QUEUED), mode, quality)
    }

    fun retry(record: DownloadRecord) {
        val current = _state.value.history.firstOrNull { it.id == record.id } ?: return
        if (current.status != DownloadStatus.FAILED) return
        DownloadWorkManager.consumePauseRequest(record.id)
        cancelledIds.remove(record.id)
        pausedIds.remove(record.id)
        setRecord(record.id) {
            copy(
                status = DownloadStatus.QUEUED,
                progress = 0f,
                detail = "Retrying download…"
            )
        }
        scheduleDownload(
            current.copy(status = DownloadStatus.QUEUED),
            current.mode,
            current.quality
        )
    }

    fun cancel(record: DownloadRecord) {
        cancelledIds.add(record.id)
        pausedIds.remove(record.id)
        appContext?.let { ctx ->
            DownloadWorkManager.cancel(ctx, record.id)
            DownloadNotificationHelper.cancel(ctx, record.id.hashCode())
            quickWorker.execute {
                val root = File(ctx.getExternalFilesDir(null) ?: ctx.filesDir, "Downly")
                File(root, record.id).deleteRecursively()
                File(root, "torrent-${record.id}").deleteRecursively()
            }
        }
        activeTorrentProcesses.remove(record.id)?.destroy()
        YoutubeDL.destroyProcessById(record.id)
        removeDownloadRecord(record.id)
    }

    fun removeRecord(record: DownloadRecord, deleteFileFromStorage: Boolean) {
        val context = appContext
        cancelledIds.add(record.id)
        pausedIds.remove(record.id)
        appContext?.let { DownloadWorkManager.cancel(it, record.id) }
        appContext?.let { DownloadNotificationHelper.cancel(it, record.id.hashCode()) }
        activeTorrentProcesses.remove(record.id)?.destroy()
        YoutubeDL.destroyProcessById(record.id)

        val nextHistory = _state.value.history.filterNot { it.id == record.id }
        val currentPrompt = _state.value.duplicatePrompt
        val shouldClearPrompt =
            currentPrompt != null && (currentPrompt.recordId == record.id || nextHistory.none { it.id == currentPrompt.recordId })
        val nextPrompt = if (shouldClearPrompt) null else currentPrompt

        mutate {
            copy(
                history = nextHistory,
                duplicatePrompt = nextPrompt,
                message = if (deleteFileFromStorage) "Download and file removed" else "Download removed from list"
            )
        }

        if (context != null) {
            if (shouldClearPrompt) HistoryStore.clearDuplicatePrompt(context)
            persistHistoryImmediately(context, nextHistory)
            quickWorker.execute {
                val root = File(context.getExternalFilesDir(null) ?: context.filesDir, "Downly")
                File(root, record.id).deleteRecursively()
                File(root, "torrent-${record.id}").deleteRecursively()

                if (deleteFileFromStorage) {
                    val isTorrent = com.sipun.downly.utils.isMagnetLink(record.url) ||
                        record.quality.startsWith("torrent:")
                    if (isTorrent) {
                        val safeName = com.sipun.downly.utils.sanitizeFileName(record.title, "torrent")
                        val relTorrentDir = record.filePath
                            ?.removePrefix("Downloads/")
                            ?.removePrefix("Download/")
                            ?.takeIf { it.isNotBlank() }
                            ?: "Downly/Torrents/$safeName"
                        val torrentDir = File(
                            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                            relTorrentDir
                        )
                        try {
                            val collection = MediaStore.Downloads.EXTERNAL_CONTENT_URI
                            context.contentResolver.delete(
                                collection,
                                "${MediaStore.MediaColumns.RELATIVE_PATH} LIKE ?",
                                arrayOf("Download/$relTorrentDir%")
                            )
                        } catch (_: Exception) {
                        }
                        try {
                            val mediaPaths = torrentDir.walkTopDown().filter { it.isFile }.map { it.absolutePath }.toList()
                            torrentDir.deleteRecursively()
                            if (mediaPaths.isNotEmpty()) {
                                android.media.MediaScannerConnection.scanFile(
                                    context,
                                    mediaPaths.toTypedArray(),
                                    null,
                                    null
                                )
                            }
                        } catch (_: Exception) {
                        }
                    } else if (!record.filePath.isNullOrBlank()) {
                        try {
                            val path = record.filePath
                            val name = path.substringAfterLast('/')
                            val ext = name.substringAfterLast('.', "").lowercase(Locale.ROOT)
                            val relDir = com.sipun.downly.utils.resolveFileCategory(ext, "", record.mode).relativeDir
                            val collection = MediaStore.Downloads.EXTERNAL_CONTENT_URI
                            val selection = "${MediaStore.MediaColumns.DISPLAY_NAME} = ? AND ${MediaStore.MediaColumns.RELATIVE_PATH} = ?"
                            context.contentResolver.delete(collection, selection, arrayOf(name, relDir))
                        } catch (_: Exception) {
                        }
                        try {
                            val file = File(record.filePath)
                            if (file.exists()) file.delete()
                            val relSub = record.filePath.removePrefix("Downloads/").removePrefix("Download/")
                            val pubFile = File(
                                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                                relSub
                            )
                            if (pubFile.exists()) pubFile.delete()
                        } catch (_: Exception) {
                        }
                    }
                }
            }
        }
    }

    fun clearFinished() {
        val context = appContext
        val finishedSet = _state.value.history.filter {
            it.status in setOf(
                DownloadStatus.COMPLETE,
                DownloadStatus.FAILED,
                DownloadStatus.CANCELLED
            )
        }
        finishedSet.forEach { cancelledIds.add(it.id) }
        val nextHistory = _state.value.history.filterNot {
            it.status in setOf(
                DownloadStatus.COMPLETE,
                DownloadStatus.FAILED,
                DownloadStatus.CANCELLED
            )
        }
        val currentPrompt = _state.value.duplicatePrompt
        val shouldClearPrompt =
            currentPrompt != null && nextHistory.none { it.id == currentPrompt.recordId }
        val nextPrompt = if (shouldClearPrompt) null else currentPrompt

        mutate {
            copy(history = nextHistory, duplicatePrompt = nextPrompt)
        }
        if (context != null) {
            if (shouldClearPrompt) HistoryStore.clearDuplicatePrompt(context)
            persistHistoryImmediately(context, nextHistory)
        }
    }

    private fun filterCancelled(records: List<DownloadRecord>): List<DownloadRecord> =
        records.filterNot { cancelledIds.contains(it.id) }

    private fun persistHistory(
        context: Context,
        snapshot: List<DownloadRecord> = _state.value.history,
        force: Boolean = false
    ) {
        if (!historyLoaded || cleared || persistenceWorker.isShutdown) return
        val now = System.currentTimeMillis()
        if (!force && now - lastHistoryPersistAt < 1_000L) return
        lastHistoryPersistAt = now
        val filtered = filterCancelled(snapshot)
        try {
            if (isWorkerInstance) {
                val id = workerDownloadId ?: return
                val workerRecord = filtered.firstOrNull { it.id == id }
                persistenceWorker.execute {
                    HistoryStore.mergeWorkerRecord(context, id, workerRecord)
                }
            } else {
                persistenceWorker.execute {
                    HistoryStore.writeHistory(context, filtered, commit = true)
                }
            }
        } catch (_: Exception) {
        }
    }

    private fun persistHistoryImmediately(context: Context, snapshot: List<DownloadRecord>) {
        if (!historyLoaded || cleared || persistenceWorker.isShutdown) return
        lastHistoryPersistAt = System.currentTimeMillis()
        val saved = java.util.concurrent.CountDownLatch(1)
        val filtered = filterCancelled(snapshot)
        val submitted = runCatching {
            persistenceWorker.execute {
                if (isWorkerInstance) {
                    val id = workerDownloadId
                    if (id != null) {
                        HistoryStore.mergeWorkerRecord(context, id, filtered.firstOrNull { it.id == id })
                    }
                } else {
                    HistoryStore.writeHistory(context, filtered, commit = true)
                }
                saved.countDown()
            }
        }.isSuccess
        if (submitted) saved.await()
    }

    private fun clearDuplicatePrompt(context: Context) {
        HistoryStore.clearDuplicatePrompt(context)
    }

    private fun reloadRecordFromWorker(id: String) {
        if (cancelledIds.contains(id)) return
        val context = appContext ?: return
        val historyFromStore = filterCancelled(
            HistoryStore.readHistory(context, markActiveFailed = false)
        )
        val updated = historyFromStore.firstOrNull { it.id == id } ?: return
        val restoredPrompt = duplicatePromptForHistory(
            historyFromStore,
            HistoryStore.readDuplicatePrompt(context)
        )
        if (restoredPrompt == null && _state.value.duplicatePrompt?.recordId == id) {
            HistoryStore.clearDuplicatePrompt(context)
        }
        mutate {
            copy(
                history = history.map { if (it.id == id) updated else it },
                duplicatePrompt = restoredPrompt ?: duplicatePrompt.takeIf { it?.recordId != id }
            )
        }
    }

    private fun setRecord(id: String, change: DownloadRecord.() -> DownloadRecord) {
        if (cancelledIds.contains(id)) return
        mutate { copy(history = history.map { if (it.id == id) it.change() else it }) }
    }

    private fun mutate(change: ScreenState.() -> ScreenState) {
        if (cleared) return
        mainHandler.post {
            if (cleared) return@post
            val previous = _state.value
            val next = previous.change()
            _state.value = next
            if (next.history != previous.history) {
                val statusChanged = next.history.size != previous.history.size ||
                    next.history.zip(previous.history).any { (a, b) -> a.id != b.id || a.status != b.status }
                appContext?.let { persistHistory(it, next.history, force = statusChanged) }
            }
        }
    }

    private fun updateConnectionType() {
        val manager = connectivityManager ?: return
        val capabilities = manager.getNetworkCapabilities(manager.activeNetwork)
        val type = when {
            capabilities == null -> "Offline"
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Mobile data"
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
            else -> "Connected"
        }
        mutate {
            copy(
                connectionType = type,
                recommendedQuality = preview?.let { recommendQuality(it.qualityOptions, type) }
                    ?: defaultQualityFor(type))
        }
    }

    fun release() {
        onCleared()
    }

    override fun onCleared() {
        cleared = true
        mainHandler.removeCallbacksAndMessages(null)
        unregisterWorkerListener?.invoke()
        unregisterProgressListener?.invoke()
        networkCallback?.let { callback ->
            try {
                connectivityManager?.unregisterNetworkCallback(callback)
            } catch (_: Exception) {
            }
        }
        worker.shutdownNow()
        fetchExecutor.shutdownNow()
        quickWorker.shutdownNow()
        persistenceWorker.shutdown()
    }
}

