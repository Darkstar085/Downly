package com.sipun.downly.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HistoryStoreTest {
    @Test
    fun jsonRoundTripPreservesDownloadRecords() {
        val original = listOf(
            DownloadRecord(
                id = "r1",
                url = "https://example.com/video",
                title = "Sample | Video",
                status = DownloadStatus.DOWNLOADING,
                progress = 0.42f,
                detail = "42% • 2.1 MB/s",
                filePath = null,
                timestamp = 1700000000000L,
                mode = MediaMode.VIDEO,
                quality = "1080p",
                totalBytes = 1_500_000_000L,
                thumbnailUrl = "https://img.example.com/thumb.jpg"
            ),
            DownloadRecord(
                id = "r2",
                url = "https://example.com/audio",
                title = "Sample Audio",
                status = DownloadStatus.COMPLETE,
                progress = 1f,
                detail = "Download complete",
                filePath = "Download/Downly/Music/Sample.mp3",
                timestamp = 1700000001000L,
                mode = MediaMode.AUDIO,
                quality = "320 kbps"
            )
        )

        val encoded = HistoryStore.encodeRecordsJson(original)
        val decoded = HistoryStore.decodeRecordsJson(encoded)

        assertEquals(original, decoded)
    }

    @Test
    fun decodeRecordsJsonHandlesCorruptedInputSafely() {
        assertTrue(HistoryStore.decodeRecordsJson("{not-valid-json").isEmpty())
    }
}
