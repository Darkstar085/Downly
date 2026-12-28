package com.sipun.downly.utils

import com.sipun.downly.data.CustomMediaMetadata
import com.sipun.downly.data.DownloadSettings
import com.sipun.downly.data.MediaDefaults
import com.sipun.downly.data.MediaMode
import com.sipun.downly.data.MediaPreview
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FfmpegProcessorTest {
    @Test
    fun resolveEffectiveSettingsOverridesOnlyLockedDefaults() {
        val settings = DownloadSettings(
            videoFormat = "MKV",
            videoCodec = "H.264",
            videoThumbnail = true,
            audioBitrate = "192 kbps"
        )
        val defaults = MediaDefaults(
            videoFormat = "MP4",
            embedThumbnail = "Off"
        )

        val effective = resolveEffectiveSettings(settings, defaults)

        assertEquals("MP4", effective.videoFormat)
        assertEquals("H.264", effective.videoCodec)
        assertFalse(effective.videoThumbnail)
        assertFalse(effective.audioThumbnail)
        assertEquals("192 kbps", effective.audioBitrate)
    }

    @Test
    fun lockedDefaultCountMatchesMode() {
        val defaults = MediaDefaults(
            videoFormat = "MP4",
            videoCodec = "H.265",
            audioBitrate = "320 kbps",
            embedMetadata = "On"
        )

        assertEquals(4, lockedDefaultCount(defaults, MediaMode.VIDEO))
        assertEquals(2, lockedDefaultCount(defaults, MediaMode.AUDIO))
    }

    @Test
    fun directMediaCustomizationDetectsVideoAndAudioOnly() {
        val mkv = MediaPreview(title = "m", url = "u", isDirectFile = true, fileExtension = "mkv", fileCategory = "Video")
        val mp3 = MediaPreview(title = "s", url = "u", isDirectFile = true, fileExtension = "mp3", fileCategory = "Audio")
        val pdf = MediaPreview(title = "d", url = "u", isDirectFile = true, fileExtension = "pdf", fileCategory = "Documents")

        assertTrue(isDirectMediaCustomizable(mkv))
        assertTrue(isDirectMediaCustomizable(mp3))
        assertTrue(isDirectAudioFile(mp3))
        assertFalse(isDirectMediaCustomizable(pdf))
    }

    @Test
    fun buildFfmpegArgsStreamCopiesOnContainerChangeOnly() {
        val args = buildFfmpegArgs(
            inputPath = "/in/movie.mkv",
            outputPath = "/out/movie.mp4",
            thumbnailPath = null,
            mode = MediaMode.VIDEO,
            settings = DownloadSettings(videoFormat = "MP4")
        )

        assertTrue(args.contains("-c:v:0"))
        assertTrue(args.contains("copy"))
        assertFalse(args.contains("libx264"))
        assertFalse(requiresReencode(DownloadSettings(videoFormat = "MP4"), MediaMode.VIDEO))
    }

    @Test
    fun buildFfmpegArgsIncludesReencodeMetadataAndMp3Cover() {
        val settings = DownloadSettings(
            audioFormat = "MP3",
            audioBitrate = "320 kbps",
            normalizeAudio = true,
            audioThumbnail = true,
            audioMetadata = true,
            customThumbnailSource = "FILE",
            customThumbnailUri = "/tmp/cover.jpg",
            customMetadata = CustomMediaMetadata(
                title = "My Track",
                artist = "Artist",
                album = "Album",
                year = "2026",
                genre = "Pop",
                comment = "Note"
            )
        )
        val args = buildFfmpegArgs(
            inputPath = "/in/video.mkv",
            outputPath = "/out/track.mp3",
            thumbnailPath = "/tmp/cover.jpg",
            mode = MediaMode.AUDIO,
            settings = settings
        )

        assertTrue(args.contains("libmp3lame"))
        assertTrue(args.contains("320k"))
        assertTrue(args.contains("loudnorm"))
        assertTrue(args.contains("-id3v2_version"))
        assertTrue(args.contains("title=My Track"))
        assertTrue(args.contains("artist=Artist"))
        assertTrue(args.contains("date=2026"))
        assertTrue(args.contains("genre=Pop"))
        assertTrue(args.contains("comment=Note"))
    }

    @Test
    fun buildFfmpegArgsAttachesCoverForMkv() {
        val args = buildFfmpegArgs(
            inputPath = "/in/video.mkv",
            outputPath = "/out/video.mkv",
            thumbnailPath = "/tmp/cover.jpg",
            mode = MediaMode.VIDEO,
            settings = DownloadSettings(
                videoThumbnail = true,
                customThumbnailSource = "FILE",
                customThumbnailUri = "/tmp/cover.jpg"
            )
        )

        assertTrue(args.contains("-attach"))
        assertTrue(args.contains("/tmp/cover.jpg"))
        assertTrue(args.contains("mimetype=image/jpeg"))
        assertTrue(args.contains("-map"))
        assertTrue(args.contains("0"))
    }

    @Test
    fun buildFfmpegArgsSkipsCustomThumbWhenToggleIsOff() {
        val settings = DownloadSettings(
            videoThumbnail = false,
            customThumbnailSource = "FILE",
            customThumbnailUri = "/tmp/cover.jpg"
        )
        assertFalse(hasCustomThumbnail(settings, MediaMode.VIDEO))
        val args = buildFfmpegArgs("/in/video.mkv", "/out/video.mkv", "/tmp/cover.jpg", MediaMode.VIDEO, settings)
        assertFalse(args.contains("-attach"))
    }

    @Test
    fun buildFfmpegArgsStripsExistingVideoMetadataWhenFieldsAreBlank() {
        val args = buildFfmpegArgs(
            inputPath = "/in/movie.mkv",
            outputPath = "/out/movie.mkv",
            thumbnailPath = null,
            mode = MediaMode.VIDEO,
            settings = DownloadSettings(videoMetadata = true)
        )

        assertTrue(args.contains("-map_metadata:g"))
        assertTrue(args.contains("-1"))
        assertTrue(args.contains("-map"))
        assertTrue(args.contains("0"))
        assertTrue(args.contains("title="))
        assertTrue(args.contains("-metadata:s:v:0"))
        assertTrue(args.contains("-metadata:s:a"))
        assertTrue(args.contains("-metadata:s:s"))
        assertTrue(args.contains("-c:s"))
        assertTrue(needsFfmpegPostProcess("mkv", MediaMode.VIDEO, DownloadSettings(videoMetadata = true), isDirectFile = true))
    }

    @Test
    fun buildFfmpegArgsWritesCustomVideoStreamTitles() {
        val settings = DownloadSettings(
            videoMetadata = true,
            customMetadata = CustomMediaMetadata(
                title = "Movie",
                videoTitle = "1080p HEVC",
                audioTitle = "Hindi 5.1",
                subtitleTitle = "English"
            )
        )
        val args = buildFfmpegArgs(
            inputPath = "/in/movie.mkv",
            outputPath = "/out/movie.mkv",
            thumbnailPath = null,
            mode = MediaMode.VIDEO,
            settings = settings
        )

        assertTrue(args.contains("title=Movie"))
        assertTrue(args.contains("title=1080p HEVC"))
        assertTrue(args.contains("title=Hindi 5.1"))
        assertTrue(args.contains("title=English"))
    }

    @Test
    fun buildFfmpegArgsSupportsVp9SvtAv1DropSubsAndMp4Faststart() {
        val vp9Args = buildFfmpegArgs(
            inputPath = "/in/movie.mkv",
            outputPath = "/out/movie.mp4",
            thumbnailPath = null,
            mode = MediaMode.VIDEO,
            settings = DownloadSettings(
                videoFormat = "MP4",
                videoCodec = "VP9",
                videoQuality = "Small (28)",
                dropSubtitles = true
            )
        )
        assertTrue(vp9Args.contains("libvpx-vp9"))
        assertTrue(vp9Args.contains("28"))
        assertTrue(vp9Args.contains("-sn"))
        assertTrue(vp9Args.contains("+faststart"))

        val av1Args = buildFfmpegArgs(
            inputPath = "/in/movie.mkv",
            outputPath = "/out/movie.mkv",
            thumbnailPath = null,
            mode = MediaMode.VIDEO,
            settings = DownloadSettings(videoCodec = "AV1 (SVT)", videoQuality = "High (18)")
        )
        assertTrue(av1Args.contains("libsvtav1"))
        assertTrue(av1Args.contains("18"))
    }

    @Test
    fun runtimeLibraryPathEnvEntrySelectsBerberisOnlyForX86Abis() {
        assertEquals(
            "LD_LIBRARY_PATH" to "/libs",
            runtimeLibraryPathEnvEntry("/libs", arrayOf("arm64-v8a"))
        )
        assertEquals(
            "BERBERIS_GUEST_LD_LIBRARY_PATH" to "/libs",
            runtimeLibraryPathEnvEntry("/libs", arrayOf("x86_64", "arm64-v8a"))
        )
        assertEquals(
            "BERBERIS_GUEST_LD_LIBRARY_PATH" to "/libs",
            runtimeLibraryPathEnvEntry("/libs", arrayOf("x86", "armeabi-v7a"))
        )
    }
}
