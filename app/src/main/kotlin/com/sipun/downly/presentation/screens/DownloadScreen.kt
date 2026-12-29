package com.sipun.downly.presentation.screens

import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.material.icons.rounded.Remove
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
import com.sipun.downly.presentation.theme.downlyCardBorder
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
            }
        }

        if (state.preview != null && state.preview.isDirectFile) {
            val preview = state.preview
            val isTorrentPreview = preview.fileCategory == "Torrents"
            val selectedTorrentFiles = preview.torrentFiles.filter {
                state.selectedTorrentFileIndices.contains(it.index)
            }
            val singleTorrentFile = isTorrentPreview && selectedTorrentFiles.size == 1
            val selectedTorrentBytes = selectedTorrentFiles.sumOf { it.sizeBytes }
            val torrentSavePath = if (singleTorrentFile) {
                "${state.downloadLocation}/${selectedTorrentFiles.first().name}"
            } else {
                state.downloadLocation
            }

            if (isTorrentPreview) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = rememberGlassCardTint()),
                        border = rememberGlassCardBorderStroke()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                val torrentVisual = remember(preview.fileExtension, preview.mimeType) {
                                    resolveFileVisual("torrent", preview.mimeType, MediaMode.FILE)
                                }
                                FilePlaceholderThumb(
                                    visual = torrentVisual,
                                    modifier = Modifier.size(50.dp),
                                    cornerRadius = 14.dp,
                                    iconSize = 24.dp,
                                    showBadge = false
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        state.customFileName.ifBlank { preview.directFileName },
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val hasPeerStats = preview.torrentSeeds != null || preview.torrentPeers != null
                                    val metaSummary = buildList {
                                        val sizeValue = if (selectedTorrentBytes > 0L) selectedTorrentBytes else preview.fileSize
                                        sizeValue?.let { add(formatBytes(it)) }
                                        if (preview.torrentFiles.isNotEmpty()) {
                                            add("${preview.torrentFiles.size} file${if (preview.torrentFiles.size == 1) "" else "s"}")
                                        }
                                        if (!hasPeerStats) add("Magnet")
                                    }.joinToString(" · ")
                                    Text(
                                        metaSummary.ifBlank { "Magnet" },
                                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (hasPeerStats) {
                                        Text(
                                            com.sipun.downly.utils.formatTorrentPeers(
                                                preview.torrentSeeds ?: 0,
                                                preview.torrentPeers ?: 0
                                            ),
                                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                            color = accentGreen
                                        )
                                    }
                                }
                            }
                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.Folder,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    torrentSavePath,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            } else {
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
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        if (isTorrentPreview && !singleTorrentFile) "Folder name" else "File name",
                        fontWeight = if (isTorrentPreview) FontWeight.SemiBold else FontWeight.Bold,
                        style = if (isTorrentPreview) MaterialTheme.typography.labelLarge else MaterialTheme.typography.titleMedium,
                        color = if (isTorrentPreview) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
                    )
                    OutlinedTextField(
                        value = state.customFileName,
                        onValueChange = vm::setCustomFileName,
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        leadingIcon = if (isTorrentPreview) null else {
                            {
                                Icon(
                                    Icons.Rounded.Edit,
                                    contentDescription = "Edit",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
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

            if (isTorrentPreview) {
                if (preview.torrentFiles.isEmpty() && state.message == "Finding files…") {
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = rememberGlassCardTint(),
                            border = downlyCardBorder()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = accentGreen
                                )
                                Text(
                                    "Finding files…",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
                if (preview.torrentFiles.isNotEmpty()) {
                    item {
                        var filesExpanded by remember { mutableStateOf(false) }
                        var expandedFolders by remember(preview.url) { mutableStateOf(setOf<String>()) }
                        val selectedCount = state.selectedTorrentFileIndices.size
                        val totalCount = preview.torrentFiles.size
                        val fileGroups = remember(preview.torrentFiles) {
                            com.sipun.downly.utils.groupTorrentFiles(preview.torrentFiles)
                        }
                        val hasSubfolders = fileGroups.any { it.folderPath.isNotEmpty() }
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .animateContentSize(),
                            shape = RoundedCornerShape(20.dp),
                            color = rememberGlassCardTint(),
                            border = downlyCardBorder()
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable { filesExpanded = !filesExpanded }
                                            .padding(vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            "Files ($selectedCount/$totalCount)",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Icon(
                                            if (filesExpanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                                            contentDescription = if (filesExpanded) "Collapse files" else "Expand files",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                                    ) {
                                        Text(
                                            "All",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold,
                                            color = accentGreen,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .clickable { vm.setAllTorrentFilesSelected(true) }
                                                .padding(horizontal = 4.dp, vertical = 2.dp)
                                        )
                                        Text(
                                            "None",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .clickable { vm.setAllTorrentFilesSelected(false) }
                                                .padding(horizontal = 4.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                if (filesExpanded) {
                                    HorizontalDivider(
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
                                    )
                                    LazyColumn(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(max = if (hasSubfolders) 320.dp else 260.dp),
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp)
                                    ) {
                                        if (!hasSubfolders) {
                                            items(
                                                items = preview.torrentFiles,
                                                key = { it.index }
                                            ) { file ->
                                                TorrentFileRow(
                                                    file = file,
                                                    checked = state.selectedTorrentFileIndices.contains(file.index),
                                                    accentGreen = accentGreen,
                                                    indented = false,
                                                    showDivider = file.index != preview.torrentFiles.last().index,
                                                    onToggle = { vm.toggleTorrentFile(file.index) }
                                                )
                                            }
                                        } else {
                                            fileGroups.forEachIndexed { groupIdx, group ->
                                                val isLastGroup = groupIdx == fileGroups.lastIndex
                                                if (group.folderPath.isEmpty()) {
                                                    items(
                                                        items = group.files,
                                                        key = { it.index }
                                                    ) { file ->
                                                        TorrentFileRow(
                                                            file = file,
                                                            checked = state.selectedTorrentFileIndices.contains(file.index),
                                                            accentGreen = accentGreen,
                                                            indented = false,
                                                            showDivider = !isLastGroup || file.index != group.files.last().index,
                                                            onToggle = { vm.toggleTorrentFile(file.index) }
                                                        )
                                                    }
                                                } else {
                                                    val folderIndices = group.files.map { it.index }.toSet()
                                                    val folderSelectedCount = folderIndices.count { state.selectedTorrentFileIndices.contains(it) }
                                                    val allInFolder = folderSelectedCount == group.files.size
                                                    val someInFolder = folderSelectedCount in 1 until group.files.size
                                                    val isFolderOpen = expandedFolders.contains(group.folderPath)
                                                    item(key = "dir:${group.folderPath}") {
                                                        Column {
                                                            Row(
                                                                modifier = Modifier
                                                                    .fillMaxWidth()
                                                                    .clickable {
                                                                        expandedFolders = if (isFolderOpen) {
                                                                            expandedFolders - group.folderPath
                                                                        } else {
                                                                            expandedFolders + group.folderPath
                                                                        }
                                                                    }
                                                                    .padding(vertical = 10.dp),
                                                                verticalAlignment = Alignment.CenterVertically,
                                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                                            ) {
                                                                Box(
                                                                    modifier = Modifier
                                                                        .clip(CircleShape)
                                                                        .clickable {
                                                                            vm.setTorrentFilesSelected(folderIndices, !allInFolder)
                                                                        }
                                                                ) {
                                                                    TorrentCheckCircle(
                                                                        checked = allInFolder,
                                                                        partial = someInFolder,
                                                                        accentGreen = accentGreen
                                                                    )
                                                                }
                                                                Icon(
                                                                    Icons.Rounded.Folder,
                                                                    contentDescription = null,
                                                                    tint = if (folderSelectedCount > 0) accentGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                                                                    modifier = Modifier.size(18.dp)
                                                                )
                                                                Column(modifier = Modifier.weight(1f)) {
                                                                    Text(
                                                                        group.folderPath,
                                                                        style = MaterialTheme.typography.bodySmall,
                                                                        fontWeight = FontWeight.SemiBold,
                                                                        color = MaterialTheme.colorScheme.onSurface,
                                                                        maxLines = 1,
                                                                        overflow = TextOverflow.Ellipsis
                                                                    )
                                                                    Text(
                                                                        "$folderSelectedCount/${group.files.size} · ${formatBytes(group.totalBytes)}",
                                                                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                                    )
                                                                }
                                                                Icon(
                                                                    if (isFolderOpen) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                                                                    contentDescription = if (isFolderOpen) "Collapse folder" else "Expand folder",
                                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                                    modifier = Modifier.size(18.dp)
                                                                )
                                                            }
                                                            if (isFolderOpen || !isLastGroup) {
                                                                HorizontalDivider(
                                                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
                                                                )
                                                            }
                                                        }
                                                    }
                                                    if (isFolderOpen) {
                                                        items(
                                                            items = group.files,
                                                            key = { it.index }
                                                        ) { file ->
                                                            TorrentFileRow(
                                                                file = file,
                                                                checked = state.selectedTorrentFileIndices.contains(file.index),
                                                                accentGreen = accentGreen,
                                                                indented = true,
                                                                showDivider = !isLastGroup || file.index != group.files.last().index,
                                                                onToggle = { vm.toggleTorrentFile(file.index) }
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
                    }
                }
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        color = rememberGlassCardTint(),
                        border = downlyCardBorder()
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                        ) {
                            SettingToggleRow(
                                label = "Sequential",
                                subtitle = "Download in order",
                                checked = state.torrentSequential,
                                onCheckedChange = vm::setTorrentSequential
                            )
                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
                            )
                            SettingToggleRow(
                                label = "Seed after finish",
                                checked = state.torrentSeed,
                                onCheckedChange = vm::setTorrentSeed
                            )
                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { vm.setAdvancedExpanded(true) }
                                    .padding(vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.Tune,
                                        contentDescription = null,
                                        tint = accentGreen,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        "Cover & tags",
                                        fontWeight = FontWeight.SemiBold,
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                }
                                Icon(
                                    Icons.Rounded.ChevronRight,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            val canCustomizeDirect = !isTorrentPreview && com.sipun.downly.utils.isDirectMediaCustomizable(preview)
            if (canCustomizeDirect) {
                item {
                    val directMode = if (!isTorrentPreview && com.sipun.downly.utils.isDirectAudioFile(preview)) MediaMode.AUDIO else MediaMode.VIDEO
                    val effectiveDirect = remember(state.downloadSettings, state.mediaDefaults) {
                        com.sipun.downly.utils.resolveEffectiveSettings(state.downloadSettings, state.mediaDefaults)
                    }
                    val lockedDirectCount = remember(state.mediaDefaults, directMode) {
                        com.sipun.downly.utils.lockedDefaultCount(state.mediaDefaults, directMode)
                    }
                    val willReencode = remember(effectiveDirect, directMode, isTorrentPreview) {
                        !isTorrentPreview && com.sipun.downly.utils.requiresReencode(effectiveDirect, directMode)
                    }
                    Surface(
                        onClick = { vm.setAdvancedExpanded(true) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = rememberGlassCardTint(),
                        border = downlyCardBorder()
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.Tune,
                                        contentDescription = null,
                                        tint = accentGreen,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Column {
                                        Text(
                                            "Advanced options",
                                            fontWeight = FontWeight.SemiBold,
                                            style = MaterialTheme.typography.titleSmall
                                        )
                                        Text(
                                            when {
                                                isTorrentPreview -> "Custom thumbnail & metadata"
                                                lockedDirectCount > 0 -> "$lockedDirectCount locked in Settings · FFmpeg, thumb & tags"
                                                else -> "FFmpeg, custom thumbnail & metadata"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Icon(
                                    Icons.Rounded.ChevronRight,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (willReencode) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = Color(0xFFF59E0B).copy(alpha = 0.14f),
                                    border = BorderStroke(0.75.dp, Color(0xFFF59E0B).copy(alpha = 0.34f))
                                ) {
                                    Text(
                                        "Re-encode active: codec, FPS or bitrate changes use CPU & battery after download.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFFFBBF24),
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                val isTorrentWithFiles = preview.fileCategory == "Torrents" && preview.torrentFiles.isNotEmpty()
                val selectedTorrentBytes = if (isTorrentWithFiles) {
                    preview.torrentFiles
                        .filter { state.selectedTorrentFileIndices.contains(it.index) }
                        .sumOf { it.sizeBytes }
                } else 0L
                val canStart = !isTorrentWithFiles || state.selectedTorrentFileIndices.isNotEmpty()
                DownlyConcentricButton(
                    onClick = vm::startBestDownload,
                    enabled = canStart,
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
                        when {
                            isTorrentWithFiles && !canStart -> "Pick a file"
                            isTorrentWithFiles && selectedTorrentFiles.size == 1 && selectedTorrentBytes > 0L ->
                                "Download · ${formatBytes(selectedTorrentBytes)}"
                            isTorrentWithFiles && selectedTorrentBytes > 0L ->
                                "Download ${selectedTorrentFiles.size} files · ${formatBytes(selectedTorrentBytes)}"
                            else -> "Download"
                        },
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                }
            }
        }
    }

    if (state.advancedExpanded && state.preview != null) {
        val sheetMode = if (state.preview.isDirectFile && com.sipun.downly.utils.isDirectAudioFile(state.preview)) {
            MediaMode.AUDIO
        } else if (state.preview.isDirectFile) {
            MediaMode.VIDEO
        } else {
            state.mode
        }
        DownlyGlassBottomSheetOverlay(
            onDismissRequest = { vm.setAdvancedExpanded(false) }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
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
                    mode = sheetMode,
                    settings = state.downloadSettings,
                    defaults = state.mediaDefaults,
                    isDirectFile = state.preview.isDirectFile,
                    thumbnailAndMetadataOnly = state.preview.fileCategory == "Torrents",
                    onSettingsChange = vm::setDownloadSettings,
                    onOpenSettings = {
                        vm.setAdvancedExpanded(false)
                        vm.setTab(6)
                    }
                )
                DownlyConcentricButton(
                    onClick = { vm.setAdvancedExpanded(false) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp, bottom = 8.dp),
                    primaryFill = true
                ) {
                    Text("Done", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}


@Composable
private fun AdvancedDownloadSettingsSheetContent(
    mode: MediaMode,
    settings: com.sipun.downly.data.DownloadSettings,
    defaults: com.sipun.downly.data.MediaDefaults = com.sipun.downly.data.MediaDefaults(),
    isDirectFile: Boolean = false,
    thumbnailAndMetadataOnly: Boolean = false,
    onSettingsChange: (com.sipun.downly.data.DownloadSettings) -> Unit,
    onOpenSettings: () -> Unit = {}
) {
    val showVideo = mode == MediaMode.VIDEO
    val showAudio = mode == MediaMode.AUDIO
    val embedThumbEnabled = when (defaults.embedThumbnail) {
        "On" -> true
        "Off" -> false
        else -> if (showAudio) settings.audioThumbnail else settings.videoThumbnail
    }
    val embedMetaEnabled = when (defaults.embedMetadata) {
        "On" -> true
        "Off" -> false
        else -> if (showAudio) settings.audioMetadata else settings.videoMetadata
    }
    val lockedCount = remember(defaults, mode) {
        com.sipun.downly.utils.lockedDefaultCount(defaults, mode)
    }
    val thumbContext = LocalContext.current
    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            val savedPath = com.sipun.downly.utils.savePickedThumbnailToAppStorage(thumbContext, uri)
            onSettingsChange(
                settings.copy(
                    customThumbnailSource = "FILE",
                    customThumbnailUri = savedPath ?: uri.toString()
                )
            )
        }
    }

    if (lockedCount > 0 && !thumbnailAndMetadataOnly) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
            border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.30f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    "$lockedCount option${if (lockedCount > 1) "s" else ""} hidden by Settings defaults",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                TextButton(
                    onClick = onOpenSettings,
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
                ) {
                    Text("Change", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                }
            }
        }
    }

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
                if (!thumbnailAndMetadataOnly) {
                    if (defaults.videoFormat == "ASK") {
                        SettingRow(
                            "Container",
                            settings.videoFormat,
                            listOf("Auto", "MP4", "MKV", "MOV", "WebM", "AVI"),
                            speedTag = if (isDirectFile) "Fast" else null
                        ) { onSettingsChange(settings.copy(videoFormat = it)) }
                    }
                    if (defaults.videoCodec == "ASK") {
                        SettingRow(
                            "Video codec",
                            settings.videoCodec,
                            listOf("Auto", "H.264", "H.265", "VP9", "AV1 (SVT)"),
                            speedTag = if (isDirectFile) "Re-encode" else null
                        ) { onSettingsChange(settings.copy(videoCodec = it)) }
                    }
                    if (defaults.videoFps == "ASK") {
                        SettingRow(
                            "FPS preference",
                            settings.videoFps,
                            listOf("Original", "30 fps", "60 fps"),
                            speedTag = if (isDirectFile) "Re-encode" else null
                        ) { onSettingsChange(settings.copy(videoFps = it)) }
                    }
                    if (isDirectFile && (settings.videoCodec != "Auto" || defaults.videoCodec != "ASK" || settings.videoFps != "Original" || defaults.videoFps != "ASK")) {
                        SettingRow(
                            "Quality (CRF)",
                            settings.videoQuality,
                            listOf("High (18)", "Balanced (23)", "Small (28)")
                        ) { onSettingsChange(settings.copy(videoQuality = it)) }
                        SettingRow(
                            "Encoding preset",
                            settings.videoPreset,
                            listOf("Ultrafast", "Fast", "Medium", "Slow")
                        ) { onSettingsChange(settings.copy(videoPreset = it)) }
                    }
                    if (defaults.videoAudioCodec == "ASK") {
                        SettingRow(
                            "Audio codec",
                            settings.videoAudioCodec,
                            listOf("Original", "AAC", "Opus", "MP3", "FLAC"),
                            speedTag = if (isDirectFile) "Re-encode" else null
                        ) { onSettingsChange(settings.copy(videoAudioCodec = it)) }
                    }
                    if (isDirectFile) {
                        SettingToggleRow("Remove subtitles", settings.dropSubtitles) {
                            onSettingsChange(settings.copy(dropSubtitles = it))
                        }
                    } else {
                        SettingToggleRow("Subtitles", settings.subtitles) {
                            onSettingsChange(settings.copy(subtitles = it))
                        }
                    }
                }
                if (defaults.embedThumbnail == "ASK") {
                    SettingToggleRow("Embed thumbnail", settings.videoThumbnail) {
                        onSettingsChange(settings.copy(videoThumbnail = it))
                    }
                }
                if (defaults.embedMetadata == "ASK") {
                    SettingToggleRow("Embed metadata", settings.videoMetadata) {
                        onSettingsChange(settings.copy(videoMetadata = it))
                    }
                }
            }
            if (showAudio) {
                if (defaults.audioFormat == "ASK") {
                    SettingRow(
                        "Format",
                        settings.audioFormat,
                        listOf("MP3", "M4A", "AAC", "FLAC", "OGG", "WAV", "Opus"),
                        speedTag = if (isDirectFile) "Re-encode" else null
                    ) { onSettingsChange(settings.copy(audioFormat = it)) }
                }
                if (defaults.audioBitrate == "ASK") {
                    SettingRow(
                        "Bitrate",
                        settings.audioBitrate,
                        listOf("Original", "96 kbps", "128 kbps", "192 kbps", "256 kbps", "320 kbps"),
                        speedTag = if (isDirectFile) "Re-encode" else null
                    ) { onSettingsChange(settings.copy(audioBitrate = it)) }
                }
                if (!isDirectFile) {
                    SettingRow(
                        "Sample rate",
                        settings.audioSampleRate,
                        listOf("Original", "44.1 kHz", "48 kHz")
                    ) { onSettingsChange(settings.copy(audioSampleRate = it)) }
                    SettingRow(
                        "Channels",
                        settings.audioChannels,
                        listOf("Original", "Stereo", "Mono")
                    ) { onSettingsChange(settings.copy(audioChannels = it)) }
                }
                if (defaults.normalizeAudio == "ASK") {
                    SettingToggleRow("Normalize volume", settings.normalizeAudio) {
                        onSettingsChange(settings.copy(normalizeAudio = it))
                    }
                }
                if (defaults.embedThumbnail == "ASK") {
                    SettingToggleRow("Embed thumbnail", settings.audioThumbnail) {
                        onSettingsChange(settings.copy(audioThumbnail = it))
                    }
                }
                if (defaults.embedMetadata == "ASK") {
                    SettingToggleRow("Embed metadata", settings.audioMetadata) {
                        onSettingsChange(settings.copy(audioMetadata = it))
                    }
                }
            }
        }
    }

    if (embedThumbEnabled) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = rememberGlassInnerContainerColor(),
        border = BorderStroke(0.85.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.09f))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                "Custom thumbnail",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            val sources = listOf("DEFAULT" to "Default", "URL" to "Link URL", "FILE" to "Choose file")
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f),
                border = BorderStroke(0.85.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    sources.forEach { (key, label) ->
                        val active = settings.customThumbnailSource == key
                        Surface(
                            onClick = { onSettingsChange(settings.copy(customThumbnailSource = key)) },
                            modifier = Modifier.weight(1f),
                            shape = CircleShape,
                            color = if (active) MaterialTheme.colorScheme.primary else Color.Transparent
                        ) {
                            Text(
                                label,
                                textAlign = TextAlign.Center,
                                fontSize = 11.5.sp,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 7.dp)
                            )
                        }
                    }
                }
            }
            if (settings.customThumbnailSource == "URL") {
                var thumbUrlText by remember { mutableStateOf(settings.customThumbnailUrl) }
                LaunchedEffect(settings.customThumbnailUrl) {
                    if (settings.customThumbnailUrl.isEmpty() && thumbUrlText.isNotEmpty()) {
                        thumbUrlText = ""
                    }
                }
                OutlinedTextField(
                    value = thumbUrlText,
                    onValueChange = {
                        thumbUrlText = it
                        onSettingsChange(settings.copy(customThumbnailUrl = it))
                    },
                    placeholder = { Text("https://example.com/poster.jpg") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            } else if (settings.customThumbnailSource == "FILE") {
                DownlyConcentricButton(
                    onClick = { imagePicker.launch("image/*") },
                    modifier = Modifier.fillMaxWidth(),
                    height = 44.dp,
                    neutral = true
                ) {
                    Text(
                        if (settings.customThumbnailUri.isBlank()) "Pick image from device" else "Change selected image",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp
                    )
                }
            }
            val thumbModel: Any? = when (settings.customThumbnailSource) {
                "URL" -> settings.customThumbnailUrl.takeIf { it.isNotBlank() }
                "FILE" -> settings.customThumbnailUri.takeIf { it.isNotBlank() }?.let { raw ->
                    if (raw.startsWith("/")) java.io.File(raw) else raw
                }
                else -> null
            }
            if (thumbModel != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AsyncImage(
                        model = thumbModel,
                        contentDescription = "Custom thumbnail preview",
                        modifier = Modifier
                            .size(width = 56.dp, height = 40.dp)
                            .clip(RoundedCornerShape(8.dp)),
                        contentScale = ContentScale.Crop
                    )
                    Text(
                        "Will convert to JPG and embed",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = {
                        try {
                            java.io.File(thumbContext.filesDir, "custom_cover.jpg").delete()
                        } catch (_: Exception) {
                        }
                        onSettingsChange(
                            settings.copy(
                                customThumbnailSource = "DEFAULT",
                                customThumbnailUrl = "",
                                customThumbnailUri = ""
                            )
                        )
                    }) {
                        Text("Clear", color = Color(0xFFEF4444), fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
    }

    if (embedMetaEnabled) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = rememberGlassInnerContainerColor(),
        border = BorderStroke(0.85.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.09f))
    ) {
        val meta = settings.customMetadata
        var titleText by remember { mutableStateOf(meta.title) }
        var videoTitleText by remember { mutableStateOf(meta.videoTitle) }
        var audioTitleText by remember { mutableStateOf(meta.audioTitle) }
        var subtitleTitleText by remember { mutableStateOf(meta.subtitleTitle) }
        var artistText by remember { mutableStateOf(meta.artist) }
        var yearText by remember { mutableStateOf(meta.year) }
        var albumText by remember { mutableStateOf(meta.album) }
        var genreText by remember { mutableStateOf(meta.genre) }
        var commentText by remember { mutableStateOf(meta.comment) }
        LaunchedEffect(meta) {
            if (!meta.hasAnyValue()) {
                titleText = ""
                videoTitleText = ""
                audioTitleText = ""
                subtitleTitleText = ""
                artistText = ""
                yearText = ""
                albumText = ""
                genreText = ""
                commentText = ""
            }
        }
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                if (showVideo) "Video metadata" else "Audio metadata",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            if (!showVideo) {
                OutlinedTextField(
                    value = titleText,
                    onValueChange = {
                        titleText = it
                        onSettingsChange(settings.copy(customMetadata = settings.customMetadata.copy(title = it)))
                    },
                    label = { Text("Title") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (showVideo) {
                OutlinedTextField(
                    value = videoTitleText,
                    onValueChange = {
                        videoTitleText = it
                        onSettingsChange(settings.copy(customMetadata = settings.customMetadata.copy(videoTitle = it)))
                    },
                    label = { Text("Video track title") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = audioTitleText,
                    onValueChange = {
                        audioTitleText = it
                        onSettingsChange(settings.copy(customMetadata = settings.customMetadata.copy(audioTitle = it)))
                    },
                    label = { Text("Audio track title") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = subtitleTitleText,
                    onValueChange = {
                        subtitleTitleText = it
                        onSettingsChange(settings.copy(customMetadata = settings.customMetadata.copy(subtitleTitle = it)))
                    },
                    label = { Text("Subtitle track title") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    "Blank fields remove existing tags (e.g. old video, audio and subtitle titles).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = artistText,
                        onValueChange = {
                            artistText = it
                            onSettingsChange(settings.copy(customMetadata = settings.customMetadata.copy(artist = it)))
                        },
                        label = { Text("Artist") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1.3f)
                    )
                    OutlinedTextField(
                        value = yearText,
                        onValueChange = {
                            val trimmed = it.take(4)
                            yearText = trimmed
                            onSettingsChange(settings.copy(customMetadata = settings.customMetadata.copy(year = trimmed)))
                        },
                        label = { Text("Year") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(0.7f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = albumText,
                        onValueChange = {
                            albumText = it
                            onSettingsChange(settings.copy(customMetadata = settings.customMetadata.copy(album = it)))
                        },
                        label = { Text("Album") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = genreText,
                        onValueChange = {
                            genreText = it
                            onSettingsChange(settings.copy(customMetadata = settings.customMetadata.copy(genre = it)))
                        },
                        label = { Text("Genre") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = commentText,
                    onValueChange = {
                        commentText = it
                        onSettingsChange(settings.copy(customMetadata = settings.customMetadata.copy(comment = it)))
                    },
                    label = { Text("Comment") },
                    maxLines = 2,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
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
    speedTag: String? = null,
    onSelect: (String) -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 40.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (speedTag != null) {
                val tagColor = if (speedTag == "Fast") Color(0xFF22C55E) else Color(0xFFF59E0B)
                Surface(
                    shape = CircleShape,
                    color = tagColor.copy(alpha = 0.14f),
                    border = BorderStroke(0.75.dp, tagColor.copy(alpha = 0.34f))
                ) {
                    Text(
                        speedTag,
                        color = tagColor,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                    )
                }
            }
        }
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
private fun TorrentCheckCircle(
    checked: Boolean,
    partial: Boolean,
    accentGreen: Color
) {
    Box(
        modifier = Modifier
            .size(20.dp)
            .clip(CircleShape)
            .background(if (checked) accentGreen else Color.Transparent)
            .border(
                width = 1.5.dp,
                color = if (checked || partial) accentGreen else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                shape = CircleShape
            ),
        contentAlignment = Alignment.Center
    ) {
        if (checked) {
            Icon(
                Icons.Rounded.Check,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(13.dp)
            )
        } else if (partial) {
            Icon(
                Icons.Rounded.Remove,
                contentDescription = null,
                tint = accentGreen,
                modifier = Modifier.size(13.dp)
            )
        }
    }
}

@Composable
private fun TorrentFileRow(
    file: com.sipun.downly.data.TorrentFileItem,
    checked: Boolean,
    accentGreen: Color,
    indented: Boolean,
    showDivider: Boolean,
    onToggle: () -> Unit
) {
    val startPad = if (indented) 22.dp else 0.dp
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onToggle)
                .padding(start = startPad, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            TorrentCheckCircle(checked = checked, partial = false, accentGreen = accentGreen)
            Text(
                file.name,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = if (checked) FontWeight.Medium else FontWeight.Normal,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = if (checked) 1f else 0.68f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Text(
                formatBytes(file.sizeBytes),
                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (showDivider) {
            HorizontalDivider(
                modifier = Modifier.padding(start = startPad + 30.dp),
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
            )
        }
    }
}

@Composable
private fun SettingToggleRow(
    label: String,
    checked: Boolean,
    subtitle: String? = null,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 44.dp)
            .padding(vertical = if (subtitle != null) 4.dp else 0.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.bodyMedium, fontWeight = if (subtitle != null) FontWeight.SemiBold else FontWeight.Normal)
            if (subtitle != null) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        DownlySwitch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

private val NON_ERROR_HOME_MESSAGES = setOf(
    "Downloader ready",
    "Starting downloader…",
    "Direct file link ready",
    "Magnet ready",
    "Finding files…",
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
