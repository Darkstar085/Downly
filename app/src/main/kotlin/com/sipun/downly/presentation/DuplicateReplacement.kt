package com.sipun.downly.presentation

import com.sipun.downly.data.DownloadRecord
import com.sipun.downly.data.DownloadStatus
import com.sipun.downly.data.DuplicateDownloadPrompt

internal fun reconcileReplacedHistory(
    history: List<DownloadRecord>,
    replacement: DownloadRecord,
    replacedPath: String
): List<DownloadRecord> = history.filterNot {
    it.id != replacement.id && it.filePath == replacedPath
}

internal fun buildReplacementRecord(
    history: List<DownloadRecord>,
    prompt: DuplicateDownloadPrompt,
    publicPath: String
): DownloadRecord {
    val existingRecord = history.firstOrNull { it.id == prompt.recordId }
    val replacedRecord = history.firstOrNull { it.filePath == prompt.existingPath }
    return DownloadRecord(
        id = prompt.recordId,
        url = existingRecord?.url.orEmpty(),
        title = prompt.fileName,
        status = DownloadStatus.COMPLETE,
        progress = 1f,
        detail = "Download complete · replaced existing file",
        filePath = publicPath,
        mode = prompt.mode,
        quality = existingRecord?.quality ?: "Best",
        totalBytes = existingRecord?.totalBytes ?: replacedRecord?.totalBytes,
        thumbnailUrl = existingRecord?.thumbnailUrl?.takeIf { it.isNotBlank() }
            ?: replacedRecord?.thumbnailUrl?.takeIf { it.isNotBlank() }
    )
}
