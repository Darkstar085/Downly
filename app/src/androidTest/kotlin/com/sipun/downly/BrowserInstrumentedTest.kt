package com.sipun.downly

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.sipun.downly.browser.BookmarkFolder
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
    fun browserStorePersistsBookmarksFoldersHistoryAndAdBlockSettings() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val prevBookmarks = BrowserStore.readBookmarks(context)
        val prevFolders = BrowserStore.readFolders(context)
        val prevHistory = BrowserStore.readHistory(context)
        val prevAdBlock = BrowserStore.readAdBlockEnabled(context)
        try {
            BrowserStore.writeBookmarks(context, emptyList())
            assertTrue(BrowserStore.readBookmarks(context).isEmpty())

            val folders = listOf(BookmarkFolder(id = "f1", name = "Anime"))
            BrowserStore.writeFolders(context, folders)
            assertEquals(folders, BrowserStore.readFolders(context))

            val bookmarks = listOf(BrowserBookmark(id = "b1", title = "Example", url = "https://example.com", folderId = "f1"))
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
        } finally {
            BrowserStore.writeFolders(context, prevFolders)
            BrowserStore.writeBookmarks(context, prevBookmarks)
            BrowserStore.writeHistory(context, prevHistory)
            BrowserStore.writeAdBlockEnabled(context, prevAdBlock)
        }
    }

    @Test
    fun browserScreenShowsGoogleHomeWithoutBookmarksAndSupportsSwipeDrawerFolders() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val prevBookmarks = BrowserStore.readBookmarks(context)
        val prevFolders = BrowserStore.readFolders(context)
        try {
            BrowserStore.writeFolders(context, emptyList())
            BrowserStore.writeBookmarks(
                context,
                listOf(BrowserBookmark(id = "b-yt", title = "YouTube", url = "https://m.youtube.com"))
            )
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
            composeRule.onNodeWithText("Google").assertIsDisplayed()
            composeRule.onNodeWithText("Search Google or enter link").assertIsDisplayed()
            composeRule.onNodeWithText("YouTube").assertDoesNotExist()
            composeRule.onNodeWithContentDescription("Browser home").assertIsDisplayed()
            composeRule.onNodeWithContentDescription("Browser home").performClick()
            composeRule.onNodeWithText("Google").assertIsDisplayed()

            composeRule.onNodeWithContentDescription("Browser menu").performTouchInput {
                swipeLeft(startX = right - 2f, endX = -600f)
            }
            composeRule.waitForIdle()
            composeRule.onNodeWithText("Bookmarks").assertIsDisplayed()
            composeRule.onNodeWithText("YouTube").assertIsDisplayed()

            composeRule.onNodeWithContentDescription("New folder").performClick()
            composeRule.onNodeWithText("Folder name").performTextInput("Anime")
            composeRule.onNodeWithText("Add").performClick()
            composeRule.onNodeWithText("Anime").assertIsDisplayed()
            composeRule.onNodeWithText("Anime").performClick()
            composeRule.onNodeWithText("All bookmarks").assertIsDisplayed()
            composeRule.onNodeWithText("No bookmarks in this folder.").assertIsDisplayed()
            composeRule.onNodeWithText("All bookmarks").performClick()
            composeRule.onNodeWithText("Bookmarks").performTouchInput {
                swipeRight(startX = left + 2f, endX = right + 600f)
            }
            composeRule.waitForIdle()

            composeRule.onNodeWithContentDescription("Browser menu").performClick()
            composeRule.onNodeWithText("Browser menu").assertIsDisplayed()
            composeRule.onNodeWithText("New incognito tab").performClick()

            composeRule.onNodeWithText("Private search").assertIsDisplayed()
            composeRule.onNodeWithText("History and cookies clear when you close this tab.").assertIsDisplayed()
        } finally {
            BrowserStore.writeFolders(context, prevFolders)
            BrowserStore.writeBookmarks(context, prevBookmarks)
        }
    }

    @Test
    fun browserScreenRendersFrostedGlassPanelsWithoutCrashing() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val prevBookmarks = BrowserStore.readBookmarks(context)
        try {
            BrowserStore.writeBookmarks(
                context,
                listOf(BrowserBookmark(id = "g-1", title = "Archive", url = "https://archive.org"))
            )
            composeRule.setContent {
                DownlyTheme(darkTheme = true, liquidGlass = true) {
                    BrowserScreen(
                        liquidGlass = true,
                        onBackToHome = {},
                        onFetchInHome = {},
                        onQueueMedia = {}
                    )
                }
            }
            composeRule.onNodeWithText("Google").assertIsDisplayed()
            composeRule.onNodeWithContentDescription("Browser menu").performClick()
            composeRule.waitUntil(3_000) {
                composeRule.onAllNodesWithText("Browser menu").fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithText("Browser menu").assertIsDisplayed()
            composeRule.onNodeWithText("Bookmarks (1)").performClick()
            composeRule.waitUntil(3_000) {
                composeRule.onAllNodesWithText("Archive").fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithText("Bookmarks").assertIsDisplayed()
            composeRule.onNodeWithText("Archive").assertIsDisplayed()
        } finally {
            BrowserStore.writeBookmarks(context, prevBookmarks)
        }
    }
}
