package com.sipun.downly.presentation.screens

import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.InsertDriveFile
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.sipun.downly.R
import com.sipun.downly.data.MediaMode
import com.sipun.downly.data.ScreenState
import com.sipun.downly.presentation.DownlyViewModel
import com.sipun.downly.presentation.theme.DownlyConcentricButton
import com.sipun.downly.presentation.theme.DownlyGlassBottomSheetOverlay
import com.sipun.downly.presentation.theme.DownlySwitch
import com.sipun.downly.presentation.theme.rememberGlassCardBorderStroke
import com.sipun.downly.presentation.theme.FilePlaceholderThumb
import com.sipun.downly.presentation.theme.resolveFileVisual
import com.sipun.downly.presentation.theme.rememberGlassCardTint
import com.sipun.downly.presentation.theme.rememberGlassInnerContainerColor
import com.sipun.downly.utils.formatBytes

@Composable
fun DownloadScreen(
    state: ScreenState,
    vm: DownlyViewModel,
    modifier: Modifier
) {
    val context = LocalContext.current
    val focusManager = androidx.compose.ui.platform.LocalFocusManager.current
    val accentGreen = MaterialTheme.colorScheme.primary

    LaunchedEffect(Unit) {
        focusManager.clearFocus()
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .imePadding(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .animateContentSize(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = rememberGlassCardTint()),
                border = rememberGlassCardBorderStroke()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(accentGreen.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Rounded.Link,
                                contentDescription = null,
                                tint = accentGreen,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Paste a link",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                "YouTube, websites or direct file links",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        val clipboardEmptyMessage = stringResource(R.string.clipboard_empty)
                        Surface(
                            onClick = {
                                val clipboard =
                                    context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                val text =
                                    clipboard.primaryClip?.getItemAt(0)?.coerceToText(context)
                                        ?.toString().orEmpty()
                                if (text.isNotBlank()) vm.setUrl(text.trim())
                                else Toast.makeText(
                                    context,
                                    clipboardEmptyMessage,
                                    Toast.LENGTH_SHORT
                                ).show()
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                1.dp,
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                            )
                        ) {
                            Icon(
                                Icons.Rounded.ContentPaste,
                                contentDescription = "Paste",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .padding(10.dp)
                                    .size(20.dp)
                            )
                        }
                    }

                    val keyboardController =
                        androidx.compose.ui.platform.LocalSoftwareKeyboardController.current

                    OutlinedTextField(
                        value = state.url,
                        onValueChange = vm::setUrl,
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = {
                            Text(
                                "https://...",
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        trailingIcon = {
                            if (state.url.isNotBlank()) {
                                IconButton(onClick = { vm.setUrl("") }) {
                                    Icon(
                                        Icons.Rounded.Close,
                                        contentDescription = "Clear",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = accentGreen,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                            cursorColor = accentGreen,
                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface
                        ),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                        keyboardActions = KeyboardActions(onGo = {
                            keyboardController?.hide()
                            focusManager.clearFocus()
                            vm.fetchInfo()
                        })
                    )

                    DownlyConcentricButton(
                        onClick = {
                            keyboardController?.hide()
                            focusManager.clearFocus()
                            vm.fetchInfo()
                        },
                        modifier = Modifier.fillMaxWidth(),
                        primaryFill = !state.busy && state.url.isNotBlank(),
                        neutral = state.busy || state.url.isBlank(),
                        enabled = !state.busy && state.url.isNotBlank()
                    ) {
                        if (state.busy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.5.dp
                            )
                            val btnText =
                                if (!state.initialized) "Installing libraries..." else "Fetching..."
                            Text(btnText, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        } else {
                            Icon(
                                Icons.Rounded.Download,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Fetch", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        }
                    }

                    if (state.busy) {
                        val subText = if (!state.initialized) {
                            state.message.ifBlank { "Setting up YouTube-DL & FFmpeg for the first time. Please wait..." }
                        } else {
                            "Analyzing link and getting download options..."
                        }
                        Text(
                            subText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else if (
                        state.preview == null &&
                        state.message.isNotBlank() &&
                        state.message !in NON_ERROR_HOME_MESSAGES
                    ) {
                        Text(
                            state.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        if (state.preview == null && !state.busy) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        "Supported Formats",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CategoryCard(
                            icon = Icons.Rounded.PlayArrow,
                            iconTint = MaterialTheme.colorScheme.primary,
                            title = "Video",
                            subtitle = "YT, Insta, X, MKV",
                            modifier = Modifier.weight(1f)
                        )
                        CategoryCard(
                            icon = Icons.Rounded.MusicNote,
                            iconTint = Color(0xFF8C55B5),
                            title = "Audio",
                            subtitle = "MP3, M4A, FLAC",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CategoryCard(
                            icon = Icons.Rounded.FolderZip,
                            iconTint = Color(0xFFF59E0B),
                            title = "Archives",
                            subtitle = "ZIP, RAR, CBR",
                            modifier = Modifier.weight(1f)
                        )
                        CategoryCard(
                            icon = Icons.Rounded.Description,
                            iconTint = Color(0xFF3B82F6),
                            title = "Files",
                            subtitle = "APK, PDF, Images",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        if (state.preview != null && !state.preview.isDirectFile) {
            val preview = state.preview

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = rememberGlassCardTint()),
                    border = BorderStroke(
                        1.dp,
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(width = 110.dp, height = 74.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            if (!preview.thumbnailUrl.isNullOrBlank()) {
                                AsyncImage(
                                    model = preview.thumbnailUrl,
                                    contentDescription = "Thumbnail",
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop
                                )
                            } else {
                                Icon(
                                    Icons.Rounded.Movie,
                                    contentDescription = null,
                                    tint = accentGreen,
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                            if (preview.duration.isNotBlank()) {
                                Surface(
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(4.dp),
                                    shape = RoundedCornerShape(4.dp),
                                    color = Color.Black.copy(alpha = 0.78f)
                                ) {
                                    Text(
                                        preview.duration,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.sp,
                                        modifier = Modifier.padding(
                                            horizontal = 4.dp,
                                            vertical = 2.dp
                                        )
                                    )
                                }
                            }
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                preview.title,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFFFF0000)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Rounded.PlayArrow,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                                val maxQuality =
                                    preview.qualityOptions.firstOrNull()?.quality ?: "1080p"
                                val estBytes = preview.qualityOptions.firstOrNull()?.estimatedBytes
                                val estSizeStr = estBytes?.let { formatBytes(it) } ?: "Unknown size"
                                Text(
                                    "${preview.uploader.ifBlank { "YouTube" }} • $maxQuality • $estSizeStr",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            item {
                val isVideo = state.mode == MediaMode.VIDEO
                val isAudio = state.mode == MediaMode.AUDIO
                val selectedVideoOpt = preview.qualityOptions.firstOrNull {
                    state.quality == "video:${it.formatSelector}" ||
                        (state.quality == "Smart" && it.quality == state.recommendedQuality)
                } ?: preview.qualityOptions.firstOrNull()
                val selectedAudioOpt = preview.audioOptions.firstOrNull {
                    state.quality == "audio:${it.formatId}"
                } ?: preview.audioOptions.firstOrNull()
                val selectedQualityLabel = if (isVideo) {
                    selectedVideoOpt?.quality ?: state.recommendedQuality
                } else {
                    selectedAudioOpt?.quality ?: "Best audio"
                }
                val selectedSizeLabel = if (isVideo) {
                    selectedVideoOpt?.estimatedBytes?.let(::formatBytes)
                } else {
                    selectedAudioOpt?.estimatedBytes?.let(::formatBytes)
                }
                val advancedSummary = if (isVideo) {
                    val subs = if (state.downloadSettings.subtitles) "Subs On" else "Subs Off"
                    "${state.downloadSettings.videoFormat} · ${state.downloadSettings.videoCodec} · $subs"
                } else {
                    "${state.downloadSettings.audioFormat} · ${state.downloadSettings.audioBitrate}"
                }

                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        shape = CircleShape,
                        color = rememberGlassCardTint(),
                        border = rememberGlassCardBorderStroke()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            listOf(
                                Triple(MediaMode.VIDEO, "Video", Icons.Rounded.Movie),
                                Triple(MediaMode.AUDIO, "Audio only", Icons.Rounded.MusicNote)
                            ).forEach { (modeItem, label, icon) ->
                                val selected = state.mode == modeItem
                                Surface(
                                    onClick = { vm.setMode(modeItem) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxSize(),
                                    shape = CircleShape,
                                    color = if (selected) accentGreen.copy(alpha = 0.16f) else Color.Transparent,
                                    border = if (selected) BorderStroke(
                                        0.85.dp,
                                        accentGreen.copy(alpha = 0.30f)
                                    ) else null
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center,
                                        modifier = Modifier.padding(horizontal = 8.dp)
                                    ) {
                                        Icon(
                                            icon,
                                            contentDescription = null,
                                            tint = if (selected) accentGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            label,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (selected) accentGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = rememberGlassCardTint()),
                        border = rememberGlassCardBorderStroke()
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Surface(
                                onClick = { vm.setQualityDropdownExpanded(true) },
                                color = Color.Transparent,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 15.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        "Quality",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            selectedQualityLabel,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        if (!selectedSizeLabel.isNullOrBlank()) {
                                            Text(
                                                "· $selectedSizeLabel",
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = accentGreen
                                            )
                                        }
                                        Icon(
                                            Icons.Rounded.KeyboardArrowDown,
                                            contentDescription = "Choose quality",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }

                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.09f)
                            )

                            Surface(
                                onClick = { vm.setAdvancedExpanded(true) },
                                color = Color.Transparent,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 15.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        "Advanced options",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            advancedSummary,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Icon(
                                            Icons.Rounded.ChevronRight,
                                            contentDescription = "Open advanced options",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    DownlyConcentricButton(
                        onClick = {
                            val qualityParam = if (isVideo) {
                                selectedVideoOpt?.let { "video:${it.formatSelector}" }
                            } else {
                                selectedAudioOpt?.let { "audio:${it.formatId}" }
                            }
                            vm.startDownload(qualityParam)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        height = 52.dp,
                        primaryFill = true
                    ) {
                        Icon(
                            Icons.Rounded.Download,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            if (!selectedSizeLabel.isNullOrBlank()) "Download · $selectedSizeLabel" else "Download",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                    }
                }

                if (state.qualityDropdownExpanded) {
                    DownlyGlassBottomSheetOverlay(
                        onDismissRequest = { vm.setQualityDropdownExpanded(false) }
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                if (isVideo) "Select video quality" else "Select audio quality",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 4.dp)
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (isVideo) {
                                    preview.qualityOptions.forEach { option ->
                                        val isSelected = selectedVideoOpt?.quality == option.quality
                                        val recommended = option.quality == state.recommendedQuality
                                        Surface(
                                            onClick = {
                                                vm.setQuality("video:${option.formatSelector}")
                                                vm.setQualityDropdownExpanded(false)
                                            },
                                            shape = RoundedCornerShape(16.dp),
                                            color = if (isSelected) accentGreen.copy(alpha = 0.16f) else rememberGlassInnerContainerColor(),
                                            border = BorderStroke(
                                                0.85.dp,
                                                if (isSelected) accentGreen.copy(alpha = 0.36f)
                                                else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
                                            ),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    Text(
                                                        if (recommended) "${option.quality} (Recommended)" else option.quality,
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = if (isSelected) accentGreen else MaterialTheme.colorScheme.onSurface
                                                    )
                                                    if (isSelected) {
                                                        Icon(
                                                            Icons.Rounded.Check,
                                                            contentDescription = null,
                                                            tint = accentGreen,
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                    }
                                                }
                                                Text(
                                                    option.estimatedBytes?.let(::formatBytes) ?: "—",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = if (isSelected) accentGreen else MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                } else {
                                    preview.audioOptions.forEach { option ->
                                        val isSelected = selectedAudioOpt?.formatId == option.formatId
                                        Surface(
                                            onClick = {
                                                vm.setQuality("audio:${option.formatId}")
                                                vm.setQualityDropdownExpanded(false)
                                            },
                                            shape = RoundedCornerShape(16.dp),
                                            color = if (isSelected) accentGreen.copy(alpha = 0.16f) else rememberGlassInnerContainerColor(),
                                            border = BorderStroke(
                                                0.85.dp,
                                                if (isSelected) accentGreen.copy(alpha = 0.36f)
                                                else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
                                            ),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(
                                                    option.quality,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = if (isSelected) accentGreen else MaterialTheme.colorScheme.onSurface
                                                )
                                                Text(
                                                    option.estimatedBytes?.let(::formatBytes) ?: "—",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = if (isSelected) accentGreen else MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            DownlyConcentricButton(
                                onClick = { vm.setQualityDropdownExpanded(false) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp, bottom = 8.dp)
                            ) {
                                Text("Close", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }

                if (state.advancedExpanded) {
                    DownlyGlassBottomSheetOverlay(
                        onDismissRequest = { vm.setAdvancedExpanded(false) }
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "Advanced options",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                TextButton(onClick = { vm.setDownloadSettings(com.sipun.downly.data.DownloadSettings()) }) {
                                    Text("Reset", color = accentGreen, fontWeight = FontWeight.SemiBold)
                                }
                            }
                            AdvancedDownloadSettingsSheetContent(
                                mode = state.mode,
                                settings = state.downloadSettings,
                                onSettingsChange = vm::setDownloadSettings
                            )
                            DownlyConcentricButton(
                                onClick = { vm.setAdvancedExpanded(false) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp, bottom = 8.dp)
                            ) {
                                Text("Done", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }

        if (state.preview != null && state.preview.isDirectFile) {
            val preview = state.preview

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = rememberGlassCardTint()),
                    border = BorderStroke(
                        1.dp,
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                    )
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            val directVisual = remember(preview.fileExtension, preview.mimeType) {
                                resolveFileVisual(preview.fileExtension, preview.mimeType, MediaMode.FILE)
                            }
                            FilePlaceholderThumb(
                                visual = directVisual,
                                modifier = Modifier.size(62.dp),
                                cornerRadius = 15.dp,
                                iconSize = 26.dp
                            )

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    state.customFileName.ifBlank { preview.directFileName },
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = accentGreen.copy(alpha = 0.2f)
                                    ) {
                                        Text(
                                            preview.fileCategory,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = accentGreen,
                                            modifier = Modifier.padding(
                                                horizontal = 8.dp,
                                                vertical = 3.dp
                                            )
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainer
                                    ) {
                                        Text(
                                            preview.fileSize?.let { formatBytes(it) } ?: "Unknown size",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(
                                                horizontal = 8.dp,
                                                vertical = 3.dp
                                            )
                                        )
                                    }
                                    if (preview.resumable == true) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = accentGreen.copy(alpha = 0.14f)
                                        ) {
                                            Text(
                                                "Resumable",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = accentGreen,
                                                modifier = Modifier.padding(
                                                    horizontal = 8.dp,
                                                    vertical = 3.dp
                                                )
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        val infoRows = buildList {
                            add("Type" to preview.mimeType.ifBlank { "application/octet-stream" })
                            if (preview.sourceHost.isNotBlank()) add("Source" to preview.sourceHost)
                            when (preview.resumable) {
                                true -> add("Resume" to "Supported")
                                false -> add("Resume" to "Not supported")
                                null -> {}
                            }
                            if (preview.lastModified.isNotBlank()) add("Updated" to preview.lastModified)
                        }
                        if (infoRows.isNotEmpty()) {
                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                infoRows.forEach { (label, value) ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            label,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            value,
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Download to",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                        shape = RoundedCornerShape(14.dp),
                        color = rememberGlassCardTint(),
                        border = BorderStroke(
                            1.dp,
                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.Folder,
                                    contentDescription = null,
                                    tint = accentGreen,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    state.downloadLocation,
                                    fontWeight = FontWeight.SemiBold,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Icon(
                                Icons.Rounded.ChevronRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "File name",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    OutlinedTextField(
                        value = state.customFileName,
                        onValueChange = vm::setCustomFileName,
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        leadingIcon = {
                            Icon(
                                Icons.Rounded.Edit,
                                contentDescription = "Edit",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = accentGreen,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                            cursorColor = accentGreen,
                            focusedContainerColor = rememberGlassCardTint(),
                            unfocusedContainerColor = rememberGlassCardTint()
                        )
                    )
                }
            }

            item {
                DownlyConcentricButton(
                    onClick = vm::startBestDownload,
                    modifier = Modifier.fillMaxWidth(),
                    height = 52.dp,
                    primaryFill = true
                ) {
                    Icon(
                        Icons.Rounded.Download,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Text("Download", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }
            }
        }
    }
}


@Composable
private fun AdvancedDownloadSettingsSheetContent(
    mode: MediaMode,
    settings: com.sipun.downly.data.DownloadSettings,
    onSettingsChange: (com.sipun.downly.data.DownloadSettings) -> Unit
) {
    val showVideo = mode == MediaMode.VIDEO
    val showAudio = mode == MediaMode.AUDIO

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = rememberGlassInnerContainerColor(),
        border = BorderStroke(0.85.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.09f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            if (showVideo) {
                SettingRow(
                    "Container",
                    settings.videoFormat,
                    listOf("Auto", "MP4", "MKV", "WebM")
                ) {
                    onSettingsChange(settings.copy(videoFormat = it))
                }
                SettingRow(
                    "Video codec",
                    settings.videoCodec,
                    listOf("Auto", "H.264", "H.265", "AV1")
                ) {
                    onSettingsChange(settings.copy(videoCodec = it))
                }
                SettingRow(
                    "FPS preference",
                    settings.videoFps,
                    listOf("Original", "30 fps", "60 fps")
                ) {
                    onSettingsChange(settings.copy(videoFps = it))
                }
                SettingRow(
                    "Audio codec",
                    settings.videoAudioCodec,
                    listOf("Original", "AAC", "Opus")
                ) {
                    onSettingsChange(settings.copy(videoAudioCodec = it))
                }
                SettingToggleRow("Subtitles", settings.subtitles) {
                    onSettingsChange(
                        settings.copy(
                            subtitles = it
                        )
                    )
                }
                SettingToggleRow("Embed thumbnail", settings.videoThumbnail) {
                    onSettingsChange(
                        settings.copy(videoThumbnail = it)
                    )
                }
                SettingToggleRow("Embed metadata", settings.videoMetadata) {
                    onSettingsChange(
                        settings.copy(videoMetadata = it)
                    )
                }
            }
            if (showAudio) {
                SettingRow(
                    "Format",
                    settings.audioFormat,
                    listOf("MP3", "M4A", "AAC", "FLAC", "WAV", "Opus")
                ) {
                    onSettingsChange(settings.copy(audioFormat = it))
                }
                SettingRow(
                    "Bitrate",
                    settings.audioBitrate,
                    listOf("96 kbps", "128 kbps", "192 kbps", "256 kbps", "320 kbps")
                ) {
                    onSettingsChange(settings.copy(audioBitrate = it))
                }
                SettingRow(
                    "Sample rate",
                    settings.audioSampleRate,
                    listOf("Original", "44.1 kHz", "48 kHz")
                ) {
                    onSettingsChange(settings.copy(audioSampleRate = it))
                }
                SettingRow(
                    "Channels",
                    settings.audioChannels,
                    listOf("Original", "Stereo", "Mono")
                ) {
                    onSettingsChange(settings.copy(audioChannels = it))
                }
                SettingToggleRow("Normalize volume", settings.normalizeAudio) {
                    onSettingsChange(
                        settings.copy(normalizeAudio = it)
                    )
                }
                SettingToggleRow("Embed thumbnail", settings.audioThumbnail) {
                    onSettingsChange(
                        settings.copy(audioThumbnail = it)
                    )
                }
                SettingToggleRow("Embed metadata", settings.audioMetadata) {
                    onSettingsChange(
                        settings.copy(audioMetadata = it)
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingRow(
    label: String,
    value: String,
    options: List<String>,
    onSelect: (String) -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 40.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            label,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Box {
            Surface(
                onClick = { menuExpanded = true },
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                border = BorderStroke(0.85.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f))
            ) {
                Row(
                    modifier = Modifier.padding(start = 12.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        value,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Icon(
                        Icons.Rounded.ArrowDropDown,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            DropdownMenu(
                expanded = menuExpanded,
                onDismissRequest = { menuExpanded = false },
                shape = RoundedCornerShape(18.dp),
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.96f),
                border = BorderStroke(0.85.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                tonalElevation = 0.dp,
                shadowElevation = 12.dp
            ) {
                options.forEach { option ->
                    val selected = option == value
                    DropdownMenuItem(
                        modifier = Modifier
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                                else Color.Transparent
                            ),
                        text = {
                            Text(
                                option,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (selected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurface
                            )
                        },
                        trailingIcon = if (selected) {
                            {
                                Icon(
                                    Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        } else null,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        onClick = { onSelect(option); menuExpanded = false }
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingToggleRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 40.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
        DownlySwitch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

private val NON_ERROR_HOME_MESSAGES = setOf(
    "Downloader ready",
    "Starting downloader…",
    "Direct file link ready",
    "Media details ready",
    "Added to download queue",
    "Download cancelled",
    "Download and file removed",
    "Download removed from list",
    "This file is already downloaded. Choose whether to replace it.",
    "Replacing existing file…",
    "Existing file replaced",
    "Kept the existing download",
    "This link is already active."
)

@Composable
private fun CategoryCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.height(72.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = rememberGlassCardTint()),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(iconTint.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    title,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    fontSize = 11.sp
                )
            }
        }
    }
}
