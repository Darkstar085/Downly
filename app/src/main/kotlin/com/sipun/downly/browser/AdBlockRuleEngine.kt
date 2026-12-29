package com.sipun.downly.browser

import kotlinx.serialization.Serializable
import java.net.URI
import java.net.URLDecoder
import java.util.Locale
import java.util.UUID

@Serializable
data class FilterListSource(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val url: String,
    val enabled: Boolean = true,
    val builtIn: Boolean = false,
    val ruleCount: Int = 0,
    val lastUpdatedAt: Long = 0L,
    val lastError: String? = null
)

enum class AdBlockResourceType(val label: String) {
    DOCUMENT("doc"),
    SUBDOCUMENT("frame"),
    SCRIPT("script"),
    IMAGE("img"),
    STYLESHEET("css"),
    XHR("xhr"),
    MEDIA("media"),
    FONT("font"),
    POPUP("popup"),
    OTHER("other")
}

enum class AdBlockDecision {
    ALLOWED,
    ALLOWED_EXCEPTION,
    BLOCKED
}

data class AdBlockMatch(
    val decision: AdBlockDecision,
    val matchedRule: String? = null
)

data class AdBlockLogEntry(
    val url: String,
    val decision: AdBlockDecision,
    val resourceType: AdBlockResourceType,
    val matchedRule: String? = null,
    val timestamp: Long = System.currentTimeMillis()
)

data class AdBlockSubscribeLink(
    val location: String,
    val title: String?
)

