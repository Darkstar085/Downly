package com.sipun.downly.browser

import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebStorage
import android.webkit.WebView
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

data class BrowserLinkTarget(
    val url: String,
    val text: String = "",
    val imageUrl: String = ""
)

internal class BrowserWebViewCallbacks(
    var isAdBlockEnabled: () -> Boolean = { true },
    var allowlist: () -> Set<String> = { emptySet() },
    var onTabUpdate: (BrowserTab.() -> BrowserTab) -> Unit = {},
    var onHistoryAdd: (title: String, url: String) -> Unit = { _, _ -> },
    var onMediaFound: (DetectedMedia) -> Unit = {},
    var onMagnet: (String) -> Unit = {},
    var onOpenNewTab: (String) -> Unit = {},
    var onResourceChecked: (AdBlockLogEntry) -> Unit = {},
    var onSubscribeList: (AdBlockSubscribeLink) -> Unit = {},
    var onProbe: () -> Unit = {},
    var onLinkLongPress: (BrowserLinkTarget) -> Unit = {}
)

class BrowserSession(initialUrl: String = "") {
    private val initialTab = BrowserTab(
        url = initialUrl,
        title = if (initialUrl.isBlank()) "New tab" else initialUrl
    )

    var tabs by mutableStateOf(listOf(initialTab))
        internal set

    var activeTabId by mutableStateOf(initialTab.id)
        internal set

    internal val webViews = mutableMapOf<String, WebView>()
    internal val callbacks = mutableMapOf<String, BrowserWebViewCallbacks>()

    fun activeTab(): BrowserTab = tabs.firstOrNull { it.id == activeTabId } ?: tabs.first()

    internal fun callbacksFor(tabId: String): BrowserWebViewCallbacks =
        callbacks.getOrPut(tabId) { BrowserWebViewCallbacks() }

    internal fun updateTab(id: String, transform: BrowserTab.() -> BrowserTab) {
        tabs = tabs.map { if (it.id == id) it.transform() else it }
    }

    internal fun detachAllWebViews() {
        webViews.values.forEach { view ->
            (view.parent as? ViewGroup)?.removeView(view)
        }
    }

    internal fun destroyWebView(webView: WebView) {
        (webView.parent as? ViewGroup)?.removeView(webView)
        webView.stopLoading()
        webView.destroy()
    }

    internal fun clearIncognitoData() {
        try {
            CookieManager.getInstance().removeAllCookies(null)
            CookieManager.getInstance().flush()
            WebStorage.getInstance().deleteAllData()
        } catch (_: Throwable) {
        }
    }

    fun closeTab(id: String) {
        val closingIndex = tabs.indexOfFirst { it.id == id }
        val closing = tabs.getOrNull(closingIndex)
        webViews.remove(id)?.let(::destroyWebView)
        callbacks.remove(id)
        val remaining = tabs.filterNot { it.id == id }
        if (closing?.incognito == true && remaining.isEmpty()) {
            clearIncognitoData()
        }
        if (remaining.isEmpty()) {
            val fresh = BrowserTab()
            tabs = listOf(fresh)
            activeTabId = fresh.id
        } else {
            tabs = remaining
            if (activeTabId == id) {
                activeTabId = remaining[(closingIndex - 1).coerceAtLeast(0)].id
            }
        }
    }

    fun closeAllTabs() {
        val hadOnlyIncognito = tabs.isNotEmpty() && tabs.all { it.incognito }
        webViews.values.forEach(::destroyWebView)
        webViews.clear()
        callbacks.clear()
        if (hadOnlyIncognito) clearIncognitoData()
        val fresh = BrowserTab()
        tabs = listOf(fresh)
        activeTabId = fresh.id
    }

    fun dispose() {
        val hadOnlyIncognito = tabs.isNotEmpty() && tabs.all { it.incognito }
        webViews.values.forEach(::destroyWebView)
        webViews.clear()
        callbacks.clear()
        if (hadOnlyIncognito) clearIncognitoData()
    }
}

@Serializable
private data class LinkProbePayload(
    val href: String = "",
    val text: String = "",
    val img: String = ""
)

private val linkProbeJson = Json { ignoreUnknownKeys = true }

internal fun parseLinkProbeJson(
    raw: String?,
    fallbackUrl: String,
    fallbackImageUrl: String = ""
): BrowserLinkTarget? {
    val cleanRaw = raw?.trim().orEmpty()
    var url = fallbackUrl.trim()
    var text = ""
    var imageUrl = fallbackImageUrl.trim()

    if (cleanRaw.isNotEmpty() && cleanRaw != "null") {
        val unquoted = if (cleanRaw.startsWith("\"") && cleanRaw.endsWith("\"")) {
            runCatching { linkProbeJson.decodeFromString<String>(cleanRaw) }.getOrNull() ?: cleanRaw
        } else {
            cleanRaw
        }
        val payload = runCatching { linkProbeJson.decodeFromString<LinkProbePayload>(unquoted) }.getOrNull()
        if (payload != null) {
            if (url.isBlank()) url = payload.href.trim()
            text = payload.text.replace(Regex("\\s+"), " ").trim()
            if (imageUrl.isBlank()) imageUrl = payload.img.trim()
        }
    }

    if (url.isBlank() && imageUrl.isBlank()) return null
    val resolvedUrl = url.ifBlank { imageUrl }
    return BrowserLinkTarget(url = resolvedUrl, text = text, imageUrl = imageUrl)
}
