package com.sipun.downly.presentation.screens

import android.annotation.SuppressLint
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Message
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebStorage
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DesktopWindows
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.sipun.downly.browser.BrowserAdBlocker
import com.sipun.downly.browser.BrowserBookmark
import com.sipun.downly.browser.BrowserHistoryEntry
import com.sipun.downly.browser.BrowserMediaSniffer
import com.sipun.downly.browser.BrowserStore
import com.sipun.downly.browser.BrowserTab
import com.sipun.downly.browser.DetectedMedia
import com.sipun.downly.presentation.theme.DownlyConcentricButton
import com.sipun.downly.presentation.theme.DownlyGlassBottomSheetOverlay
import com.sipun.downly.presentation.theme.DownlySwitch
import com.sipun.downly.presentation.theme.downlyCardBorder
import com.sipun.downly.presentation.theme.rememberGlassCardTint
import com.sipun.downly.utils.formatBytes
import org.json.JSONArray
import java.io.ByteArrayInputStream
import java.util.Locale

private const val DESKTOP_USER_AGENT =
    "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"

private const val DOM_MEDIA_PROBE_JS = """
(function() {
  var found = [];
  function push(u, m) {
    if (u && (u.indexOf('http') === 0 || u.indexOf('magnet:') === 0)) {
      found.push({url: u, mime: m || ''});
    }
  }
  document.querySelectorAll('video, audio').forEach(function(el) {
    push(el.currentSrc || el.src, el.tagName === 'AUDIO' ? 'audio/*' : 'video/*');
    el.querySelectorAll('source').forEach(function(s) { push(s.src, s.type || ''); });
  });
  document.querySelectorAll('a[href^="magnet:"]').forEach(function(a) { push(a.href, 'application/x-bittorrent'); });
  return JSON.stringify(found.slice(0, 40));
})();
"""

enum class BrowserSheet {
    NONE,
    MEDIA,
    BOOKMARKS,
    HISTORY,
    TABS,
    MENU
}

