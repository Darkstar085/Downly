package com.sipun.downly

import android.content.Context
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.sipun.downly.core.notification.DownloadNotificationHelper
import com.sipun.downly.data.DownloadRecord
import com.sipun.downly.data.DownloadStatus
import com.sipun.downly.data.HistoryStore
import com.sipun.downly.data.MediaMode
import com.sipun.downly.utils.encodeText
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AuditFixesInstrumentedTest {
    private lateinit var context: Context
    private var previousRecordsJson: String? = null
    private var previousRecordsLegacy: String? = null

    @Before
    fun setUp() {
        context = InstrumentationRegistry.getInstrumentation().targetContext
        val prefs = context.getSharedPreferences("downly-history", Context.MODE_PRIVATE)
        previousRecordsJson = prefs.getString("records_json", null)
        previousRecordsLegacy = prefs.getString("records", null)
        prefs.edit().remove("records_json").remove("records").commit()
    }

    @After
    fun tearDown() {
        val editor = context.getSharedPreferences("downly-history", Context.MODE_PRIVATE).edit()
        if (previousRecordsJson != null) editor.putString("records_json", previousRecordsJson)
        else editor.remove("records_json")
        if (previousRecordsLegacy != null) editor.putString("records", previousRecordsLegacy)
        else editor.remove("records")
        editor.commit()
    }

    @Test
    fun readHistoryPreservesActiveRecordsUnlessMarkedFailed() {
        val active = DownloadRecord(
            id = "active-1",
            url = "https://example.com/v.mp4",
            title = "Active",
            status = DownloadStatus.DOWNLOADING,
            mode = MediaMode.VIDEO,
            quality = "720p"
        )
        HistoryStore.writeHistory(context, listOf(active), commit = true)

        assertEquals(
            DownloadStatus.DOWNLOADING,
            HistoryStore.readHistory(context, markActiveFailed = false).single().status
        )
        assertEquals(
            DownloadStatus.FAILED,
            HistoryStore.readHistory(context, markActiveFailed = true).single().status
        )
    }

    @Test
    fun updateAndRemoveRecordPersistImmediately() {
        val record = DownloadRecord(
            id = "rec-1",
            url = "https://example.com/a.mp3",
            title = "Song",
            status = DownloadStatus.DOWNLOADING,
            mode = MediaMode.AUDIO,
            quality = "320 kbps"
        )
        HistoryStore.writeHistory(context, listOf(record), commit = true)

        HistoryStore.updateRecordStatus(
            context,
            "rec-1",
            DownloadStatus.PAUSED,
            "Paused"
        )
        val paused = HistoryStore.readHistory(context, markActiveFailed = false).single()
        assertEquals(DownloadStatus.PAUSED, paused.status)
        assertEquals("Paused", paused.detail)

        HistoryStore.removeRecordById(context, "rec-1")
        assertTrue(HistoryStore.readHistory(context, markActiveFailed = false).isEmpty())
    }

    @Test
    fun legacyBase64HistoryIsStillReadable() {
        val legacyLine = listOf(
            "leg-1",
            encodeText("https://example.com/old"),
            encodeText("Old Title"),
            DownloadStatus.COMPLETE.name,
            "1.0",
            encodeText("Download complete"),
            "-",
            "1700000000000",
            MediaMode.VIDEO.name,
            encodeText("1080p")
        ).joinToString("|")
        context.getSharedPreferences("downly-history", Context.MODE_PRIVATE)
            .edit().putString("records", legacyLine).commit()

        val loaded = HistoryStore.readHistory(context, markActiveFailed = false).single()
        assertEquals("leg-1", loaded.id)
        assertEquals("Old Title", loaded.title)
        assertEquals(DownloadStatus.COMPLETE, loaded.status)
    }

    @Test
    fun downloadNotificationUsesMonochromeSmallIcon() {
        val notification = DownloadNotificationHelper.buildProgressNotification(
            context = context,
            notificationId = 999,
            title = "Test",
            percent = 50,
            detail = "50%",
            downloadId = "n-1"
        )
        assertEquals(R.drawable.ic_stat_downly, notification.smallIcon.resId)
    }
}
