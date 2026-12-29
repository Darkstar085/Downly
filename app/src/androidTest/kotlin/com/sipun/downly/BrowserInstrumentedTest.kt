package com.sipun.downly

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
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
import com.sipun.downly.browser.BrowserSession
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
    fun adBlockerFiltersStreamingAdsAndResolvesEpisodePopups() {
        assertTrue(
            com.sipun.downly.browser.BrowserAdBlocker.isBlocked(
                "https://ed.handsabdal.com/r8QYcxdOKBc/131627",
                "https://new19.hdhub4u.cl",
                true,
                emptySet()
            )
        )
        assertTrue(
            com.sipun.downly.browser.BrowserAdBlocker.isBlocked(
                "https://cvt-s2.agl002.online/o/s/e76a9373ce91219b49a6044fc2da252e.js",
                "https://new19.hdhub4u.cl",
                true,
                emptySet()
            )
        )
        assertEquals(
            com.sipun.downly.browser.BrowserAdBlocker.PopupAction.OPEN_TAB,
            com.sipun.downly.browser.BrowserAdBlocker.resolvePopupAction(
                "https://hdplay4u.net/series/tt13918446/s-01/ep-01",
                "https://new19.hdhub4u.cl",
                true,
                emptySet()
            )
        )
        assertEquals(
            com.sipun.downly.browser.BrowserAdBlocker.PopupAction.BLOCK,
            com.sipun.downly.browser.BrowserAdBlocker.resolvePopupAction(
                "https://1xbet.com/santa",
                "https://new19.hdhub4u.cl",
                true,
                emptySet()
            )
        )
        assertTrue(
            com.sipun.downly.browser.BrowserAdBlocker.isBlocked(
                "https://d3h4vtr7axmx3p.cloudfront.net/?rtvhd=1142489",
                "https://greenmotors.cc",
                true,
                emptySet()
            )
        )
        assertEquals(
            com.sipun.downly.browser.BrowserAdBlocker.PopupAction.BLOCK,
            com.sipun.downly.browser.BrowserAdBlocker.resolvePopupAction(
                targetUrl = "https://hijack.example/promo",
                pageUrl = "https://new19.hdhub4u.cl",
                enabled = true,
                allowlistedHosts = emptySet(),
                anchorUrl = "https://greenmotors.club/?id=abc"
            )
        )
    }

    @Test
    fun browserStorePersistsFilterListsAndManualFiltersAndAdBlockSheetWorks() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val prevLists = BrowserStore.readFilterLists(context)
        val prevManual = BrowserStore.readManualFilters(context)
        try {
            val customList = com.sipun.downly.browser.FilterListSource(
                id = "test-custom",
                title = "Custom Test",
                url = "https://example.com/list.txt",
                enabled = true,
                builtIn = false,
                ruleCount = 42
            )
            BrowserStore.writeFilterLists(context, prevLists + customList)
            assertTrue(BrowserStore.readFilterLists(context).any { it.id == "test-custom" && it.ruleCount == 42 })

            BrowserStore.writeManualFilters(context, "||blocked-manual.example^")
            assertEquals("||blocked-manual.example^", BrowserStore.readManualFilters(context))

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
            composeRule.onNodeWithContentDescription("Browser menu").performClick()
            composeRule.waitUntil(3_000) {
                composeRule.onAllNodesWithText("Browser menu").fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithText("Manage filters", substring = true).performClick()
            composeRule.waitUntil(3_000) {
                composeRule.onAllNodesWithText("AdBlock filters").fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithText("EasyList").assertIsDisplayed()
            composeRule.onNodeWithText("Add").performClick()
            composeRule.onNodeWithText("Subscribe to filter list").assertIsDisplayed()
            composeRule.onNodeWithText("Cancel").performClick()
            composeRule.onNodeWithText("Manual").performClick()
            composeRule.onNodeWithText("Save & apply").assertIsDisplayed()
            composeRule.onNodeWithText("Resources (0)").performClick()
            composeRule.onNodeWithText("Reload the page to inspect blocked and allowed requests.").assertIsDisplayed()
        } finally {
            BrowserStore.writeFilterLists(context, prevLists)
            BrowserStore.writeManualFilters(context, prevManual)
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
            val forwardBounds = composeRule.onNodeWithContentDescription("Forward").fetchSemanticsNode().boundsInRoot
            val reloadBounds = composeRule.onNodeWithContentDescription("Reload")
                .assertIsDisplayed()
                .assertIsNotEnabled()
                .fetchSemanticsNode().boundsInRoot
            val homeBounds = composeRule.onNodeWithContentDescription("Browser home")
                .assertIsDisplayed()
                .fetchSemanticsNode().boundsInRoot
            assertTrue(forwardBounds.left < reloadBounds.left)
            assertTrue(reloadBounds.left < homeBounds.left)
            composeRule.onNodeWithContentDescription("Bookmark").assertDoesNotExist()
            composeRule.onNodeWithContentDescription("Remove bookmark").assertDoesNotExist()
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
            composeRule.onNodeWithText("Bookmarks").performTouchInput {
                swipeRight(startX = left + 2f, endX = right + 600f)
            }
            composeRule.waitForIdle()

            composeRule.onNodeWithText("1").performClick()
            composeRule.waitUntil(3_000) {
                composeRule.onAllNodesWithText("Tabs (1)").fetchSemanticsNodes().isNotEmpty()
            }
            assertTrue(composeRule.onAllNodesWithText("New tab").fetchSemanticsNodes().size >= 2)
            composeRule.onNodeWithText("Start page").assertIsDisplayed()
            composeRule.onNodeWithText("Incognito").assertIsDisplayed()
            composeRule.onNodeWithContentDescription("Close").performClick()
            composeRule.waitForIdle()

            composeRule.onNodeWithContentDescription("Browser menu").performClick()
            composeRule.waitUntil(3_000) {
                composeRule.onAllNodesWithText("Manage filters", substring = true).fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithText("Manage filters", substring = true).performClick()
            composeRule.waitUntil(3_000) {
                composeRule.onAllNodesWithText("AdBlock filters").fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithText("EasyList").assertIsDisplayed()
            composeRule.onNodeWithText("Manual").performClick()
            composeRule.onNodeWithText("Save & apply").assertIsDisplayed()
            composeRule.onNodeWithText("Resources (0)").performClick()
            composeRule.onNodeWithText("Reload the page to inspect blocked and allowed requests.").assertIsDisplayed()
            composeRule.onNodeWithContentDescription("Close").performClick()
        } finally {
            BrowserStore.writeBookmarks(context, prevBookmarks)
        }
    }

    @Test
    fun bookmarkModalCreatesFolderSavesEditsAndRemovesBookmark() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val prevBookmarks = BrowserStore.readBookmarks(context)
        val prevFolders = BrowserStore.readFolders(context)
        val prevHistory = BrowserStore.readHistory(context)
        try {
            BrowserStore.writeBookmarks(context, emptyList())
            BrowserStore.writeFolders(context, emptyList())

            composeRule.setContent {
                DownlyTheme(darkTheme = true, liquidGlass = true) {
                    BrowserScreen(
                        liquidGlass = true,
                        initialUrl = "https://example.com",
                        onBackToHome = {},
                        onFetchInHome = {},
                        onQueueMedia = {}
                    )
                }
            }

            composeRule.onNodeWithContentDescription("Browser menu").performClick()
            composeRule.waitUntil(3_000) {
                composeRule.onAllNodesWithText("Add bookmark").fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithText("Add bookmark").performClick()
            composeRule.waitUntil(3_000) {
                composeRule.onAllNodesWithText("No folder (outside on sheet)").fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithText("Outside").assertIsDisplayed()
            composeRule.onNodeWithText("No folder (outside on sheet)").performClick()
            composeRule.waitUntil(3_000) {
                composeRule.onAllNodesWithText("+ New folder").fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithText("+ New folder").performClick()
            composeRule.onNodeWithText("Folder name").performTextInput("Watch Later")
            composeRule.onNodeWithText("Add").performClick()
            composeRule.waitUntil(3_000) {
                composeRule.onAllNodesWithText("Inside folder").fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithText("Watch Later").assertIsDisplayed()
            composeRule.onNodeWithText("Save").performClick()
            composeRule.waitUntil(3_000) {
                BrowserStore.readBookmarks(context).isNotEmpty()
            }

            val savedFolders = BrowserStore.readFolders(context)
            val watchLater = savedFolders.firstOrNull { it.name == "Watch Later" }
            assertTrue(watchLater != null)
            val savedBookmark = BrowserStore.readBookmarks(context).single()
            assertTrue(savedBookmark.url.startsWith("https://example.com"))
            assertEquals(watchLater!!.id, savedBookmark.folderId)

            composeRule.onNodeWithContentDescription("Browser menu").performClick()
            composeRule.waitUntil(3_000) {
                composeRule.onAllNodesWithText("Edit bookmark").fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithText("Edit bookmark").performClick()
            composeRule.waitUntil(3_000) {
                composeRule.onAllNodesWithText("Update").fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithText("Watch Later").assertIsDisplayed()
            composeRule.onNodeWithText("Remove").performClick()
            composeRule.waitUntil(3_000) {
                BrowserStore.readBookmarks(context).isEmpty()
            }
        } finally {
            BrowserStore.writeFolders(context, prevFolders)
            BrowserStore.writeBookmarks(context, prevBookmarks)
            BrowserStore.writeHistory(context, prevHistory)
        }
    }

    @Test
    fun backClosesActiveTabBeforeExitingBrowser() {
        var exitedHome = false
        composeRule.setContent {
            DownlyTheme(darkTheme = false, liquidGlass = true) {
                BrowserScreen(
                    liquidGlass = true,
                    initialUrl = "",
                    onBackToHome = { exitedHome = true },
                    onFetchInHome = {},
                    onQueueMedia = {}
                )
            }
        }

        composeRule.onNodeWithText("1").performClick()
        composeRule.waitUntil(3_000) {
            composeRule.onAllNodesWithText("New tab").fetchSemanticsNodes().size >= 2
        }
        composeRule.onAllNodesWithText("New tab")[1].performClick()
        composeRule.waitUntil(3_000) {
            composeRule.onAllNodesWithText("2").fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithContentDescription("Back").performClick()
        composeRule.waitUntil(3_000) {
            composeRule.onAllNodesWithText("1").fetchSemanticsNodes().isNotEmpty()
        }
        assertFalse(exitedHome)

        composeRule.onNodeWithContentDescription("Back").performClick()
        assertTrue(exitedHome)
    }

    @Test
    fun browserSessionPreservesTabsAcrossScreenExitAndSupportsCloseAll() {
        val session = BrowserSession()
        var showBrowser by mutableStateOf(true)
        var exitedHome = false

        composeRule.setContent {
            DownlyTheme(darkTheme = true, liquidGlass = true) {
                if (showBrowser) {
                    BrowserScreen(
                        liquidGlass = true,
                        session = session,
                        onBackToHome = { exitedHome = true },
                        onFetchInHome = { showBrowser = false },
                        onQueueMedia = {}
                    )
                }
            }
        }

        composeRule.onNodeWithText("1").performClick()
        composeRule.waitUntil(3_000) {
            composeRule.onAllNodesWithText("New tab").fetchSemanticsNodes().size >= 2
        }
        composeRule.onAllNodesWithText("New tab")[1].performClick()
        composeRule.waitUntil(3_000) {
            composeRule.onAllNodesWithText("2").fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.runOnIdle { showBrowser = false }
        composeRule.waitForIdle()
        assertEquals(2, session.tabs.size)

        composeRule.runOnIdle { showBrowser = true }
        composeRule.waitUntil(3_000) {
            composeRule.onAllNodesWithText("2").fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithText("2").performClick()
        composeRule.waitUntil(3_000) {
            composeRule.onAllNodesWithText("Close all").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Close all").performClick()
        composeRule.waitUntil(3_000) {
            composeRule.onAllNodesWithText("1").fetchSemanticsNodes().isNotEmpty()
        }
        assertEquals(1, session.tabs.size)

        composeRule.onNodeWithContentDescription("Browser menu").performClick()
        composeRule.waitUntil(3_000) {
            composeRule.onAllNodesWithText("Exit & close all tabs").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Exit & close all tabs").performClick()
        assertTrue(exitedHome)
        assertEquals(1, session.tabs.size)
    }
}
