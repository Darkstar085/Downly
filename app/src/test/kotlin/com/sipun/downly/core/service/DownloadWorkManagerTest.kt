package com.sipun.downly.core.service

import com.sipun.downly.presentation.MAX_CONCURRENT_DOWNLOADS
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.atomic.AtomicInteger

class DownloadWorkManagerTest {
    @Test
    fun pauseRequestIsConsumedByTheDownloadWorkerOnce() {
        val id = "pause-test-id"

        DownloadWorkManager.requestPause(id)

        assertTrue(DownloadWorkManager.consumePauseRequest(id))
        assertFalse(DownloadWorkManager.consumePauseRequest(id))
    }

    @Test
    fun withDownloadSlotLimitsConcurrentDownloads() = runBlocking {
        val running = AtomicInteger(0)
        val peak = AtomicInteger(0)
        (1..5).map {
            async {
                DownloadWorkManager.withDownloadSlot {
                    val now = running.incrementAndGet()
                    peak.updateAndGet { prev -> maxOf(prev, now) }
                    delay(40)
                    running.decrementAndGet()
                }
            }
        }.awaitAll()
        assertEquals(MAX_CONCURRENT_DOWNLOADS, peak.get())
        assertEquals(0, running.get())
    }
}
