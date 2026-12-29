package com.sipun.downly.presentation.screens

import android.annotation.SuppressLint
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Message
import android.view.MotionEvent
import android.view.ViewGroup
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
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.DriveFileMove
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DesktopWindows
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FindInPage
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.GppBad
import androidx.compose.material.icons.rounded.GppGood
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PauseCircleOutline
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SortByAlpha
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import coil.compose.AsyncImage
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.sipun.downly.browser.BookmarkFolder
import com.sipun.downly.browser.BrowserAdBlocker
import com.sipun.downly.browser.BrowserBookmark
import com.sipun.downly.browser.BrowserHistoryEntry
import com.sipun.downly.browser.BrowserLinkTarget
import com.sipun.downly.browser.BrowserMediaSniffer
import com.sipun.downly.browser.BrowserSession
import com.sipun.downly.browser.BrowserStore
import com.sipun.downly.browser.BrowserTab
import com.sipun.downly.browser.BrowserWebViewCallbacks
import com.sipun.downly.browser.DetectedMedia
import com.sipun.downly.browser.parseLinkProbeJson
import com.sipun.downly.presentation.theme.DownlyConcentricButton
import com.sipun.downly.presentation.theme.DownlyGlassBottomSheetOverlay
import com.sipun.downly.presentation.theme.DownlySwitch
import com.sipun.downly.presentation.theme.FrostedBackdropSnapshot
import com.sipun.downly.presentation.theme.FrostedGlassSurface
import com.sipun.downly.presentation.theme.LocalLiquidGlassEnabled
import com.sipun.downly.presentation.theme.captureFrostedBackdrop
import io.github.itshedimisawi.vitro.LocalGlassDarkTheme
import com.sipun.downly.presentation.theme.downlyCardBorder
import com.sipun.downly.presentation.theme.rememberGlassBarBorderStroke
import com.sipun.downly.presentation.theme.rememberGlassCardBorderStroke
import com.sipun.downly.presentation.theme.rememberGlassCardTint
import com.sipun.downly.presentation.theme.rememberGlassInnerContainerColor
import androidx.compose.foundation.isSystemInDarkTheme
import com.sipun.downly.utils.formatBytes
import com.sipun.downly.browser.AdBlockDecision
import com.sipun.downly.browser.AdBlockEngine
import com.sipun.downly.browser.AdBlockLogEntry
import com.sipun.downly.browser.AdBlockResourceType
import com.sipun.downly.browser.AdBlockSubscribeLink
import com.sipun.downly.browser.FilterListSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.io.ByteArrayInputStream
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.roundToInt

private const val DESKTOP_USER_AGENT =
    "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"

internal fun shouldReloadForUserAgent(currentUserAgent: String?, desktopMode: Boolean): Boolean =
    (currentUserAgent == DESKTOP_USER_AGENT) != desktopMode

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
    TABS,
    MENU,
    ADBLOCK,
    LINK_OPTIONS
}

private enum class EdgeDrawerTab {
    BOOKMARKS,
    HISTORY
}

