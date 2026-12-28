package com.sipun.downly

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.sipun.downly.browser.BrowserBookmark
import com.sipun.downly.browser.BrowserStore
import com.sipun.downly.presentation.screens.BrowserScreen
import com.sipun.downly.presentation.theme.DownlyTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BrowserInstrumentedTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun browserStorePersistsBookmarksHistoryAndAdBlockSettings() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val bookmarks = listOf(BrowserBookmark(id = "b1", title = "Example", url = "https://example.com"))
        BrowserStore.writeBookmarks(context, bookmarks)
        assertEquals(bookmarks, BrowserStore.readBookmarks(context))

        BrowserStore.clearHistory(context)
        BrowserStore.addHistory(context, "Example", "https://example.com")
        BrowserStore.addHistory(context, "Second", "https://second.example")
        val history = BrowserStore.readHistory(context)
        assertEquals(2, history.size)
        assertEquals("https://second.example", history.first().url)

        BrowserStore.clearHistory(context)
        assertTrue(BrowserStore.readHistory(context).isEmpty())

        BrowserStore.writeAdBlockEnabled(context, false)
        assertFalse(BrowserStore.readAdBlockEnabled(context))
        BrowserStore.writeAdBlockEnabled(context, true)
        assertTrue(BrowserStore.readAdBlockEnabled(context))
    }

    @Test
    fun browserScreenShowsNewTabBookmarksIncognitoAndAdBlockControls() {
        composeRule.setContent {
            DownlyTheme(darkTheme = true, liquidGlass = false) {
                BrowserScreen(
                    liquidGlass = false,
                    onBackToHome = {},
                    onFetchInHome = {},
                    onQueueMedia = {}
                )
            }
        }
        composeRule.onNodeWithText("Downly Browser").assertIsDisplayed()
        composeRule.onNodeWithText("AdBlock").assertIsDisplayed()
        composeRule.onNodeWithText("Media grabber").assertIsDisplayed()

        composeRule.onNodeWithContentDescription("Browser menu").performClick()
        composeRule.onNodeWithText("Browser menu").assertIsDisplayed()
        composeRule.onNodeWithText("New incognito tab").performClick()

        composeRule.onNodeWithText("Private tab").assertIsDisplayed()
        composeRule.onNodeWithText("History and cookies clear when you close this tab.").assertIsDisplayed()
    }
}
