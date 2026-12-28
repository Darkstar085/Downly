package com.sipun.downly.presentation.screens

import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.MediaStore
import android.widget.Toast
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.InsertDriveFile
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.VideoFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.sipun.downly.R
import com.sipun.downly.data.DownloadRecord
import com.sipun.downly.data.DownloadStatus
import com.sipun.downly.data.DuplicateDownloadPrompt
import com.sipun.downly.data.MediaMode
import com.sipun.downly.data.ScreenState
import com.sipun.downly.presentation.DownlyViewModel
import com.sipun.downly.presentation.duplicateChoiceFor
import com.sipun.downly.presentation.theme.DownlyConcentricButton
import com.sipun.downly.presentation.theme.DownlyGlassDialogOverlay
import com.sipun.downly.presentation.theme.DownlyUiShapes
import com.sipun.downly.presentation.theme.downlyCardBorder
import com.sipun.downly.presentation.theme.FilePlaceholderThumb
import com.sipun.downly.presentation.theme.resolveFileVisual
import com.sipun.downly.presentation.theme.rememberGlassCardTint
import com.sipun.downly.presentation.theme.rememberGlassInnerContainerColor
import com.sipun.downly.utils.downloadTotalSize
import com.sipun.downly.utils.resolveFileCategory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File
import java.text.DateFormat
import java.util.Date
import java.util.Locale

private enum class HistoryFilter { ALL, VIDEO, AUDIO, FILES }

fun isAudioRecord(record: DownloadRecord): Boolean {
    if (record.mode == MediaMode.AUDIO) return true
    val path = record.filePath.orEmpty().lowercase(Locale.ROOT)
    val url = record.url.lowercase(Locale.ROOT)
    val audioExts = setOf("mp3", "m4a", "aac", "flac", "ogg", "opus", "wav", "wma", "m4b")
    val ext = path.substringAfterLast('.', url.substringAfterLast('.', "")).substringBefore('?')
    return ext in audioExts || path.contains("/music/")
}

fun isVideoRecord(record: DownloadRecord): Boolean {
    if (record.mode == MediaMode.VIDEO) return true
    val path = record.filePath.orEmpty().lowercase(Locale.ROOT)
    val url = record.url.lowercase(Locale.ROOT)
    val videoExts = setOf("mp4", "mkv", "webm", "avi", "mov", "flv", "wmv", "3gp", "m4v", "ts")
    val ext = path.substringAfterLast('.', url.substringAfterLast('.', "")).substringBefore('?')
    return ext in videoExts || path.contains("/videos/")
}

fun isFileRecord(record: DownloadRecord): Boolean {
    return !isVideoRecord(record) && !isAudioRecord(record)
}

