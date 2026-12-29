package com.sipun.downly.core.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.sipun.downly.core.service.DownloadWorkManager
import com.sipun.downly.data.DownloadStatus
import com.sipun.downly.data.HistoryStore
import com.sipun.youtubedl_android.YoutubeDL

class DownloadNotificationActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val notificationId = intent.getIntExtra(DownloadNotificationHelper.EXTRA_NOTIFICATION_ID, 0)
        val title = intent.getStringExtra(DownloadNotificationHelper.EXTRA_TITLE).orEmpty()
        val downloadId =
            intent.getStringExtra(DownloadNotificationHelper.EXTRA_DOWNLOAD_ID).orEmpty()
        when (intent.action) {
            DownloadNotificationHelper.ACTION_PAUSE -> {
                DownloadWorkManager.requestPause(downloadId)
                DownloadWorkManager.cancel(context, downloadId)
                YoutubeDL.destroyProcessById(downloadId)
                HistoryStore.updateRecordStatus(
                    context,
                    downloadId,
                    DownloadStatus.PAUSED,
                    "Paused · tap Resume to continue"
                )
                DownloadNotificationHelper.showPaused(context, notificationId, title, downloadId)
            }

            DownloadNotificationHelper.ACTION_CANCEL,
            DownloadNotificationHelper.ACTION_REMOVE -> {
                DownloadWorkManager.consumePauseRequest(downloadId)
                DownloadWorkManager.cancel(context, downloadId)
                YoutubeDL.destroyProcessById(downloadId)
                val baseDir = java.io.File(context.getExternalFilesDir(null) ?: context.filesDir, "Downly")
                java.io.File(baseDir, downloadId).deleteRecursively()
                java.io.File(baseDir, "torrent-$downloadId").deleteRecursively()
                HistoryStore.removeRecordById(context, downloadId)
                DownloadNotificationHelper.cancel(context, notificationId)
            }
        }
    }
}
