package com.sipun.downly.browser

import android.content.Context
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import java.util.Locale

object BrowserAdBlocker {
    private const val MAX_LIST_BYTES = 25L * 1024L * 1024L
    private const val CONNECT_TIMEOUT_MS = 15_000
    private const val READ_TIMEOUT_MS = 30_000

    @Volatile
    private var compiledEngine: AdBlockEngine? = null

    @Volatile
    var activeRuleCount: Int = 0
        private set

    @Volatile
    var activeListCount: Int = 0
        private set
    private val blockedHosts = setOf(
        "doubleclick.net",
        "googlesyndication.com",
        "googleadservices.com",
        "googletagservices.com",
        "google-analytics.com",
        "googletagmanager.com",
        "adservice.google.com",
        "pagead2.googlesyndication.com",
        "ads.youtube.com",
        "adnxs.com",
        "adsrvr.org",
        "adroll.com",
        "taboola.com",
        "outbrain.com",
        "popads.net",
        "popcash.net",
        "propellerads.com",
        "exoclick.com",
        "juicyads.com",
        "trafficjunky.net",
        "mgid.com",
        "revcontent.com",
        "criteo.com",
        "criteo.net",
        "pubmatic.com",
        "rubiconproject.com",
        "openx.net",
        "casalemedia.com",
        "advertising.com",
        "scorecardresearch.com",
        "quantserve.com",
        "hotjar.com",
        "moatads.com",
        "amazon-adsystem.com",
        "facebook.net",
        "connect.facebook.net",
        "adcolony.com",
        "unityads.unity3d.com",
        "applovin.com",
        "vungle.com",
        "ironsrc.com",
        "chartboost.com",
        "yieldmo.com",
        "sharethrough.com",
        "bidswitch.net",
        "smartadserver.com",
        "adform.net",
        "adsterra.com",
        "highperformanceformat.com",
        "effectivegatecpm.com",
        "profitableratecpm.com",
        "onclickads.net",
        "clickadu.com",
        "hilltopads.net",
        "monetag.com",
        "a-ads.com",
        "handsabdal.com",
        "agl001.online",
        "agl002.online",
        "agl003.online",
        "agl004.online",
        "adcash.com",
        "acscdn.com",
        "acint.net",
        "alwingulla.com",
        "nap5k.com",
        "galaksion.com",
        "onmarshtomorrow.com",
        "exosrv.com",
        "realsrv.com",
        "magsrv.com",
        "tsyndicate.com",
        "trafficstars.com",
        "pemsrv.com",
        "adtng.com",
        "adskeeper.com",
        "yllix.com",
        "bidvertiser.com",
        "popmyads.com",
        "plugrush.com",
        "onclickperformance.com",
        "onclkds.com",
        "pushame.com",
        "propellerclick.com",
        "dolohen.com",
        "tzegilo.com",
        "1xbet.com",
        "1xbet.in",
        "melbet.com",
        "mostbet.com",
        "parimatch.com",
        "adsboosters.xyz",
        "ukankingwithea.com",
        "rirki.com",
        "073m.com",
        "meet-vandjo.site",
        "adsco.re",
        "cleverwebserver.com",
        "traffichaus.com",
        "swettry.com",
        "wingsmob.com",
        "scrtsai.com",
        "dodgyfactoidprecut.com",
        "bobsleddomesticglandular.com",
        "nappyonsetstiffness.com",
        "imasdk.googleapis.com",
        "gatsmamilla.com",
        "twesirrukxa.de",
        "funyme.com"
    )

    private val blockedHostRegexes = listOf(
        Regex("""^(?:[a-z0-9-]+\.)*agl\d{3,}\.(?:online|site|xyz|top|live|club)$"""),
        Regex("""^(?:[a-z0-9-]+\.)*(?:adangle|adsterra|popads|popcash|exoclick|propellerads|onclickads|clickadu|hilltopads|monetag|parimatch|dafabet|1xbet|melbet|mostbet)[a-z0-9-]*\.[a-z]{2,}$""")
    )

