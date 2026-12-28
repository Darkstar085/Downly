package com.sipun.downly.presentation

import com.sipun.downly.data.DownloadRecord
import com.sipun.downly.data.DownloadStatus

internal const val MAX_CONCURRENT_DOWNLOADS = 3
internal const val QUEUED_DETAIL = "Waiting in queue…"

internal fun enqueueDownloadRecord(
    history: List<DownloadRecord>,
    record: DownloadRecord
): List<DownloadRecord> = listOf(record) + history

internal fun activeDownloadCount(history: List<DownloadRecord>): Int =
    history.count { it.status == DownloadStatus.QUEUED || it.status == DownloadStatus.DOWNLOADING }

internal fun statusForWorkerProgress(percent: Int, detail: String): DownloadStatus =
    if (percent < 0 && detail == QUEUED_DETAIL) DownloadStatus.QUEUED else DownloadStatus.DOWNLOADING
