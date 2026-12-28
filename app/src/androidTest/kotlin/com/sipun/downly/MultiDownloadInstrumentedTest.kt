package com.sipun.downly

import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.sipun.downly.data.DownloadRecord
import com.sipun.downly.data.DownloadStatus
import com.sipun.downly.data.HistoryStore
import com.sipun.downly.data.ScreenState
import com.sipun.downly.presentation.DownlyViewModel
import com.sipun.downly.presentation.activeDownloadCount
import com.sipun.downly.presentation.screens.ActivityScreen
import com.sipun.downly.presentation.screens.DownloadScreen
import com.sipun.downly.presentation.theme.DownlyTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

@RunWith(AndroidJUnit4::class)
class MultiDownloadInstrumentedTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun concurrentWorkerMergesPreserveAllQueuedRecords() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val first = DownloadRecord(
            id = "multi-1",
            url = "https://example.com/one.mp4",
            title = "First",
            status = DownloadStatus.QUEUED
        )
        val second = DownloadRecord(
            id = "multi-2",
            url = "https://example.com/two.mp4",
            title = "Second",
            status = DownloadStatus.QUEUED
        )
        HistoryStore.writeHistory(context, listOf(first, second), commit = true)

        val pool = Executors.newFixedThreadPool(2)
        val start = CountDownLatch(1)
        val done = CountDownLatch(2)
        pool.execute {
            start.await()
            HistoryStore.mergeWorkerRecord(
                context,
                first.id,
                first.copy(status = DownloadStatus.COMPLETE, progress = 1f, detail = "Download complete")
            )
            done.countDown()
        }
        pool.execute {
            start.await()
            HistoryStore.mergeWorkerRecord(
                context,
                second.id,
                second.copy(status = DownloadStatus.DOWNLOADING, progress = 0.5f, detail = "50%")
            )
            done.countDown()
        }
        start.countDown()
        done.await(5, TimeUnit.SECONDS)
        pool.shutdownNow()

        val saved = HistoryStore.readHistory(context, markActiveFailed = false)
        val savedFirst = saved.firstOrNull { it.id == first.id }
        val savedSecond = saved.firstOrNull { it.id == second.id }
        assertNotNull(savedFirst)
        assertNotNull(savedSecond)
        assertEquals(DownloadStatus.COMPLETE, savedFirst!!.status)
        assertEquals(DownloadStatus.DOWNLOADING, savedSecond!!.status)
        assertEquals(1, activeDownloadCount(saved))
    }

    @Test
    fun queueUiShowsQueuedStateAndActiveCount() {
        val vm = DownlyViewModel()
        val history = listOf(
            DownloadRecord(
                id = "q-1",
                url = "https://example.com/1.mp4",
                title = "Queued Episode",
                status = DownloadStatus.QUEUED,
                detail = "Waiting in queue…"
            ),
            DownloadRecord(
                id = "d-1",
                url = "https://example.com/2.mp4",
                title = "Downloading Episode",
                status = DownloadStatus.DOWNLOADING,
                progress = 0.45f,
                detail = "45% at 2.1MB/s"
            ),
            DownloadRecord(
                id = "p-1",
                url = "https://example.com/3.mp4",
                title = "Paused Episode",
                status = DownloadStatus.PAUSED,
                progress = 0.2f
            )
        )
        composeRule.setContent {
            DownlyTheme(darkTheme = true, liquidGlass = false) {
                ActivityScreen(
                    state = ScreenState(history = history),
                    vm = vm,
                    modifier = Modifier
                )
            }
        }
        composeRule.onNodeWithText("Active (3)").assertIsDisplayed()
        composeRule.onNodeWithText("Queued").assertIsDisplayed()
        composeRule.onNodeWithText("Waiting in queue…").assertIsDisplayed()
        composeRule.onNodeWithText("45% · 2.1MB/s").assertIsDisplayed()
    }

    @Test
    fun fetchStaysEnabledWhileDownloadIsOngoing() {
        val vm = DownlyViewModel()
        val ongoing = DownloadRecord(
            id = "d-active",
            url = "https://example.com/first.mp4",
            title = "First Video",
            status = DownloadStatus.DOWNLOADING,
            progress = 0.3f
        )
        composeRule.setContent {
            DownlyTheme(darkTheme = true, liquidGlass = false) {
                DownloadScreen(
                    state = ScreenState(
                        url = "https://example.com/second.mp4",
                        initialized = true,
                        busy = false,
                        history = listOf(ongoing)
                    ),
                    vm = vm,
                    modifier = Modifier
                )
            }
        }
        composeRule.onNodeWithText("Fetch").assertIsDisplayed().assertIsEnabled()
    }
}
