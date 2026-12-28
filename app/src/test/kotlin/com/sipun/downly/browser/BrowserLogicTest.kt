package com.sipun.downly.browser

import com.sipun.downly.presentation.theme.boxBlurArgb
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BrowserLogicTest {
    @Test
    fun adBlockerBlocksKnownHostsSubdomainsAndPathsWithAllowlist() {
        assertTrue(BrowserAdBlocker.isBlocked("https://pagead2.googlesyndication.com/pagead/js/adsbygoogle.js", "https://example.com", true, emptySet()))
        assertTrue(BrowserAdBlocker.isBlocked("https://sub.doubleclick.net/pixel", "https://example.com", true, emptySet()))
        assertTrue(BrowserAdBlocker.isBlocked("https://cdn.example.net/popunder.js", "https://example.com", true, emptySet()))
        assertFalse(BrowserAdBlocker.isBlocked("https://cdn.example.com/movie.mp4", "https://example.com", true, emptySet()))
        assertFalse(BrowserAdBlocker.isBlocked("https://doubleclick.net/ad.js", "https://example.com", false, emptySet()))
        assertFalse(BrowserAdBlocker.isBlocked("https://doubleclick.net/ad.js", "https://www.trusted.org/video", true, setOf("trusted.org")))
        assertTrue(BrowserAdBlocker.isHostAllowlisted("https://m.trusted.org/watch", setOf("trusted.org")))
        assertFalse(BrowserAdBlocker.isHostAllowlisted("https://other.org/watch", setOf("trusted.org")))
    }

    @Test
    fun mediaSnifferResolvesInputsAndDetectsMediaFiles() {
        assertEquals("https://github.com", BrowserMediaSniffer.resolveBrowserInput("github.com"))
        assertEquals("https://www.google.com/s2/favicons?domain=github.com&sz=128", BrowserMediaSniffer.faviconUrlFor("https://www.github.com/repo"))
        assertNull(BrowserMediaSniffer.faviconUrlFor("not a url"))
        assertEquals("https://example.com/test", BrowserMediaSniffer.resolveBrowserInput("https://example.com/test"))
        assertEquals("magnet:?xt=urn:btih:1234", BrowserMediaSniffer.resolveBrowserInput("magnet:?xt=urn:btih:1234"))
        assertTrue(BrowserMediaSniffer.resolveBrowserInput("open source movies").startsWith("https://www.google.com/search?q="))
        assertEquals("", BrowserMediaSniffer.resolveBrowserInput("   "))

        val mp4 = BrowserMediaSniffer.inspectUrl("https://cdn.example.com/Big%20Buck%20Bunny.mp4", contentLength = 10_000_000L)
        assertNotNull(mp4)
        assertEquals("MP4", mp4!!.extension)
        assertEquals("Video", mp4.kind)
        assertEquals("Big Buck Bunny.mp4", mp4.title)
        assertEquals(10_000_000L, mp4.sizeBytes)

        val hls = BrowserMediaSniffer.inspectUrl("https://stream.example.com/master.m3u8")
        assertNotNull(hls)
        assertEquals("Stream", hls!!.kind)

        val magnet = BrowserMediaSniffer.inspectUrl("magnet:?xt=urn:btih:abcdef", fallbackTitle = "Ubuntu")
        assertNotNull(magnet)
        assertEquals("Torrent", magnet!!.kind)

        assertNull(BrowserMediaSniffer.inspectUrl("https://cdn.example.com/app.js"))
        assertNull(BrowserMediaSniffer.inspectUrl("https://cdn.example.com/poster.jpg"))
        assertNull(BrowserMediaSniffer.inspectUrl("https://cdn.example.com/tiny.mp4", contentLength = 1024L))
    }

    @Test
    fun mergeDetectedDeduplicatesAndUpdatesSize() {
        val base = DetectedMedia(url = "https://a/v.mp4", title = "v.mp4", extension = "MP4", kind = "Video")
        val sized = base.copy(sizeBytes = 5_000_000L)
        val merged = BrowserMediaSniffer.mergeDetected(listOf(base), sized)
        assertEquals(1, merged.size)
        assertEquals(5_000_000L, merged.first().sizeBytes)

        val audio = DetectedMedia(url = "https://a/v.ogg", title = "v.ogg", extension = "OGG", kind = "Audio")
        val sorted = BrowserMediaSniffer.mergeDetected(listOf(audio), base)
        assertEquals(listOf("Video", "Audio"), sorted.map { it.kind })
    }

    @Test
    fun storeEncodesAndDecodesBookmarksAndHistorySafely() {
        val bookmarks = listOf(BrowserBookmark(id = "1", title = "Archive", url = "https://archive.org", folderId = "f1"))
        assertEquals(bookmarks, BrowserStore.decodeBookmarks(BrowserStore.encodeBookmarks(bookmarks)))
        assertTrue(BrowserStore.decodeBookmarks("{bad").isEmpty())

        val legacyJson = """[{"id":"1","title":"Archive","url":"https://archive.org","createdAt":10}]"""
        val legacy = BrowserStore.decodeBookmarks(legacyJson)
        assertEquals(1, legacy.size)
        assertNull(legacy.first().folderId)

        val folders = listOf(BookmarkFolder(id = "f1", name = "Anime", createdAt = 20))
        assertEquals(folders, BrowserStore.decodeFolders(BrowserStore.encodeFolders(folders)))
        assertTrue(BrowserStore.decodeFolders("{bad").isEmpty())

        val history = listOf(BrowserHistoryEntry(id = "h1", title = "GitHub", url = "https://github.com"))
        assertEquals(history, BrowserStore.decodeHistory(BrowserStore.encodeHistory(history)))
        assertTrue(BrowserStore.decodeHistory("{bad").isEmpty())
    }

    @Test
    fun folderHelpersCreateRenameMoveAndUnfileSafely() {
        val added = BrowserStore.addFolder(emptyList(), "  Anime  ")
        assertEquals(listOf("Anime"), added.map { it.name })
        assertEquals(added, BrowserStore.addFolder(added, "anime"))
        assertEquals(added, BrowserStore.addFolder(added, "   "))

        val withSecond = BrowserStore.addFolder(added, "Private")
        val animeId = withSecond.first().id
        val renamed = BrowserStore.renameFolder(withSecond, animeId, "Shows")
        assertEquals(listOf("Shows", "Private"), renamed.map { it.name })
        assertEquals(renamed, BrowserStore.renameFolder(renamed, animeId, "private"))
        assertEquals(renamed, BrowserStore.renameFolder(renamed, animeId, ""))

        val bookmarks = listOf(
            BrowserBookmark(id = "b1", title = "A", url = "https://a.example"),
            BrowserBookmark(id = "b2", title = "B", url = "https://b.example")
        )
        val moved = BrowserStore.moveBookmarkToFolder(bookmarks, "b1", animeId)
        assertEquals(animeId, moved.first { it.id == "b1" }.folderId)
        assertNull(moved.first { it.id == "b2" }.folderId)

        val (remainingFolders, unfiledBookmarks) = BrowserStore.deleteFolderAndUnfile(renamed, moved, animeId)
        assertEquals(listOf("Private"), remainingFolders.map { it.name })
        assertNull(unfiledBookmarks.first { it.id == "b1" }.folderId)
        assertEquals(2, unfiledBookmarks.size)
    }

    @Test
    fun boxBlurArgbBlursSharpEdgeAndPreservesSolidColor() {
        val solid = IntArray(16 * 16) { 0xFF336699.toInt() }
        boxBlurArgb(solid, 16, 16, radius = 2)
        assertTrue(solid.all { it == 0xFF336699.toInt() })

        val edge = IntArray(20 * 10) { idx -> if (idx % 20 < 10) 0xFF000000.toInt() else 0xFFFFFFFF.toInt() }
        boxBlurArgb(edge, 20, 10, radius = 2)
        val leftOfEdge = edge[5 * 20 + 9] and 0xFF
        val rightOfEdge = edge[5 * 20 + 10] and 0xFF
        assertTrue(leftOfEdge in 1..254)
        assertTrue(rightOfEdge in 1..254)
        assertTrue(rightOfEdge > leftOfEdge)
    }
}