    private val blockedPathTokens = listOf(
        "/pagead/",
        "/adserver",
        "/popunder",
        "/popup.js",
        "/pop.js",
        "/pops/",
        "/prebid",
        "/doubleclick/",
        "/adsbygoogle",
        "/show_ads",
        "/inpagepush",
        "/1clkn/",
        "/ytcs/adinteraction",
        "/api/stats/ads",
        "/youtubei/v1/player/ad_break",
        "/native_ad",
        "/interstitial",
        "/vast.xml",
        "/banner_ad",
        "/ad-banner",
        "/rtb/"
    )

    private val blockedScriptPathRegex = Regex("""/o/s/[0-9a-f]{24,}\.js(?:$|\?)""")
    private val blockedAdUrlRegexes = listOf(
        Regex("""^https?://[a-z0-9]+\.cloudfront\.net/\?[a-z]{4,6}=\d{6,}(?:&|$)"""),
        Regex("""^https?://[^/]+/[a-z0-9]{10,}/\d{5,}(?:$|\?)""")
    )

    const val COSMETIC_HIDE_JS = """
(function() {
  var css = [
    'ins.adsbygoogle',
    'ins[data-cp-host]',
    'ins[data-cp-domain]',
    'ins[data-key][data-cp-host]',
    '[data-ad-slot]',
    '[data-ad-client]',
    '[id^="div-gpt-ad"]',
    '[id^="google_ads_iframe"]',
    'iframe[id^="aswift_"]',
    'iframe[src*="doubleclick.net"]',
    'iframe[src*="googlesyndication.com"]',
    'iframe[src*="adsterra"]',
    '[class*="ad-sticky" i]',
    '[class*="sticky-ad" i]',
    '[class*="floating-ad" i]',
    '[id*="sticky-ad" i]',
    '[id*="ad-bottom" i]',
    '[id*="ad_bottom" i]',
    '[class*="bottom-ad" i]',
    '[class*="adangle" i]',
    '[id*="adangle" i]',
    'a[href*="1xbet" i]',
    'a[href*="melbet" i]',
    'a[href*="mostbet" i]',
    'a[href*="parimatch" i]',
    'a[href*="dafabet" i]',
    'img[src*="1xbet" i]',
    'img[alt*="1xbet" i]',
    'img[src*="melbet" i]',
    'img[alt*="melbet" i]',
    'img[src*="dafabet" i]',
    'img[alt*="dafabet" i]'
  ].join(',') + '{display:none!important;visibility:hidden!important;height:0!important;min-height:0!important;pointer-events:none!important;}';
  var root = document.head || document.documentElement;
  if (root && !document.getElementById('downly-adblock-css')) {
    var style = document.createElement('style');
    style.id = 'downly-adblock-css';
    style.textContent = css;
    root.appendChild(style);
  }
  function sweep() {
    document.querySelectorAll('a[href*="1xbet" i],a[href*="melbet" i],a[href*="mostbet" i],a[href*="parimatch" i],a[href*="dafabet" i],img[alt*="1xbet" i],img[alt*="dafabet" i],ins[data-cp-host]').forEach(function(el) {
      var node = el;
      for (var i = 0; i < 4 && node && node !== document.body; i++) {
        var pos = '';
        try { pos = getComputedStyle(node).position; } catch (e) {}
        if (pos === 'fixed' || pos === 'sticky') {
          node.style.setProperty('display', 'none', 'important');
          return;
        }
        node = node.parentElement;
      }
      el.style.setProperty('display', 'none', 'important');
    });
  }
  sweep();
  if (!window.__downlyAdSweep && document.documentElement && window.MutationObserver) {
    window.__downlyAdSweep = true;
    var timer = null;
    new MutationObserver(function() {
      if (timer) return;
      timer = setTimeout(function() { timer = null; sweep(); }, 250);
    }).observe(document.documentElement, {childList: true, subtree: true});
  }
})();
"""