@Composable
fun BrowserScreen(
    liquidGlass: Boolean,
    initialUrl: String = "",
    session: BrowserSession = remember { BrowserSession(initialUrl) },
    onBackToHome: () -> Unit,
    onFetchInHome: (String) -> Unit,
    onQueueMedia: (List<DetectedMedia>) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val tabs = session.tabs
    val activeTabId = session.activeTabId
    var bookmarks by remember { mutableStateOf(BrowserStore.readBookmarks(context)) }
    var folders by remember { mutableStateOf(BrowserStore.readFolders(context)) }
    var history by remember { mutableStateOf(BrowserStore.readHistory(context)) }
    var adBlockEnabled by remember { mutableStateOf(BrowserStore.readAdBlockEnabled(context)) }
    var allowlist by remember { mutableStateOf(BrowserStore.readAllowlist(context)) }
    var filterLists by remember { mutableStateOf(BrowserStore.readFilterLists(context)) }
    var manualFilters by remember { mutableStateOf(BrowserStore.readManualFilters(context)) }
    var activeRuleCount by remember { mutableStateOf(BrowserAdBlocker.activeRuleCount) }
    var updatingFilterLists by remember { mutableStateOf(false) }
    var pendingSubscribe by remember { mutableStateOf<AdBlockSubscribeLink?>(null) }
    val resourceLogs = remember { androidx.compose.runtime.mutableStateMapOf<String, List<AdBlockLogEntry>>() }
    var activeSheet by remember { mutableStateOf(BrowserSheet.NONE) }
    var bookmarkDialogOpen by remember { mutableStateOf(false) }
    var editingUrl by remember { mutableStateOf(false) }
    var urlInput by remember { mutableStateOf("") }
    var homeQuery by remember { mutableStateOf("") }
    var findVisible by remember { mutableStateOf(false) }
    var findQuery by remember { mutableStateOf("") }
    var drawerTab by remember { mutableStateOf(EdgeDrawerTab.BOOKMARKS) }
    var drawerFolderId by remember { mutableStateOf<String?>(null) }
    var drawerSearchOpen by remember { mutableStateOf(false) }
    var drawerSearch by remember { mutableStateOf("") }
    var drawerSortAsc by remember { mutableStateOf(false) }
    var addingFolder by remember { mutableStateOf(false) }
    var newFolderName by remember { mutableStateOf("") }
    var renamingFolder by remember { mutableStateOf<BookmarkFolder?>(null) }
    var renameFolderName by remember { mutableStateOf("") }
    var selectedMediaUrls by remember { mutableStateOf(setOf<String>()) }
    var linkMenuTarget by remember { mutableStateOf<BrowserLinkTarget?>(null) }
    var backdropSnapshot by remember { mutableStateOf<FrostedBackdropSnapshot?>(null) }
    var snapshotInFlight by remember { mutableStateOf(false) }
    val drawerProgress = remember { Animatable(0f) }

    val webViews = session.webViews
    val activeTab = session.activeTab()
    val currentAdBlock by rememberUpdatedState(adBlockEnabled)
    val currentAllowlist by rememberUpdatedState(allowlist)
    val currentOnFetch by rememberUpdatedState(onFetchInHome)

    androidx.compose.runtime.LaunchedEffect(Unit) {
        val count = withContext(Dispatchers.IO) {
            BrowserAdBlocker.rebuildNow(context).second
        }
        activeRuleCount = count
        val hasMissingEnabled = filterLists.any { item ->
            if (!item.enabled) return@any false
            val file = BrowserStore.filterListFile(context, item.id)
            !file.isFile || file.length() == 0L
        }
        if (hasMissingEnabled && !updatingFilterLists) {
            updatingFilterLists = true
            val updated = withContext(Dispatchers.IO) {
                BrowserAdBlocker.refreshAllLists(context, onlyMissing = true)
            }
            filterLists = updated
            activeRuleCount = BrowserAdBlocker.activeRuleCount
            updatingFilterLists = false
        }
    }

    fun recordResourceLog(tabId: String, entry: AdBlockLogEntry) {
        val current = resourceLogs[tabId].orEmpty()
        if (current.firstOrNull()?.let { it.url == entry.url && it.decision == entry.decision } == true) return
        resourceLogs[tabId] = (listOf(entry) + current).take(60)
    }

    fun rebuildFiltersAsync(reloadActive: Boolean = false) {
        scope.launch {
            val (_, count) = withContext(Dispatchers.IO) { BrowserAdBlocker.rebuildNow(context) }
            activeRuleCount = count
            if (reloadActive && activeTab.url.isNotBlank()) webViews[activeTab.id]?.reload()
        }
    }

    fun updateAllFilterLists() {
        if (updatingFilterLists) return
        updatingFilterLists = true
        scope.launch {
            val updated = withContext(Dispatchers.IO) { BrowserAdBlocker.refreshAllLists(context) }
            filterLists = updated
            activeRuleCount = BrowserAdBlocker.activeRuleCount
            updatingFilterLists = false
            Toast.makeText(context, "Filter lists updated", Toast.LENGTH_SHORT).show()
            if (activeTab.url.isNotBlank()) webViews[activeTab.id]?.reload()
        }
    }

    fun addFilterList(url: String, title: String) {
        if (updatingFilterLists) return
        val existing = filterLists.firstOrNull { it.url.equals(url, ignoreCase = true) }
        val targetSource = existing?.copy(
            title = title.ifBlank { existing.title },
            enabled = true
        ) ?: FilterListSource(title = title.ifBlank { BrowserAdBlocker.extractHost(url) ?: url }, url = url, enabled = true)
        updatingFilterLists = true
        scope.launch {
            val fetched = withContext(Dispatchers.IO) {
                val downloaded = BrowserAdBlocker.downloadList(context, targetSource)
                val next = if (existing != null) {
                    filterLists.map { if (it.id == existing.id) downloaded else it }
                } else {
                    filterLists + downloaded
                }
                BrowserStore.writeFilterLists(context, next)
                BrowserAdBlocker.rebuildNow(context)
                next to downloaded
            }
            filterLists = fetched.first
            activeRuleCount = BrowserAdBlocker.activeRuleCount
            updatingFilterLists = false
            val err = fetched.second.lastError
            val msg = if (err == null) "Added ${fetched.second.title}" else "List error: $err"
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
        }
    }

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

    val isDark = LocalGlassDarkTheme.current ?: isSystemInDarkTheme()
    val sheetDark = isDark || incognito
    val baseScheme = MaterialTheme.colorScheme
    val sheetScheme = remember(baseScheme, incognito, isDark) {
        if (incognito && !isDark) {
            baseScheme.copy(
                background = Color(0xFF141619),
                surface = Color(0xFF181B21),
                surfaceContainerLow = Color(0xFF1A1E24),
                surfaceContainer = Color(0xFF1E2228),
                surfaceContainerHigh = Color(0xFF23272E),
                surfaceContainerHighest = Color(0xFF2B3038),
                onSurface = Color(0xFFEEF1F4),
                onSurfaceVariant = Color(0xFF98A2AD),
                outline = Color.White.copy(alpha = 0.22f),
                outlineVariant = Color.White.copy(alpha = 0.12f)
            )
        } else baseScheme
    }
    val drawerSurface = when {
        incognito -> Color(0xFF14171D).copy(alpha = if (liquidGlass) 0.62f else 0.98f)
        isDark -> Color(0xFF14171D).copy(alpha = if (liquidGlass) 0.58f else 0.98f)
        else -> Color.White.copy(alpha = if (liquidGlass) 0.56f else 0.98f)
    }
    val drawerFallback = when {
        incognito -> Color(0xFF1E2228).copy(alpha = if (liquidGlass) 0.90f else 0.98f)
        isDark -> Color(0xFF1E2127).copy(alpha = if (liquidGlass) 0.90f else 0.98f)
        else -> Color.White.copy(alpha = if (liquidGlass) 0.90f else 0.98f)
    }
    val drawerSettleSpec = spring<Float>(dampingRatio = 0.86f, stiffness = 420f)

    fun captureSnapshotIfNeeded(force: Boolean = false, after: (() -> Unit)? = null) {
        if (!liquidGlass || (!force && (backdropSnapshot != null || snapshotInFlight))) {
            after?.invoke()
            return
        }
        snapshotInFlight = true
        captureFrostedBackdrop(context) { snap ->
            snapshotInFlight = false
            backdropSnapshot = snap
            after?.invoke()
        }
    }

    fun closeSheet() {
        activeSheet = BrowserSheet.NONE
        linkMenuTarget = null
        if (!bookmarkDialogOpen && drawerProgress.value <= 0.001f) backdropSnapshot = null
    }

    fun openBookmarkDialog() {
        if (activeTab.url.isBlank()) return
        val fromSheet = activeSheet != BrowserSheet.NONE
        activeSheet = BrowserSheet.NONE
        if (liquidGlass && !fromSheet && backdropSnapshot == null) {
            captureSnapshotIfNeeded(force = true) { bookmarkDialogOpen = true }
        } else {
            bookmarkDialogOpen = true
        }
    }

    fun closeBookmarkDialog() {
        bookmarkDialogOpen = false
        if (activeSheet == BrowserSheet.NONE && drawerProgress.value <= 0.001f) backdropSnapshot = null
    }

    fun openSheet(sheet: BrowserSheet) {
        if (liquidGlass && (activeSheet == BrowserSheet.NONE || backdropSnapshot == null)) {
            captureSnapshotIfNeeded(force = activeSheet == BrowserSheet.NONE) { activeSheet = sheet }
        } else {
            activeSheet = sheet
        }
    }

    fun openDrawer(targetTab: EdgeDrawerTab = EdgeDrawerTab.BOOKMARKS) {
        val fromMenu = activeSheet != BrowserSheet.NONE
        activeSheet = BrowserSheet.NONE
        drawerTab = targetTab
        if (liquidGlass && !fromMenu) {
            captureSnapshotIfNeeded(force = true) {
                scope.launch { drawerProgress.animateTo(1f, drawerSettleSpec) }
            }
        } else {
            scope.launch { drawerProgress.animateTo(1f, drawerSettleSpec) }
        }
    }

    fun closeDrawer() {
        addingFolder = false
        renamingFolder = null
        scope.launch {
            drawerProgress.animateTo(0f, drawerSettleSpec)
            if (activeSheet == BrowserSheet.NONE && !bookmarkDialogOpen) backdropSnapshot = null
        }
    }

    fun settleDrawer(openingBias: Boolean) {
        val threshold = if (openingBias) 0.22f else 0.78f
        val target = if (drawerProgress.value >= threshold) 1f else 0f
        if (target == 0f) {
            addingFolder = false
            renamingFolder = null
        }
        scope.launch {
            drawerProgress.animateTo(target, drawerSettleSpec)
            if (target == 0f && activeSheet == BrowserSheet.NONE && !bookmarkDialogOpen) backdropSnapshot = null
        }
    }

    fun updateTab(id: String, transform: BrowserTab.() -> BrowserTab) {
        session.updateTab(id, transform)
    }

    fun copyToClipboard(label: String, value: String, toastMessage: String) {
        if (value.isBlank()) return
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText(label, value))
        Toast.makeText(context, toastMessage, Toast.LENGTH_SHORT).show()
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
        homeQuery = ""
        updateTab(tabId) { copy(url = resolved, loading = true, progress = 10, detectedMedia = emptyList(), blockedCount = 0) }
        webViews[tabId]?.loadUrl(resolved)
    }

    fun probeDomMedia(tabId: String) {
        val wv = webViews[tabId] ?: return
        val tabTitle = tabs.firstOrNull { it.id == tabId }?.title.orEmpty()
        wv.evaluateJavascript(DOM_MEDIA_PROBE_JS) { raw ->
            val clean = raw?.takeIf { it.length >= 2 } ?: return@evaluateJavascript
            try {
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
            } catch (_: Exception) {
            }
        }
    }

    fun clearIncognitoData() {
        session.clearIncognitoData()
    }

    fun goHome() {
        webViews.remove(activeTab.id)?.let(session::destroyWebView)
        session.callbacks.remove(activeTab.id)
        resourceLogs.remove(activeTab.id)
        editingUrl = false
        urlInput = ""
        homeQuery = ""
        findVisible = false
        findQuery = ""
        updateTab(activeTab.id) {
            copy(
                url = "",
                title = if (incognito) "Private tab" else "New tab",
                loading = false,
                progress = 0,
                canGoBack = false,
                canGoForward = false,
                blockedCount = 0,
                detectedMedia = emptyList()
            )
        }
    }

    fun closeTab(id: String) {
        resourceLogs.remove(id)
        session.closeTab(id)
    }

    fun closeAllTabs() {
        resourceLogs.clear()
        session.closeAllTabs()
        editingUrl = false
        findVisible = false
        findQuery = ""
        closeSheet()
    }

    fun handleBack() {
        val wv = webViews[activeTab.id]
        when {
            wv?.canGoBack() == true -> wv.goBack()
            tabs.size > 1 -> closeTab(activeTab.id)
            else -> onBackToHome()
        }
    }

    fun openNewTab(isIncognito: Boolean, url: String = "") {
        val tab = BrowserTab(
            url = url,
            title = if (url.isBlank()) (if (isIncognito) "Private tab" else "New tab") else url,
            incognito = isIncognito
        )
        session.tabs = session.tabs + tab
        session.activeTabId = tab.id
        closeSheet()
        editingUrl = false
    }

    DisposableEffect(session) {
        onDispose {
            session.detachAllWebViews()
        }
    }

    BackHandler {
        when {
            bookmarkDialogOpen -> closeBookmarkDialog()
            drawerProgress.value > 0.05f && drawerFolderId != null && drawerTab == EdgeDrawerTab.BOOKMARKS -> drawerFolderId = null
            drawerProgress.value > 0.05f -> closeDrawer()
            activeSheet != BrowserSheet.NONE -> closeSheet()
            editingUrl -> editingUrl = false
            findVisible -> {
                findVisible = false
                findQuery = ""
                webViews[activeTab.id]?.clearMatches()
            }
            else -> handleBack()
        }
    }

    val currentHost = BrowserAdBlocker.extractHost(activeTab.url)
    val hostAllowlisted = BrowserAdBlocker.isHostAllowlisted(activeTab.url, allowlist)
    val existingBookmark = bookmarks.firstOrNull { activeTab.url.isNotBlank() && it.url == activeTab.url }

    Box(modifier = modifier.fillMaxSize()) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(pageBg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        val drawerWidthDp = maxWidth * 0.79f
        val drawerWidthPx = with(density) { drawerWidthDp.toPx() }.coerceAtLeast(1f)
        val dragModifier = Modifier.pointerInput(drawerWidthPx) {
            var openingBias = true
            detectHorizontalDragGestures(
                onDragStart = {
                    openingBias = drawerProgress.value < 0.5f
                    if (openingBias && drawerProgress.value <= 0.001f) {
                        captureSnapshotIfNeeded(force = true)
                    }
                    activeSheet = BrowserSheet.NONE
                },
                onDragEnd = { settleDrawer(openingBias) },
                onDragCancel = { settleDrawer(openingBias) },
                onHorizontalDrag = { change, dragAmount ->
                    if (dragAmount < 0f || drawerProgress.value > 0f) {
                        change.consume()
                        val next = (drawerProgress.value - dragAmount / drawerWidthPx).coerceIn(0f, 1f)
                        scope.launch { drawerProgress.snapTo(next) }
                    }
                }
            )
        }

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
                        searchQuery = homeQuery,
                        onSearchQueryChange = { homeQuery = it },
                        onSubmitSearch = { navigate(activeTab.id, homeQuery) },
                        ink = ink,
                        mutedInk = mutedInk,
                        accent = accent,
                        accentFg = accentFg,
                        pillBg = pillBg,
                        dividerColor = dividerColor,
                        onBackToHome = onBackToHome
                    )
                } else {
                    val liveCallbacks = session.callbacksFor(activeTab.id)
                    liveCallbacks.isAdBlockEnabled = { currentAdBlock }
                    liveCallbacks.allowlist = { currentAllowlist }
                    liveCallbacks.onTabUpdate = { fn -> updateTab(activeTab.id, fn) }
                    liveCallbacks.onHistoryAdd = { title, url ->
                        if (!activeTab.incognito) {
                            BrowserStore.addHistory(context, title, url)
                            history = BrowserStore.readHistory(context)
                        }
                    }
                    liveCallbacks.onMediaFound = { media -> recordMedia(activeTab.id, media) }
                    liveCallbacks.onMagnet = { magnet -> currentOnFetch(magnet) }
                    liveCallbacks.onOpenNewTab = { url -> openNewTab(isIncognito = activeTab.incognito, url = url) }
                    liveCallbacks.onResourceChecked = { entry -> recordResourceLog(activeTab.id, entry) }
                    liveCallbacks.onSubscribeList = { link ->
                        pendingSubscribe = link
                        openSheet(BrowserSheet.ADBLOCK)
                    }
                    liveCallbacks.onProbe = { probeDomMedia(activeTab.id) }
                    liveCallbacks.onLinkLongPress = { target ->
                        linkMenuTarget = target
                        openSheet(BrowserSheet.LINK_OPTIONS)
                    }

                    androidx.compose.runtime.key(activeTab.id) {
                        AndroidView(
                            modifier = Modifier.fillMaxSize(),
                            factory = { ctx ->
                                getOrCreateWebView(
                                    context = ctx,
                                    cache = webViews,
                                    tab = activeTab,
                                    backgroundColor = pageBg.toArgb(),
                                    callbacks = liveCallbacks
                                )
                            },
                            update = { target ->
                                if (shouldReloadForUserAgent(target.settings.userAgentString, activeTab.desktopMode)) {
                                    target.settings.userAgentString = if (activeTab.desktopMode) DESKTOP_USER_AGENT else null
                                    if (activeTab.url.isNotBlank()) target.reload()
                                }
                            },
                            onRelease = { view ->
                                (view.parent as? ViewGroup)?.removeView(view)
                            }
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                ) {
                if (activeTab.detectedMedia.isNotEmpty() && !editingUrl && !findVisible) {
                    Surface(
                        onClick = {
                            probeDomMedia(activeTab.id)
                            selectedMediaUrls = setOf(activeTab.detectedMedia.first().url)
                            openSheet(BrowserSheet.MEDIA)
                        },
                        modifier = Modifier
                            .align(Alignment.End)
                            .padding(end = 14.dp, bottom = 6.dp),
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

            if (findVisible) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    shape = CircleShape,
                    color = dockTint,
                    border = BorderStroke(0.85.dp, dividerColor),
                    shadowElevation = if (liquidGlass) 8.dp else 2.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Rounded.Search, null, tint = mutedInk, modifier = Modifier.size(16.dp))
                        DownlyPlainTextField(
                            value = findQuery,
                            onValueChange = {
                                findQuery = it
                                if (it.isBlank()) webViews[activeTab.id]?.clearMatches()
                                else webViews[activeTab.id]?.findAllAsync(it)
                            },
                            placeholder = "Find on page",
                            textStyle = TextStyle(color = ink, fontSize = 13.sp),
                            placeholderColor = mutedInk,
                            cursorColor = accent,
                            modifier = Modifier.weight(1f)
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

            val floatingPillShape = RoundedCornerShape(30.dp)
            val floatingPillBaseColor = when {
                !liquidGlass && incognito -> Color(0xFF1F2329)
                !liquidGlass -> MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.96f)
                incognito -> Color(0xFF1A1E24).copy(alpha = 0.88f)
                isDark -> Color(0xFF16191F).copy(alpha = 0.86f)
                else -> Color.White.copy(alpha = 0.88f)
            }
            val floatingPillSheen = if (sheetDark) {
                Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.14f),
                        Color.White.copy(alpha = 0.02f),
                        Color.White.copy(alpha = 0.06f)
                    )
                )
            } else {
                Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.42f),
                        Color.White.copy(alpha = 0.06f),
                        Color.White.copy(alpha = 0.18f)
                    )
                )
            }
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                shape = floatingPillShape,
                color = floatingPillBaseColor,
                border = rememberGlassBarBorderStroke(),
                shadowElevation = if (liquidGlass) 12.dp else 4.dp
            ) {
                Column(
                    modifier = Modifier
                        .let { mod -> if (liquidGlass) mod.background(floatingPillSheen) else mod }
                        .padding(horizontal = 8.dp, vertical = 8.dp),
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
                        val leadingIcon = when {
                            incognito -> Icons.Rounded.VisibilityOff
                            activeTab.url.isBlank() -> Icons.Rounded.Search
                            activeTab.url.startsWith("https://", ignoreCase = true) -> Icons.Rounded.Lock
                            else -> Icons.Rounded.LockOpen
                        }
                        val leadingTint = when {
                            incognito -> ink
                            activeTab.url.isBlank() -> mutedInk
                            activeTab.url.startsWith("https://", ignoreCase = true) -> accent
                            else -> Color(0xFFF59E0B)
                        }
                        Icon(
                            leadingIcon,
                            contentDescription = null,
                            tint = leadingTint,
                            modifier = Modifier.size(16.dp)
                        )
                        if (editingUrl) {
                            DownlyPlainTextField(
                                value = urlInput,
                                onValueChange = { urlInput = it },
                                placeholder = "Search or enter link",
                                textStyle = TextStyle(color = ink, fontSize = 13.sp),
                                placeholderColor = mutedInk,
                                cursorColor = accent,
                                imeAction = ImeAction.Go,
                                onImeAction = { navigate(activeTab.id, urlInput) },
                                modifier = Modifier.weight(1f)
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
                                    .clickable { openSheet(BrowserSheet.MENU) }
                                    .padding(horizontal = 4.dp, vertical = 2.dp)
                            ) {
                                Icon(
                                    if (adBlockEnabled && !hostAllowlisted) Icons.Rounded.GppGood else Icons.Rounded.GppBad,
                                    contentDescription = "AdBlock",
                                    tint = if (adBlockEnabled && !hostAllowlisted) accent else mutedInk,
                                    modifier = Modifier.size(16.dp)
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
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceAround,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = ::handleBack,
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
                        val canReload = activeTab.url.isNotBlank()
                        IconButton(
                            onClick = {
                                val wv = webViews[activeTab.id]
                                if (activeTab.loading) wv?.stopLoading() else wv?.reload()
                            },
                            enabled = canReload,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                if (activeTab.loading) Icons.Rounded.Close else Icons.Rounded.Refresh,
                                if (activeTab.loading) "Stop" else "Reload",
                                tint = ink.copy(alpha = if (canReload) 1f else 0.35f),
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        IconButton(
                            onClick = ::goHome,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(Icons.Rounded.Home, "Browser home", tint = ink, modifier = Modifier.size(19.dp))
                        }
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .clickable { openSheet(BrowserSheet.TABS) },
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
                            onClick = { openSheet(BrowserSheet.MENU) },
                            modifier = Modifier
                                .size(36.dp)
                                .systemGestureExclusion()
                                .then(dragModifier)
                                .semantics {}
                        ) {
                            Icon(Icons.Rounded.MoreVert, "Browser menu", tint = ink, modifier = Modifier.size(19.dp))
                        }
                    }
                }
            }
                }
            }
        }

        if (drawerProgress.value <= 0.001f) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(bottom = 112.dp)
                    .width(24.dp)
                    .height(140.dp)
                    .systemGestureExclusion()
                    .then(dragModifier)
            )
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 56.dp, bottom = 252.dp)
                    .width(20.dp)
                    .fillMaxHeight()
                    .then(dragModifier)
            )
        }

        if (drawerProgress.value > 0.001f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.50f * drawerProgress.value))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = ::closeDrawer
                    )
            )
            CompositionLocalProvider(LocalGlassDarkTheme provides sheetDark) {
                EdgeBookmarksDrawer(
                widthDp = drawerWidthDp,
                offsetPx = ((1f - drawerProgress.value) * drawerWidthPx).roundToInt(),
                liquidGlass = liquidGlass,
                backdropSnapshot = backdropSnapshot,
                surfaceColor = drawerSurface,
                fallbackColor = drawerFallback,
                ink = ink,
                mutedInk = mutedInk,
                accent = accent,
                accentFg = accentFg,
                pillBg = pillBg,
                dividerColor = dividerColor,
                tab = drawerTab,
                bookmarks = bookmarks,
                folders = folders,
                history = history,
                activeFolderId = drawerFolderId,
                onOpenFolder = { drawerFolderId = it },
                searchOpen = drawerSearchOpen,
                onToggleSearch = {
                    drawerSearchOpen = !drawerSearchOpen
                    if (!drawerSearchOpen) drawerSearch = ""
                },
                searchQuery = drawerSearch,
                onSearchQueryChange = { drawerSearch = it },
                sortAsc = drawerSortAsc,
                onToggleSort = { drawerSortAsc = !drawerSortAsc },
                addingFolder = addingFolder,
                newFolderName = newFolderName,
                onToggleAddFolder = {
                    addingFolder = !addingFolder
                    renamingFolder = null
                    newFolderName = ""
                },
                onNewFolderNameChange = { newFolderName = it },
                onConfirmAddFolder = {
                    val updated = BrowserStore.addFolder(folders, newFolderName)
                    if (updated !== folders) {
                        folders = updated
                        BrowserStore.writeFolders(context, updated)
                    }
                    addingFolder = false
                    newFolderName = ""
                },
                renamingFolder = renamingFolder,
                renameFolderName = renameFolderName,
                onStartRenameFolder = { folder ->
                    renamingFolder = folder
                    renameFolderName = folder.name
                    addingFolder = false
                },
                onRenameFolderNameChange = { renameFolderName = it },
                onConfirmRenameFolder = {
                    val target = renamingFolder ?: return@EdgeBookmarksDrawer
                    val updated = BrowserStore.renameFolder(folders, target.id, renameFolderName)
                    folders = updated
                    BrowserStore.writeFolders(context, updated)
                    renamingFolder = null
                    renameFolderName = ""
                },
                onCancelRenameFolder = { renamingFolder = null },
                onDeleteFolder = { folderId ->
                    val (nextFolders, nextBookmarks) = BrowserStore.deleteFolderAndUnfile(folders, bookmarks, folderId)
                    folders = nextFolders
                    bookmarks = nextBookmarks
                    BrowserStore.writeFolders(context, nextFolders)
                    BrowserStore.writeBookmarks(context, nextBookmarks)
                    if (drawerFolderId == folderId) drawerFolderId = null
                },
                onMoveBookmark = { bookmarkId, folderId ->
                    val next = BrowserStore.moveBookmarkToFolder(bookmarks, bookmarkId, folderId)
                    bookmarks = next
                    BrowserStore.writeBookmarks(context, next)
                },
                onDeleteBookmark = { id ->
                    bookmarks = bookmarks.filterNot { it.id == id }
                    BrowserStore.writeBookmarks(context, bookmarks)
                },
                onDeleteHistory = { id ->
                    history = history.filterNot { it.id == id }
                    BrowserStore.writeHistory(context, history)
                },
                onClearHistory = {
                    history = emptyList()
                    BrowserStore.clearHistory(context)
                },
                onOpenUrl = { url ->
                    closeDrawer()
                    navigate(activeTab.id, url)
                },
                dragModifier = dragModifier,
                modifier = Modifier.align(Alignment.CenterEnd)
                )
            }
        }
    }

    if (bookmarkDialogOpen && activeTab.url.isNotBlank()) {
        CompositionLocalProvider(LocalGlassDarkTheme provides sheetDark) {
            MaterialTheme(colorScheme = sheetScheme) {
                CompositionLocalProvider(LocalContentColor provides sheetScheme.onSurface) {
                    BookmarkEditorDialog(
                        url = activeTab.url,
                        host = currentHost,
                        initialTitle = existingBookmark?.title ?: activeTab.title.ifBlank { activeTab.url },
                        initialFolderId = existingBookmark?.folderId,
                        isEditing = existingBookmark != null,
                        folders = folders,
                        incognito = incognito,
                        liquidGlass = liquidGlass,
                        backdropSnapshot = backdropSnapshot,
                        onCreateFolder = { name ->
                            val clean = name.trim()
                            if (clean.isBlank()) return@BookmarkEditorDialog null
                            val nextFolders = BrowserStore.addFolder(folders, clean)
                            if (nextFolders !== folders) {
                                folders = nextFolders
                                BrowserStore.writeFolders(context, nextFolders)
                            }
                            nextFolders.firstOrNull { it.name.equals(clean, ignoreCase = true) }?.id
                        },
                        onSave = { title, folderId ->
                            val cleanTitle = title.trim().ifBlank { activeTab.url }
                            val next = if (existingBookmark != null) {
                                bookmarks.map {
                                    if (it.id == existingBookmark.id) it.copy(title = cleanTitle, folderId = folderId) else it
                                }
                            } else {
                                listOf(BrowserBookmark(title = cleanTitle, url = activeTab.url, folderId = folderId)) + bookmarks
                            }
                            bookmarks = next
                            BrowserStore.writeBookmarks(context, next)
                            val folderName = folderId?.let { id -> folders.firstOrNull { it.id == id }?.name }
                            Toast.makeText(
                                context,
                                if (folderName != null) "Saved in \"$folderName\"" else "Saved outside on Bookmarks sheet",
                                Toast.LENGTH_SHORT
                            ).show()
                            closeBookmarkDialog()
                        },
                        onRemove = {
                            val next = bookmarks.filterNot { it.url == activeTab.url }
                            bookmarks = next
                            BrowserStore.writeBookmarks(context, next)
                            Toast.makeText(context, "Bookmark removed", Toast.LENGTH_SHORT).show()
                            closeBookmarkDialog()
                        },
                        onDismiss = ::closeBookmarkDialog
                    )
                }
            }
        }
    }
    }

    if (activeSheet != BrowserSheet.NONE) {
        DownlyGlassBottomSheetOverlay(
            onDismissRequest = ::closeSheet,
            containerColor = if (incognito && !isDark) Color(0xFF181B21) else MaterialTheme.colorScheme.surface,
            useBackdropBlur = activeTab.url.isBlank(),
            backdropSnapshot = backdropSnapshot,
            darkTheme = sheetDark,
            frostedTint = when {
                incognito -> Color(0xFF14171D).copy(alpha = 0.62f)
                isDark -> Color(0xFF14171D).copy(alpha = 0.58f)
                else -> Color.White.copy(alpha = 0.56f)
            },
            glassTint = when {
                incognito -> Color(0xFF14171D).copy(alpha = 0.48f)
                isDark -> Color(0xFF14171D).copy(alpha = 0.46f)
                else -> Color.White.copy(alpha = 0.42f)
            }
        ) {
            CompositionLocalProvider(LocalGlassDarkTheme provides sheetDark) {
                MaterialTheme(colorScheme = sheetScheme) {
                    CompositionLocalProvider(LocalContentColor provides sheetScheme.onSurface) {
                        when (activeSheet) {
                BrowserSheet.MEDIA -> MediaGrabSheetContent(
                    media = activeTab.detectedMedia,
                    selectedUrls = selectedMediaUrls,
                    onToggle = { url ->
                        selectedMediaUrls = if (url in selectedMediaUrls) selectedMediaUrls - url else selectedMediaUrls + url
                    },
                    onFetchSingle = { url ->
                        closeSheet()
                        onFetchInHome(url)
                    },
                    onQueueSelected = { items ->
                        closeSheet()
                        onQueueMedia(items)
                    },
                    onClose = ::closeSheet
                )
                BrowserSheet.TABS -> TabsSheetContent(
                    tabs = tabs,
                    activeTabId = activeTab.id,
                    onSelect = { id ->
                        session.activeTabId = id
                        closeSheet()
                    },
                    onCloseTab = ::closeTab,
                    onCloseAllTabs = ::closeAllTabs,
                    onNewTab = { openNewTab(isIncognito = false) },
                    onNewIncognito = { openNewTab(isIncognito = true) },
                    onClose = ::closeSheet
                )
                BrowserSheet.MENU -> BrowserMenuSheetContent(
                    activeTab = activeTab,
                    adBlockEnabled = adBlockEnabled,
                    host = currentHost,
                    hostAllowlisted = hostAllowlisted,
                    bookmarkCount = bookmarks.size,
                    isBookmarked = existingBookmark != null,
                    onOpenBookmarkDialog = ::openBookmarkDialog,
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
                    onOpenAdBlockFilters = { openSheet(BrowserSheet.ADBLOCK) },
                    activeFilterCount = filterLists.count { it.enabled },
                    activeRuleCount = activeRuleCount,
                    onToggleDesktop = { enabled ->
                        updateTab(activeTab.id) { copy(desktopMode = enabled) }
                        webViews[activeTab.id]?.apply {
                            settings.userAgentString = if (enabled) DESKTOP_USER_AGENT else null
                            if (activeTab.url.isNotBlank()) reload()
                        }
                        closeSheet()
                    },
                    onFindInPage = {
                        closeSheet()
                        findVisible = true
                    },
                    onOpenBookmarks = { openDrawer(EdgeDrawerTab.BOOKMARKS) },
                    onOpenHistory = { openDrawer(EdgeDrawerTab.HISTORY) },
                    onHome = {
                        closeSheet()
                        onBackToHome()
                    },
                    onCopyUrl = {
                        copyToClipboard("URL", activeTab.url, "Link copied")
                        closeSheet()
                    },
                    onShareUrl = {
                        if (activeTab.url.isNotBlank()) {
                            try {
                                context.startActivity(
                                    Intent.createChooser(
                                        Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, activeTab.url),
                                        "Share link"
                                    )
                                )
                            } catch (_: Exception) {
                            }
                        }
                        closeSheet()
                    },
                    onOpenExternal = {
                        if (activeTab.url.isNotBlank()) {
                            try {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(activeTab.url)))
                            } catch (_: Exception) {
                            }
                        }
                        closeSheet()
                    },
                    onExitCloseAll = {
                        closeAllTabs()
                        onBackToHome()
                    },
                    onClearData = {
                        history = emptyList()
                        BrowserStore.clearHistory(context)
                        clearIncognitoData()
                        webViews.values.forEach { it.clearCache(true) }
                        Toast.makeText(context, "Browsing data cleared", Toast.LENGTH_SHORT).show()
                        closeSheet()
                    },
                    onClose = ::closeSheet
                )
                BrowserSheet.LINK_OPTIONS -> linkMenuTarget?.let { target ->
                    LinkOptionsSheetContent(
                        target = target,
                        incognito = activeTab.incognito,
                        onOpenNewTab = { openNewTab(isIncognito = activeTab.incognito, url = target.url) },
                        onOpenIncognito = { openNewTab(isIncognito = true, url = target.url) },
                        onCopyLink = {
                            copyToClipboard("URL", target.url, "Link copied")
                            closeSheet()
                        },
                        onCopyText = {
                            copyToClipboard("Text", target.text, "Text copied")
                            closeSheet()
                        },
                        onDownload = {
                            closeSheet()
                            onFetchInHome(target.url)
                        },
                        onShare = {
                            try {
                                context.startActivity(
                                    Intent.createChooser(
                                        Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, target.url),
                                        "Share link"
                                    )
                                )
                            } catch (_: Exception) {
                            }
                            closeSheet()
                        },
                        onClose = ::closeSheet
                    )
                }
                BrowserSheet.ADBLOCK -> AdBlockSheetContent(
                    filterLists = filterLists,
                    manualFilters = manualFilters,
                    resourceLog = resourceLogs[activeTab.id].orEmpty(),
                    activeRuleCount = activeRuleCount,
                    updatingLists = updatingFilterLists,
                    pendingSubscribe = pendingSubscribe,
                    onConsumePendingSubscribe = { pendingSubscribe = null },
                    onToggleList = { id, enabled ->
                        val next = filterLists.map { if (it.id == id) it.copy(enabled = enabled) else it }
                        filterLists = next
                        BrowserStore.writeFilterLists(context, next)
                        rebuildFiltersAsync(reloadActive = true)
                    },
                    onDeleteList = { id ->
                        val next = filterLists.filterNot { it.id == id }
                        filterLists = next
                        BrowserStore.writeFilterLists(context, next)
                        BrowserStore.filterListFile(context, id).delete()
                        rebuildFiltersAsync(reloadActive = true)
                    },
                    onAddList = ::addFilterList,
                    onUpdateAll = ::updateAllFilterLists,
                    onSaveManualFilters = { raw ->
                        manualFilters = raw
                        BrowserStore.writeManualFilters(context, raw)
                        rebuildFiltersAsync(reloadActive = true)
                        Toast.makeText(context, "Manual rules saved", Toast.LENGTH_SHORT).show()
                    },
                    onClearLog = { resourceLogs[activeTab.id] = emptyList() },
                    onClose = ::closeSheet
                )
                BrowserSheet.NONE -> {}
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BrowserNewTabContent(
    incognito: Boolean,
    adBlockEnabled: Boolean,
    blockedCount: Int,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onSubmitSearch: () -> Unit,
    ink: Color,
    mutedInk: Color,
    accent: Color,
    accentFg: Color,
    pillBg: Color,
    dividerColor: Color,
    onBackToHome: () -> Unit
) {
    val googleWordmark = remember {
        buildAnnotatedString {
            withStyle(SpanStyle(color = Color(0xFF4285F4))) { append("G") }
            withStyle(SpanStyle(color = Color(0xFFEA4335))) { append("o") }
            withStyle(SpanStyle(color = Color(0xFFFBBC05))) { append("o") }
            withStyle(SpanStyle(color = Color(0xFF4285F4))) { append("g") }
            withStyle(SpanStyle(color = Color(0xFF34A853))) { append("l") }
            withStyle(SpanStyle(color = Color(0xFFEA4335))) { append("e") }
        }
    }
    Box(modifier = Modifier.fillMaxSize()) {
        Text(
            "Home",
            color = accent,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 12.dp, end = 14.dp)
                .clip(CircleShape)
                .clickable(onClick = onBackToHome)
                .padding(horizontal = 12.dp, vertical = 6.dp)
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 40.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            if (incognito) {
                Box(
                    modifier = Modifier
                        .size(50.dp)
                        .clip(CircleShape)
                        .background(pillBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.VisibilityOff, null, tint = ink, modifier = Modifier.size(24.dp))
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    "Private search",
                    color = ink,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "History and cookies clear when you close this tab.",
                    color = mutedInk,
                    style = MaterialTheme.typography.bodySmall,
                    textAlign = TextAlign.Center
                )
            } else {
                Text(
                    googleWordmark,
                    fontSize = 42.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = (-0.8).sp
                )
            }
            Spacer(Modifier.height(24.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .clip(CircleShape)
                    .background(pillBg)
                    .border(0.85.dp, dividerColor, CircleShape)
                    .padding(start = 16.dp, end = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(Icons.Rounded.Search, null, tint = mutedInk, modifier = Modifier.size(19.dp))
                DownlyPlainTextField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChange,
                    placeholder = "Search Google or enter link",
                    textStyle = TextStyle(color = ink, fontSize = 14.sp),
                    placeholderColor = mutedInk,
                    cursorColor = accent,
                    imeAction = ImeAction.Search,
                    onImeAction = onSubmitSearch,
                    modifier = Modifier.weight(1f)
                )
                if (searchQuery.isNotBlank()) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(accent)
                            .clickable(onClick = onSubmitSearch),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = "Search Google",
                            tint = accentFg,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    if (adBlockEnabled) Icons.Rounded.GppGood else Icons.Rounded.GppBad,
                    contentDescription = null,
                    tint = if (adBlockEnabled) accent else mutedInk,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    buildString {
                        append(if (adBlockEnabled) "AdBlock on" else "AdBlock off")
                        if (adBlockEnabled && blockedCount > 0) append(" · $blockedCount blocked")
                        append(" · Media grabber ready")
                    },
                    color = mutedInk,
                    style = MaterialTheme.typography.labelSmall
                )
            }
        }
    }
}

@Composable
private fun EdgeBookmarksDrawer(
    widthDp: androidx.compose.ui.unit.Dp,
    offsetPx: Int,
    liquidGlass: Boolean,
    backdropSnapshot: FrostedBackdropSnapshot?,
    surfaceColor: Color,
    fallbackColor: Color,
    ink: Color,
    mutedInk: Color,
    accent: Color,
    accentFg: Color,
    pillBg: Color,
    dividerColor: Color,
    tab: EdgeDrawerTab,
    bookmarks: List<BrowserBookmark>,
    folders: List<BookmarkFolder>,
    history: List<BrowserHistoryEntry>,
    activeFolderId: String?,
    onOpenFolder: (String?) -> Unit,
    searchOpen: Boolean,
    onToggleSearch: () -> Unit,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    sortAsc: Boolean,
    onToggleSort: () -> Unit,
    addingFolder: Boolean,
    newFolderName: String,
    onToggleAddFolder: () -> Unit,
    onNewFolderNameChange: (String) -> Unit,
    onConfirmAddFolder: () -> Unit,
    renamingFolder: BookmarkFolder?,
    renameFolderName: String,
    onStartRenameFolder: (BookmarkFolder) -> Unit,
    onRenameFolderNameChange: (String) -> Unit,
    onConfirmRenameFolder: () -> Unit,
    onCancelRenameFolder: () -> Unit,
    onDeleteFolder: (String) -> Unit,
    onMoveBookmark: (String, String?) -> Unit,
    onDeleteBookmark: (String) -> Unit,
    onDeleteHistory: (String) -> Unit,
    onClearHistory: () -> Unit,
    onOpenUrl: (String) -> Unit,
    dragModifier: Modifier,
    modifier: Modifier = Modifier
) {
    val activeFolder = activeFolderId?.let { id -> folders.firstOrNull { it.id == id } }
    val q = searchQuery.trim()
    val filteredFolders = remember(folders, q, sortAsc) {
        folders.filter { q.isBlank() || it.name.contains(q, ignoreCase = true) }
            .let { list -> if (sortAsc) list.sortedBy { it.name.lowercase(Locale.ROOT) } else list }
    }
    val filteredBookmarks = remember(bookmarks, activeFolderId, q, sortAsc) {
        bookmarks.filter { bm ->
            val inScope = if (activeFolderId != null) bm.folderId == activeFolderId else bm.folderId == null
            inScope && (q.isBlank() || bm.title.contains(q, ignoreCase = true) || bm.url.contains(q, ignoreCase = true))
        }.let { list -> if (sortAsc) list.sortedBy { it.title.lowercase(Locale.ROOT) } else list }
    }
    val filteredHistory = remember(history, q) {
        history.filter { q.isBlank() || it.title.contains(q, ignoreCase = true) || it.url.contains(q, ignoreCase = true) }
    }

    val drawerShape = RoundedCornerShape(topStart = 24.dp, bottomStart = 24.dp)
    Box(
        modifier = modifier
            .offset { IntOffset(offsetPx, 0) }
            .width(widthDp)
            .fillMaxHeight()
            .then(dragModifier)
    ) {
        if (liquidGlass) {
            FrostedGlassSurface(
                snapshot = backdropSnapshot,
                shape = drawerShape,
                tint = surfaceColor,
                fallbackColor = fallbackColor,
                modifier = Modifier.matchParentSize()
            )
        } else {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .clip(drawerShape)
                    .background(fallbackColor, drawerShape)
                    .border(BorderStroke(0.85.dp, dividerColor), drawerShape)
            )
        }
        Column(modifier = Modifier.fillMaxSize().clip(drawerShape)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    if (tab == EdgeDrawerTab.BOOKMARKS) Icons.Rounded.StarBorder else Icons.Rounded.History,
                    contentDescription = null,
                    tint = ink,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    when {
                        tab == EdgeDrawerTab.HISTORY -> "History"
                        activeFolder != null -> activeFolder.name
                        else -> "Bookmarks"
                    },
                    color = ink,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onToggleSearch, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.Rounded.Search, "Search bookmarks", tint = if (searchOpen) accent else ink, modifier = Modifier.size(19.dp))
                }
                if (tab == EdgeDrawerTab.BOOKMARKS) {
                    IconButton(onClick = onToggleAddFolder, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.Rounded.CreateNewFolder, "New folder", tint = if (addingFolder) accent else ink, modifier = Modifier.size(19.dp))
                    }
                    IconButton(onClick = onToggleSort, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.Rounded.SortByAlpha, "Sort bookmarks", tint = if (sortAsc) accent else ink, modifier = Modifier.size(19.dp))
                    }
                } else if (history.isNotEmpty()) {
                    Text(
                        "Clear",
                        color = Color(0xFFEF4444),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable(onClick = onClearHistory)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
            HorizontalDivider(color = dividerColor)

            if (searchOpen) {
                DrawerInlineInput(
                    value = searchQuery,
                    onValueChange = onSearchQueryChange,
                    placeholder = if (tab == EdgeDrawerTab.BOOKMARKS) "Filter bookmarks" else "Filter history",
                    ink = ink,
                    mutedInk = mutedInk,
                    accent = accent,
                    pillBg = pillBg,
                    dividerColor = dividerColor,
                    actionLabel = if (searchQuery.isNotEmpty()) "Clear" else null,
                    actionFg = mutedInk,
                    actionBg = Color.Transparent,
                    onAction = { onSearchQueryChange("") }
                )
            }

            if (addingFolder && tab == EdgeDrawerTab.BOOKMARKS) {
                DrawerInlineInput(
                    value = newFolderName,
                    onValueChange = onNewFolderNameChange,
                    placeholder = "Folder name",
                    ink = ink,
                    mutedInk = mutedInk,
                    accent = accent,
                    pillBg = pillBg,
                    dividerColor = dividerColor,
                    actionLabel = "Add",
                    actionFg = accentFg,
                    actionBg = accent,
                    onAction = onConfirmAddFolder
                )
            }

            if (renamingFolder != null && tab == EdgeDrawerTab.BOOKMARKS) {
                DrawerInlineInput(
                    value = renameFolderName,
                    onValueChange = onRenameFolderNameChange,
                    placeholder = "Rename folder",
                    ink = ink,
                    mutedInk = mutedInk,
                    accent = accent,
                    pillBg = pillBg,
                    dividerColor = dividerColor,
                    actionLabel = "Save",
                    actionFg = accentFg,
                    actionBg = accent,
                    onAction = onConfirmRenameFolder,
                    onCancel = onCancelRenameFolder
                )
            }

            if (tab == EdgeDrawerTab.BOOKMARKS && activeFolder != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenFolder(null) }
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, null, tint = accent, modifier = Modifier.size(16.dp))
                    Text("All bookmarks", color = accent, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                }
                HorizontalDivider(color = dividerColor)
            }

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                if (tab == EdgeDrawerTab.BOOKMARKS) {
                    if (activeFolder == null && filteredFolders.isNotEmpty()) {
                        items(filteredFolders, key = { "folder-${it.id}" }) { folder ->
                            val count = bookmarks.count { it.folderId == folder.id }
                            var menuOpen by remember { mutableStateOf(false) }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenFolder(folder.id) }
                                    .padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(Icons.Rounded.Folder, null, tint = ink, modifier = Modifier.size(22.dp))
                                Text(
                                    folder.name,
                                    color = ink,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    count.toString(),
                                    color = mutedInk,
                                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum")
                                )
                                Box {
                                    IconButton(onClick = { menuOpen = true }, modifier = Modifier.size(28.dp)) {
                                        Icon(Icons.Rounded.MoreVert, "Folder options", tint = mutedInk, modifier = Modifier.size(17.dp))
                                    }
                                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                                        DropdownMenuItem(
                                            text = { Text("Rename") },
                                            leadingIcon = { Icon(Icons.Rounded.Edit, null, modifier = Modifier.size(18.dp)) },
                                            onClick = {
                                                menuOpen = false
                                                onStartRenameFolder(folder)
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text("Delete folder", color = Color(0xFFEF4444)) },
                                            leadingIcon = { Icon(Icons.Rounded.DeleteOutline, null, tint = Color(0xFFEF4444), modifier = Modifier.size(18.dp)) },
                                            onClick = {
                                                menuOpen = false
                                                onDeleteFolder(folder.id)
                                            }
                                        )
                                    }
                                }
                                Icon(Icons.Rounded.ChevronRight, null, tint = mutedInk, modifier = Modifier.size(18.dp))
                            }
                            HorizontalDivider(modifier = Modifier.padding(start = 48.dp), color = dividerColor)
                        }
                    }

                    if (filteredBookmarks.isEmpty() && (activeFolder != null || filteredFolders.isEmpty())) {
                        item {
                            Text(
                                if (activeFolder != null) "No bookmarks in this folder." else "No bookmarks yet.",
                                color = mutedInk,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 22.dp)
                            )
                        }
                    } else {
                        items(filteredBookmarks, key = { "bm-${it.id}" }) { bm ->
                            var menuOpen by remember { mutableStateOf(false) }
                            val tint = shortcutTintFor(bm.url, accent)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenUrl(bm.url) }
                                    .padding(start = 14.dp, end = 6.dp, top = 9.dp, bottom = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                val faviconUrl = remember(bm.url) { BrowserMediaSniffer.faviconUrlFor(bm.url) }
                                var iconLoaded by remember(faviconUrl) { mutableStateOf(false) }
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(if (iconLoaded) Color.White.copy(alpha = 0.92f) else tint.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (!iconLoaded) {
                                        Text(
                                            bm.title.take(1).uppercase(Locale.ROOT),
                                            color = tint,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    if (faviconUrl != null) {
                                        AsyncImage(
                                            model = faviconUrl,
                                            contentDescription = null,
                                            contentScale = ContentScale.Crop,
                                            onSuccess = { iconLoaded = true },
                                            onError = { iconLoaded = false },
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(if (iconLoaded) 3.dp else 0.dp)
                                                .clip(CircleShape)
                                        )
                                    }
                                }
                                Text(
                                    bm.title,
                                    color = ink,
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Box {
                                    IconButton(onClick = { menuOpen = true }, modifier = Modifier.size(28.dp)) {
                                        Icon(Icons.Rounded.MoreVert, "Bookmark options", tint = mutedInk, modifier = Modifier.size(17.dp))
                                    }
                                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                                        if (bm.folderId != null) {
                                            DropdownMenuItem(
                                                text = { Text("Move to root") },
                                                leadingIcon = { Icon(Icons.AutoMirrored.Rounded.DriveFileMove, null, modifier = Modifier.size(18.dp)) },
                                                onClick = {
                                                    menuOpen = false
                                                    onMoveBookmark(bm.id, null)
                                                }
                                            )
                                        }
                                        folders.filter { it.id != bm.folderId }.forEach { folder ->
                                            DropdownMenuItem(
                                                text = { Text("Move to ${folder.name}") },
                                                leadingIcon = { Icon(Icons.Rounded.Folder, null, modifier = Modifier.size(18.dp)) },
                                                onClick = {
                                                    menuOpen = false
                                                    onMoveBookmark(bm.id, folder.id)
                                                }
                                            )
                                        }
                                        DropdownMenuItem(
                                            text = { Text("Delete", color = Color(0xFFEF4444)) },
                                            leadingIcon = { Icon(Icons.Rounded.DeleteOutline, null, tint = Color(0xFFEF4444), modifier = Modifier.size(18.dp)) },
                                            onClick = {
                                                menuOpen = false
                                                onDeleteBookmark(bm.id)
                                            }
                                        )
                                    }
                                }
                            }
                            HorizontalDivider(modifier = Modifier.padding(start = 56.dp), color = dividerColor)
                        }
                    }
                } else {
                    if (filteredHistory.isEmpty()) {
                        item {
                            Text(
                                "No browsing history.",
                                color = mutedInk,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 22.dp)
                            )
                        }
                    } else {
                        items(filteredHistory, key = { "hist-${it.id}" }) { entry ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenUrl(entry.url) }
                                    .padding(start = 14.dp, end = 6.dp, top = 9.dp, bottom = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(Icons.Rounded.History, null, tint = mutedInk, modifier = Modifier.size(18.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(entry.title, color = ink, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(entry.url, color = mutedInk, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                IconButton(onClick = { onDeleteHistory(entry.id) }, modifier = Modifier.size(28.dp)) {
                                    Icon(Icons.Rounded.Close, "Remove", tint = mutedInk, modifier = Modifier.size(16.dp))
                                }
                            }
                            HorizontalDivider(modifier = Modifier.padding(start = 44.dp), color = dividerColor)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DrawerInlineInput(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    ink: Color,
    mutedInk: Color,
    accent: Color,
    pillBg: Color,
    dividerColor: Color,
    actionLabel: String?,
    actionFg: Color,
    actionBg: Color,
    onAction: () -> Unit,
    onCancel: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        DownlyPlainTextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = placeholder,
            textStyle = TextStyle(color = ink, fontSize = 13.sp),
            placeholderColor = mutedInk,
            cursorColor = accent,
            imeAction = ImeAction.Done,
            onImeAction = onAction,
            modifier = Modifier
                .weight(1f)
                .clip(CircleShape)
                .background(pillBg)
                .border(0.75.dp, dividerColor, CircleShape)
                .padding(horizontal = 12.dp, vertical = 8.dp)
        )
        if (onCancel != null) {
            IconButton(onClick = onCancel, modifier = Modifier.size(30.dp)) {
                Icon(Icons.Rounded.Close, "Cancel", tint = mutedInk, modifier = Modifier.size(17.dp))
            }
        }
        if (actionLabel != null) {
            Text(
                actionLabel,
                color = actionFg,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(actionBg)
                    .clickable(onClick = onAction)
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            )
        }
    }
    HorizontalDivider(color = dividerColor)
}

@Composable
private fun DownlyPlainTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    textStyle: TextStyle,
    placeholderColor: Color,
    cursorColor: Color,
    modifier: Modifier = Modifier,
    imeAction: ImeAction = ImeAction.Default,
    onImeAction: (() -> Unit)? = null
) {
    val state = rememberTextFieldState(initialText = value)
    val latestValue by rememberUpdatedState(value)
    val latestOnChange by rememberUpdatedState(onValueChange)
    val latestOnIme by rememberUpdatedState(onImeAction)
    LaunchedEffect(value) {
        if (value != state.text.toString()) state.setTextAndPlaceCursorAtEnd(value)
    }
    LaunchedEffect(state) {
        snapshotFlow { state.text.toString() }.collect { current ->
            if (current != latestValue) latestOnChange(current)
        }
    }
    BasicTextField(
        state = state,
        lineLimits = TextFieldLineLimits.SingleLine,
        textStyle = textStyle,
        cursorBrush = SolidColor(cursorColor),
        keyboardOptions = KeyboardOptions(imeAction = imeAction),
        onKeyboardAction = { latestOnIme?.invoke() },
        modifier = modifier,
        decorator = { inner ->
            if (state.text.isEmpty()) {
                Text(placeholder, color = placeholderColor, fontSize = textStyle.fontSize)
            }
            inner()
        }
    )
}

@Composable
internal fun browserSheetInnerBorder(divider: Color): BorderStroke =
    if (LocalLiquidGlassEnabled.current) rememberGlassBarBorderStroke()
    else BorderStroke(0.75.dp, divider)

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
    val divider = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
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
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = rememberGlassInnerContainerColor(),
            border = browserSheetInnerBorder(divider)
        ) {
            LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 290.dp)) {
                items(media, key = { it.url }) { item ->
                    val checked = item.url in selectedUrls
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onToggle(item.url) }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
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
                        HorizontalDivider(modifier = Modifier.padding(start = 42.dp), color = divider)
                    }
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
private fun TabsSheetContent(
    tabs: List<BrowserTab>,
    activeTabId: String,
    onSelect: (String) -> Unit,
    onCloseTab: (String) -> Unit,
    onCloseAllTabs: () -> Unit,
    onNewTab: () -> Unit,
    onNewIncognito: () -> Unit,
    onClose: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Tabs (${tabs.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (tabs.size > 1 || tabs.any { it.url.isNotBlank() }) {
                    Text(
                        "Close all",
                        color = Color(0xFFEF4444),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable(onClick = onCloseAllTabs)
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
                IconButton(onClick = onClose, modifier = Modifier.size(34.dp)) { Icon(Icons.Rounded.Close, "Close") }
            }
        }
        LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 260.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(tabs, key = { it.id }) { tab ->
                val selected = tab.id == activeTabId
                val liquidGlass = LocalLiquidGlassEnabled.current
                Surface(
                    onClick = { onSelect(tab.id) },
                    shape = RoundedCornerShape(16.dp),
                    color = if (tab.incognito) {
                        Color(0xFF1F2329).copy(alpha = if (liquidGlass) 0.78f else 1f)
                    } else {
                        rememberGlassInnerContainerColor()
                    },
                    border = rememberGlassCardBorderStroke(selected = selected)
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
    isBookmarked: Boolean,
    onOpenBookmarkDialog: () -> Unit,
    onNewIncognito: () -> Unit,
    onToggleAdBlock: (Boolean) -> Unit,
    onToggleHostAllow: (String) -> Unit,
    onOpenAdBlockFilters: () -> Unit,
    activeFilterCount: Int,
    activeRuleCount: Int,
    onToggleDesktop: (Boolean) -> Unit,
    onFindInPage: () -> Unit,
    onOpenBookmarks: () -> Unit,
    onOpenHistory: () -> Unit,
    onHome: () -> Unit,
    onCopyUrl: () -> Unit,
    onShareUrl: () -> Unit,
    onOpenExternal: () -> Unit,
    onExitCloseAll: () -> Unit,
    onClearData: () -> Unit,
    onClose: () -> Unit
) {
    val divider = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Browser menu", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            IconButton(onClick = onClose, modifier = Modifier.size(34.dp)) { Icon(Icons.Rounded.Close, "Close") }
        }
        MenuToggleItem(
            icon = if (adBlockEnabled) Icons.Rounded.GppGood else Icons.Rounded.GppBad,
            label = "AdBlock",
            subtitle = "${activeTab.blockedCount} blocked on this tab",
            checked = adBlockEnabled,
            onCheckedChange = onToggleAdBlock
        )
        if (host != null && adBlockEnabled) {
            MenuActionItem(
                icon = if (hostAllowlisted) Icons.Rounded.PlayCircleOutline else Icons.Rounded.PauseCircleOutline,
                label = if (hostAllowlisted) "Resume AdBlock on $host" else "Pause AdBlock on $host",
                onClick = { onToggleHostAllow(host) }
            )
        }
        MenuActionItem(
            icon = Icons.Rounded.GppGood,
            label = if (activeRuleCount > 0) "Manage filters ($activeFilterCount lists · $activeRuleCount)" else "Manage filters & lists",
            onClick = onOpenAdBlockFilters
        )
        MenuToggleItem(Icons.Rounded.DesktopWindows, "Desktop site", null, activeTab.desktopMode, onToggleDesktop)
        HorizontalDivider(color = divider)
        MenuActionItem(Icons.Rounded.VisibilityOff, "New incognito tab", onClick = onNewIncognito)
        if (activeTab.url.isNotBlank()) {
            MenuActionItem(
                icon = if (isBookmarked) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                label = if (isBookmarked) "Edit bookmark" else "Add bookmark",
                tint = if (isBookmarked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                onClick = onOpenBookmarkDialog
            )
        }
        MenuActionItem(Icons.Rounded.Bookmarks, "Bookmarks ($bookmarkCount)", onClick = onOpenBookmarks)
        MenuActionItem(Icons.Rounded.History, "Browsing history", onClick = onOpenHistory)
        if (activeTab.url.isNotBlank()) {
            MenuActionItem(Icons.Rounded.FindInPage, "Find in page", onClick = onFindInPage)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                shape = RoundedCornerShape(16.dp),
                color = rememberGlassInnerContainerColor(),
                border = browserSheetInnerBorder(divider)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    MenuQuickIcon(Icons.Rounded.ContentCopy, "Copy", onCopyUrl)
                    MenuQuickIcon(Icons.Rounded.Share, "Share", onShareUrl)
                    MenuQuickIcon(Icons.AutoMirrored.Rounded.OpenInNew, "Open", onOpenExternal)
                    MenuQuickIcon(Icons.Rounded.Home, "Home", onHome)
                }
            }
        }
        HorizontalDivider(color = divider)
        MenuActionItem(Icons.Rounded.Close, "Exit & close all tabs", tint = Color(0xFFEF4444), onClick = onExitCloseAll)
        MenuActionItem(Icons.Rounded.DeleteOutline, "Clear browsing data", tint = Color(0xFFEF4444), onClick = onClearData)
    }
}

@Composable
private fun LinkOptionsSheetContent(
    target: BrowserLinkTarget,
    incognito: Boolean,
    onOpenNewTab: () -> Unit,
    onOpenIncognito: () -> Unit,
    onCopyLink: () -> Unit,
    onCopyText: () -> Unit,
    onDownload: () -> Unit,
    onShare: () -> Unit,
    onClose: () -> Unit
) {
    val divider = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
    val heading = target.text.ifBlank { BrowserAdBlocker.extractHost(target.url) ?: "Link options" }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    Icons.Rounded.Link,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        heading,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        target.url,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            IconButton(onClick = onClose, modifier = Modifier.size(34.dp)) {
                Icon(Icons.Rounded.Close, "Close")
            }
        }
        HorizontalDivider(color = divider)
        MenuActionItem(Icons.Rounded.Add, "Open in new tab", onClick = onOpenNewTab)
        if (!incognito) {
            MenuActionItem(Icons.Rounded.VisibilityOff, "Open in incognito tab", onClick = onOpenIncognito)
        }
        MenuActionItem(Icons.Rounded.ContentCopy, "Copy link address", onClick = onCopyLink)
        if (target.text.isNotBlank()) {
            MenuActionItem(Icons.Rounded.ContentCopy, "Copy link text", onClick = onCopyText)
        }
        MenuActionItem(Icons.Rounded.Download, "Download with Downly", onClick = onDownload)
        MenuActionItem(Icons.Rounded.Share, "Share link", onClick = onShare)
    }
}