@Composable
fun BrowserScreen(
    liquidGlass: Boolean,
    initialUrl: String = "",
    onBackToHome: () -> Unit,
    onFetchInHome: (String) -> Unit,
    onQueueMedia: (List<DetectedMedia>) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var tabs by remember {
        mutableStateOf(listOf(BrowserTab(url = initialUrl, title = if (initialUrl.isBlank()) "New tab" else initialUrl)))
    }
    var activeTabId by remember { mutableStateOf(tabs.first().id) }
    var bookmarks by remember { mutableStateOf(BrowserStore.readBookmarks(context)) }
    var history by remember { mutableStateOf(BrowserStore.readHistory(context)) }
    var adBlockEnabled by remember { mutableStateOf(BrowserStore.readAdBlockEnabled(context)) }
    var allowlist by remember { mutableStateOf(BrowserStore.readAllowlist(context)) }
    var activeSheet by remember { mutableStateOf(BrowserSheet.NONE) }
    var editingUrl by remember { mutableStateOf(false) }
    var urlInput by remember { mutableStateOf("") }
    var findVisible by remember { mutableStateOf(false) }
    var findQuery by remember { mutableStateOf("") }
    var searchFilter by remember { mutableStateOf("") }
    var selectedMediaUrls by remember { mutableStateOf(setOf<String>()) }

    val webViews = remember { mutableMapOf<String, WebView>() }
    val activeTab = tabs.firstOrNull { it.id == activeTabId } ?: tabs.first()
    val currentAdBlock by rememberUpdatedState(adBlockEnabled)
    val currentAllowlist by rememberUpdatedState(allowlist)
    val currentOnFetch by rememberUpdatedState(onFetchInHome)

    val incognito = activeTab.incognito
    val pageBg = if (incognito) Color(0xFF141619) else MaterialTheme.colorScheme.background
    val dockTint = if (incognito) Color(0xFF1F2329).copy(alpha = if (liquidGlass) 0.88f else 0.98f)
    else rememberGlassCardTint()
    val accent = if (incognito) Color(0xFFE5E7EB) else MaterialTheme.colorScheme.primary
    val accentFg = if (incognito) Color(0xFF111316) else MaterialTheme.colorScheme.onPrimary
    val ink = if (incognito) Color(0xFFEEF1F4) else MaterialTheme.colorScheme.onSurface
    val mutedInk = if (incognito) Color(0xFF98A2AD) else MaterialTheme.colorScheme.onSurfaceVariant
    val pillBg = if (incognito) Color.White.copy(alpha = 0.08f) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f)
    val dividerColor = if (incognito) Color.White.copy(alpha = 0.09f) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)

    fun updateTab(id: String, transform: BrowserTab.() -> BrowserTab) {
        tabs = tabs.map { if (it.id == id) it.transform() else it }
    }

    fun recordMedia(tabId: String, candidate: DetectedMedia) {
        updateTab(tabId) {
            copy(detectedMedia = BrowserMediaSniffer.mergeDetected(detectedMedia, candidate))
        }
    }

    fun navigate(tabId: String, raw: String) {
        val resolved = BrowserMediaSniffer.resolveBrowserInput(raw)
        if (resolved.isBlank()) return
        if (resolved.startsWith("magnet:?", ignoreCase = true)) {
            currentOnFetch(resolved)
            return
        }
        editingUrl = false
        updateTab(tabId) { copy(url = resolved, loading = true, progress = 10, detectedMedia = emptyList(), blockedCount = 0) }
        webViews[tabId]?.loadUrl(resolved)
    }

    fun probeDomMedia(tabId: String) {
        val wv = webViews[tabId] ?: return
        val tabTitle = tabs.firstOrNull { it.id == tabId }?.title.orEmpty()
        wv.evaluateJavascript(DOM_MEDIA_PROBE_JS) { raw ->
            val clean = raw?.takeIf { it.length >= 2 } ?: return@evaluateJavascript
            runCatching {
                val unquoted = if (clean.startsWith("\"") && clean.endsWith("\"")) {
                    JSONArray("[$clean]").getString(0)
                } else clean
                val arr = JSONArray(unquoted)
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val candidate = BrowserMediaSniffer.inspectUrl(
                        url = obj.optString("url"),
                        mimeType = obj.optString("mime"),
                        fallbackTitle = tabTitle
                    )
                    if (candidate != null) recordMedia(tabId, candidate)
                }
            }
        }
    }

    fun clearIncognitoData() {
        CookieManager.getInstance().removeAllCookies(null)
        CookieManager.getInstance().flush()
        WebStorage.getInstance().deleteAllData()
    }

    fun closeTab(id: String) {
        val closing = tabs.firstOrNull { it.id == id }
        webViews.remove(id)?.apply {
            stopLoading()
            destroy()
        }
        val remaining = tabs.filterNot { it.id == id }
        if (closing?.incognito == true && remaining.none { it.incognito }) {
            clearIncognitoData()
        }
        if (remaining.isEmpty()) {
            val fresh = BrowserTab()
            tabs = listOf(fresh)
            activeTabId = fresh.id
        } else {
            tabs = remaining
            if (activeTabId == id) activeTabId = remaining.last().id
        }
    }

    fun openNewTab(isIncognito: Boolean, url: String = "") {
        val tab = BrowserTab(
            url = url,
            title = if (url.isBlank()) (if (isIncognito) "Private tab" else "New tab") else url,
            incognito = isIncognito
        )
        tabs = tabs + tab
        activeTabId = tab.id
        activeSheet = BrowserSheet.NONE
        editingUrl = false
    }

    fun toggleBookmark() {
        val url = activeTab.url
        if (url.isBlank()) return
        val existing = bookmarks.firstOrNull { it.url == url }
        val next = if (existing != null) {
            bookmarks.filterNot { it.url == url }
        } else {
            listOf(BrowserBookmark(title = activeTab.title.ifBlank { url }, url = url)) + bookmarks
        }
        bookmarks = next
        BrowserStore.writeBookmarks(context, next)
    }

    DisposableEffect(Unit) {
        onDispose {
            val hadIncognito = tabs.any { it.incognito }
            webViews.values.forEach {
                it.stopLoading()
                it.destroy()
            }
            webViews.clear()
            if (hadIncognito) clearIncognitoData()
        }
    }

    BackHandler {
        when {
            activeSheet != BrowserSheet.NONE -> activeSheet = BrowserSheet.NONE
            editingUrl -> editingUrl = false
            findVisible -> {
                findVisible = false
                findQuery = ""
                webViews[activeTab.id]?.clearMatches()
            }
            webViews[activeTab.id]?.canGoBack() == true -> webViews[activeTab.id]?.goBack()
            else -> onBackToHome()
        }
    }

    val isBookmarked = activeTab.url.isNotBlank() && bookmarks.any { it.url == activeTab.url }
    val currentHost = BrowserAdBlocker.extractHost(activeTab.url)
    val hostAllowlisted = BrowserAdBlocker.isHostAllowlisted(activeTab.url, allowlist)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(pageBg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            if (activeTab.loading && activeTab.progress in 1..99) {
                LinearProgressIndicator(
                    progress = { activeTab.progress / 100f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.dp),
                    color = accent,
                    trackColor = pillBg,
                    gapSize = 0.dp,
                    drawStopIndicator = {}
                )
            } else {
                Spacer(Modifier.height(2.dp))
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                if (activeTab.url.isBlank()) {
                    BrowserNewTabContent(
                        incognito = incognito,
                        adBlockEnabled = adBlockEnabled,
                        blockedCount = activeTab.blockedCount,
                        bookmarks = bookmarks,
                        ink = ink,
                        mutedInk = mutedInk,
                        accent = accent,
                        pillBg = pillBg,
                        dividerColor = dividerColor,
                        onOpenUrl = { navigate(activeTab.id, it) },
                        onBackToHome = onBackToHome
                    )
                } else {
                    androidx.compose.runtime.key(activeTab.id) {
                        AndroidView(
                            modifier = Modifier.fillMaxSize(),
                            factory = { ctx ->
                                getOrCreateWebView(
                                    context = ctx,
                                    cache = webViews,
                                    tab = activeTab,
                                    isAdBlockEnabled = { currentAdBlock },
                                    allowlist = { currentAllowlist },
                                    onTabUpdate = { fn -> updateTab(activeTab.id, fn) },
                                    onHistoryAdd = { title, url ->
                                        if (!activeTab.incognito) {
                                            BrowserStore.addHistory(context, title, url)
                                            history = BrowserStore.readHistory(context)
                                        }
                                    },
                                    onMediaFound = { media -> recordMedia(activeTab.id, media) },
                                    onMagnet = { magnet -> currentOnFetch(magnet) },
                                    onProbe = { probeDomMedia(activeTab.id) }
                                )
                            },
                            update = { target ->
                                val desiredUa = if (activeTab.desktopMode) DESKTOP_USER_AGENT else null
                                if (activeTab.desktopMode && target.settings.userAgentString != desiredUa) {
                                    target.settings.userAgentString = desiredUa
                                    if (activeTab.url.isNotBlank()) target.reload()
                                }
                                if (activeTab.url.isNotBlank() && target.url.isNullOrBlank()) {
                                    target.loadUrl(activeTab.url)
                                }
                            }
                        )
                    }
                }

                if (activeTab.detectedMedia.isNotEmpty() && !editingUrl && !findVisible) {
                    Surface(
                        onClick = {
                            probeDomMedia(activeTab.id)
                            selectedMediaUrls = setOf(activeTab.detectedMedia.first().url)
                            activeSheet = BrowserSheet.MEDIA
                        },
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 14.dp, bottom = 12.dp),
                        shape = CircleShape,
                        color = accent,
                        shadowElevation = 6.dp
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Download,
                                contentDescription = "Detected media",
                                tint = accentFg,
                                modifier = Modifier.size(16.dp)
                            )
                            val count = activeTab.detectedMedia.size
                            Text(
                                "$count media",
                                color = accentFg,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            if (findVisible) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    shape = CircleShape,
                    color = dockTint,
                    border = BorderStroke(0.85.dp, dividerColor)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Rounded.Search, null, tint = mutedInk, modifier = Modifier.size(16.dp))
                        BasicTextField(
                            value = findQuery,
                            onValueChange = {
                                findQuery = it
                                if (it.isBlank()) webViews[activeTab.id]?.clearMatches()
                                else webViews[activeTab.id]?.findAllAsync(it)
                            },
                            singleLine = true,
                            textStyle = TextStyle(color = ink, fontSize = 13.sp),
                            cursorBrush = SolidColor(accent),
                            modifier = Modifier.weight(1f),
                            decorationBox = { inner ->
                                if (findQuery.isEmpty()) Text("Find on page", color = mutedInk, fontSize = 13.sp)
                                inner()
                            }
                        )
                        IconButton(onClick = { webViews[activeTab.id]?.findNext(false) }, modifier = Modifier.size(30.dp)) {
                            Icon(Icons.Rounded.KeyboardArrowUp, "Previous", tint = ink, modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = { webViews[activeTab.id]?.findNext(true) }, modifier = Modifier.size(30.dp)) {
                            Icon(Icons.Rounded.KeyboardArrowDown, "Next", tint = ink, modifier = Modifier.size(18.dp))
                        }
                        IconButton(
                            onClick = {
                                findVisible = false
                                findQuery = ""
                                webViews[activeTab.id]?.clearMatches()
                            },
                            modifier = Modifier.size(30.dp)
                        ) {
                            Icon(Icons.Rounded.Close, "Close find", tint = mutedInk, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }

            // One-Handed Liquid Glass Dock
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                shape = RoundedCornerShape(24.dp),
                color = dockTint,
                border = downlyCardBorder()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(38.dp)
                            .clip(CircleShape)
                            .background(pillBg)
                            .clickable(enabled = !editingUrl) {
                                urlInput = activeTab.url
                                editingUrl = true
                            }
                            .padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            if (incognito) Icons.Rounded.VisibilityOff else Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = if (incognito) ink else accent,
                            modifier = Modifier.size(15.dp)
                        )
                        if (editingUrl) {
                            BasicTextField(
                                value = urlInput,
                                onValueChange = { urlInput = it },
                                singleLine = true,
                                textStyle = TextStyle(color = ink, fontSize = 13.sp),
                                cursorBrush = SolidColor(accent),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                                keyboardActions = KeyboardActions(onGo = { navigate(activeTab.id, urlInput) }),
                                modifier = Modifier.weight(1f),
                                decorationBox = { inner ->
                                    if (urlInput.isBlank()) Text("Search or enter link", color = mutedInk, fontSize = 13.sp)
                                    inner()
                                }
                            )
                            if (urlInput.isNotBlank()) {
                                Icon(
                                    Icons.Rounded.Close,
                                    contentDescription = "Clear",
                                    tint = mutedInk,
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clickable { urlInput = "" }
                                )
                            }
                        } else {
                            Text(
                                currentHost ?: "Search or enter link",
                                color = if (currentHost != null) ink else mutedInk,
                                fontSize = 13.sp,
                                fontWeight = if (currentHost != null) FontWeight.Medium else FontWeight.Normal,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable { activeSheet = BrowserSheet.MENU }
                                    .padding(horizontal = 4.dp, vertical = 2.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.Shield,
                                    contentDescription = "AdBlock",
                                    tint = if (adBlockEnabled && !hostAllowlisted) accent else mutedInk,
                                    modifier = Modifier.size(15.dp)
                                )
                                if (adBlockEnabled && !hostAllowlisted && activeTab.blockedCount > 0) {
                                    Text(
                                        activeTab.blockedCount.toString(),
                                        color = accent,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                            if (activeTab.url.isNotBlank()) {
                                Icon(
                                    if (activeTab.loading) Icons.Rounded.Close else Icons.Rounded.Refresh,
                                    contentDescription = if (activeTab.loading) "Stop" else "Reload",
                                    tint = mutedInk,
                                    modifier = Modifier
                                        .size(17.dp)
                                        .clickable {
                                            val wv = webViews[activeTab.id]
                                            if (activeTab.loading) wv?.stopLoading() else wv?.reload()
                                        }
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceAround,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = {
                                val wv = webViews[activeTab.id]
                                if (wv?.canGoBack() == true) wv.goBack() else onBackToHome()
                            },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = ink, modifier = Modifier.size(19.dp))
                        }
                        IconButton(
                            onClick = { webViews[activeTab.id]?.goForward() },
                            enabled = activeTab.canGoForward,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                Icons.AutoMirrored.Rounded.ArrowForward,
                                "Forward",
                                tint = ink.copy(alpha = if (activeTab.canGoForward) 1f else 0.35f),
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        IconButton(
                            onClick = {
                                if (activeTab.url.isBlank()) activeSheet = BrowserSheet.BOOKMARKS
                                else toggleBookmark()
                            },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                if (isBookmarked) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                if (isBookmarked) "Remove bookmark" else "Bookmark",
                                tint = if (isBookmarked) accent else ink,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .clickable { activeSheet = BrowserSheet.TABS },
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .border(1.6.dp, ink, RoundedCornerShape(5.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    tabs.size.toString(),
                                    color = ink,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        IconButton(
                            onClick = { activeSheet = BrowserSheet.MENU },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(Icons.Rounded.MoreVert, "Browser menu", tint = ink, modifier = Modifier.size(19.dp))
                        }
                    }
                }
            }
        }
    }

    if (activeSheet != BrowserSheet.NONE) {
        DownlyGlassBottomSheetOverlay(
            onDismissRequest = {
                activeSheet = BrowserSheet.NONE
                searchFilter = ""
            }
        ) {
            when (activeSheet) {
                BrowserSheet.MEDIA -> MediaGrabSheetContent(
                    media = activeTab.detectedMedia,
                    selectedUrls = selectedMediaUrls,
                    onToggle = { url ->
                        selectedMediaUrls = if (url in selectedMediaUrls) selectedMediaUrls - url else selectedMediaUrls + url
                    },
                    onFetchSingle = { url ->
                        activeSheet = BrowserSheet.NONE
                        onFetchInHome(url)
                    },
                    onQueueSelected = { items ->
                        activeSheet = BrowserSheet.NONE
                        onQueueMedia(items)
                    },
                    onClose = { activeSheet = BrowserSheet.NONE }
                )
                BrowserSheet.BOOKMARKS -> BookmarksSheetContent(
                    bookmarks = bookmarks,
                    search = searchFilter,
                    onSearchChange = { searchFilter = it },
                    onOpen = { url ->
                        activeSheet = BrowserSheet.NONE
                        searchFilter = ""
                        navigate(activeTab.id, url)
                    },
                    onDelete = { id ->
                        bookmarks = bookmarks.filterNot { it.id == id }
                        BrowserStore.writeBookmarks(context, bookmarks)
                    },
                    onClose = { activeSheet = BrowserSheet.NONE; searchFilter = "" }
                )
                BrowserSheet.HISTORY -> HistorySheetContent(
                    entries = history,
                    search = searchFilter,
                    onSearchChange = { searchFilter = it },
                    onOpen = { url ->
                        activeSheet = BrowserSheet.NONE
                        searchFilter = ""
                        navigate(activeTab.id, url)
                    },
                    onDelete = { id ->
                        history = history.filterNot { it.id == id }
                        BrowserStore.writeHistory(context, history)
                    },
                    onClearAll = {
                        history = emptyList()
                        BrowserStore.clearHistory(context)
                    },
                    onClose = { activeSheet = BrowserSheet.NONE; searchFilter = "" }
                )
                BrowserSheet.TABS -> TabsSheetContent(
                    tabs = tabs,
                    activeTabId = activeTab.id,
                    onSelect = { id ->
                        activeTabId = id
                        activeSheet = BrowserSheet.NONE
                    },
                    onCloseTab = ::closeTab,
                    onNewTab = { openNewTab(isIncognito = false) },
                    onNewIncognito = { openNewTab(isIncognito = true) },
                    onClose = { activeSheet = BrowserSheet.NONE }
                )
                BrowserSheet.MENU -> BrowserMenuSheetContent(
                    activeTab = activeTab,
                    adBlockEnabled = adBlockEnabled,
                    host = currentHost,
                    hostAllowlisted = hostAllowlisted,
                    bookmarkCount = bookmarks.size,
                    onNewIncognito = { openNewTab(isIncognito = true) },
                    onToggleAdBlock = {
                        adBlockEnabled = it
                        BrowserStore.writeAdBlockEnabled(context, it)
                        webViews[activeTab.id]?.reload()
                    },
                    onToggleHostAllow = { host ->
                        val next = if (host in allowlist) allowlist - host else allowlist + host
                        allowlist = next
                        BrowserStore.writeAllowlist(context, next)
                        webViews[activeTab.id]?.reload()
                    },
                    onToggleDesktop = { enabled ->
                        updateTab(activeTab.id) { copy(desktopMode = enabled) }
                        webViews[activeTab.id]?.apply {
                            settings.userAgentString = if (enabled) DESKTOP_USER_AGENT else null
                            if (activeTab.url.isNotBlank()) reload()
                        }
                        activeSheet = BrowserSheet.NONE
                    },
                    onFindInPage = {
                        activeSheet = BrowserSheet.NONE
                        findVisible = true
                    },
                    onOpenBookmarks = { activeSheet = BrowserSheet.BOOKMARKS; searchFilter = "" },
                    onOpenHistory = { activeSheet = BrowserSheet.HISTORY; searchFilter = "" },
                    onHome = {
                        activeSheet = BrowserSheet.NONE
                        onBackToHome()
                    },
                    onCopyUrl = {
                        if (activeTab.url.isNotBlank()) {
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cm.setPrimaryClip(ClipData.newPlainText("URL", activeTab.url))
                            Toast.makeText(context, "Link copied", Toast.LENGTH_SHORT).show()
                        }
                        activeSheet = BrowserSheet.NONE
                    },
                    onShareUrl = {
                        if (activeTab.url.isNotBlank()) {
                            runCatching {
                                context.startActivity(
                                    Intent.createChooser(
                                        Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, activeTab.url),
                                        "Share link"
                                    )
                                )
                            }
                        }
                        activeSheet = BrowserSheet.NONE
                    },
                    onOpenExternal = {
                        if (activeTab.url.isNotBlank()) {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(activeTab.url)))
                            }
                        }
                        activeSheet = BrowserSheet.NONE
                    },
                    onClearData = {
                        history = emptyList()
                        BrowserStore.clearHistory(context)
                        clearIncognitoData()
                        webViews.values.forEach { it.clearCache(true) }
                        Toast.makeText(context, "Browsing data cleared", Toast.LENGTH_SHORT).show()
                        activeSheet = BrowserSheet.NONE
                    },
                    onClose = { activeSheet = BrowserSheet.NONE }
                )
                BrowserSheet.NONE -> {}
            }
        }
    }
}

@Composable
private fun BrowserNewTabContent(
    incognito: Boolean,
    adBlockEnabled: Boolean,
    blockedCount: Int,
    bookmarks: List<BrowserBookmark>,
    ink: Color,
    mutedInk: Color,
    accent: Color,
    pillBg: Color,
    dividerColor: Color,
    onOpenUrl: (String) -> Unit,
    onBackToHome: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 18.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (incognito) {
                    Icon(Icons.Rounded.VisibilityOff, null, tint = ink, modifier = Modifier.size(20.dp))
                }
                Text(
                    if (incognito) "Private tab" else "Downly Browser",
                    color = ink,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                "Home",
                color = accent,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(onClick = onBackToHome)
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            )
        }
        Text(
            if (incognito) "History and cookies clear when you close this tab."
            else "Open any page. Videos and files appear above the bar automatically.",
            color = mutedInk,
            style = MaterialTheme.typography.bodySmall
        )
        if (bookmarks.isNotEmpty()) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(4),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.heightIn(max = 220.dp)
            ) {
                items(bookmarks.take(8), key = { it.id }) { bm ->
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onOpenUrl(bm.url) }
                            .padding(vertical = 4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(pillBg)
                                .border(0.85.dp, dividerColor, RoundedCornerShape(14.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                bm.title.take(1).uppercase(Locale.ROOT),
                                color = accent,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp
                            )
                        }
                        Text(
                            bm.title,
                            color = ink,
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = pillBg,
            border = BorderStroke(0.85.dp, dividerColor)
        ) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("AdBlock", color = ink, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                    Text(
                        if (adBlockEnabled) "On · $blockedCount blocked" else "Off",
                        color = if (adBlockEnabled) accent else mutedInk,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                HorizontalDivider(color = dividerColor)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Media grabber", color = ink, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                    Text("Ready", color = accent, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
private fun MediaGrabSheetContent(
    media: List<DetectedMedia>,
    selectedUrls: Set<String>,
    onToggle: (String) -> Unit,
    onFetchSingle: (String) -> Unit,
    onQueueSelected: (List<DetectedMedia>) -> Unit,
    onClose: () -> Unit
) {
    val accent = MaterialTheme.colorScheme.primary
    val chosen = media.filter { it.url in selectedUrls }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column {
                Text("Detected media (${media.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text("Pick items to queue or inspect in Home", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton(onClick = onClose, modifier = Modifier.size(34.dp)) {
                Icon(Icons.Rounded.Close, "Close")
            }
        }
        LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 290.dp)) {
            items(media, key = { it.url }) { item ->
                val checked = item.url in selectedUrls
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onToggle(item.url) }
                            .padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(20.dp)
                                .clip(CircleShape)
                                .background(if (checked) accent else Color.Transparent)
                                .border(1.5.dp, if (checked) accent else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            if (checked) {
                                Icon(Icons.Rounded.Check, null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(13.dp))
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.title, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${item.extension} · ${item.kind}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        item.sizeBytes?.let { bytes ->
                            Text(
                                formatBytes(bytes),
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    HorizontalDivider(modifier = Modifier.padding(start = 30.dp), color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
                }
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            DownlyConcentricButton(
                onClick = { chosen.firstOrNull()?.let { onFetchSingle(it.url) } },
                enabled = chosen.size == 1,
                modifier = Modifier.weight(1f),
                height = 46.dp,
                neutral = true
            ) {
                Text("Fetch in Home", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
            }
            DownlyConcentricButton(
                onClick = { onQueueSelected(chosen) },
                enabled = chosen.isNotEmpty(),
                modifier = Modifier.weight(1f),
                height = 46.dp,
                primaryFill = true
            ) {
                Text("Queue (${chosen.size})", fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }
        }
    }
}

@Composable
private fun BookmarksSheetContent(
    bookmarks: List<BrowserBookmark>,
    search: String,
    onSearchChange: (String) -> Unit,
    onOpen: (String) -> Unit,
    onDelete: (String) -> Unit,
    onClose: () -> Unit
) {
    val visible = bookmarks.filter {
        search.isBlank() || it.title.contains(search, ignoreCase = true) || it.url.contains(search, ignoreCase = true)
    }
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Bookmarks (${bookmarks.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            IconButton(onClick = onClose, modifier = Modifier.size(34.dp)) { Icon(Icons.Rounded.Close, "Close") }
        }
        OutlinedTextField(
            value = search,
            onValueChange = onSearchChange,
            singleLine = true,
            placeholder = { Text("Search bookmarks") },
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )
        if (visible.isEmpty()) {
            Text("No bookmarks yet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 16.dp))
        } else {
            LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 280.dp)) {
                items(visible, key = { it.id }) { bm ->
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { onOpen(bm.url) }.padding(vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Rounded.Bookmark, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(bm.title, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(bm.url, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        IconButton(onClick = { onDelete(bm.id) }, modifier = Modifier.size(30.dp)) {
                            Icon(Icons.Rounded.DeleteOutline, "Remove", tint = Color(0xFFEF4444), modifier = Modifier.size(18.dp))
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
                }
            }
        }
    }
}

@Composable
private fun HistorySheetContent(
    entries: List<BrowserHistoryEntry>,
    search: String,
    onSearchChange: (String) -> Unit,
    onOpen: (String) -> Unit,
    onDelete: (String) -> Unit,
    onClearAll: () -> Unit,
    onClose: () -> Unit
) {
    val visible = entries.filter {
        search.isBlank() || it.title.contains(search, ignoreCase = true) || it.url.contains(search, ignoreCase = true)
    }
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("History (${entries.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (entries.isNotEmpty()) {
                    Text(
                        "Clear",
                        color = Color(0xFFEF4444),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.clip(CircleShape).clickable(onClick = onClearAll).padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                IconButton(onClick = onClose, modifier = Modifier.size(34.dp)) { Icon(Icons.Rounded.Close, "Close") }
            }
        }
        OutlinedTextField(
            value = search,
            onValueChange = onSearchChange,
            singleLine = true,
            placeholder = { Text("Search history") },
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )
        if (visible.isEmpty()) {
            Text("No browsing history.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 16.dp))
        } else {
            LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 280.dp)) {
                items(visible, key = { it.id }) { item ->
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { onOpen(item.url) }.padding(vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Rounded.History, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.title, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(item.url, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        IconButton(onClick = { onDelete(item.id) }, modifier = Modifier.size(30.dp)) {
                            Icon(Icons.Rounded.Close, "Remove", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
                }
            }
        }
    }
}

@Composable
private fun TabsSheetContent(
    tabs: List<BrowserTab>,
    activeTabId: String,
    onSelect: (String) -> Unit,
    onCloseTab: (String) -> Unit,
    onNewTab: () -> Unit,
    onNewIncognito: () -> Unit,
    onClose: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Tabs (${tabs.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            IconButton(onClick = onClose, modifier = Modifier.size(34.dp)) { Icon(Icons.Rounded.Close, "Close") }
        }
        LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 260.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(tabs, key = { it.id }) { tab ->
                val selected = tab.id == activeTabId
                Surface(
                    onClick = { onSelect(tab.id) },
                    shape = RoundedCornerShape(16.dp),
                    color = if (tab.incognito) Color(0xFF1F2329) else MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.7f),
                    border = BorderStroke(
                        if (selected) 1.4.dp else 0.85.dp,
                        if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f)
                    )
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (tab.incognito) {
                            Icon(Icons.Rounded.VisibilityOff, null, tint = Color(0xFFEEF1F4), modifier = Modifier.size(16.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                tab.title.ifBlank { "New tab" },
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (tab.incognito) Color(0xFFEEF1F4) else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                buildList {
                                    BrowserAdBlocker.extractHost(tab.url)?.let(::add) ?: add(if (tab.incognito) "Private" else "Start page")
                                    if (tab.detectedMedia.isNotEmpty()) add("${tab.detectedMedia.size} media")
                                }.joinToString(" · "),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (tab.incognito) Color(0xFF98A2AD) else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(onClick = { onCloseTab(tab.id) }, modifier = Modifier.size(30.dp)) {
                            Icon(Icons.Rounded.Close, "Close tab", tint = if (tab.incognito) Color(0xFF98A2AD) else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(17.dp))
                        }
                    }
                }
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            DownlyConcentricButton(onClick = onNewTab, modifier = Modifier.weight(1f), height = 46.dp, primaryFill = true) {
                Icon(Icons.Rounded.Add, null, modifier = Modifier.size(17.dp))
                Text("New tab", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
            }
            DownlyConcentricButton(onClick = onNewIncognito, modifier = Modifier.weight(1f), height = 46.dp, neutral = true) {
                Icon(Icons.Rounded.VisibilityOff, null, modifier = Modifier.size(16.dp))
                Text("Incognito", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
            }
        }
    }
}

@Composable
private fun BrowserMenuSheetContent(
    activeTab: BrowserTab,
    adBlockEnabled: Boolean,
    host: String?,
    hostAllowlisted: Boolean,
    bookmarkCount: Int,
    onNewIncognito: () -> Unit,
    onToggleAdBlock: (Boolean) -> Unit,
    onToggleHostAllow: (String) -> Unit,
    onToggleDesktop: (Boolean) -> Unit,
    onFindInPage: () -> Unit,
    onOpenBookmarks: () -> Unit,
    onOpenHistory: () -> Unit,
    onHome: () -> Unit,
    onCopyUrl: () -> Unit,
    onShareUrl: () -> Unit,
    onOpenExternal: () -> Unit,
    onClearData: () -> Unit,
    onClose: () -> Unit
) {
    val divider = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Browser menu", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            IconButton(onClick = onClose, modifier = Modifier.size(34.dp)) { Icon(Icons.Rounded.Close, "Close") }
        }
        MenuToggleItem(Icons.Rounded.Shield, "AdBlock", "${activeTab.blockedCount} blocked on this tab", adBlockEnabled, onToggleAdBlock)
        if (host != null && adBlockEnabled) {
            MenuActionItem(Icons.Rounded.Shield, if (hostAllowlisted) "Resume AdBlock on $host" else "Pause AdBlock on $host", onClick = { onToggleHostAllow(host) })
        }
        MenuToggleItem(Icons.Rounded.DesktopWindows, "Desktop site", null, activeTab.desktopMode, onToggleDesktop)
        HorizontalDivider(color = divider)
        MenuActionItem(Icons.Rounded.VisibilityOff, "New incognito tab", onClick = onNewIncognito)
        MenuActionItem(Icons.Rounded.Bookmark, "Bookmarks ($bookmarkCount)", onClick = onOpenBookmarks)
        MenuActionItem(Icons.Rounded.History, "Browsing history", onClick = onOpenHistory)
        if (activeTab.url.isNotBlank()) {
            MenuActionItem(Icons.Rounded.Search, "Find in page", onClick = onFindInPage)
            HorizontalDivider(color = divider)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                MenuQuickIcon(Icons.Rounded.ContentCopy, "Copy", onCopyUrl)
                MenuQuickIcon(Icons.Rounded.Share, "Share", onShareUrl)
                MenuQuickIcon(Icons.AutoMirrored.Rounded.OpenInNew, "Open", onOpenExternal)
                MenuQuickIcon(Icons.Rounded.Home, "Home", onHome)
            }
        }
        HorizontalDivider(color = divider)
        MenuActionItem(Icons.Rounded.DeleteOutline, "Clear browsing data", tint = Color(0xFFEF4444), onClick = onClearData)
    }
}

@Composable
private fun MenuToggleItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    subtitle: String?,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(icon, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(19.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        DownlySwitch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun MenuActionItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(19.dp))
        Text(label, style = MaterialTheme.typography.bodyMedium, color = tint, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun MenuQuickIcon(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(icon, label, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(19.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@SuppressLint("SetJavaScriptEnabled")
private fun getOrCreateWebView(
    context: Context,
    cache: MutableMap<String, WebView>,
    tab: BrowserTab,
    isAdBlockEnabled: () -> Boolean,
    allowlist: () -> Set<String>,
    onTabUpdate: (BrowserTab.() -> BrowserTab) -> Unit,
    onHistoryAdd: (title: String, url: String) -> Unit,
    onMediaFound: (DetectedMedia) -> Unit,
    onMagnet: (String) -> Unit,
    onProbe: () -> Unit
): WebView = cache.getOrPut(tab.id) {
    WebView(context).apply {
        CookieManager.getInstance().setAcceptCookie(!tab.incognito)
        settings.javaScriptEnabled = true
        settings.domStorageEnabled = true
        settings.mediaPlaybackRequiresUserGesture = false
        settings.setSupportMultipleWindows(true)
        settings.javaScriptCanOpenWindowsAutomatically = false
        settings.useWideViewPort = true
        settings.loadWithOverviewMode = true
        settings.builtInZoomControls = true
        settings.displayZoomControls = false
        settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
        if (tab.incognito) {
            settings.cacheMode = WebSettings.LOAD_NO_CACHE
            settings.databaseEnabled = false
        }
        if (tab.desktopMode) settings.userAgentString = DESKTOP_USER_AGENT

        setDownloadListener { url, _, contentDisposition, mimeType, contentLength ->
            val fallbackName = Regex("""filename="?([^";]+)"?""", RegexOption.IGNORE_CASE)
                .find(contentDisposition.orEmpty())?.groupValues?.getOrNull(1).orEmpty()
            val candidate = BrowserMediaSniffer.inspectUrl(
                url = url,
                mimeType = mimeType.orEmpty(),
                contentLength = contentLength.takeIf { it > 0L },
                fallbackTitle = fallbackName
            ) ?: DetectedMedia(
                url = url,
                title = fallbackName.ifBlank { url.substringAfterLast('/').substringBefore('?').ifBlank { "Download" } },
                extension = url.substringAfterLast('.', "").substringBefore('?').uppercase(Locale.ROOT).take(4).ifBlank { "FILE" },
                kind = "File",
                sizeBytes = contentLength.takeIf { it > 0L },
                mimeType = mimeType.orEmpty()
            )
            onMediaFound(candidate)
        }

        webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                onTabUpdate { copy(progress = newProgress, loading = newProgress in 1..99) }
            }

            override fun onReceivedTitle(view: WebView?, title: String?) {
                if (!title.isNullOrBlank()) {
                    onTabUpdate { copy(title = title) }
                    val curUrl = view?.url.orEmpty()
                    if (curUrl.isNotBlank()) onHistoryAdd(title, curUrl)
                }
            }

            override fun onCreateWindow(
                view: WebView?,
                isDialog: Boolean,
                isUserGesture: Boolean,
                resultMsg: Message?
            ): Boolean {
                if (isAdBlockEnabled() && !isUserGesture) {
                    onTabUpdate { copy(blockedCount = blockedCount + 1) }
                    return false
                }
                return false
            }
        }

        webViewClient = object : WebViewClient() {
            @Volatile
            private var currentPageUrl: String = tab.url

            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                val url = request?.url?.toString().orEmpty()
                if (url.startsWith("magnet:?", ignoreCase = true)) {
                    onMagnet(url)
                    return true
                }
                if (url.startsWith("http://") || url.startsWith("https://")) return false
                return true
            }

            override fun shouldInterceptRequest(view: WebView?, request: WebResourceRequest?): WebResourceResponse? {
                val reqUrl = request?.url?.toString().orEmpty()
                if (BrowserAdBlocker.isBlocked(reqUrl, currentPageUrl, isAdBlockEnabled(), allowlist())) {
                    post { onTabUpdate { copy(blockedCount = blockedCount + 1) } }
                    return WebResourceResponse("text/plain", "utf-8", ByteArrayInputStream(ByteArray(0)))
                }
                val accept = request?.requestHeaders?.get("Accept").orEmpty()
                val hintMime = when {
                    accept.contains("mpegurl", ignoreCase = true) -> "application/vnd.apple.mpegurl"
                    accept.contains("dash+xml", ignoreCase = true) -> "application/dash+xml"
                    else -> ""
                }
                val detected = BrowserMediaSniffer.inspectUrl(reqUrl, mimeType = hintMime)
                if (detected != null) {
                    post { onMediaFound(detected) }
                }
                return super.shouldInterceptRequest(view, request)
            }

            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                if (!url.isNullOrBlank()) currentPageUrl = url
                onTabUpdate {
                    copy(
                        url = url.orEmpty(),
                        loading = true,
                        canGoBack = view?.canGoBack() == true,
                        canGoForward = view?.canGoForward() == true
                    )
                }
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                if (!url.isNullOrBlank()) currentPageUrl = url
                onTabUpdate {
                    copy(
                        url = url.orEmpty(),
                        title = view?.title?.takeIf { it.isNotBlank() } ?: title,
                        loading = false,
                        progress = 100,
                        canGoBack = view?.canGoBack() == true,
                        canGoForward = view?.canGoForward() == true
                    )
                }
                if (!url.isNullOrBlank()) {
                    onHistoryAdd(view?.title.orEmpty(), url)
                    onProbe()
                }
            }
        }
        if (tab.url.isNotBlank()) loadUrl(tab.url)
    }
}