    fun extractHost(url: String): String? = AdBlockEngine.extractHost(url)

    private val rebuildLock = Any()

    internal fun rebuildNow(context: Context): Pair<Int, Int> = synchronized(rebuildLock) {
        val lists = BrowserStore.readFilterLists(context)
        val enabledFiles = lists.filter { it.enabled }.map { BrowserStore.filterListFile(context, it.id) }.filter { it.isFile && it.length() > 0L }
        val manual = BrowserStore.readManualFilters(context)
        val readers = enabledFiles.mapNotNull { file ->
            runCatching { file.bufferedReader() }.getOrNull()
        }
        val engine = try {
            val sequences = readers.map { it.lineSequence() } + listOf(manual.lineSequence())
            AdBlockEngine.parse(sequences)
        } finally {
            readers.forEach { reader -> try { reader.close() } catch (_: Exception) {} }
        }
        compiledEngine = engine
        activeRuleCount = engine.ruleCount
        activeListCount = lists.count { it.enabled }
        activeListCount to activeRuleCount
    }

    internal fun downloadList(context: Context, source: FilterListSource): FilterListSource {
        val uri = runCatching { URI(source.url) }.getOrNull()
        val scheme = uri?.scheme?.lowercase(Locale.ROOT)
        if (scheme != "https" && scheme != "http") {
            return source.copy(lastError = "Only http/https filter URLs are supported")
        }
        val target = BrowserStore.filterListFile(context, source.id)
        val temp = File(target.parentFile, "${target.name}.part")
        var connection: HttpURLConnection? = null
        return try {
            connection = (URL(source.url).openConnection() as HttpURLConnection).apply {
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", "Downly-Android")
                setRequestProperty("Accept", "text/plain,*/*")
            }
            val code = connection.responseCode
            if (code !in 200..299) throw IOException("HTTP $code")
            if (connection.contentLengthLong > MAX_LIST_BYTES) throw IOException("List exceeds 25 MB limit")
            connection.inputStream.use { input ->
                FileOutputStream(temp).use { output ->
                    val buffer = ByteArray(32 * 1024)
                    var total = 0L
                    while (true) {
                        val read = input.read(buffer)
                        if (read < 0) break
                        total += read
                        if (total > MAX_LIST_BYTES) throw IOException("List exceeds 25 MB limit")
                        output.write(buffer, 0, read)
                    }
                    output.fd.sync()
                }
            }
            if (!temp.isFile || temp.length() == 0L) throw IOException("Downloaded list is empty")
            if (target.exists()) target.delete()
            if (!temp.renameTo(target)) throw IOException("Could not save filter list")
            val parsedCount = target.bufferedReader().use { AdBlockEngine.parse(listOf(it.lineSequence())).ruleCount }
            val detectedTitle = if (source.title.isBlank() || source.title == source.url) {
                target.bufferedReader().use { AdBlockEngine.extractListTitle(it.lineSequence()) }
            } else null
            source.copy(
                title = detectedTitle ?: source.title.ifBlank { uri.host ?: source.url },
                ruleCount = parsedCount,
                lastUpdatedAt = System.currentTimeMillis(),
                lastError = null
            )
        } catch (error: Exception) {
            temp.delete()
            source.copy(lastError = error.message?.take(120) ?: "Download failed")
        } finally {
            connection?.disconnect()
        }
    }

    internal fun refreshAllLists(context: Context, onlyMissing: Boolean = false): List<FilterListSource> {
        val initial = BrowserStore.readFilterLists(context)
        val downloadedById = initial.mapNotNull { item ->
            val file = BrowserStore.filterListFile(context, item.id)
            val missing = !file.isFile || file.length() == 0L
            if (item.enabled && (!onlyMissing || missing)) {
                item.id to downloadList(context, item)
            } else null
        }.toMap()
        val merged = synchronized(rebuildLock) {
            val latest = BrowserStore.readFilterLists(context)
            val next = latest.map { item ->
                val fresh = downloadedById[item.id] ?: return@map item
                fresh.copy(enabled = item.enabled, title = item.title.ifBlank { fresh.title })
            }
            BrowserStore.writeFilterLists(context, next)
            next
        }
        rebuildNow(context)
        return merged
    }