@Composable
private fun BookmarkEditorDialog(
    url: String,
    host: String?,
    initialTitle: String,
    initialFolderId: String?,
    isEditing: Boolean,
    folders: List<BookmarkFolder>,
    incognito: Boolean,
    liquidGlass: Boolean,
    backdropSnapshot: FrostedBackdropSnapshot?,
    onCreateFolder: (String) -> String?,
    onSave: (title: String, folderId: String?) -> Unit,
    onRemove: () -> Unit,
    onDismiss: () -> Unit
) {
    val isDark = LocalGlassDarkTheme.current ?: isSystemInDarkTheme()
    var title by remember(url, initialTitle) { mutableStateOf(initialTitle) }
    var selectedFolderId by remember(url, initialFolderId) { mutableStateOf(initialFolderId) }
    var dropdownExpanded by remember { mutableStateOf(false) }
    var creatingFolder by remember { mutableStateOf(false) }
    var newFolderDraft by remember { mutableStateOf("") }
    val progress = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        progress.animateTo(
            targetValue = 1f,
            animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 440f)
        )
    }

    val divider = MaterialTheme.colorScheme.onSurface.copy(alpha = if (isDark) 0.12f else 0.10f)
    val ink = MaterialTheme.colorScheme.onSurface
    val mutedInk = MaterialTheme.colorScheme.onSurfaceVariant
    val accent = if (incognito) Color(0xFFE5E7EB) else MaterialTheme.colorScheme.primary
    val accentFg = if (incognito) Color(0xFF111316) else MaterialTheme.colorScheme.onPrimary
    val accentSoft = accent.copy(alpha = if (isDark) 0.18f else 0.14f)
    val innerBg = rememberGlassInnerContainerColor()
    val innerBorder = browserSheetInnerBorder(divider)
    val modalShape = RoundedCornerShape(28.dp)
    val modalTint = when {
        incognito -> Color(0xFF14171D).copy(alpha = 0.68f)
        isDark -> Color(0xFF14171D).copy(alpha = 0.66f)
        else -> Color.White.copy(alpha = 0.64f)
    }
    val modalFallback = MaterialTheme.colorScheme.surfaceContainerHigh
    val selectedFolder = selectedFolderId?.let { id -> folders.firstOrNull { it.id == id } }

    fun submitNewFolder() {
        val createdId = onCreateFolder(newFolderDraft) ?: return
        selectedFolderId = createdId
        newFolderDraft = ""
        creatingFolder = false
        dropdownExpanded = false
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = (if (isDark) 0.50f else 0.28f) * progress.value))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
        )
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 20.dp)
                .fillMaxWidth()
                .widthIn(max = 420.dp)
                .graphicsLayer {
                    alpha = progress.value
                    val s = 0.94f + (0.06f * progress.value)
                    scaleX = s
                    scaleY = s
                }
                .clip(modalShape)
        ) {
            if (liquidGlass) {
                FrostedGlassSurface(
                    snapshot = backdropSnapshot,
                    shape = modalShape,
                    tint = modalTint,
                    fallbackColor = modalFallback,
                    modifier = Modifier.matchParentSize()
                )
            } else {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(modalFallback, modalShape)
                        .border(BorderStroke(0.85.dp, divider), modalShape)
                )
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .animateContentSize(spring(stiffness = Spring.StiffnessMediumLow))
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(accentSoft)
                            .border(0.85.dp, divider, RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            if (isEditing) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            if (isEditing) "Edit bookmark" else "Add bookmark",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = ink
                        )
                        Text(
                            host ?: url,
                            style = MaterialTheme.typography.labelSmall,
                            color = mutedInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Rounded.Close, "Close", tint = ink.copy(alpha = 0.72f), modifier = Modifier.size(18.dp))
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(innerBg)
                        .border(innerBorder, RoundedCornerShape(16.dp))
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        "Title",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = mutedInk
                    )
                    DownlyPlainTextField(
                        value = title,
                        onValueChange = { title = it },
                        placeholder = "Bookmark title",
                        textStyle = TextStyle(color = ink, fontSize = 13.sp, fontWeight = FontWeight.Medium),
                        placeholderColor = mutedInk,
                        cursorColor = accent,
                        imeAction = ImeAction.Done,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Folder (optional)",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = mutedInk
                        )
                        Text(
                            if (selectedFolder != null) "Inside folder" else "Outside",
                            style = MaterialTheme.typography.labelSmall,
                            color = mutedInk
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (dropdownExpanded) accentSoft else innerBg)
                            .border(
                                if (dropdownExpanded) BorderStroke(1.dp, accent) else innerBorder,
                                RoundedCornerShape(16.dp)
                            )
                            .clickable { dropdownExpanded = !dropdownExpanded }
                            .padding(horizontal = 12.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (selectedFolder != null) {
                            Icon(
                                Icons.Rounded.Folder,
                                contentDescription = null,
                                tint = if (dropdownExpanded) accent else ink.copy(alpha = 0.8f),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Text(
                            selectedFolder?.name ?: "No folder (outside on sheet)",
                            color = if (dropdownExpanded) accent else ink,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            if (dropdownExpanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                            contentDescription = null,
                            tint = if (dropdownExpanded) accent else mutedInk,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    if (dropdownExpanded) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = innerBg,
                            border = innerBorder
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                BookmarkFolderOptionRow(
                                    label = "No folder (outside on sheet)",
                                    selected = selectedFolderId == null,
                                    accent = accent,
                                    accentSoft = accentSoft,
                                    ink = ink,
                                    showFolderIcon = false,
                                    onClick = {
                                        selectedFolderId = null
                                        dropdownExpanded = false
                                    }
                                )
                                folders.forEach { folder ->
                                    HorizontalDivider(color = divider)
                                    BookmarkFolderOptionRow(
                                        label = folder.name,
                                        selected = selectedFolderId == folder.id,
                                        accent = accent,
                                        accentSoft = accentSoft,
                                        ink = ink,
                                        showFolderIcon = true,
                                        onClick = {
                                            selectedFolderId = folder.id
                                            dropdownExpanded = false
                                        }
                                    )
                                }
                                HorizontalDivider(color = divider)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { creatingFolder = !creatingFolder }
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "+ New folder",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = accent
                                    )
                                }
                            }
                        }
                    }
                }

                if (creatingFolder) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DownlyPlainTextField(
                            value = newFolderDraft,
                            onValueChange = { newFolderDraft = it },
                            placeholder = "Folder name",
                            textStyle = TextStyle(color = ink, fontSize = 13.sp),
                            placeholderColor = mutedInk,
                            cursorColor = accent,
                            imeAction = ImeAction.Done,
                            onImeAction = ::submitNewFolder,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(innerBg)
                                .border(innerBorder, RoundedCornerShape(14.dp))
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                        )
                        Surface(
                            onClick = ::submitNewFolder,
                            enabled = newFolderDraft.isNotBlank(),
                            shape = RoundedCornerShape(14.dp),
                            color = accent.copy(alpha = if (newFolderDraft.isNotBlank()) 1f else 0.45f)
                        ) {
                            Text(
                                "Add",
                                color = accentFg,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (isEditing) {
                        Surface(
                            onClick = onRemove,
                            modifier = Modifier.height(44.dp),
                            shape = CircleShape,
                            color = Color(0xFFEF4444).copy(alpha = 0.14f)
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 18.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    "Remove",
                                    color = Color(0xFFEF4444),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    } else {
                        Surface(
                            onClick = onDismiss,
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp),
                            shape = CircleShape,
                            color = innerBg,
                            border = innerBorder
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    "Cancel",
                                    color = ink,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                    Surface(
                        onClick = { onSave(title, selectedFolderId) },
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp),
                        shape = CircleShape,
                        color = accent
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                if (isEditing) "Update" else "Save",
                                color = accentFg,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BookmarkFolderOptionRow(
    label: String,
    selected: Boolean,
    accent: Color,
    accentSoft: Color,
    ink: Color,
    showFolderIcon: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (selected) accentSoft else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (showFolderIcon) {
            Icon(
                Icons.Rounded.Folder,
                contentDescription = null,
                tint = if (selected) accent else ink.copy(alpha = 0.78f),
                modifier = Modifier.size(16.dp)
            )
        }
        Text(
            label,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = if (selected) accent else ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (selected) {
            Icon(
                Icons.Rounded.Check,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(16.dp)
            )
        }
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
        Icon(
            icon,
            null,
            tint = if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.86f),
            modifier = Modifier.size(20.dp)
        )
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
        Icon(icon, null, tint = tint.copy(alpha = if (tint == MaterialTheme.colorScheme.onSurface) 0.86f else 1f), modifier = Modifier.size(20.dp))
        Text(label, style = MaterialTheme.typography.bodyMedium, color = tint, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

private fun shortcutTintFor(url: String, fallback: Color): Color {
    val host = BrowserAdBlocker.extractHost(url).orEmpty()
    return when {
        host.contains("youtube") -> Color(0xFFEF4444)
        host.contains("archive.org") -> Color(0xFFF59E0B)
        host.contains("github") -> Color(0xFF94A3B8)
        host.contains("vimeo") -> Color(0xFF0EA5E9)
        else -> fallback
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

@SuppressLint("SetJavaScriptEnabled", "ClickableViewAccessibility")
private fun getOrCreateWebView(
    context: Context,
    cache: MutableMap<String, WebView>,
    tab: BrowserTab,
    backgroundColor: Int,
    callbacks: BrowserWebViewCallbacks
): WebView = cache.getOrPut(tab.id) {
    WebView(context).apply {
        var lastTouchX = 0f
        var lastTouchY = 0f
        setBackgroundColor(backgroundColor)
        settings.javaScriptEnabled = true
        settings.domStorageEnabled = !tab.incognito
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
        }
        if (tab.desktopMode) settings.userAgentString = DESKTOP_USER_AGENT

        setOnTouchListener { _, event ->
            if (event.actionMasked == MotionEvent.ACTION_DOWN) {
                lastTouchX = event.x
                lastTouchY = event.y
            }
            false
        }

        setOnLongClickListener { view ->
            val wv = view as WebView
            val hit = wv.hitTestResult
            val type = hit.type
            val fallbackUrl = when (type) {
                WebView.HitTestResult.SRC_ANCHOR_TYPE,
                WebView.HitTestResult.SRC_IMAGE_ANCHOR_TYPE -> hit.extra.orEmpty()
                else -> ""
            }
            val fallbackImage = if (type == WebView.HitTestResult.IMAGE_TYPE) hit.extra.orEmpty() else ""
            if (type != WebView.HitTestResult.SRC_ANCHOR_TYPE &&
                type != WebView.HitTestResult.SRC_IMAGE_ANCHOR_TYPE &&
                type != WebView.HitTestResult.IMAGE_TYPE
            ) {
                return@setOnLongClickListener false
            }
            val cssX = (lastTouchX / context.resources.displayMetrics.density).coerceAtLeast(0f)
            val cssY = (lastTouchY / context.resources.displayMetrics.density).coerceAtLeast(0f)
            val js = """
                (function() {
                  var el = document.elementFromPoint($cssX, $cssY);
                  var a = el ? el.closest('a') : null;
                  var img = el && el.tagName === 'IMG' ? el : (a ? a.querySelector('img') : null);
                  return JSON.stringify({
                    href: a ? (a.href || '') : '',
                    text: a ? ((a.innerText || a.textContent || a.getAttribute('aria-label') || '').trim()) : '',
                    img: img ? (img.currentSrc || img.src || '') : ''
                  });
                })();
            """.trimIndent()
            wv.evaluateJavascript(js) { raw ->
                val target = parseLinkProbeJson(raw, fallbackUrl, fallbackImage)
                if (target != null) {
                    callbacks.onLinkLongPress(target)
                }
            }
            true
        }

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
            callbacks.onMediaFound(candidate)
        }

        webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                callbacks.onTabUpdate { copy(progress = newProgress, loading = newProgress in 1..99) }
            }

            override fun onReceivedTitle(view: WebView?, title: String?) {
                if (!title.isNullOrBlank()) {
                    callbacks.onTabUpdate { copy(title = title) }
                    val curUrl = view?.url.orEmpty()
                    if (curUrl.isNotBlank()) callbacks.onHistoryAdd(title, curUrl)
                }
            }

            override fun onCreateWindow(
                view: WebView?,
                isDialog: Boolean,
                isUserGesture: Boolean,
                resultMsg: Message?
            ): Boolean {
                if (callbacks.isAdBlockEnabled() && !isUserGesture && !BrowserAdBlocker.isHostAllowlisted(view?.url, callbacks.allowlist())) {
                    callbacks.onTabUpdate { copy(blockedCount = blockedCount + 1) }
                    return false
                }
                val transport = resultMsg?.obj as? WebView.WebViewTransport ?: return false
                val anchorUrl = view?.hitTestResult?.let { hit ->
                    if (hit.type == WebView.HitTestResult.SRC_ANCHOR_TYPE) hit.extra else null
                }
                val handled = AtomicBoolean(false)
                val tempWebView = WebView(context).apply {
                    settings.javaScriptEnabled = false
                    webViewClient = object : WebViewClient() {
                        private fun handleUrl(popup: WebView?, rawUrl: String?): Boolean {
                            val target = rawUrl.orEmpty()
                            val action = BrowserAdBlocker.resolvePopupAction(
                                targetUrl = target,
                                pageUrl = view?.url,
                                enabled = callbacks.isAdBlockEnabled(),
                                allowlistedHosts = callbacks.allowlist(),
                                anchorUrl = anchorUrl
                            )
                            if (action == BrowserAdBlocker.PopupAction.WAIT) return false
                            if (!handled.compareAndSet(false, true)) return true
                            popup?.post { popup.destroy() }
                            when (action) {
                                BrowserAdBlocker.PopupAction.MAGNET -> callbacks.onMagnet(target)
                                BrowserAdBlocker.PopupAction.BLOCK -> callbacks.onTabUpdate { copy(blockedCount = blockedCount + 1) }
                                BrowserAdBlocker.PopupAction.OPEN_TAB -> callbacks.onOpenNewTab(target)
                                BrowserAdBlocker.PopupAction.WAIT,
                                BrowserAdBlocker.PopupAction.IGNORE -> Unit
                            }
                            return true
                        }

                        override fun shouldOverrideUrlLoading(popup: WebView?, request: WebResourceRequest?): Boolean =
                            handleUrl(popup, request?.url?.toString())

                        override fun onPageStarted(popup: WebView?, url: String?, favicon: Bitmap?) {
                            handleUrl(popup, url)
                        }
                    }
                    postDelayed({
                        if (handled.compareAndSet(false, true)) destroy()
                    }, 5_000L)
                }
                transport.webView = tempWebView
                resultMsg.sendToTarget()
                return true
            }
        }

        webViewClient = object : WebViewClient() {
            @Volatile
            private var currentPageUrl: String = tab.url

            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                val url = request?.url?.toString().orEmpty()
                AdBlockEngine.parseSubscribeLink(url)?.let { sub ->
                    callbacks.onSubscribeList(sub)
                    return true
                }
                if (url.startsWith("magnet:?", ignoreCase = true)) {
                    callbacks.onMagnet(url)
                    return true
                }
                if (url.startsWith("http://") || url.startsWith("https://")) {
                    if (BrowserAdBlocker.isBlocked(url, view?.url, callbacks.isAdBlockEnabled(), callbacks.allowlist(), isMainFrame = true)) {
                        callbacks.onTabUpdate { copy(blockedCount = blockedCount + 1) }
                        return true
                    }
                    return false
                }
                return true
            }

            private fun applyCosmeticAdFilter(view: WebView?, url: String?) {
                if (callbacks.isAdBlockEnabled() && !BrowserAdBlocker.isHostAllowlisted(url, callbacks.allowlist())) {
                    val js = BrowserAdBlocker.buildCosmeticJs(url)
                    view?.evaluateJavascript(js, null)
                }
            }

            override fun shouldInterceptRequest(view: WebView?, request: WebResourceRequest?): WebResourceResponse? {
                val reqUrl = request?.url?.toString().orEmpty()
                val accept = request?.requestHeaders?.get("Accept").orEmpty()
                val isMainFrame = request?.isForMainFrame == true
                val resourceType = AdBlockEngine.inferResourceType(reqUrl, accept, isMainFrame)
                val match = BrowserAdBlocker.evaluateRequest(
                    requestUrl = reqUrl,
                    pageUrl = currentPageUrl,
                    enabled = callbacks.isAdBlockEnabled(),
                    allowlistedHosts = callbacks.allowlist(),
                    resourceType = resourceType
                )
                if (reqUrl.startsWith("http://") || reqUrl.startsWith("https://")) {
                    post {
                        callbacks.onResourceChecked(
                            AdBlockLogEntry(
                                url = reqUrl,
                                decision = match.decision,
                                resourceType = resourceType,
                                matchedRule = match.matchedRule
                            )
                        )
                    }
                }
                if (match.decision == AdBlockDecision.BLOCKED) {
                    post { callbacks.onTabUpdate { copy(blockedCount = blockedCount + 1) } }
                    return WebResourceResponse("text/plain", "utf-8", ByteArrayInputStream(ByteArray(0)))
                }
                val hintMime = when {
                    accept.contains("mpegurl", ignoreCase = true) -> "application/vnd.apple.mpegurl"
                    accept.contains("dash+xml", ignoreCase = true) -> "application/dash+xml"
                    else -> ""
                }
                val detected = BrowserMediaSniffer.inspectUrl(reqUrl, mimeType = hintMime)
                if (detected != null) {
                    post { callbacks.onMediaFound(detected) }
                }
                return super.shouldInterceptRequest(view, request)
            }

            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                val prevBase = currentPageUrl.substringBefore('#')
                val nextBase = url.orEmpty().substringBefore('#')
                val pageChanged = nextBase.isNotBlank() && prevBase != nextBase
                if (!url.isNullOrBlank()) currentPageUrl = url
                applyCosmeticAdFilter(view, url)
                callbacks.onTabUpdate {
                    copy(
                        url = url.orEmpty(),
                        loading = true,
                        detectedMedia = if (pageChanged) emptyList() else detectedMedia,
                        canGoBack = view?.canGoBack() == true,
                        canGoForward = view?.canGoForward() == true
                    )
                }
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                if (!url.isNullOrBlank()) currentPageUrl = url
                applyCosmeticAdFilter(view, url)
                callbacks.onTabUpdate {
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
                    callbacks.onHistoryAdd(view?.title.orEmpty(), url)
                    callbacks.onProbe()
                }
            }
        }
        if (tab.url.isNotBlank()) loadUrl(tab.url)
    }
}
