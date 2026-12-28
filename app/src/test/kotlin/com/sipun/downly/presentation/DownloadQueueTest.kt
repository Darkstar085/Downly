package com.sipun.downly.presentation

import com.sipun.downly.data.DownloadRecord
import com.sipun.downly.data.DownloadStatus
import org.junit.Assert.assertEquals
import org.junit.Test

class DownloadQueueTest {
    @Test
    fun enqueueDownloadRecordKeepsPreviouslyQueuedDownloads() {
        val first = DownloadRecord(
            id = "first",
            url = "https://example.com/first",
            title = "First",
            status = DownloadStatus.QUEUED
        )
        val second = DownloadRecord(
            id = "second",
            url = "https://example.com/second",
            title = "Second",
            status = DownloadStatus.QUEUED
        )

        val queue = enqueueDownloadRecord(listOf(first), second)

        assertEquals(listOf(second, first), queue)
    }

    @Test
    fun activeDownloadCountCountsOnlyQueuedAndDownloading() {
        val history = listOf(
            DownloadRecord(id = "1", url = "https://a", title = "A", status = DownloadStatus.QUEUED),
            DownloadRecord(id = "2", url = "https://b", title = "B", status = DownloadStatus.DOWNLOADING),
            DownloadRecord(id = "3", url = "https://c", title = "C", status = DownloadStatus.PAUSED),
            DownloadRecord(id = "4", url = "https://d", title = "D", status = DownloadStatus.COMPLETE),
            DownloadRecord(id = "5", url = "https://e", title = "E", status = DownloadStatus.FAILED),
            DownloadRecord(id = "6", url = "https://f", title = "F", status = DownloadStatus.CANCELLED)
        )
        assertEquals(2, activeDownloadCount(history))
    }

    @Test
    fun statusForWorkerProgressPreservesQueuedWhileWaitingInQueue() {
        assertEquals(DownloadStatus.QUEUED, statusForWorkerProgress(-1, QUEUED_DETAIL))
        assertEquals(DownloadStatus.DOWNLOADING, statusForWorkerProgress(0, "Starting download…"))
        assertEquals(DownloadStatus.DOWNLOADING, statusForWorkerProgress(35, "35%"))
    }
}