@Composable
fun ActivityScreen(state: ScreenState, vm: DownlyViewModel, modifier: Modifier) {
    var filter by remember { mutableStateOf(HistoryFilter.ALL) }
    val searchQuery = state.historySearchQuery.trim().lowercase(Locale.ROOT)
    val visibleRecords = state.history.filter { record ->
        val isAudio = isAudioRecord(record)
        val isVideo = isVideoRecord(record)
        val isFile = isFileRecord(record)
        val matchesFilter = when (filter) {
            HistoryFilter.ALL -> true
            HistoryFilter.VIDEO -> isVideo
            HistoryFilter.AUDIO -> isAudio
            HistoryFilter.FILES -> isFile
        }
        val matchesSearch = searchQuery.isBlank() ||
                record.title.lowercase(Locale.ROOT).contains(searchQuery) ||
                record.url.lowercase(Locale.ROOT).contains(searchQuery)
        matchesFilter && matchesSearch
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (state.isSearchActive) {
            item {
                OutlinedTextField(
                    value = state.historySearchQuery,
                    onValueChange = vm::setHistorySearchQuery,
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Search downloads…") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    trailingIcon = {
                        IconButton(onClick = {
                            vm.setHistorySearchQuery("")
                            vm.setIsSearchActive(false)
                        }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close search")
                        }
                    }
                )
            }
        }

        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                HistoryFilterChip(
                    "All",
                    filter == HistoryFilter.ALL,
                    Modifier.weight(1f)
                ) { filter = HistoryFilter.ALL }
                HistoryFilterChip(
                    "Video",
                    filter == HistoryFilter.VIDEO,
                    Modifier.weight(1f),
                    Icons.Rounded.VideoFile
                ) { filter = HistoryFilter.VIDEO }
                HistoryFilterChip(
                    "Audio",
                    filter == HistoryFilter.AUDIO,
                    Modifier.weight(1f),
                    Icons.Rounded.MusicNote
                ) { filter = HistoryFilter.AUDIO }
                HistoryFilterChip(
                    "Files",
                    filter == HistoryFilter.FILES,
                    Modifier.weight(1f),
                    Icons.AutoMirrored.Rounded.InsertDriveFile
                ) { filter = HistoryFilter.FILES }
            }
        }
        if (visibleRecords.isEmpty()) item {
            Box(
                modifier = Modifier
                    .fillParentMaxHeight(0.52f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = DownlyUiShapes.card,
                    colors = CardDefaults.cardColors(containerColor = rememberGlassCardTint()),
                    border = downlyCardBorder()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 30.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(76.dp)
                                .clip(RoundedCornerShape(26.dp))
                                .background(MaterialTheme.colorScheme.secondaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Rounded.History,
                                contentDescription = null,
                                tint = colorResource(R.color.downly_accent),
                                modifier = Modifier.size(38.dp)
                            )
                        }
                        Text(
                            if (state.history.isEmpty()) "Your library is waiting" else "No downloads found",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            if (state.history.isEmpty()) "Videos, audio and files you download will show up here." else "Try a different filter.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
        val activeRecords = visibleRecords.filter {
            it.status in setOf(
                DownloadStatus.QUEUED,
                DownloadStatus.DOWNLOADING,
                DownloadStatus.PAUSED
            )
        }
        val finishedRecords = visibleRecords.filter {
            it.status in setOf(
                DownloadStatus.COMPLETE,
                DownloadStatus.FAILED,
                DownloadStatus.CANCELLED
            )
        }
        if (activeRecords.isNotEmpty()) {
            item {
                Text(
                    "Active (${activeRecords.size})",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(start = 4.dp, top = 4.dp)
                )
            }
            items(activeRecords, key = { it.id }) { record ->
                DownloadCard(record, vm, duplicateChoiceFor(record, state.duplicatePrompt))
            }
        }
        if (finishedRecords.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 4.dp, top = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "History (${finishedRecords.size})",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    TextButton(
                        onClick = vm::clearFinished,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                    ) {
                        Text(
                            "Clear finished",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = DownlyUiShapes.card,
                    colors = CardDefaults.cardColors(containerColor = rememberGlassCardTint()),
                    border = downlyCardBorder()
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        finishedRecords.forEachIndexed { index, record ->
                            DownloadCard(
                                record = record,
                                vm = vm,
                                duplicatePrompt = duplicateChoiceFor(record, state.duplicatePrompt),
                                grouped = true
                            )
                            if (index < finishedRecords.lastIndex) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(start = 68.dp, end = 14.dp),
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.09f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HistoryFilterChip(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    onClick: () -> Unit
) {
    val accentGreen = MaterialTheme.colorScheme.primary
    Surface(
        onClick = onClick, modifier = modifier.height(40.dp), shape = RoundedCornerShape(50),
        color = if (selected) accentGreen else rememberGlassCardTint(),
        border = if (selected) null else BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (icon != null) {
                Icon(
                    icon, contentDescription = null,
                    tint = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(4.dp))
            }
            Text(
                label,
                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.labelMedium
            )
        }
    }
}

@Composable
fun DownloadCard(
    record: DownloadRecord,
    vm: DownlyViewModel,
    duplicatePrompt: DuplicateDownloadPrompt? = null,
    grouped: Boolean = false
) {
    val context = LocalContext.current
    val audio = isAudioRecord(record)
    val fileName =
        record.filePath?.substringAfterLast('/')?.takeIf { it.isNotBlank() } ?: record.title
    var showCompletedMessage by remember(record.id, record.status) {
        mutableStateOf(record.status == DownloadStatus.COMPLETE)
    }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var deleteStorageFile by remember { mutableStateOf(false) }

    LaunchedEffect(record.id, record.status) {
        if (record.status == DownloadStatus.COMPLETE) {
            showCompletedMessage = true
            delay(5_000)
            showCompletedMessage = false
        } else {
            showCompletedMessage = false
        }
    }

    val details by produceState(
        initialValue = MediaCardDetails(),
        key1 = record.filePath,
        key2 = record.status,
        key3 = record.totalBytes
    ) {
        value =
            withContext(Dispatchers.IO) { resolveMediaDetails(context, record.filePath, record) }
    }

    val contentBody: @Composable () -> Unit = {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            val actualSize = details.size.takeIf { it != "—" }
            val estimatedSize = record.totalBytes?.takeIf { it > 0L }?.let { com.sipun.downly.utils.formatBytes(it) }
                ?: downloadTotalSize(record.detail)
            val sizeLabel = actualSize
                ?: estimatedSize?.let {
                    if (record.status == DownloadStatus.COMPLETE) it else "~$it"
                }
                ?: "—"
            val embedSkipped = record.status == DownloadStatus.COMPLETE &&
                record.detail.contains("optional settings skipped", ignoreCase = true)
            val isTorrentRecord = record.quality.startsWith("torrent:") ||
                com.sipun.downly.utils.isMagnetLink(record.url)
            val metaLine = buildList {
                if (isTorrentRecord) {
                    add("TORRENT")
                } else if (details.fileType.isNotBlank()) {
                    add(details.fileType)
                }
                if (sizeLabel != "—") add(sizeLabel)
                val qualityText = record.quality
                    .takeIf {
                        it.isNotBlank() &&
                            !it.startsWith("video:") &&
                            !it.startsWith("audio:") &&
                            !it.startsWith("torrent:") &&
                            it != "Best" &&
                            it != "Smart"
                    }
                if (!qualityText.isNullOrBlank()) add(qualityText)
                if (isTorrentRecord && record.quality.startsWith("torrent:")) {
                    val count = record.quality.removePrefix("torrent:").split(",").count { it.isNotBlank() }
                    if (count > 0) add("$count file${if (count > 1) "s" else ""}")
                }
                if (record.status == DownloadStatus.PAUSED) add("Paused")
                if (embedSkipped) add("Embed skipped")
                if (record.status == DownloadStatus.COMPLETE) add(
                    DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(record.timestamp))
                )
            }.joinToString(" · ")

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val fallbackVisual = remember(record.filePath, record.title, record.mode, details.fileType) {
                    resolveFileVisual(
                        fileNameOrExt = record.filePath?.substringAfterLast('/').orEmpty().ifBlank { record.title },
                        mime = details.fileType,
                        mode = record.mode
                    )
                }
                Box(
                    Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    if (!record.thumbnailUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = record.thumbnailUrl,
                            contentDescription = "Media thumbnail",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    } else if (details.artwork != null) {
                        Image(
                            details.artwork!!.asImageBitmap(),
                            contentDescription = "Media artwork",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        FilePlaceholderThumb(
                            visual = fallbackVisual,
                            modifier = Modifier.fillMaxSize(),
                            cornerRadius = 14.dp,
                            iconSize = 20.dp
                        )
                    }
                }

                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        fileName,
                        fontWeight = FontWeight.SemiBold,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        metaLine.ifBlank { details.fileType },
                        color = if (record.status == DownloadStatus.FAILED) MaterialTheme.colorScheme.error
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (record.status == DownloadStatus.QUEUED || record.status == DownloadStatus.DOWNLOADING) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        IconButton(
                            onClick = { vm.pause(record) },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Pause,
                                contentDescription = stringResource(R.string.pause_download),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        IconButton(
                            onClick = { vm.cancel(record) },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.cancel_download),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                } else if (record.status == DownloadStatus.PAUSED) {
                    Surface(
                        onClick = { vm.resume(record) },
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                        border = BorderStroke(
                            0.85.dp,
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.30f)
                        )
                    ) {
                        Text(
                            stringResource(R.string.resume_download),
                            color = MaterialTheme.colorScheme.primary,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                } else if (duplicatePrompt == null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (record.status == DownloadStatus.COMPLETE && record.filePath != null) {
                            val isMedia =
                                record.mode == MediaMode.VIDEO || record.mode == MediaMode.AUDIO || isVideoRecord(
                                    record
                                ) || isAudioRecord(record)
                            Surface(
                                onClick = { playMedia(context, record.filePath, audio, record.mode) },
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                                border = BorderStroke(
                                    0.85.dp,
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.30f)
                                )
                            ) {
                                Text(
                                    if (isMedia) stringResource(R.string.play_action) else "Open",
                                    color = MaterialTheme.colorScheme.primary,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                )
                            }
                        } else if (record.status == DownloadStatus.FAILED) {
                            Surface(
                                onClick = { vm.retry(record) },
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.error.copy(alpha = 0.14f),
                                border = BorderStroke(
                                    0.85.dp,
                                    MaterialTheme.colorScheme.error.copy(alpha = 0.32f)
                                )
                            ) {
                                Text(
                                    stringResource(R.string.retry_download),
                                    color = MaterialTheme.colorScheme.error,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                )
                            }
                        }
                        IconButton(
                            onClick = { showDeleteDialog = true },
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(
                                Icons.Rounded.DeleteOutline,
                                contentDescription = "Remove",
                                tint = Color(0xFFEF4444),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            if (duplicatePrompt != null) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f),
                    border = BorderStroke(
                        1.dp,
                        MaterialTheme.colorScheme.tertiary.copy(alpha = 0.45f)
                    )
                ) {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            "Duplicate file found",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            "Choose whether to keep the existing file or replace it.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { vm.resolveDuplicate(replaceExisting = false) },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(50),
                                contentPadding = PaddingValues(vertical = 9.dp)
                            ) { Text(stringResource(R.string.keep_existing), maxLines = 1) }
                            Button(
                                onClick = { vm.resolveDuplicate(replaceExisting = true) },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(50),
                                contentPadding = PaddingValues(vertical = 9.dp)
                            ) {
                                Icon(Icons.Rounded.Refresh, null, Modifier.size(17.dp))
                                Spacer(Modifier.width(5.dp))
                                Text(stringResource(R.string.replace_download), maxLines = 1)
                            }
                        }
                    }
                }
            } else if (record.status == DownloadStatus.QUEUED || record.status == DownloadStatus.DOWNLOADING) {
                val progressModifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(50))
                if (record.status == DownloadStatus.QUEUED || record.progress <= 0f) {
                    LinearProgressIndicator(
                        modifier = progressModifier,
                        color = MaterialTheme.colorScheme.primary,
                        gapSize = 0.dp
                    )
                } else {
                    val animatedProgress by animateFloatAsState(
                        targetValue = record.progress.coerceIn(0f, 1f),
                        animationSpec = tween(
                            durationMillis = 220,
                            easing = LinearOutSlowInEasing
                        ),
                        label = "download_progress"
                    )
                    LinearProgressIndicator(
                        progress = { animatedProgress },
                        modifier = progressModifier,
                        color = MaterialTheme.colorScheme.primary,
                        gapSize = 0.dp,
                        drawStopIndicator = {}
                    )
                }
                val cleanedDetail = record.detail
                    .replace("KiB", "KB")
                    .replace("MiB", "MB")
                    .replace("GiB", "GB")
                    .replace("TiB", "TB")
                val etaMatch = Regex("""ETA\s+\S+""", RegexOption.IGNORE_CASE).find(cleanedDetail)?.value
                val speedMatch = Regex("""\d+(?:\.\d+)?\s*(?:B|KB|MB|GB)/s""", RegexOption.IGNORE_CASE).find(cleanedDetail)?.value
                val leftText = when {
                    record.status == DownloadStatus.QUEUED -> "Queued"
                    cleanedDetail.startsWith("[") && !cleanedDetail.contains("%") -> "Preparing download…"
                    speedMatch != null -> "${(record.progress * 100).toInt()}% · $speedMatch"
                    record.progress <= 0f -> "Starting…"
                    else -> "${(record.progress * 100).toInt()}%"
                }
                val rightText = when {
                    !etaMatch.isNullOrBlank() -> etaMatch
                    record.status == DownloadStatus.QUEUED -> "Waiting in queue…"
                    else -> null
                }
                val peerLabel = if (isTorrentRecord) {
                    com.sipun.downly.utils.parseTorrentDetailPeers(record.detail)
                } else null
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        leftText,
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (!rightText.isNullOrBlank()) {
                        Text(
                            rightText,
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (peerLabel != null) {
                    Text(
                        peerLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else if (record.status == DownloadStatus.PAUSED && record.progress > 0f) {
                LinearProgressIndicator(
                    progress = { record.progress.coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(50)),
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                    gapSize = 0.dp,
                    drawStopIndicator = {}
                )
            } else if (record.status == DownloadStatus.FAILED && record.detail.isNotBlank()) {
                Text(
                    record.detail.replace("KiB", "KB").replace("MiB", "MB").replace("GiB", "GB"),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }

    if (grouped) {
        contentBody()
    } else {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .animateContentSize(),
            shape = DownlyUiShapes.card,
            colors = CardDefaults.cardColors(containerColor = rememberGlassCardTint()),
            border = downlyCardBorder(),
            content = { contentBody() }
        )
    }

    if (showDeleteDialog) {
        val danger = Color(0xFFEF4444)
        DownlyGlassDialogOverlay(
            onDismissRequest = { showDeleteDialog = false },
            shape = DownlyUiShapes.dialog,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp, vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(danger.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Rounded.DeleteOutline,
                        contentDescription = null,
                        tint = danger,
                        modifier = Modifier.size(28.dp)
                    )
                }
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        "Remove download",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        "Remove this item from your download list?",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
                if (!record.filePath.isNullOrBlank()) {
                    Surface(
                        onClick = { deleteStorageFile = !deleteStorageFile },
                        shape = RoundedCornerShape(16.dp),
                        color = rememberGlassInnerContainerColor(),
                        border = BorderStroke(
                            0.85.dp,
                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Checkbox(
                                checked = deleteStorageFile,
                                onCheckedChange = { deleteStorageFile = it },
                                colors = CheckboxDefaults.colors(checkedColor = danger)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                "Also delete file from storage",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    DownlyConcentricButton(
                        onClick = { showDeleteDialog = false },
                        modifier = Modifier.weight(1f),
                        neutral = true
                    ) {
                        Text("Cancel", fontWeight = FontWeight.SemiBold, maxLines = 1)
                    }
                    DownlyConcentricButton(
                        onClick = {
                            showDeleteDialog = false
                            vm.removeRecord(record, deleteStorageFile)
                        },
                        modifier = Modifier.weight(1f),
                        destructive = true
                    ) {
                        Text("Remove", fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                }
            }
        }
    }
}

private data class MediaCardDetails(
    val artwork: Bitmap? = null,
    val size: String = "—",
    val fileType: String = "",
    val icon: ImageVector = Icons.AutoMirrored.Rounded.InsertDriveFile,
    val iconTint: Color = Color(0xFF22C55E)
)

private fun resolveMediaDetails(
    context: Context,
    path: String?,
    record: DownloadRecord
): MediaCardDetails {
    val cleanPath = path.orEmpty().lowercase(Locale.ROOT)
    val ext = cleanPath.substringAfterLast('.', "")
        .ifBlank { record.title.substringAfterLast('.', "").lowercase(Locale.ROOT) }

    val catInfo = resolveFileCategory(ext, "", record.mode)

    var artwork: Bitmap? = null
    var size = "—"
    var mime = ext.uppercase(Locale.ROOT)

    val targetFile = if (!path.isNullOrBlank()) {
        if (path.startsWith("/")) {
            File(path)
        } else {
            val downloadsDir =
                android.os.Environment.getExternalStoragePublicDirectory(android.os.Environment.DIRECTORY_DOWNLOADS)
            File(downloadsDir, path.removePrefix("Download/").removePrefix("Downloads/"))
        }
    } else null

    if (targetFile != null && targetFile.exists() && targetFile.isFile && targetFile.length() > 0) {
        size = com.sipun.downly.utils.formatBytes(targetFile.length())
    } else if (!path.isNullOrBlank()) {
        val name = path.substringAfterLast('/')
        val collection = MediaStore.Downloads.EXTERNAL_CONTENT_URI
        try {
            val projection =
                arrayOf(MediaStore.MediaColumns.SIZE, MediaStore.MediaColumns.MIME_TYPE)
            val selection = "${MediaStore.MediaColumns.DISPLAY_NAME} = ? AND ${MediaStore.MediaColumns.RELATIVE_PATH} = ?"
            context.contentResolver.query(collection, projection, selection, arrayOf(name, catInfo.relativeDir), null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val mediaSize =
                            cursor.getLong(cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.SIZE))
                        if (mediaSize > 0) size = com.sipun.downly.utils.formatBytes(mediaSize)
                        val mediaMime =
                            cursor.getString(cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.MIME_TYPE))
                        if (!mediaMime.isNullOrBlank()) {
                            val subtype = mediaMime.substringAfter('/').uppercase(Locale.ROOT)
                            if (subtype != "OCTET-STREAM" && subtype.isNotBlank()) mime = subtype
                        }
                    }
                }
        } catch (_: Exception) {
        }
    }

    if (size == "—") {
        val knownBytes = record.totalBytes?.takeIf { it > 0L }?.let { com.sipun.downly.utils.formatBytes(it) }
        val extracted = downloadTotalSize(record.detail)
        if (!knownBytes.isNullOrBlank()) size = knownBytes
        else if (!extracted.isNullOrBlank()) size = extracted
    }

    if (targetFile != null && targetFile.exists()) {
        val realPath = targetFile.absolutePath

        if (ext in setOf("jpg", "jpeg", "png", "webp", "gif", "bmp")) {
            artwork = runCatching {
                val opts = android.graphics.BitmapFactory.Options().apply { inSampleSize = 2 }
                android.graphics.BitmapFactory.decodeFile(realPath, opts)
            }.getOrNull()
        }

        if (artwork == null && (record.mode == MediaMode.VIDEO || ext in setOf(
                "mp4",
                "mkv",
                "webm",
                "avi",
                "mov",
                "flv",
                "3gp",
                "m4v"
            ))
        ) {
            artwork = runCatching {
                val retriever = MediaMetadataRetriever()
                try {
                    retriever.setDataSource(realPath)
                    val durationMs = retriever.extractMetadata(
                        MediaMetadataRetriever.METADATA_KEY_DURATION
                    )?.toLongOrNull() ?: 0L
                    val frameTimeUs = if (durationMs > 8_000L) (durationMs * 250L) else 3_000_000L
                    retriever.getFrameAtTime(frameTimeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                } finally {
                    try {
                        retriever.release()
                    } catch (_: Exception) {
                    }
                }
            }.getOrNull()
        }

        if (artwork == null && (record.mode == MediaMode.AUDIO || ext in setOf(
                "mp3",
                "m4a",
                "wav",
                "flac",
                "aac",
                "ogg",
                "opus"
            ))
        ) {
            artwork = runCatching {
                val retriever = MediaMetadataRetriever()
                try {
                    retriever.setDataSource(realPath)
                    val bytes = retriever.embeddedPicture
                    if (bytes != null) android.graphics.BitmapFactory.decodeByteArray(
                        bytes,
                        0,
                        bytes.size
                    ) else null
                } finally {
                    try {
                        retriever.release()
                    } catch (_: Exception) {
                    }
                }
            }.getOrNull()
        }
    }

    val (icon, iconTint) = when (catInfo.categoryName) {
        "Video" -> Icons.Rounded.VideoFile to Color(0xFF22C55E)
        "Audio" -> Icons.Rounded.MusicNote to Color(0xFF8C55B5)
        "Photos" -> Icons.Rounded.Image to Color(0xFF14B8A6)
        "Documents" -> Icons.Rounded.Description to Color(0xFF3B82F6)
        "Compressed" -> Icons.Rounded.FolderZip to Color(0xFFF59E0B)
        "Programs" -> Icons.Rounded.Android to Color(0xFF10B981)
        "Torrents" -> Icons.Rounded.Hub to Color(0xFF22C55E)
        else -> Icons.AutoMirrored.Rounded.InsertDriveFile to Color(0xFF64748B)
    }

    return MediaCardDetails(
        artwork = artwork,
        size = size,
        fileType = if (mime.isNotBlank()) mime else catInfo.badgeLabel,
        icon = icon,
        iconTint = iconTint
    )
}

private fun formatDisplayLocation(filePath: String?, mode: MediaMode, title: String): String {
    if (!filePath.isNullOrBlank()) {
        val clean = filePath.replace('\\', '/')
        if (clean.contains("Download/")) {
            return "Downloads/" + clean.substringAfter("Download/").substringBeforeLast('/')
        }
        if (clean.contains("Downloads/")) {
            return "Downloads/" + clean.substringAfter("Downloads/").substringBeforeLast('/')
        }
    }
    val ext = filePath.orEmpty().substringAfterLast('.', "")
        .ifBlank { title.substringAfterLast('.', "").lowercase(Locale.ROOT) }
    val catInfo = resolveFileCategory(ext, "", mode)
    return catInfo.folderPath
}

private fun findMediaUri(context: Context, path: String, mode: MediaMode): Uri? {
    val name = path.substringAfterLast('/')
    val ext = name.substringAfterLast('.', "").lowercase(Locale.ROOT)
    val relDir = resolveFileCategory(ext, "", mode).relativeDir
    val collection = MediaStore.Downloads.EXTERNAL_CONTENT_URI
    return runCatching {
        val selection = "${MediaStore.MediaColumns.DISPLAY_NAME} = ? AND ${MediaStore.MediaColumns.RELATIVE_PATH} = ?"
        context.contentResolver.query(
            collection,
            arrayOf(MediaStore.MediaColumns._ID),
            selection,
            arrayOf(name, relDir),
            null
        )?.use { cursor ->
            if (cursor.moveToFirst()) ContentUris.withAppendedId(
                collection,
                cursor.getLong(cursor.getColumnIndexOrThrow(MediaStore.MediaColumns._ID))
            ) else null
        }
    }.getOrNull()
}

private fun playMedia(context: Context, path: String, audio: Boolean, mode: MediaMode) {
    val uri = findMediaUri(context, path, mode)
    val intent = if (uri != null) {
        Intent(Intent.ACTION_VIEW).setDataAndType(uri, if (audio) "audio/*" else "*/*")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    } else {
        val file = if (path.startsWith("/")) {
            File(path)
        } else {
            val downloadsDir =
                android.os.Environment.getExternalStoragePublicDirectory(android.os.Environment.DIRECTORY_DOWNLOADS)
            File(downloadsDir, path.removePrefix("Download/").removePrefix("Downloads/"))
        }
        if (!file.exists()) {
            Toast.makeText(
                context,
                context.getString(R.string.file_not_found_media_library),
                Toast.LENGTH_LONG
            ).show()
            return
        }
        val fileUri = androidx.core.content.FileProvider.getUriForFile(
            context,
            "${context.packageName}.files",
            file
        )
        Intent(Intent.ACTION_VIEW).setDataAndType(fileUri, if (audio) "audio/*" else "*/*")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }

    runCatching { context.startActivity(intent) }.onFailure {
        Toast.makeText(context, context.getString(R.string.no_app_to_play_file), Toast.LENGTH_LONG)
            .show()
    }
}