    internal fun buildCosmeticJs(pageUrl: String?): String {
        val base = buildString {
            append(COSMETIC_HIDE_JS)
            val pageHost = pageUrl?.let(::extractHost)
            if (pageHost != null && hostMatches(pageHost, "youtube.com")) {
                append('\n')
                append(YOUTUBE_AD_SKIP_JS)
            }
        }
        val extra = compiledEngine?.buildCosmeticSelectors(pageUrl).orEmpty()
        if (extra.isEmpty()) return base
        return base + "\n" + AdBlockEngine.buildCosmeticInjectionJs(extra)
    }

    internal const val YOUTUBE_AD_SKIP_JS = """
(function() {
  var css = [
    'ytm-ad-slot-renderer',
    'ytm-promoted-sparkles-web-renderer',
    'ytm-promoted-video-renderer',
    'ytm-companion-slot-renderer',
    'ytm-in-feed-ad-layout-renderer',
    'ytm-banner-promo-renderer',
    'ytm-statement-banner-renderer',
    'ytd-ad-slot-renderer',
    'ytd-in-feed-ad-layout-renderer',
    'ytd-banner-promo-renderer-background',
    '.ytp-ad-overlay-container',
    '.ytp-ad-message-container'
  ].join(',') + '{display:none!important;visibility:hidden!important;height:0!important;min-height:0!important;pointer-events:none!important;}';
  var root = document.head || document.documentElement;
  if (root && !document.getElementById('downly-yt-adblock-css')) {
    var style = document.createElement('style');
    style.id = 'downly-yt-adblock-css';
    style.textContent = css;
    root.appendChild(style);
  }
  if (window.__downlyYtAdSkip) return;
  window.__downlyYtAdSkip = true;
  setInterval(function() {
    var skip = document.querySelector('.ytp-skip-ad-button,.ytp-ad-skip-button,.ytp-ad-skip-button-modern,.ytp-ad-overlay-close-button');
    if (skip && typeof skip.click === 'function') skip.click();
    var video = document.querySelector('video');
    if (!video) return;
    var adActive = !!document.querySelector('.html5-video-player.ad-showing,.html5-video-player.ad-interrupting');
    if (adActive) {
      if (window.__downlyYtWasMuted === undefined) window.__downlyYtWasMuted = video.muted;
      video.muted = true;
      if (isFinite(video.duration) && video.duration > 0) {
        video.currentTime = video.duration;
      }
    } else if (window.__downlyYtWasMuted !== undefined) {
      video.muted = window.__downlyYtWasMuted;
      window.__downlyYtWasMuted = undefined;
    }
  }, 250);
})();
"""

