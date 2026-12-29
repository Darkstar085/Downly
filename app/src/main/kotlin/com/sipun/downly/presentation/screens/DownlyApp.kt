package com.sipun.downly.presentation.screens

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.util.Size
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.InsertDriveFile
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.VideoFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.sipun.downly.R
import com.sipun.downly.data.MediaMode
import com.sipun.downly.presentation.DownlyViewModel
import com.sipun.downly.presentation.activeDownloadCount
import com.sipun.downly.presentation.theme.DownlyGlassBackdropBox
import com.sipun.downly.presentation.theme.DownlyGlassDialogOverlay
import com.sipun.downly.presentation.theme.DownlyGlassIconButton
import com.sipun.downly.presentation.theme.DownlyTheme
import com.sipun.downly.presentation.theme.DownlyUiShapes
import com.sipun.downly.presentation.theme.GlassOverlayHost
import com.sipun.downly.presentation.theme.GlassOverlayLayer
import com.sipun.downly.presentation.theme.LocalGlassBackdrop
import com.sipun.downly.presentation.theme.LocalGlassOverlayHost
import com.sipun.downly.presentation.theme.downlyCardBorder
import com.sipun.downly.presentation.theme.downlyGlassContainer
import com.sipun.downly.presentation.theme.FilePlaceholderThumb
import com.sipun.downly.presentation.theme.resolveFileVisual
import com.sipun.downly.presentation.theme.rememberGlassCardTint
import com.sipun.downly.ui.update.UpdateContent
import io.github.itshedimisawi.vitro.rememberGlassBackdrop
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File
import java.text.DateFormat
import java.util.Date
import java.util.Locale

private data class ExistingMediaDetails(
    val name: String,
    val mimeType: String,
    val sizeBytes: Long?,
    val modifiedMillis: Long?,
    val durationMillis: Long?
)

private fun loadExistingMediaDetails(
    context: Context,
    uriString: String,
    fallbackName: String
): ExistingMediaDetails {
    val uri = runCatching { Uri.parse(uriString) }.getOrNull()
    if (uri != null && uri.scheme == "file") {
        val file = File(uri.path.orEmpty())
        if (file.exists()) {
            val ext = file.extension.lowercase(Locale.ROOT)
            return ExistingMediaDetails(
                name = file.name,
                mimeType = ext.uppercase(Locale.ROOT),
                sizeBytes = file.length(),
                modifiedMillis = file.lastModified(),
                durationMillis = null
            )
        }
    }
    val projection = arrayOf(
        MediaStore.MediaColumns.DISPLAY_NAME,
        MediaStore.MediaColumns.MIME_TYPE,
        MediaStore.MediaColumns.SIZE,
        MediaStore.MediaColumns.DATE_MODIFIED,
        MediaStore.Video.VideoColumns.DURATION
    )
    return runCatching {
        if (uri == null) return@runCatching ExistingMediaDetails(fallbackName, "", null, null, null)
        context.contentResolver.query(uri, projection, null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                fun longValue(column: String): Long? {
                    val index = cursor.getColumnIndex(column)
                    return if (index >= 0 && !cursor.isNull(index)) cursor.getLong(index) else null
                }

                val nameIndex = cursor.getColumnIndex(MediaStore.MediaColumns.DISPLAY_NAME)
                val mimeIndex = cursor.getColumnIndex(MediaStore.MediaColumns.MIME_TYPE)
                ExistingMediaDetails(
                    name = if (nameIndex >= 0) cursor.getString(nameIndex)
                        ?: fallbackName else fallbackName,
                    mimeType = if (mimeIndex >= 0) cursor.getString(mimeIndex).orEmpty() else "",
                    sizeBytes = longValue(MediaStore.MediaColumns.SIZE),
                    modifiedMillis = longValue(MediaStore.MediaColumns.DATE_MODIFIED)?.let { if (it < 10_000_000_000L) it * 1000 else it },
                    durationMillis = longValue(MediaStore.Video.VideoColumns.DURATION)
                )
            } else ExistingMediaDetails(fallbackName, "", null, null, null)
        } ?: ExistingMediaDetails(fallbackName, "", null, null, null)
    }.getOrElse { ExistingMediaDetails(fallbackName, "", null, null, null) }
}


