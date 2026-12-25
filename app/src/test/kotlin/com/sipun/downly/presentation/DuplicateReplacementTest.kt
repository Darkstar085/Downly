package com.sipun.downly.presentation

import com.sipun.downly.data.DownloadRecord
import com.sipun.downly.data.DownloadStatus
import com.sipun.downly.data.DuplicateDownloadPrompt
import com.sipun.downly.data.MediaMode
import org.junit.Assert.assertEquals
import org.junit.Test

class DuplicateReplacementTest {
    @Test
    fun duplicateChoiceIsAvailableOnlyForTheWaitingRecord() {
        val prompt = DuplicateDownloadPrompt(
            "waiting",
            "/tmp/source",
            "content://existing",
            "Download/Downly/Videos/item.mp4",
            MediaMode.VIDEO,
            "item.mp4"
        )
        val waiting = DownloadRecord(
            id = "waiting",
            url = "url",
            title = "Waiting",
            status = DownloadStatus.FAILED
        )
        val other = DownloadRecord(
            id = "other",
            url = "url",
            title = "Other",
            status = DownloadStatus.FAILED
        )

        assertEquals(prompt, duplicateChoiceFor(waiting, prompt))
        assertEquals(null, duplicateChoiceFor(other, prompt))
    }

    @Test
    fun workerRefreshRestoresPromptOnlyWhenItsRecordIsStillInHistory() {
        val prompt = DuplicateDownloadPrompt(
            "waiting",
            "/tmp/source",
            "content://existing",
            "Download/Downly/Videos/item.mp4",
            MediaMode.VIDEO,
            "item.mp4"
        )
        val waiting = DownloadRecord(
            id = "waiting",
            url = "url",
            title = "Waiting",
            status = DownloadStatus.FAILED
        )

        assertEquals(prompt, duplicatePromptForHistory(listOf(waiting), prompt))
        assertEquals(null, duplicatePromptForHistory(emptyList(), prompt))
    }

    @Test
    fun replacementRemovesOlderHistoryEntryForTheSamePublishedPath() {
        val old = DownloadRecord(
            id = "old",
            url = "old",
            title = "Old",
            status = DownloadStatus.COMPLETE,
            filePath = "Download/Downly/Videos/item.mp4"
        )
        val current = DownloadRecord(
            id = "current",
            url = "new",
            title = "New",
            status = DownloadStatus.COMPLETE,
            filePath = "Download/Downly/Videos/item.mp4"
        )

        val result = reconcileReplacedHistory(
            listOf(current, old),
            current,
            "Download/Downly/Videos/item.mp4"
        )

        assertEquals(listOf(current), result)
    }

    @Test
    fun replacementPreservesThumbnailAndTotalBytesFromActiveOrReplacedRecord() {
        val prompt = DuplicateDownloadPrompt(
            "current",
            "/tmp/source",
            "content://existing",
            "Download/Downly/Videos/item.mp4",
            MediaMode.VIDEO,
            "item.mp4"
        )
        val old = DownloadRecord(
            id = "old",
            url = "https://example.com/v",
            title = "Old",
            status = DownloadStatus.COMPLETE,
            filePath = prompt.existingPath,
            totalBytes = 397_500_000L,
            thumbnailUrl = "https://img.example.com/old.jpg"
        )
        val current = DownloadRecord(
            id = "current",
            url = "https://example.com/v",
            title = "Current",
            status = DownloadStatus.DOWNLOADING,
            quality = "1080p",
            thumbnailUrl = "https://img.example.com/new.jpg"
        )

        val result = buildReplacementRecord(listOf(current, old), prompt, prompt.existingPath)

        assertEquals("https://img.example.com/new.jpg", result.thumbnailUrl)
        assertEquals(397_500_000L, result.totalBytes)
        assertEquals("1080p", result.quality)
    }

}