    internal fun evaluateRequest(
        requestUrl: String,
        pageUrl: String?,
        enabled: Boolean,
        allowlistedHosts: Set<String>,
        resourceType: AdBlockResourceType = AdBlockResourceType.OTHER
    ): AdBlockMatch {
        if (!enabled) return AdBlockMatch(AdBlockDecision.ALLOWED)
        val pageHost = pageUrl?.let(::extractHost)
        if (pageHost != null && allowlistedHosts.any { hostMatches(pageHost, it) }) {
            return AdBlockMatch(AdBlockDecision.ALLOWED_EXCEPTION, "Site paused")
        }
        val engineMatch = compiledEngine?.evaluate(requestUrl, pageUrl, resourceType)
        if (engineMatch != null && engineMatch.decision != AdBlockDecision.ALLOWED) return engineMatch
        val reqHost = extractHost(requestUrl) ?: return AdBlockMatch(AdBlockDecision.ALLOWED)
        if (blockedHosts.any { hostMatches(reqHost, it) } ||
            blockedHostRegexes.any { it.matches(reqHost) }
        ) return AdBlockMatch(AdBlockDecision.BLOCKED, "||$reqHost^")
        if (resourceType == AdBlockResourceType.DOCUMENT) return AdBlockMatch(AdBlockDecision.ALLOWED)
        val lower = requestUrl.lowercase(Locale.ROOT)
        blockedPathTokens.firstOrNull { lower.contains(it) }?.let {
            return AdBlockMatch(AdBlockDecision.BLOCKED, it)
        }
        if (blockedScriptPathRegex.containsMatchIn(lower)) {
            return AdBlockMatch(AdBlockDecision.BLOCKED, "script-hash")
        }
        if (blockedAdUrlRegexes.any { it.containsMatchIn(lower) }) {
            return AdBlockMatch(AdBlockDecision.BLOCKED, "ad-pattern")
        }
        return AdBlockMatch(AdBlockDecision.ALLOWED)
    }

    fun isBlocked(
        requestUrl: String,
        pageUrl: String?,
        enabled: Boolean,
        allowlistedHosts: Set<String>,
        isMainFrame: Boolean = false
    ): Boolean = evaluateRequest(
        requestUrl = requestUrl,
        pageUrl = pageUrl,
        enabled = enabled,
        allowlistedHosts = allowlistedHosts,
        resourceType = if (isMainFrame) AdBlockResourceType.DOCUMENT else AdBlockResourceType.OTHER
    ).decision == AdBlockDecision.BLOCKED

    fun resolvePopupAction(
        targetUrl: String,
        pageUrl: String?,
        enabled: Boolean,
        allowlistedHosts: Set<String>,
        anchorUrl: String? = null
    ): PopupAction {
        val clean = targetUrl.trim()
        if (clean.isBlank() || clean.equals("about:blank", ignoreCase = true)) return PopupAction.WAIT
        if (clean.startsWith("magnet:?", ignoreCase = true)) return PopupAction.MAGNET
        if (enabled && !isHostAllowlisted(pageUrl, allowlistedHosts)) {
            val engineMatch = compiledEngine?.evaluate(clean, pageUrl, AdBlockResourceType.POPUP)
            if (engineMatch?.decision == AdBlockDecision.ALLOWED_EXCEPTION) return PopupAction.OPEN_TAB
            if (engineMatch?.decision == AdBlockDecision.BLOCKED) return PopupAction.BLOCK
            val lower = clean.lowercase(Locale.ROOT)
            if (isBlocked(clean, pageUrl, true, allowlistedHosts, isMainFrame = true) ||
                blockedAdUrlRegexes.any { it.containsMatchIn(lower) }
            ) return PopupAction.BLOCK
            val anchorHost = anchorUrl?.let(::extractHost)
            val targetHost = extractHost(clean)
            if (anchorHost != null && targetHost != null &&
                !hostMatches(targetHost, anchorHost) && !hostMatches(anchorHost, targetHost)
            ) return PopupAction.BLOCK
        }
        return if (clean.startsWith("http://", ignoreCase = true) || clean.startsWith("https://", ignoreCase = true)) {
            PopupAction.OPEN_TAB
        } else {
            PopupAction.IGNORE
        }
    }

    enum class PopupAction {
        WAIT,
        OPEN_TAB,
        MAGNET,
        BLOCK,
        IGNORE
    }

    fun isHostAllowlisted(pageUrl: String?, allowlistedHosts: Set<String>): Boolean {
        val host = pageUrl?.let(::extractHost) ?: return false
        return allowlistedHosts.any { hostMatches(host, it) }
    }

    private fun hostMatches(host: String, domain: String): Boolean =
        AdBlockEngine.hostMatches(host, domain)
}