private fun loadExistingVideoThumbnail(context: Context, uriString: String): Bitmap? {
    val uri = Uri.parse(uriString)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        val thumbnail = runCatching {
            context.contentResolver.loadThumbnail(uri, Size(480, 320), null)
        }.getOrNull()
        if (thumbnail != null) return thumbnail
    }
    val retriever = MediaMetadataRetriever()
    return try {
        retriever.setDataSource(context, uri)
        val durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
        val frameTimeUs = when {
            durationMs > 8_000L -> (durationMs / 4L) * 1_000L
            durationMs > 3_000L -> 3_000_000L
            else -> 1_000_000L
        }
        retriever.getFrameAtTime(frameTimeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
    } catch (_: Exception) {
        null
    } finally {
        try {
            retriever.release()
        } catch (_: Exception) {
        }
    }
}

private fun formatFileSize(bytes: Long?): String =
    if (bytes == null || bytes < 0L) "Unknown" else com.sipun.downly.utils.formatBytes(bytes)

private fun formatMediaDuration(milliseconds: Long?): String? {
    if (milliseconds == null || milliseconds <= 0L) return null
    val totalSeconds = milliseconds / 1000
    return "%d:%02d".format(totalSeconds / 60, totalSeconds % 60)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DownlyApp(
    vm: DownlyViewModel = viewModel(),
    checkUpdatesRequested: Boolean = false,
    onCheckUpdatesRequestConsumed: () -> Unit = {},
    notificationUpdateRequested: Boolean = false,
    onNotificationUpdateRequestConsumed: () -> Unit = {},
    installUpdateRequested: Boolean = false,
    onInstallUpdateRequestConsumed: () -> Unit = {},
    openHistoryRequested: Boolean = false,
    onOpenHistoryRequestConsumed: () -> Unit = {},
) {
    val state by vm.state.collectAsState()
    val context = LocalContext.current
    var requestAnotherUpdateCheck by remember { mutableStateOf(false) }
    var showBatteryPrompt by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { vm.attach(context) }
    LaunchedEffect(openHistoryRequested) {
        if (openHistoryRequested) {
            vm.setTab(1)
            onOpenHistoryRequestConsumed()
        }
    }
    LaunchedEffect(state.initialized) {
        if (state.initialized) {
            delay(4500)
            if (state.duplicatePrompt == null && !com.sipun.downly.utils.isIgnoringBatteryOptimizations(
                    context
                )
            ) {
                showBatteryPrompt = true
            }
        }
    }
    LaunchedEffect(state.duplicatePrompt?.recordId) {
        if (state.duplicatePrompt != null) showBatteryPrompt = false
    }
    BackHandler(enabled = state.tab != 0) {
        vm.setTab(if (state.tab in 3..6) 2 else 0)
    }

    val darkTheme = when (state.themeMode) {
        "Light" -> false
        "Dark" -> true
        else -> isSystemInDarkTheme()
    }
    val accentColor = remember(state.accentColorHex) {
        com.sipun.downly.presentation.theme.parseAccentColor(state.accentColorHex)
    }

    val view = androidx.compose.ui.platform.LocalView.current
    if (!view.isInEditMode) {
        val window = generateSequence(view.context) { (it as? android.content.ContextWrapper)?.baseContext }
            .filterIsInstance<android.app.Activity>()
            .firstOrNull()?.window
        androidx.compose.runtime.SideEffect {
            if (window != null) {
                androidx.core.view.WindowCompat.getInsetsController(
                    window,
                    view
                ).isAppearanceLightStatusBars = !darkTheme
            }
        }
    }

    val backdrop = rememberGlassBackdrop()
    val overlayHost = remember { GlassOverlayHost() }
    val browserSession = remember { com.sipun.downly.browser.BrowserSession() }
    DisposableEffect(browserSession) {
        onDispose { browserSession.dispose() }
    }
    DownlyTheme(
        darkTheme = darkTheme,
        dynamicColor = state.dynamicColor,
        pureBlack = state.pureBlack,
        liquidGlass = state.liquidGlass,
        accentColor = accentColor
    ) {
        CompositionLocalProvider(
            LocalGlassBackdrop provides (if (state.liquidGlass) backdrop else null),
            LocalGlassOverlayHost provides overlayHost
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                Scaffold(
                    containerColor = MaterialTheme.colorScheme.background,
                    topBar = {
                        if (state.tab != 7) TopAppBar(
                            navigationIcon = {
                                if (state.tab != 0) {
                                    DownlyGlassIconButton(
                                        onClick = { vm.setTab(if (state.tab >= 3) 2 else 0) },
                                        modifier = Modifier.padding(start = 6.dp)
                                    ) {
                                        Icon(
                                            Icons.AutoMirrored.Rounded.ArrowBack,
                                            contentDescription = "Back"
                                        )
                                    }
                                }
                            },
                            title = {
                                Column(
                                    modifier = Modifier.padding(start = if (state.tab != 0) 12.dp else 0.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        when (state.tab) {
                                            1 -> "Downloads"
                                            2 -> stringResource(R.string.settings_title)
                                            3 -> stringResource(R.string.about_title)
                                            4 -> stringResource(R.string.appearance_title)
                                            5 -> stringResource(R.string.permissions_title)
                                            6 -> "Media Defaults"
                                            else -> "Downly"
                                        },
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Text(
                                        when (state.tab) {
                                            1 -> "Active and completed downloads"
                                            2 -> stringResource(R.string.settings_subtitle)
                                            3 -> stringResource(R.string.about_app_description)
                                            4 -> stringResource(R.string.appearance_description)
                                            5 -> stringResource(R.string.permissions_description)
                                            6 -> "Lock FFmpeg, thumbnail and metadata defaults"
                                            else -> stringResource(R.string.home_tagline)
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            },
                            actions = {
                                Row(
                                    modifier = Modifier
                                        .padding(end = 6.dp)
                                        .downlyGlassContainer(state.liquidGlass),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (state.tab == 0) {
                                        val activeCount = activeDownloadCount(state.history)
                                        DownlyGlassIconButton(onClick = { vm.setTab(7) }) {
                                            Icon(
                                                Icons.Rounded.Public,
                                                contentDescription = "Browser"
                                            )
                                        }
                                        Box {
                                            DownlyGlassIconButton(onClick = { vm.setTab(1) }) {
                                                Icon(
                                                    Icons.Rounded.History,
                                                    contentDescription = stringResource(R.string.download_history)
                                                )
                                            }
                                            if (activeCount > 0) {
                                                Box(
                                                    modifier = Modifier
                                                        .align(Alignment.TopEnd)
                                                        .padding(top = 1.dp, end = 1.dp)
                                                        .size(18.dp)
                                                        .clip(CircleShape)
                                                        .background(MaterialTheme.colorScheme.primary),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(
                                                        if (activeCount > 9) "9+" else activeCount.toString(),
                                                        color = MaterialTheme.colorScheme.onPrimary,
                                                        fontSize = 10.sp,
                                                        lineHeight = 10.sp,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                            }
                                        }
                                        DownlyGlassIconButton(onClick = { vm.setTab(2) }) {
                                            Icon(
                                                Icons.Rounded.Settings,
                                                contentDescription = stringResource(R.string.settings_title)
                                            )
                                        }
                                    } else if (state.tab == 1) {
                                        DownlyGlassIconButton(onClick = { vm.setIsSearchActive(!state.isSearchActive) }) {
                                            Icon(Icons.Rounded.Search, contentDescription = "Search")
                                        }
                                        DownlyGlassIconButton(onClick = { vm.setTab(2) }) {
                                            Icon(
                                                Icons.Rounded.Settings,
                                                contentDescription = stringResource(R.string.settings_title)
                                            )
                                        }
                                    }
                                }
                            },
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = if (state.liquidGlass) Color.Transparent else MaterialTheme.colorScheme.surface,
                                scrolledContainerColor = if (state.liquidGlass) Color.Transparent else MaterialTheme.colorScheme.surface,
                                titleContentColor = MaterialTheme.colorScheme.onSurface
                            )
                        )
                    }
                ) { padding ->
                    DownlyGlassBackdropBox(
                        backdrop = backdrop,
                        enabled = state.liquidGlass
                    ) {
                        AnimatedContent(
                            targetState = state.tab,
                            transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
                            label = "downly_screen_transition"
                        ) { tab ->
                            when (tab) {
                                0 -> DownloadScreen(state, vm, Modifier.padding(padding))
                                1 -> ActivityScreen(state, vm, Modifier.padding(padding))
                                2 -> SettingsScreen(
                                    state,
                                    vm,
                                    Modifier.padding(padding),
                                    onOpenAppearance = { vm.setTab(4) },
                                    onOpenMediaDefaults = { vm.setTab(6) },
                                    onOpenPermissions = { vm.setTab(5) },
                                    onOpenAbout = { vm.setTab(3) }
                                )
                                3 -> AboutScreen(
                                    modifier = Modifier.padding(padding),
                                    onCheckForUpdates = { requestAnotherUpdateCheck = true }
                                )
                                4 -> AppearanceScreen(
                                    state = state,
                                    vm = vm,
                                    modifier = Modifier.padding(padding)
                                )
                                6 -> MediaDefaultsScreen(
                                    state = state,
                                    vm = vm,
                                    modifier = Modifier.padding(padding)
                                )
                                7 -> BrowserScreen(
                                    liquidGlass = state.liquidGlass,
                                    session = browserSession,
                                    onBackToHome = { vm.setTab(0) },
                                    onFetchInHome = { vm.openUrlInHome(it) },
                                    onQueueMedia = { vm.queueMediaFromBrowser(it) },
                                    modifier = Modifier.fillMaxSize()
                                )
                                else -> PermissionsScreen(
                                    modifier = Modifier.padding(padding)
                                )
                            }
                        }
                    }
                }
                GlassOverlayLayer(overlayHost)
                UpdateContent(
                    checkRequested = checkUpdatesRequested || requestAnotherUpdateCheck,
                    onCheckRequestConsumed = {
                        requestAnotherUpdateCheck = false
                        onCheckUpdatesRequestConsumed()
                    },
                    onRequestCheck = { requestAnotherUpdateCheck = true },
                    notificationRequested = notificationUpdateRequested,
                    onNotificationRequestConsumed = onNotificationUpdateRequestConsumed,
                    installRequested = installUpdateRequested,
                    onInstallRequestConsumed = onInstallUpdateRequestConsumed,
                )

                if (showBatteryPrompt) {
                    com.sipun.downly.ui.components.ExpressiveBottomSheetDialog(
                        onDismiss = { showBatteryPrompt = false },
                        title = stringResource(R.string.battery_optimization_dialog_title),
                        message = stringResource(R.string.battery_optimization_dialog_message),
                        confirmText = stringResource(R.string.battery_optimization_dialog_action),
                        onConfirm = {
                            showBatteryPrompt = false
                            com.sipun.downly.utils.requestIgnoreBatteryOptimizations(context)
                        },
                        dismissText = stringResource(R.string.action_cancel),
                        onDismissClick = { showBatteryPrompt = false },
                        icon = {
                            Icon(
                                Icons.Rounded.Bolt,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                    )
                }

                state.duplicatePrompt?.let { prompt ->
            val ext = prompt.fileName.substringAfterLast('.', "").lowercase(Locale.ROOT)
            val catInfo = com.sipun.downly.utils.resolveFileCategory(ext, "", prompt.mode)
            val targetFolder = catInfo.folderPath
            val details by produceState(
                initialValue = ExistingMediaDetails(
                    name = prompt.fileName,
                    mimeType = "",
                    sizeBytes = null,
                    modifiedMillis = null,
                    durationMillis = null
                ),
                prompt.existingUri,
                prompt.fileName
            ) {
                value = withContext(Dispatchers.IO) {
                    loadExistingMediaDetails(context, prompt.existingUri, prompt.fileName)
                }
            }
            val isAudio = prompt.mode == MediaMode.AUDIO
            val duration = formatMediaDuration(details.durationMillis)
            val existingThumbUrl = remember(state.history, prompt.recordId, prompt.existingPath) {
                state.history.firstOrNull { it.id == prompt.recordId }?.thumbnailUrl?.takeIf { it.isNotBlank() }
                    ?: state.history.firstOrNull { it.filePath == prompt.existingPath }?.thumbnailUrl?.takeIf { it.isNotBlank() }
            }
            val videoThumbnail by produceState<Bitmap?>(
                initialValue = null,
                prompt.existingUri,
                isAudio,
                existingThumbUrl
            ) {
                value = if (isAudio || existingThumbUrl != null) null else withContext(Dispatchers.IO) {
                    loadExistingVideoThumbnail(context, prompt.existingUri)
                }
            }
            DownlyGlassDialogOverlay(
                onDismissRequest = {
                    if (!state.duplicateReplacementInProgress) vm.resolveDuplicate(replaceExisting = false)
                },
                shape = DownlyUiShapes.dialog,
                containerColor = MaterialTheme.colorScheme.surface
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Folder,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(26.dp)
                            )
                            Column(
                                Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    stringResource(R.string.file_already_exists),
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    "A file with this name is already in your library.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Surface(
                            shape = DownlyUiShapes.card,
                            color = rememberGlassCardTint(),
                            border = downlyCardBorder()
                        ) {
                            Column(
                                Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    val existingVisual = remember(prompt.fileName, details.mimeType, prompt.mode) {
                                        resolveFileVisual(prompt.fileName, details.mimeType, prompt.mode)
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(
                                                width = if (isAudio) 80.dp else 104.dp,
                                                height = 80.dp
                                            )
                                            .clip(RoundedCornerShape(14.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (!existingThumbUrl.isNullOrBlank()) {
                                            AsyncImage(
                                                model = existingThumbUrl,
                                                contentDescription = stringResource(R.string.existing_video_thumbnail),
                                                modifier = Modifier.fillMaxSize(),
                                                contentScale = ContentScale.Crop
                                            )
                                        } else if (!isAudio && videoThumbnail != null) {
                                            AsyncImage(
                                                model = videoThumbnail,
                                                contentDescription = stringResource(R.string.existing_video_thumbnail),
                                                modifier = Modifier.fillMaxSize(),
                                                contentScale = ContentScale.Crop
                                            )
                                        } else {
                                            FilePlaceholderThumb(
                                                visual = existingVisual,
                                                modifier = Modifier.fillMaxSize(),
                                                cornerRadius = 14.dp,
                                                iconSize = 28.dp
                                            )
                                        }
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column(
                                        Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Text(
                                            details.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 3,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                Icons.Rounded.Folder,
                                                contentDescription = stringResource(R.string.download_folder),
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(
                                                targetFolder,
                                                color = MaterialTheme.colorScheme.primary,
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                        if (!isAudio && duration != null) {
                                            Text(
                                                duration,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                style = MaterialTheme.typography.labelSmall
                                            )
                                        }
                                    }
                                }
                                Surface(
                                    shape = DownlyUiShapes.nestedCard,
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    border = downlyCardBorder()
                                ) {
                                    Column(
                                        Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalArrangement = Arrangement.spacedBy(9.dp)
                                    ) {
                                        DetailRow(
                                            Icons.AutoMirrored.Rounded.InsertDriveFile,
                                            "File type",
                                            if (isAudio) "MP3 (Audio)" else details.mimeType.substringAfter(
                                                '/'
                                            ).uppercase().ifBlank { "Video" })
                                        DetailRow(
                                            Icons.Rounded.Storage,
                                            "File size",
                                            formatFileSize(details.sizeBytes)
                                        )
                                        DetailRow(
                                            Icons.Rounded.CalendarMonth,
                                            "Last modified",
                                            details.modifiedMillis?.let {
                                                DateFormat.getDateTimeInstance(
                                                    DateFormat.MEDIUM,
                                                    DateFormat.SHORT
                                                ).format(Date(it))
                                            } ?: "Unknown"
                                        )
                                    }
                                }
                            }
                        }

                        Text(
                            "Replace the existing file with this download, or keep the current one?",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        if (state.duplicateReplacementInProgress) {
                            Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                                LinearProgressIndicator(
                                    modifier = Modifier.fillMaxWidth(),
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    "Replacing existing file…",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        } else Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            androidx.compose.material3.OutlinedButton(
                                onClick = { vm.resolveDuplicate(replaceExisting = false) },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(50),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                contentPadding = androidx.compose.foundation.layout.PaddingValues(
                                    horizontal = 8.dp,
                                    vertical = 13.dp
                                )
                            ) {
                                Text(
                                    stringResource(R.string.keep_existing),
                                    maxLines = 1,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Button(
                                onClick = { vm.resolveDuplicate(replaceExisting = true) },
                                modifier = Modifier.weight(1.12f),
                                shape = RoundedCornerShape(50),
                                contentPadding = androidx.compose.foundation.layout.PaddingValues(
                                    horizontal = 8.dp,
                                    vertical = 13.dp
                                ),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                            ) {
                                Icon(
                                    Icons.Rounded.Refresh,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    stringResource(R.string.replace_download),
                                    maxLines = 1,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
}

@Composable
private fun DetailRow(icon: ImageVector, label: String, value: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .width(28.dp)
                .size(20.dp)
        )
        Text(
            label,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.weight(1f)
        )
        Text(
            value,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
