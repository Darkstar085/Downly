package com.sipun.downly.browser

import java.net.URI
import java.util.Locale

object BrowserAdBlocker {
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
        "a-ads.com"
    )

    private val blockedPathTokens = listOf(
        "/pagead/",
        "/adserver",
        "/popunder",
        "/popup.js",
        "/prebid",
        "/doubleclick/"
    )

    fun extractHost(url: String): String? =
        runCatching { URI(url).host?.lowercase(Locale.ROOT)?.removePrefix("www.") }.getOrNull()
            ?.takeIf { it.isNotBlank() }

    fun isBlocked(
        requestUrl: String,
        pageUrl: String?,
        enabled: Boolean,
        allowlistedHosts: Set<String>
    ): Boolean {
        if (!enabled) return false
        val pageHost = pageUrl?.let(::extractHost)
        if (pageHost != null && allowlistedHosts.any { hostMatches(pageHost, it) }) return false
        val reqHost = extractHost(requestUrl) ?: return false
        if (blockedHosts.any { hostMatches(reqHost, it) }) return true
        val lower = requestUrl.lowercase(Locale.ROOT)
        return blockedPathTokens.any { lower.contains(it) }
    }

    fun isHostAllowlisted(pageUrl: String?, allowlistedHosts: Set<String>): Boolean {
        val host = pageUrl?.let(::extractHost) ?: return false
        return allowlistedHosts.any { hostMatches(host, it) }
    }

    private fun hostMatches(host: String, domain: String): Boolean {
        val cleanDomain = domain.lowercase(Locale.ROOT).removePrefix("www.")
        return host == cleanDomain || host.endsWith(".$cleanDomain")
    }
}
