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
        assertTrue(BrowserAdBlocker.isBlocked("https://ed.handsabdal.com/r8QYcxdOKBc/131627", "https://new19.hdhub4u.cl", true, emptySet()))
        assertTrue(BrowserAdBlocker.isBlocked("https://cvt-s2.agl002.online/o/s/e76a9373ce91219b49a6044fc2da252e.js", "https://new19.hdhub4u.cl", true, emptySet()))
        assertTrue(BrowserAdBlocker.isBlocked("https://x.agl099.site/o/s/0123456789abcdef0123456789abcdef.js", "https://new19.hdhub4u.cl", true, emptySet()))
        assertTrue(BrowserAdBlocker.isBlocked("https://cdn.example.net/o/s/e76a9373ce91219b49a6044fc2da252e.js", "https://new19.hdhub4u.cl", true, emptySet()))
        assertTrue(BrowserAdBlocker.isBlocked("https://sads.adsboosters.xyz/45853c7768b73459d33b659b9837a869.js", "https://greenmotors.cc", true, emptySet()))
        assertTrue(BrowserAdBlocker.isBlocked("https://ukankingwithea.com/", "https://hdplay4u.net", true, emptySet()))
        assertTrue(BrowserAdBlocker.isBlocked("https://d7oc8z3lu6svo.cloudfront.net/?lzcod=1740695", "https://hdplay4u.net", true, emptySet()))
        assertTrue(BrowserAdBlocker.isBlocked("https://d3h4vtr7axmx3p.cloudfront.net/?rtvhd=1142489", "https://greenmotors.cc", true, emptySet()))
        assertTrue(BrowserAdBlocker.isBlocked("https://scripts.cleverwebserver.com/5c331aac4ed7df6d91074fd332f8891a.js", "https://4khdhub.lol", true, emptySet()))
        assertTrue(BrowserAdBlocker.isBlocked("https://win.parimatchs-casinos.com/in/casino/adult-wheel/", "https://xanimeporn.com", true, emptySet()))
        assertTrue(BrowserAdBlocker.isBlocked("https://media.scrtsai.com/vast.xml?g=twinred_pps", "https://xanimeporn.com", true, emptySet()))
        assertTrue(BrowserAdBlocker.isBlocked("https://cdn1.traffichaus.com/scripts/v5.20.5/videojs_ima.js", "https://xanimeporn.com", true, emptySet()))
        assertTrue(BrowserAdBlocker.isBlocked("https://4.adsco.re/", "https://xanimeporn.com", true, emptySet()))
        assertTrue(BrowserAdBlocker.isBlocked("https://dodgyfactoidprecut.com/bn.js", "https://xanimeporn.com", true, emptySet()))
        assertTrue(BrowserAdBlocker.isBlocked("https://bobsleddomesticglandular.com/on.js", "https://xanimeporn.com", true, emptySet()))
        assertTrue(BrowserAdBlocker.isBlocked("https://nappyonsetstiffness.com/on.js", "https://xanimeporn.com", true, emptySet()))
        assertTrue(BrowserAdBlocker.isBlocked("https://wingsmob.com/1/e5e8dd1c9c149a5e60b72911a0f16acf", "https://4khdhub.lol", true, emptySet()))
        assertTrue(BrowserAdBlocker.isBlocked("https://awta.swettry.com/global/landpage/_assets/_shared/Page.js", "https://4khdhub.lol", true, emptySet()))
        assertTrue(BrowserAdBlocker.isBlocked("https://gatsmamilla.com/1clkn/48786", "https://ouo.press", true, emptySet()))
        assertTrue(BrowserAdBlocker.isBlocked("https://rotating-ad.example/1clkn/99999", "https://ouo.press", true, emptySet()))
        assertTrue(BrowserAdBlocker.isBlocked("https://go.dafabet.com/promo", "https://ouo.press", true, emptySet()))
        assertTrue(BrowserAdBlocker.isBlocked("https://twesirrukxa.de/xzojmuoj/atltcelt", "https://hanime.moe", true, emptySet()))
        assertTrue(BrowserAdBlocker.isBlocked("https://funyme.com/prelanders/clickbox/index.html", "https://hanime.moe", true, emptySet()))
        assertTrue(BrowserAdBlocker.isBlocked("https://www.youtube.com/ytcs/adinteraction?label=videoplaytime100", "https://m.youtube.com", true, emptySet()))
        assertTrue(BrowserAdBlocker.isBlocked("https://www.youtube.com/api/stats/ads?ns=yt", "https://m.youtube.com", true, emptySet()))
        assertTrue(BrowserAdBlocker.isBlocked("https://m.youtube.com/youtubei/v1/player/ad_break", "https://m.youtube.com", true, emptySet()))
        assertTrue(BrowserAdBlocker.buildCosmeticJs("https://m.youtube.com/watch?v=abc").contains("downly-yt-adblock-css"))
        assertFalse(BrowserAdBlocker.buildCosmeticJs("https://example.com/").contains("downly-yt-adblock-css"))
        assertFalse(BrowserAdBlocker.isBlocked("https://d12345.cloudfront.net/video/episode1.mp4", "https://example.com", true, emptySet()))
        assertFalse(BrowserAdBlocker.isBlocked("https://example.com/articles/ad-banner-guide", "https://example.com", true, emptySet(), isMainFrame = true))
        assertEquals(
            BrowserAdBlocker.PopupAction.OPEN_TAB,
            BrowserAdBlocker.resolvePopupAction("https://hdplay4u.net/series/tt13918446/s-01/ep-01", "https://new19.hdhub4u.cl", true, emptySet())
        )
        assertEquals(
            BrowserAdBlocker.PopupAction.BLOCK,
            BrowserAdBlocker.resolvePopupAction("https://random-ad.example/i2fyQ6ERXHhM9/141561?param_5=3689", "https://greenmotors.cc", true, emptySet())
        )
        assertEquals(
            BrowserAdBlocker.PopupAction.BLOCK,
            BrowserAdBlocker.resolvePopupAction(
                targetUrl = "https://hijack.example/promo",
                pageUrl = "https://new19.hdhub4u.cl",
                enabled = true,
                allowlistedHosts = emptySet(),
                anchorUrl = "https://greenmotors.club/?id=abc"
            )
        )
        assertEquals(
            BrowserAdBlocker.PopupAction.OPEN_TAB,
            BrowserAdBlocker.resolvePopupAction(
                targetUrl = "https://sub.greenmotors.club/?id=abc",
                pageUrl = "https://new19.hdhub4u.cl",
                enabled = true,
                allowlistedHosts = emptySet(),
                anchorUrl = "https://greenmotors.club/?id=abc"
            )
        )
        assertEquals(
            BrowserAdBlocker.PopupAction.BLOCK,
            BrowserAdBlocker.resolvePopupAction("https://1xbet.com/promo", "https://new19.hdhub4u.cl", true, emptySet())
        )
        assertEquals(
            BrowserAdBlocker.PopupAction.MAGNET,
            BrowserAdBlocker.resolvePopupAction("magnet:?xt=urn:btih:1234", "https://new19.hdhub4u.cl", true, emptySet())
        )
        assertEquals(
            BrowserAdBlocker.PopupAction.WAIT,
            BrowserAdBlocker.resolvePopupAction("about:blank", "https://new19.hdhub4u.cl", true, emptySet())
        )
        assertEquals(
            BrowserAdBlocker.PopupAction.IGNORE,
            BrowserAdBlocker.resolvePopupAction("intent://open", "https://new19.hdhub4u.cl", true, emptySet())
        )
        assertTrue(BrowserAdBlocker.COSMETIC_HIDE_JS.contains("downly-adblock-css"))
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

    @Test
    fun adBlockEngineSupportsHostsNetworkExceptionsModifiersPopupsAndCosmetics() {
        val rules = listOf(
            "! Title: Test Filter List",
            "[Adblock Plus 2.0]",
            "0.0.0.0 localhost",
            "0.0.0.0 tracker.example.com # inline comment",
            "127.0.0.1 ads.beta.org",
            "||adserver.net^",
            "||cdn.example.com/ads/*\$script,third-party",
            "@@||cdn.example.com/ads/player.js\$script,domain=good.com",
            "||forced.net^\$important",
            "@@||forced.net^",
            "*\$popup,domain=poppy.site",
            "||bad.unsupported^\$redirect=noopjs",
            "example.com##+js(set-constant, x, false)",
            "##.global-ad-box",
            "news.site##.sticky-banner",
            "news.site#@#.global-ad-box",
            "~safe.site##.nag-overlay"
        )
        assertEquals("Test Filter List", AdBlockEngine.extractListTitle(rules.asSequence()))
        val engine = AdBlockEngine.parse(listOf(rules.asSequence()))

        assertEquals(
            AdBlockDecision.BLOCKED,
            engine.evaluate("https://sub.tracker.example.com/pixel", "https://news.site", AdBlockResourceType.IMAGE).decision
        )
        assertEquals(
            AdBlockDecision.ALLOWED,
            engine.evaluate("https://localhost/api", "https://news.site", AdBlockResourceType.XHR).decision
        )
        assertEquals(
            AdBlockDecision.BLOCKED,
            engine.evaluate("https://ads.beta.org/b.js", "https://news.site", AdBlockResourceType.SCRIPT).decision
        )
        assertEquals(
            AdBlockDecision.BLOCKED,
            engine.evaluate("https://cdn.example.com/ads/slot.js", "https://news.site", AdBlockResourceType.SCRIPT).decision
        )
        assertEquals(
            AdBlockDecision.ALLOWED,
            engine.evaluate("https://cdn.example.com/ads/slot.js", "https://cdn.example.com", AdBlockResourceType.SCRIPT).decision
        )
        assertEquals(
            AdBlockDecision.ALLOWED,
            engine.evaluate("https://cdn.example.com/ads/slot.png", "https://news.site", AdBlockResourceType.IMAGE).decision
        )
        assertEquals(
            AdBlockDecision.ALLOWED_EXCEPTION,
            engine.evaluate("https://cdn.example.com/ads/player.js", "https://good.com", AdBlockResourceType.SCRIPT).decision
        )
        assertEquals(
            AdBlockDecision.BLOCKED,
            engine.evaluate("https://forced.net/ad.js", "https://news.site", AdBlockResourceType.SCRIPT).decision
        )
        assertEquals(
            AdBlockDecision.BLOCKED,
            engine.evaluate("https://anything.example/promo", "https://poppy.site", AdBlockResourceType.POPUP).decision
        )
        assertEquals(
            AdBlockDecision.ALLOWED,
            engine.evaluate("https://anything.example/promo", "https://other.site", AdBlockResourceType.POPUP).decision
        )
        assertEquals(
            AdBlockDecision.ALLOWED,
            engine.evaluate("https://bad.unsupported/a.js", "https://news.site", AdBlockResourceType.SCRIPT).decision
        )

        val newsSelectors = engine.buildCosmeticSelectors("https://www.news.site/article")
        assertTrue(newsSelectors.contains(".sticky-banner"))
        assertFalse(newsSelectors.contains(".global-ad-box"))
        assertTrue(newsSelectors.contains(".nag-overlay"))

        val safeSelectors = engine.buildCosmeticSelectors("https://safe.site/home")
        assertTrue(safeSelectors.contains(".global-ad-box"))
        assertFalse(safeSelectors.contains(".nag-overlay"))
        assertTrue(AdBlockEngine.buildCosmeticInjectionJs(newsSelectors).contains("downly-filter-css"))
    }

    @Test
    fun subscribeLinksAndResourceTypesParseCorrectly() {
        val abp = AdBlockEngine.parseSubscribeLink("abp:subscribe?location=https%3A%2F%2Feasylist.to%2Feasylist%2Feasylist.txt&title=EasyList+Custom")
        assertEquals("https://easylist.to/easylist/easylist.txt", abp?.location)
        assertEquals("EasyList Custom", abp?.title)

        val ubo = AdBlockEngine.parseSubscribeLink("ubo:subscribe?location=https://small.oisd.nl/")
        assertEquals("https://small.oisd.nl/", ubo?.location)
        assertNull(ubo?.title)

        val web = AdBlockEngine.parseSubscribeLink("https://subscribe.adblockplus.org/?location=https%3A%2F%2Fexample.com%2Flist.txt&title=Demo")
        assertEquals("https://example.com/list.txt", web?.location)
        assertEquals("Demo", web?.title)

        assertNull(AdBlockEngine.parseSubscribeLink("abp:subscribe?location=javascript:alert(1)"))
        assertNull(AdBlockEngine.parseSubscribeLink("https://example.com/page"))

        assertEquals(AdBlockResourceType.DOCUMENT, AdBlockEngine.inferResourceType("https://example.com", "text/html", true))
        assertEquals(AdBlockResourceType.SCRIPT, AdBlockEngine.inferResourceType("https://cdn.example/app.js?v=1", "*/*", false))
        assertEquals(AdBlockResourceType.IMAGE, AdBlockEngine.inferResourceType("https://cdn.example/a", "image/webp", false))
        assertEquals(AdBlockResourceType.STYLESHEET, AdBlockEngine.inferResourceType("https://cdn.example/s.css", "*/*", false))
        assertEquals(AdBlockResourceType.MEDIA, AdBlockEngine.inferResourceType("https://cdn.example/v.m3u8", "*/*", false))
        assertTrue(AdBlockEngine.sameRegistrableDomain("sub.site.co.uk", "www.site.co.uk"))
        assertFalse(AdBlockEngine.sameRegistrableDomain("a.co.uk", "b.co.uk"))
    }

    @Test
    fun defaultFilterListsAreUniqueOrderedAndUseHttps() {
        val lists = AdBlockEngine.defaultFilterLists()
        val ids = lists.map { it.id }
        assertEquals(ids.size, ids.toSet().size)
        assertEquals(21, lists.size)
        assertTrue(lists.all { it.url.startsWith("https://") && it.builtIn })

        assertTrue(lists.all { it.enabled })

        val expectedNewIds = setOf(
            "ublock-filters",
            "ublock-unbreak",
            "ublock-quick-fixes",
            "ublock-resource-abuse",
            "ublock-badware",
            "ublock-privacy",
            "adguard-base",
            "adguard-tracking",
            "adguard-popup-overlays",
            "adguard-social",
            "adblock-warning-removal",
            "aaklist",
            "fanboy-indian",
            "oisd-big",
            "hagezi-pro"
        )
        assertTrue(ids.containsAll(expectedNewIds))

        val megaIndex = listOf("oisd-big", "hagezi-pro", "adguard-tracking").minOf { ids.indexOf(it) }
        listOf("ublock-unbreak", "ublock-quick-fixes", "adblock-warning-removal", "easylist", "adguard-popup-overlays").forEach { id ->
            assertTrue("Expected $id before mega-lists", ids.indexOf(id) in 0 until megaIndex)
        }
    }

    @Test
    fun parseLinkProbeJsonHandlesQuotedJsonFallbacksAndImages() {
        val raw = "\"{\\\"href\\\":\\\"https://example.com/file\\\",\\\"text\\\":\\\"  Download\\n  Now  \\\",\\\"img\\\":\\\"https://example.com/p.png\\\"}\""
        val parsed = parseLinkProbeJson(raw, fallbackUrl = "")
        assertNotNull(parsed)
        assertEquals("https://example.com/file", parsed!!.url)
        assertEquals("Download Now", parsed.text)
        assertEquals("https://example.com/p.png", parsed.imageUrl)

        val fallback = parseLinkProbeJson("null", fallbackUrl = "https://fallback.example/item")
        assertNotNull(fallback)
        assertEquals("https://fallback.example/item", fallback!!.url)
        assertEquals("", fallback.text)

        val imageOnly = parseLinkProbeJson("{bad", fallbackUrl = "", fallbackImageUrl = "https://img.example/a.jpg")
        assertNotNull(imageOnly)
        assertEquals("https://img.example/a.jpg", imageOnly!!.url)
        assertEquals("https://img.example/a.jpg", imageOnly.imageUrl)

        assertNull(parseLinkProbeJson("null", fallbackUrl = "", fallbackImageUrl = ""))
    }

    @Test
    fun browserSessionKeepsTabsOnDetachAndResetsOnCloseAll() {
        val session = BrowserSession("https://example.com")
        val firstId = session.activeTabId
        val second = BrowserTab(url = "https://second.example", title = "Second", incognito = true)
        session.tabs = session.tabs + second
        session.activeTabId = second.id

        session.detachAllWebViews()
        assertEquals(2, session.tabs.size)
        assertEquals(second.id, session.activeTabId)

        session.closeTab(second.id)
        assertEquals(1, session.tabs.size)
        assertEquals(firstId, session.activeTabId)

        val third = BrowserTab(url = "https://third.example", title = "Third")
        session.tabs = session.tabs + third
        session.activeTabId = third.id

        session.closeAllTabs()
        assertEquals(1, session.tabs.size)
        assertEquals("", session.activeTab().url)
        assertFalse(session.activeTab().incognito)
    }

    @Test
    fun adBlockEngineKeepsCosmeticExceptionsAndRejectsBadSelectors() {
        val rules = listOf(
            "~www.example.com##.nag-overlay",
            "##^script:has-text(ad)",
            "##?div:matches-path(/ads)"
        )
        val engine = AdBlockEngine.parse(listOf(rules.asSequence()))
        assertFalse(engine.buildCosmeticSelectors("https://www.example.com/page").contains(".nag-overlay"))
        assertTrue(engine.buildCosmeticSelectors("https://other.example/page").contains(".nag-overlay"))
        assertTrue(engine.buildCosmeticSelectors("https://other.example/page").none { it.startsWith("^") || it.startsWith("?") })
    }

    @Test
    fun adBlockEngineDoesNotTurnExcessAllowRulesIntoBlockRules() {
        val allows = (1..4100).map { "@@/allow-only-$it.js\$script" }
        val engine = AdBlockEngine.parse(listOf(allows.asSequence()))
        assertEquals(
            AdBlockDecision.ALLOWED,
            engine.evaluate("https://cdn.example/allow-only-4050.js", "https://news.site", AdBlockResourceType.SCRIPT).decision
        )
    }

    @Test
    fun userAgentReloadCheckPreventsInfiniteLoopOnDefaultMobileUa() {
        val defaultMobileUa = "Mozilla/5.0 (Linux; Android 15; SM-S918B) AppleWebKit/537.36 Mobile Safari/537.36"
        val desktopUa = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"

        assertFalse(com.sipun.downly.presentation.screens.shouldReloadForUserAgent(defaultMobileUa, desktopMode = false))
        assertFalse(com.sipun.downly.presentation.screens.shouldReloadForUserAgent(null, desktopMode = false))
        assertTrue(com.sipun.downly.presentation.screens.shouldReloadForUserAgent(defaultMobileUa, desktopMode = true))
        assertFalse(com.sipun.downly.presentation.screens.shouldReloadForUserAgent(desktopUa, desktopMode = true))
        assertTrue(com.sipun.downly.presentation.screens.shouldReloadForUserAgent(desktopUa, desktopMode = false))
    }
}