internal class AdBlockEngine private constructor(
    private val blockedHosts: Set<String>,
    private val allowedHosts: Set<String>,
    private val blockedHostRules: Map<String, List<NetworkRule>>,
    private val allowedHostRules: Map<String, List<NetworkRule>>,
    private val genericBlockRules: List<NetworkRule>,
    private val genericAllowRules: List<NetworkRule>,
    private val popupBlockRules: List<NetworkRule>,
    private val popupAllowRules: List<NetworkRule>,
    private val importantBlockHosts: Set<String>,
    private val importantBlockRules: List<NetworkRule>,
    private val globalCosmeticSelectors: List<String>,
    private val domainCosmeticRules: Map<String, List<String>>,
    private val domainCosmeticExceptions: Map<String, List<String>>,
    val ruleCount: Int
) {
    fun evaluate(
        requestUrl: String,
        pageUrl: String?,
        resourceType: AdBlockResourceType
    ): AdBlockMatch {
        val reqHost = extractHost(requestUrl) ?: return AdBlockMatch(AdBlockDecision.ALLOWED)
        val pageHost = pageUrl?.let(::extractHost)
        val thirdParty = pageHost != null && !sameRegistrableDomain(reqHost, pageHost)
        val lowerUrl = requestUrl.lowercase(Locale.ROOT)
        val ctx = MatchContext(lowerUrl, reqHost, pageHost, resourceType, thirdParty)

        if (resourceType != AdBlockResourceType.DOCUMENT) {
            findMatchingHost(reqHost, importantBlockHosts)?.let {
                return AdBlockMatch(AdBlockDecision.BLOCKED, "||$it^\$important")
            }
            importantBlockRules.firstOrNull { it.matches(ctx) }?.let {
                return AdBlockMatch(AdBlockDecision.BLOCKED, it.raw)
            }
        }

        if (resourceType == AdBlockResourceType.POPUP) {
            popupAllowRules.firstOrNull { it.matches(ctx) }?.let {
                return AdBlockMatch(AdBlockDecision.ALLOWED_EXCEPTION, it.raw)
            }
            findMatchingHost(reqHost, allowedHosts)?.let {
                return AdBlockMatch(AdBlockDecision.ALLOWED_EXCEPTION, "@@||$it^")
            }
            findHostRuleMatch(reqHost, allowedHostRules, ctx)?.let {
                return AdBlockMatch(AdBlockDecision.ALLOWED_EXCEPTION, it.raw)
            }
            popupBlockRules.firstOrNull { it.matches(ctx) }?.let {
                return AdBlockMatch(AdBlockDecision.BLOCKED, it.raw)
            }
            findMatchingHost(reqHost, blockedHosts)?.let {
                return AdBlockMatch(AdBlockDecision.BLOCKED, "||$it^")
            }
            return AdBlockMatch(AdBlockDecision.ALLOWED)
        }

        findMatchingHost(reqHost, allowedHosts)?.let {
            return AdBlockMatch(AdBlockDecision.ALLOWED_EXCEPTION, "@@||$it^")
        }
        findHostRuleMatch(reqHost, allowedHostRules, ctx)?.let {
            return AdBlockMatch(AdBlockDecision.ALLOWED_EXCEPTION, it.raw)
        }
        genericAllowRules.firstOrNull { it.matches(ctx) }?.let {
            return AdBlockMatch(AdBlockDecision.ALLOWED_EXCEPTION, it.raw)
        }

        if (resourceType == AdBlockResourceType.DOCUMENT) {
            findMatchingHost(reqHost, blockedHosts)?.let {
                return AdBlockMatch(AdBlockDecision.BLOCKED, "||$it^")
            }
            return AdBlockMatch(AdBlockDecision.ALLOWED)
        }

        findMatchingHost(reqHost, blockedHosts)?.let {
            return AdBlockMatch(AdBlockDecision.BLOCKED, "||$it^")
        }
        findHostRuleMatch(reqHost, blockedHostRules, ctx)?.let {
            return AdBlockMatch(AdBlockDecision.BLOCKED, it.raw)
        }
        genericBlockRules.firstOrNull { it.matches(ctx) }?.let {
            return AdBlockMatch(AdBlockDecision.BLOCKED, it.raw)
        }
        return AdBlockMatch(AdBlockDecision.ALLOWED)
    }

    fun buildCosmeticSelectors(pageUrl: String?): List<String> {
        val pageHost = pageUrl?.let(::extractHost)
        val excluded = LinkedHashSet<String>()
        val extra = LinkedHashSet<String>()
        if (pageHost != null) {
            var host: String = pageHost
            while (true) {
                domainCosmeticExceptions[host]?.let(excluded::addAll)
                domainCosmeticRules[host]?.let(extra::addAll)
                val dot = host.indexOf('.')
                if (dot < 0 || dot == host.length - 1) break
                host = host.substring(dot + 1)
            }
        }
        if (extra.isEmpty() && globalCosmeticSelectors.isEmpty()) return emptyList()
        val result = ArrayList<String>(extra.size + globalCosmeticSelectors.size)
        extra.forEach { if (it !in excluded) result += it }
        globalCosmeticSelectors.forEach { if (it !in excluded) result += it }
        return result
    }

    private data class MatchContext(
        val lowerUrl: String,
        val reqHost: String,
        val pageHost: String?,
        val resourceType: AdBlockResourceType,
        val thirdParty: Boolean
    )

    private class NetworkRule(
        val raw: String,
        private val pattern: String,
        private val domainAnchored: Boolean,
        private val startAnchored: Boolean,
        private val endAnchored: Boolean,
        private val regex: Regex?,
        private val typeMask: Int,
        private val excludedTypeMask: Int,
        private val partyFilter: Int,
        private val includeDomains: Set<String>,
        private val excludeDomains: Set<String>,
        private val popupOnly: Boolean
    ) {
        fun matches(ctx: MatchContext): Boolean {
            if (ctx.resourceType == AdBlockResourceType.POPUP) {
                if (!popupOnly && (typeMask and TYPE_ALL) == 0) return false
            } else {
                if (popupOnly && typeMask == 0) return false
                val bit = ctx.resourceType.bitMask()
                if (typeMask != 0 && (typeMask and bit) == 0 && (typeMask and TYPE_ALL) == 0) return false
                if (excludedTypeMask != 0 && (excludedTypeMask and bit) != 0) return false
            }
            if (partyFilter == 1 && !ctx.thirdParty) return false
            if (partyFilter == -1 && ctx.thirdParty) return false
            if (includeDomains.isNotEmpty() || excludeDomains.isNotEmpty()) {
                val pageHost = ctx.pageHost ?: return false
                if (excludeDomains.any { hostMatches(pageHost, it) }) return false
                if (includeDomains.isNotEmpty() && includeDomains.none { hostMatches(pageHost, it) }) return false
            }
            if (pattern.isEmpty() || pattern == "*") return true
            return when {
                regex != null -> regex.containsMatchIn(ctx.lowerUrl)
                domainAnchored -> {
                    val idx = ctx.lowerUrl.indexOf(pattern)
                    if (idx < 0) false else {
                        val before = if (idx > 0) ctx.lowerUrl[idx - 1] else '/'
                        val hostBoundary = before == '/' || before == '.' || before == ':'
                        if (!hostBoundary) false
                        else if (endAnchored) idx + pattern.length == ctx.lowerUrl.length
                        else true
                    }
                }
                startAnchored && endAnchored -> ctx.lowerUrl == pattern
                startAnchored -> ctx.lowerUrl.startsWith(pattern)
                endAnchored -> ctx.lowerUrl.endsWith(pattern)
                else -> ctx.lowerUrl.contains(pattern)
            }
        }
    }

    companion object {
        private const val TYPE_DOCUMENT = 1 shl 0
        private const val TYPE_SUBDOCUMENT = 1 shl 1
        private const val TYPE_SCRIPT = 1 shl 2
        private const val TYPE_IMAGE = 1 shl 3
        private const val TYPE_STYLESHEET = 1 shl 4
        private const val TYPE_XHR = 1 shl 5
        private const val TYPE_MEDIA = 1 shl 6
        private const val TYPE_FONT = 1 shl 7
        private const val TYPE_OTHER = 1 shl 8
        private const val TYPE_ALL = 1 shl 9

        private const val MAX_GLOBAL_COSMETIC = 2_500
        private const val MAX_GENERIC_RULES = 4_000
        private const val MAX_HOST_RULES = 500_000

        private val IGNORED_HOST_NAMES = setOf(
            "localhost",
            "localhost.localdomain",
            "local",
            "broadcasthost",
            "ip6-localhost",
            "ip6-loopback",
            "0.0.0.0"
        )

        private val MULTI_PART_TLDS = setOf(
            "co.uk", "org.uk", "ac.uk", "gov.uk",
            "com.au", "net.au", "org.au",
            "co.in", "net.in", "org.in", "gov.in",
            "co.jp", "co.nz", "co.za", "com.br", "com.mx", "com.tr"
        )

        private val DOMAIN_LABEL_REGEX = Regex("""^[a-z0-9][a-z0-9.-]*\.[a-z]{2,}$""")

        val EMPTY = AdBlockEngine(
            emptySet(), emptySet(), emptyMap(), emptyMap(), emptyList(), emptyList(),
            emptyList(), emptyList(), emptySet(), emptyList(), emptyList(), emptyMap(), emptyMap(), 0
        )

        fun defaultFilterLists(): List<FilterListSource> = listOf(
            FilterListSource(
                id = "ublock-unbreak",
                title = "uBlock filters – Unbreak",
                url = "https://ublockorigin.github.io/uAssets/filters/unbreak.txt",
                enabled = true,
                builtIn = true
            ),
            FilterListSource(
                id = "ublock-quick-fixes",
                title = "uBlock filters – Quick fixes",
                url = "https://ublockorigin.github.io/uAssets/filters/quick-fixes.txt",
                enabled = true,
                builtIn = true
            ),
            FilterListSource(
                id = "adblock-warning-removal",
                title = "Adblock Warning Removal List",
                url = "https://easylist-downloads.adblockplus.org/antiadblockfilters.txt",
                enabled = true,
                builtIn = true
            ),
            FilterListSource(
                id = "ublock-filters",
                title = "uBlock filters",
                url = "https://ublockorigin.github.io/uAssets/filters/filters.txt",
                enabled = true,
                builtIn = true
            ),
            FilterListSource(
                id = "easylist",
                title = "EasyList",
                url = "https://easylist.to/easylist/easylist.txt",
                enabled = true,
                builtIn = true
            ),
            FilterListSource(
                id = "adguard-mobile",
                title = "AdGuard Mobile Ads",
                url = "https://filters.adtidy.org/extension/ublock/filters/11.txt",
                enabled = true,
                builtIn = true
            ),
            FilterListSource(
                id = "adguard-popup-overlays",
                title = "AdGuard Popups filter",
                url = "https://filters.adtidy.org/extension/ublock/filters/19.txt",
                enabled = true,
                builtIn = true
            ),
            FilterListSource(
                id = "peter-lowe",
                title = "Peter Lowe's Ad & Tracking List",
                url = "https://pgl.yoyo.org/adservers/serverlist.php?hostformat=hosts&showintro=0&mimetype=plaintext",
                enabled = true,
                builtIn = true
            ),
            FilterListSource(
                id = "fanboy-indian",
                title = "Fanboy's Indian filter",
                url = "https://easylist-downloads.adblockplus.org/indianlist.txt",
                enabled = true,
                builtIn = true
            ),
            FilterListSource(
                id = "easyprivacy",
                title = "EasyPrivacy",
                url = "https://easylist.to/easylist/easyprivacy.txt",
                enabled = true,
                builtIn = true
            ),
            FilterListSource(
                id = "adguard-base",
                title = "AdGuard Base filter",
                url = "https://filters.adtidy.org/extension/ublock/filters/2_without_easylist.txt",
                enabled = true,
                builtIn = true
            ),
            FilterListSource(
                id = "adguard-social",
                title = "AdGuard Social Media filter",
                url = "https://filters.adtidy.org/extension/ublock/filters/4.txt",
                enabled = true,
                builtIn = true
            ),
            FilterListSource(
                id = "ublock-badware",
                title = "uBlock filters – Badware risks",
                url = "https://ublockorigin.github.io/uAssets/filters/badware.txt",
                enabled = true,
                builtIn = true
            ),
            FilterListSource(
                id = "ublock-privacy",
                title = "uBlock filters – Privacy",
                url = "https://ublockorigin.github.io/uAssets/filters/privacy.txt",
                enabled = true,
                builtIn = true
            ),
            FilterListSource(
                id = "ublock-resource-abuse",
                title = "uBlock filters – Resource abuse",
                url = "https://ublockorigin.github.io/uAssets/filters/resource-abuse.txt",
                enabled = true,
                builtIn = true
            ),
            FilterListSource(
                id = "aaklist",
                title = "AakList (Anti-Adblock Killer)",
                url = "https://raw.githubusercontent.com/reek/anti-adblock-killer/master/anti-adblock-killer-filters.txt",
                enabled = true,
                builtIn = true
            ),
            FilterListSource(
                id = "oisd-small",
                title = "OISD Small",
                url = "https://small.oisd.nl/",
                enabled = true,
                builtIn = true
            ),
            FilterListSource(
                id = "hagezi-light",
                title = "HaGeZi Multi Light",
                url = "https://raw.githubusercontent.com/hagezi/dns-blocklists/main/adblock/light.txt",
                enabled = true,
                builtIn = true
            ),
            FilterListSource(
                id = "oisd-big",
                title = "OISD Big",
                url = "https://big.oisd.nl/",
                enabled = true,
                builtIn = true
            ),
            FilterListSource(
                id = "hagezi-pro",
                title = "HaGeZi Multi PRO",
                url = "https://raw.githubusercontent.com/hagezi/dns-blocklists/main/adblock/pro.txt",
                enabled = true,
                builtIn = true
            ),
            FilterListSource(
                id = "adguard-tracking",
                title = "AdGuard Tracking Protection",
                url = "https://filters.adtidy.org/extension/ublock/filters/3.txt",
                enabled = true,
                builtIn = true
            )
        )

        fun extractHost(url: String): String? =
            runCatching { URI(url).host?.lowercase(Locale.ROOT)?.removePrefix("www.") }.getOrNull()
                ?.takeIf { it.isNotBlank() }

        fun hostMatches(host: String, domain: String): Boolean {
            val clean = domain.lowercase(Locale.ROOT).removePrefix("www.")
            return host == clean || host.endsWith(".$clean")
        }

        fun sameRegistrableDomain(a: String, b: String): Boolean =
            registrableDomain(a) == registrableDomain(b)

        private fun registrableDomain(host: String): String {
            val parts = host.lowercase(Locale.ROOT).split('.')
            if (parts.size <= 2) return host.lowercase(Locale.ROOT)
            val tail2 = "${parts[parts.size - 2]}.${parts[parts.size - 1]}"
            return if (tail2 in MULTI_PART_TLDS && parts.size >= 3) {
                "${parts[parts.size - 3]}.$tail2"
            } else {
                tail2
            }
        }

        fun inferResourceType(
            url: String,
            acceptHeader: String,
            isMainFrame: Boolean
        ): AdBlockResourceType {
            if (isMainFrame) return AdBlockResourceType.DOCUMENT
            val lowerAccept = acceptHeader.lowercase(Locale.ROOT)
            val lowerPath = url.substringBefore('?').substringBefore('#').lowercase(Locale.ROOT)
            return when {
                lowerAccept.contains("text/css") || lowerPath.endsWith(".css") -> AdBlockResourceType.STYLESHEET
                lowerAccept.contains("image/") || lowerPath.endsWith(".png") || lowerPath.endsWith(".jpg") ||
                    lowerPath.endsWith(".jpeg") || lowerPath.endsWith(".webp") || lowerPath.endsWith(".gif") ||
                    lowerPath.endsWith(".svg") || lowerPath.endsWith(".ico") -> AdBlockResourceType.IMAGE
                lowerAccept.contains("javascript") || lowerPath.endsWith(".js") || lowerPath.endsWith(".mjs") ->
                    AdBlockResourceType.SCRIPT
                lowerAccept.contains("font/") || lowerPath.endsWith(".woff2") || lowerPath.endsWith(".woff") ||
                    lowerPath.endsWith(".ttf") -> AdBlockResourceType.FONT
                lowerAccept.contains("video/") || lowerAccept.contains("audio/") || lowerAccept.contains("mpegurl") ||
                    lowerPath.endsWith(".mp4") || lowerPath.endsWith(".webm") || lowerPath.endsWith(".m3u8") ||
                    lowerPath.endsWith(".mpd") -> AdBlockResourceType.MEDIA
                lowerAccept.contains("text/html") -> AdBlockResourceType.SUBDOCUMENT
                lowerAccept.contains("application/json") -> AdBlockResourceType.XHR
                else -> AdBlockResourceType.OTHER
            }
        }

        fun extractListTitle(lines: Sequence<String>): String? {
            var checked = 0
            for (raw in lines) {
                if (checked++ >= 25) break
                val line = raw.trim()
                if (line.startsWith("! Title:", ignoreCase = true) || line.startsWith("# Title:", ignoreCase = true)) {
                    return line.substringAfter(':').trim().takeIf { it.isNotBlank() }
                }
            }
            return null
        }

        fun parseSubscribeLink(rawUrl: String): AdBlockSubscribeLink? {
            val trimmed = rawUrl.trim()
            val query = when {
                trimmed.startsWith("abp:subscribe?", ignoreCase = true) -> trimmed.substringAfter('?')
                trimmed.startsWith("ubo:subscribe?", ignoreCase = true) -> trimmed.substringAfter('?')
                trimmed.startsWith("https://subscribe.adblockplus.org/?", ignoreCase = true) -> trimmed.substringAfter('?')
                else -> return null
            }
            val params = query.split('&').mapNotNull { pair ->
                val eq = pair.indexOf('=')
                if (eq <= 0) null else {
                    val key = pair.substring(0, eq).lowercase(Locale.ROOT)
                    val value = runCatching { URLDecoder.decode(pair.substring(eq + 1), "UTF-8") }.getOrNull()
                    if (value != null) key to value else null
                }
            }.toMap()
            val location = params["location"]?.trim()?.takeIf {
                it.startsWith("https://", ignoreCase = true) || it.startsWith("http://", ignoreCase = true)
            } ?: return null
            val title = params["title"]?.trim()?.takeIf { it.isNotBlank() }
            return AdBlockSubscribeLink(location = location, title = title)
        }

        fun parse(lineSequences: List<Sequence<String>>): AdBlockEngine {
            val blockedHosts = HashSet<String>()
            val allowedHosts = HashSet<String>()
            val importantBlockHosts = HashSet<String>()
            val blockedHostRules = HashMap<String, MutableList<NetworkRule>>()
            val allowedHostRules = HashMap<String, MutableList<NetworkRule>>()
            val genericBlockRules = ArrayList<NetworkRule>()
            val genericAllowRules = ArrayList<NetworkRule>()
            val popupBlockRules = ArrayList<NetworkRule>()
            val popupAllowRules = ArrayList<NetworkRule>()
            val importantBlockRules = ArrayList<NetworkRule>()
            val globalCosmetic = ArrayList<String>()
            val domainCosmetic = HashMap<String, MutableList<String>>()
            val domainCosmeticExceptions = HashMap<String, MutableList<String>>()
            var count = 0

            for (lines in lineSequences) {
                for (rawLine in lines) {
                    val line = rawLine.trim()
                    if (line.isEmpty() || line.startsWith("!") || line.startsWith("[Adblock", ignoreCase = true)) continue
                    if (line.startsWith("#")) {
                        if (line.startsWith("##") && !line.startsWith("##+js(") && globalCosmetic.size < MAX_GLOBAL_COSMETIC) {
                            val sel = line.substring(2).trim()
                            if (isSafeCssSelector(sel)) {
                                globalCosmetic += sel
                                count++
                            }
                        }
                        continue
                    }

                    if (line.contains("#$#") || line.contains("#%#") || line.contains("##+js(") || line.contains("#?##")) continue

                    val exceptionCosmeticIdx = line.indexOf("#@#")
                    if (exceptionCosmeticIdx >= 0) {
                        val domainsPart = line.substring(0, exceptionCosmeticIdx)
                        val selector = line.substring(exceptionCosmeticIdx + 3).trim()
                        if (isSafeCssSelector(selector) && domainsPart.isNotBlank()) {
                            domainsPart.split(',').map { it.trim().lowercase(Locale.ROOT).removePrefix("www.") }
                                .filter { it.isNotBlank() && !it.startsWith("~") }
                                .forEach { domainCosmeticExceptions.getOrPut(it) { ArrayList() }.add(selector) }
                            count++
                        }
                        continue
                    }

                    val cosmeticIdx = line.indexOf("##")
                    if (cosmeticIdx >= 0) {
                        val domainsPart = line.substring(0, cosmeticIdx)
                        val selector = line.substring(cosmeticIdx + 2).trim()
                        if (isSafeCssSelector(selector)) {
                            if (domainsPart.isBlank()) {
                                if (globalCosmetic.size < MAX_GLOBAL_COSMETIC) {
                                    globalCosmetic += selector
                                    count++
                                }
                            } else {
                                var anyInclude = false
                                var anyExclude = false
                                domainsPart.split(',').map { it.trim().lowercase(Locale.ROOT) }
                                    .filter { it.isNotBlank() }
                                    .forEach { rawDomain ->
                                        if (rawDomain.startsWith("~") && rawDomain.length > 1) {
                                            val clean = rawDomain.substring(1).removePrefix("www.")
                                            if (clean.isNotBlank()) {
                                                domainCosmeticExceptions.getOrPut(clean) { ArrayList() }.add(selector)
                                                anyExclude = true
                                            }
                                        } else if (!rawDomain.startsWith("~")) {
                                            val clean = rawDomain.removePrefix("www.")
                                            if (clean.isNotBlank()) {
                                                domainCosmetic.getOrPut(clean) { ArrayList() }.add(selector)
                                                anyInclude = true
                                            }
                                        }
                                    }
                                if (!anyInclude && anyExclude && globalCosmetic.size < MAX_GLOBAL_COSMETIC) {
                                    globalCosmetic += selector
                                    count++
                                } else if (anyInclude) {
                                    count++
                                }
                            }
                        }
                        continue
                    }

                    if (parseHostsEntry(line, blockedHosts)) {
                        count++
                        continue
                    }

                    if (count >= MAX_HOST_RULES) continue
                    val parsed = parseNetworkRule(line) ?: continue
                    val (rule, isException, isImportant, anchorHost, isSimpleHostRule, isPopupOnly) = parsed
                    if (isSimpleHostRule && anchorHost != null) {
                        when {
                            isImportant && !isException -> importantBlockHosts += anchorHost
                            isException -> allowedHosts += anchorHost
                            else -> blockedHosts += anchorHost
                        }
                        count++
                        continue
                    }
                    when {
                        isImportant && !isException -> importantBlockRules += rule
                        isPopupOnly && isException -> popupAllowRules += rule
                        isPopupOnly -> popupBlockRules += rule
                        anchorHost != null && isException -> allowedHostRules.getOrPut(anchorHost) { ArrayList() }.add(rule)
                        anchorHost != null -> blockedHostRules.getOrPut(anchorHost) { ArrayList() }.add(rule)
                        isException -> if (genericAllowRules.size < MAX_GENERIC_RULES) genericAllowRules += rule else continue
                        genericBlockRules.size < MAX_GENERIC_RULES -> genericBlockRules += rule
                        else -> continue
                    }
                    count++
                }
            }

            return AdBlockEngine(
                blockedHosts = blockedHosts,
                allowedHosts = allowedHosts,
                blockedHostRules = blockedHostRules,
                allowedHostRules = allowedHostRules,
                genericBlockRules = genericBlockRules,
                genericAllowRules = genericAllowRules,
                popupBlockRules = popupBlockRules,
                popupAllowRules = popupAllowRules,
                importantBlockHosts = importantBlockHosts,
                importantBlockRules = importantBlockRules,
                globalCosmeticSelectors = globalCosmetic,
                domainCosmeticRules = domainCosmetic,
                domainCosmeticExceptions = domainCosmeticExceptions,
                ruleCount = count
            )
        }

        private data class ParsedRuleResult(
            val rule: NetworkRule,
            val isException: Boolean,
            val isImportant: Boolean,
            val anchorHost: String?,
            val isSimpleHostRule: Boolean,
            val isPopupOnly: Boolean
        )

        private fun parseHostsEntry(line: String, target: MutableSet<String>): Boolean {
            if (!(line.startsWith("0.0.0.0 ") || line.startsWith("127.0.0.1 ") ||
                    line.startsWith("0.0.0.0\t") || line.startsWith("127.0.0.1\t") ||
                    line.startsWith("::1 ") || line.startsWith("::1\t"))
            ) return false
            val withoutComment = line.substringBefore('#').trim()
            val tokens = withoutComment.split(Regex("""\s+"""))
            if (tokens.size < 2) return false
            var added = false
            for (i in 1 until tokens.size) {
                val host = tokens[i].lowercase(Locale.ROOT).removePrefix("www.")
                if (host !in IGNORED_HOST_NAMES && DOMAIN_LABEL_REGEX.matches(host)) {
                    target += host
                    added = true
                }
            }
            return added
        }

        private fun parseNetworkRule(rawLine: String): ParsedRuleResult? {
            var line = rawLine
            val isException = line.startsWith("@@")
            if (isException) line = line.substring(2)

            var optionsPart = ""
            val dollarIdx = line.lastIndexOf('$')
            if (dollarIdx > 0 && !line.startsWith("/") && line.indexOf('$') == dollarIdx) {
                optionsPart = line.substring(dollarIdx + 1)
                line = line.substring(0, dollarIdx)
            } else if (dollarIdx == 0) {
                optionsPart = line.substring(1)
                line = ""
            } else if (dollarIdx > 0) {
                val tail = line.substring(dollarIdx + 1)
                if (!tail.contains('/') || tail.contains("domain=")) {
                    optionsPart = tail
                    line = line.substring(0, dollarIdx)
                }
            }

            if (line.startsWith("/") && line.endsWith("/") && line.length > 2) return null

            var typeMask = 0
            var excludedTypeMask = 0
            var partyFilter = 0
            var isImportant = false
            var isPopup = false
            val includeDomains = HashSet<String>()
            val excludeDomains = HashSet<String>()

            if (optionsPart.isNotBlank()) {
                for (rawOpt in optionsPart.split(',')) {
                    val opt = rawOpt.trim().lowercase(Locale.ROOT)
                    if (opt.isEmpty()) continue
                    val negated = opt.startsWith("~")
                    val name = if (negated) opt.substring(1) else opt
                    when {
                        name == "third-party" || name == "3p" -> partyFilter = if (negated) -1 else 1
                        name == "first-party" || name == "1p" -> partyFilter = if (negated) 1 else -1
                        name == "important" && !negated -> isImportant = true
                        name == "popup" && !negated -> isPopup = true
                        name == "all" && !negated -> {
                            typeMask = typeMask or TYPE_ALL
                            isPopup = true
                        }
                        name.startsWith("domain=") -> {
                            name.substringAfter('=').split('|').forEach { d ->
                                val clean = d.trim().removePrefix("www.")
                                if (clean.startsWith("~") && clean.length > 1) excludeDomains += clean.substring(1)
                                else if (clean.isNotEmpty()) includeDomains += clean
                            }
                        }
                        name == "document" || name == "doc" -> if (negated) excludedTypeMask = excludedTypeMask or TYPE_DOCUMENT else typeMask = typeMask or TYPE_DOCUMENT
                        name == "subdocument" || name == "frame" -> if (negated) excludedTypeMask = excludedTypeMask or TYPE_SUBDOCUMENT else typeMask = typeMask or TYPE_SUBDOCUMENT
                        name == "script" -> if (negated) excludedTypeMask = excludedTypeMask or TYPE_SCRIPT else typeMask = typeMask or TYPE_SCRIPT
                        name == "image" || name == "img" -> if (negated) excludedTypeMask = excludedTypeMask or TYPE_IMAGE else typeMask = typeMask or TYPE_IMAGE
                        name == "stylesheet" || name == "css" -> if (negated) excludedTypeMask = excludedTypeMask or TYPE_STYLESHEET else typeMask = typeMask or TYPE_STYLESHEET
                        name == "xmlhttprequest" || name == "xhr" -> if (negated) excludedTypeMask = excludedTypeMask or TYPE_XHR else typeMask = typeMask or TYPE_XHR
                        name == "media" -> if (negated) excludedTypeMask = excludedTypeMask or TYPE_MEDIA else typeMask = typeMask or TYPE_MEDIA
                        name == "font" -> if (negated) excludedTypeMask = excludedTypeMask or TYPE_FONT else typeMask = typeMask or TYPE_FONT
                        name == "other" -> if (negated) excludedTypeMask = excludedTypeMask or TYPE_OTHER else typeMask = typeMask or TYPE_OTHER
                        else -> return null
                    }
                }
            }

            val domainAnchored = line.startsWith("||")
            if (domainAnchored) line = line.substring(2)
            val startAnchored = !domainAnchored && line.startsWith("|")
            if (startAnchored) line = line.substring(1)
            val endAnchored = line.endsWith("|")
            if (endAnchored) line = line.substring(0, line.length - 1)

            val lowerPattern = line.lowercase(Locale.ROOT)
            val anchorHost = if (domainAnchored) {
                val hostToken = lowerPattern.substringBefore('/').substringBefore('^').substringBefore('?').substringBefore('*').removePrefix("www.")
                hostToken.takeIf { DOMAIN_LABEL_REGEX.matches(it) }
            } else null

            val noModifiers = typeMask == 0 && excludedTypeMask == 0 && partyFilter == 0 &&
                includeDomains.isEmpty() && excludeDomains.isEmpty() && !isPopup
            val isSimpleHostRule = domainAnchored && anchorHost != null && noModifiers &&
                (lowerPattern == anchorHost || lowerPattern == "$anchorHost^" || lowerPattern == "www.$anchorHost" || lowerPattern == "www.$anchorHost^")

            if (isSimpleHostRule) {
                return ParsedRuleResult(
                    rule = NetworkRule(rawLine, anchorHost, true, false, false, null, 0, 0, 0, emptySet(), emptySet(), false),
                    isException = isException,
                    isImportant = isImportant,
                    anchorHost = anchorHost,
                    isSimpleHostRule = true,
                    isPopupOnly = false
                )
            }

            if (lowerPattern.isEmpty() && !isPopup && typeMask == 0) return null
            if (lowerPattern.length in 1..2 && !isPopup && anchorHost == null) return null

            val needsRegex = lowerPattern.contains('*') || lowerPattern.contains('^')
            val compiledRegex = if (needsRegex && lowerPattern.isNotEmpty() && lowerPattern != "*") {
                runCatching { compileAdblockPattern(lowerPattern, domainAnchored, startAnchored, endAnchored) }.getOrNull()
                    ?: return null
            } else null

            val isPopupOnly = isPopup && typeMask == 0
            return ParsedRuleResult(
                rule = NetworkRule(
                    raw = rawLine,
                    pattern = lowerPattern.trimEnd('^'),
                    domainAnchored = domainAnchored,
                    startAnchored = startAnchored,
                    endAnchored = endAnchored,
                    regex = compiledRegex,
                    typeMask = typeMask,
                    excludedTypeMask = excludedTypeMask,
                    partyFilter = partyFilter,
                    includeDomains = includeDomains,
                    excludeDomains = excludeDomains,
                    popupOnly = isPopupOnly
                ),
                isException = isException,
                isImportant = isImportant,
                anchorHost = anchorHost,
                isSimpleHostRule = false,
                isPopupOnly = isPopupOnly
            )
        }

        private fun compileAdblockPattern(
            pattern: String,
            domainAnchored: Boolean,
            startAnchored: Boolean,
            endAnchored: Boolean
        ): Regex {
            val sb = StringBuilder()
            if (domainAnchored) sb.append("""^https?://(?:[^/]+\.)?""")
            else if (startAnchored) sb.append('^')
            for (ch in pattern) {
                when (ch) {
                    '*' -> sb.append(".*")
                    '^' -> sb.append("""(?:[/:?&=;#]|$)""")
                    '.', '?', '+', '(', ')', '[', ']', '{', '}', '\\', '|', '$' -> sb.append('\\').append(ch)
                    else -> sb.append(ch)
                }
            }
            if (endAnchored) sb.append('$')
            return Regex(sb.toString())
        }

        private fun isSafeCssSelector(selector: String): Boolean =
            selector.isNotBlank() && selector.length <= 240 &&
                !selector.contains('{') && !selector.contains('}') &&
                !selector.startsWith('^') && !selector.startsWith('?') &&
                !selector.contains(":has-text(") && !selector.contains(":xpath(") &&
                !selector.contains(":-abp-") && !selector.contains(":upward(") &&
                !selector.contains(":remove(") && !selector.contains(":style(") &&
                !selector.contains(":matches-path(") && !selector.contains(":min-text-length(") &&
                !selector.contains(":watch-attr(")

        private fun findMatchingHost(host: String, set: Set<String>): String? {
            if (set.isEmpty()) return null
            var cur = host
            while (true) {
                if (cur in set) return cur
                val dot = cur.indexOf('.')
                if (dot < 0 || dot == cur.length - 1) return null
                cur = cur.substring(dot + 1)
            }
        }

        private fun findHostRuleMatch(
            host: String,
            map: Map<String, List<NetworkRule>>,
            ctx: MatchContext
        ): NetworkRule? {
            if (map.isEmpty()) return null
            var cur = host
            while (true) {
                map[cur]?.firstOrNull { it.matches(ctx) }?.let { return it }
                val dot = cur.indexOf('.')
                if (dot < 0 || dot == cur.length - 1) return null
                cur = cur.substring(dot + 1)
            }
        }

        private fun AdBlockResourceType.bitMask(): Int = when (this) {
            AdBlockResourceType.DOCUMENT -> TYPE_DOCUMENT
            AdBlockResourceType.SUBDOCUMENT -> TYPE_SUBDOCUMENT
            AdBlockResourceType.SCRIPT -> TYPE_SCRIPT
            AdBlockResourceType.IMAGE -> TYPE_IMAGE
            AdBlockResourceType.STYLESHEET -> TYPE_STYLESHEET
            AdBlockResourceType.XHR -> TYPE_XHR
            AdBlockResourceType.MEDIA -> TYPE_MEDIA
            AdBlockResourceType.FONT -> TYPE_FONT
            AdBlockResourceType.POPUP -> 0
            AdBlockResourceType.OTHER -> TYPE_OTHER
        }

        fun buildCosmeticInjectionJs(selectors: List<String>, elementId: String = "downly-filter-css"): String {
            if (selectors.isEmpty()) return ""
            val css = selectors.joinToString(",") +
                "{display:none!important;visibility:hidden!important;height:0!important;min-height:0!important;}"
            val escaped = css
                .replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "")
                .replace("\r", "")
                .replace("</style", "<\\/style")
            return "(function(){var r=document.head||document.documentElement;if(!r)return;" +
                "var s=document.getElementById('$elementId');" +
                "if(!s){s=document.createElement('style');s.id='$elementId';r.appendChild(s);}" +
                "s.textContent=\"$escaped\";})();"
        }
    }
}
