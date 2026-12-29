package com.sipun.downly.presentation.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import android.widget.ImageView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.DisposableEffect
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.airbnb.lottie.LottieProperty
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.LottieConstants
import com.airbnb.lottie.compose.animateLottieCompositionAsState
import com.airbnb.lottie.compose.rememberLottieComposition
import com.airbnb.lottie.compose.rememberLottieDynamicProperties
import com.airbnb.lottie.compose.rememberLottieDynamicProperty
import com.sipun.downly.BuildConfig
import com.sipun.downly.R
import com.sipun.downly.data.ScreenState
import com.sipun.downly.presentation.DownlyViewModel
import com.sipun.downly.presentation.theme.AccentColorPresets
import com.sipun.downly.presentation.theme.DownlyConcentricButton
import com.sipun.downly.presentation.theme.DownlyGlassBottomSheetOverlay
import com.sipun.downly.presentation.theme.DownlyGlassDialogOverlay
import com.sipun.downly.presentation.theme.DownlySwitch
import com.sipun.downly.presentation.theme.DownlyUiShapes
import com.sipun.downly.presentation.theme.contrastContentColor
import com.sipun.downly.presentation.theme.downlyCardBorder
import com.sipun.downly.presentation.theme.parseAccentColor
import com.sipun.downly.presentation.theme.rememberGlassCardBorderStroke
import com.sipun.downly.presentation.theme.rememberGlassCardTint
import com.sipun.downly.presentation.theme.rememberGlassInnerContainerColor
import java.util.Locale
import kotlin.math.roundToInt

private const val MIT_LICENSE_TEXT = """MIT License

Copyright (c) 2026 S I P U N

Permission is hereby granted, free of charge, to any person obtaining a copy of this software and associated documentation files (the "Software"), to deal in the Software without restriction, including without limitation the rights to use, copy, modify, merge, publish, distribute, sublicense, and/or sell copies of the Software, and to permit persons to whom the Software is furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in all copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY, FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM, OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE SOFTWARE."""

@Composable
fun SettingsScreen(
    state: ScreenState,
    vm: DownlyViewModel,
    modifier: Modifier,
    onOpenAppearance: () -> Unit = {},
    onOpenMediaDefaults: () -> Unit = {},
    onOpenPermissions: () -> Unit = {},
    onOpenAbout: () -> Unit = {}
) {
    val hairlineColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.09f)
    val cardBorder = rememberGlassCardBorderStroke()
    val cardColor = rememberGlassCardTint()
    val lockedCount = remember(state.mediaDefaults) {
        com.sipun.downly.utils.lockedDefaultCount(state.mediaDefaults, com.sipun.downly.data.MediaMode.VIDEO)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 760.dp),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = cardColor),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            border = cardBorder
        ) {
            Column {
                SettingsRow(
                    icon = Icons.Rounded.Palette,
                    title = stringResource(R.string.appearance_title),
                    subtitle = stringResource(R.string.appearance_description),
                    onClick = onOpenAppearance,
                    trailing = {
                        Icon(
                            Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                )

                AlignedDivider(hairlineColor)

                SettingsRow(
                    icon = Icons.Rounded.Tune,
                    title = "Media Defaults",
                    subtitle = "Lock FFmpeg, thumbnail and metadata defaults globally",
                    onClick = onOpenMediaDefaults,
                    trailing = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            StatusPill(
                                text = if (lockedCount == 0) "Ask all" else "$lockedCount locked",
                                highlighted = lockedCount > 0
                            )
                            Icon(
                                Icons.Rounded.ChevronRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                )

                AlignedDivider(hairlineColor)

                SettingsRow(
                    icon = Icons.Rounded.Security,
                    title = stringResource(R.string.permissions_title),
                    subtitle = stringResource(R.string.permissions_description),
                    onClick = onOpenPermissions,
                    trailing = {
                        Icon(
                            Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                )

                AlignedDivider(hairlineColor)

                SettingsRow(
                    icon = Icons.Rounded.Info,
                    title = stringResource(R.string.about_title),
                    subtitle = stringResource(R.string.settings_about_description),
                    onClick = onOpenAbout,
                    trailing = {
                        Icon(
                            Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                )
            }
        }

        Spacer(Modifier.height(12.dp))
    }
}

@Composable
fun MediaDefaultsScreen(
    state: ScreenState,
    vm: DownlyViewModel,
    modifier: Modifier = Modifier
) {
    val defs = state.mediaDefaults
    val hairlineColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.09f)
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 760.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.30f))
            ) {
                Text(
                    "Pick a value instead of Ask every time to lock it globally and hide it from Advanced options.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                )
            }

            MediaDefaultsSectionCard("Video Defaults") {
                MediaDefaultRow("Container", "Wrapper format only", defs.videoFormat, true, listOf("ASK", "Auto", "MP4", "MKV", "MOV", "WebM", "AVI")) {
                    vm.setMediaDefaults(defs.copy(videoFormat = it))
                }
                AlignedDivider(hairlineColor)
                MediaDefaultRow("Video codec", "Re-encodes direct files", defs.videoCodec, false, listOf("ASK", "Auto", "H.264", "H.265", "VP9", "AV1 (SVT)")) {
                    vm.setMediaDefaults(defs.copy(videoCodec = it))
                }
                AlignedDivider(hairlineColor)
                MediaDefaultRow("FPS preference", "Re-encodes when changed", defs.videoFps, false, listOf("ASK", "Original", "30 fps", "60 fps")) {
                    vm.setMediaDefaults(defs.copy(videoFps = it))
                }
                AlignedDivider(hairlineColor)
                MediaDefaultRow("Video audio codec", "Transcodes audio stream", defs.videoAudioCodec, false, listOf("ASK", "Original", "AAC", "Opus", "MP3", "FLAC")) {
                    vm.setMediaDefaults(defs.copy(videoAudioCodec = it))
                }
            }

            MediaDefaultsSectionCard("Audio Defaults") {
                MediaDefaultRow("Audio format", "Output container or codec", defs.audioFormat, false, listOf("ASK", "MP3", "M4A", "AAC", "FLAC", "OGG", "Opus", "WAV")) {
                    vm.setMediaDefaults(defs.copy(audioFormat = it))
                }
                AlignedDivider(hairlineColor)
                MediaDefaultRow("Audio bitrate", "Target quality for audio", defs.audioBitrate, false, listOf("ASK", "Original", "320 kbps", "192 kbps", "128 kbps")) {
                    vm.setMediaDefaults(defs.copy(audioBitrate = it))
                }
                AlignedDivider(hairlineColor)
                MediaDefaultRow("Normalize volume", "Uses FFmpeg loudnorm", defs.normalizeAudio, false, listOf("ASK", "On", "Off")) {
                    vm.setMediaDefaults(defs.copy(normalizeAudio = it))
                }
            }

            MediaDefaultsSectionCard("Thumbnail & Metadata") {
                MediaDefaultRow("Embed thumbnail", "Converts cover art to JPG", defs.embedThumbnail, true, listOf("ASK", "On", "Off")) {
                    vm.setMediaDefaults(defs.copy(embedThumbnail = it))
                }
                AlignedDivider(hairlineColor)
                MediaDefaultRow("Embed metadata", "Writes tags to container", defs.embedMetadata, true, listOf("ASK", "On", "Off")) {
                    vm.setMediaDefaults(defs.copy(embedMetadata = it))
                }
            }

            DownlyConcentricButton(
                onClick = { vm.resetMediaDefaults() },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                neutral = true
            ) {
                Text("Reset all to Ask every time", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun MediaDefaultsSectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            title.uppercase(Locale.ROOT),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = DownlyUiShapes.card,
            color = rememberGlassInnerContainerColor(),
            border = downlyCardBorder()
        ) {
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)) {
                content()
            }
        }
    }
}

@Composable
private fun MediaDefaultRow(
    label: String,
    description: String,
    value: String,
    fast: Boolean,
    options: List<String>,
    onSelect: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val locked = value != "ASK"
    val primary = MaterialTheme.colorScheme.primary
    val chipColor = if (fast) Color(0xFF22C55E) else Color(0xFFF59E0B)
    val displayLabel = if (locked) value else "Ask every time"

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    label,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Surface(
                    shape = CircleShape,
                    color = chipColor.copy(alpha = 0.14f),
                    border = BorderStroke(0.75.dp, chipColor.copy(alpha = 0.34f))
                ) {
                    Text(
                        if (fast) "Fast" else "Re-encode",
                        color = chipColor,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                    )
                }
            }
            Text(
                description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Box {
            Surface(
                onClick = { expanded = true },
                shape = CircleShape,
                color = if (locked) primary.copy(alpha = 0.14f) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f),
                border = BorderStroke(
                    0.85.dp,
                    if (locked) primary.copy(alpha = 0.34f) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f)
                )
            ) {
                Text(
                    displayLabel,
                    color = if (locked) primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                shape = RoundedCornerShape(18.dp),
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.96f),
                border = BorderStroke(0.85.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                tonalElevation = 0.dp,
                shadowElevation = 12.dp
            ) {
                options.forEach { option ->
                    val selected = option == value
                    val labelText = if (option == "ASK") "Ask every time" else option
                    DropdownMenuItem(
                        modifier = Modifier
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) primary.copy(alpha = 0.16f) else Color.Transparent),
                        text = {
                            Text(
                                labelText,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (selected) primary else MaterialTheme.colorScheme.onSurface
                            )
                        },
                        trailingIcon = if (selected) {
                            {
                                Icon(
                                    Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        } else null,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        onClick = { onSelect(option); expanded = false }
                    )
                }
            }
        }
    }
}

@Composable
fun AppearanceScreen(
    state: ScreenState,
    vm: DownlyViewModel,
    modifier: Modifier = Modifier
) {
    var showThemePreferences by remember { mutableStateOf(false) }
    val darkTheme = when (state.themeMode) {
        "Light" -> false
        "Dark" -> true
        else -> isSystemInDarkTheme()
    }
    val dynamicEnabled = state.dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val selectedThemeIcon = when (state.themeMode) {
        "Light" -> Icons.Rounded.LightMode
        "Dark" -> Icons.Rounded.DarkMode
        else -> Icons.Rounded.BrightnessAuto
    }
    val selectedThemeName = when (state.themeMode) {
        "Light" -> stringResource(R.string.theme_light)
        "Dark" -> stringResource(R.string.theme_dark)
        else -> stringResource(R.string.theme_system)
    }
    val hairlineColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.09f)
    val cardBorder = rememberGlassCardBorderStroke()
    val cardColor = rememberGlassCardTint()

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 760.dp)
                .animateContentSize(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = cardColor),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            border = cardBorder
        ) {
            Column {
                SettingsRow(
                    icon = selectedThemeIcon,
                    title = stringResource(R.string.theme_title),
                    subtitle = stringResource(R.string.theme_description),
                    onClick = { showThemePreferences = true },
                    trailing = {
                        StatusPill(text = selectedThemeName, highlighted = true)
                    }
                )

                AlignedDivider(hairlineColor)

                SettingsRow(
                    icon = Icons.Rounded.Contrast,
                    title = stringResource(R.string.pure_black_title),
                    subtitle = stringResource(
                        if (darkTheme) R.string.pure_black_description
                        else R.string.pure_black_unavailable
                    ),
                    enabled = darkTheme,
                    onClick = { if (darkTheme) vm.setPureBlack(!state.pureBlack) },
                    trailing = {
                        DownlySwitch(
                            checked = state.pureBlack && darkTheme,
                            onCheckedChange = vm::setPureBlack,
                            enabled = darkTheme
                        )
                    }
                )

                AlignedDivider(hairlineColor)

                SettingsRow(
                    icon = Icons.Rounded.BlurOn,
                    title = stringResource(R.string.liquid_glass_title),
                    subtitle = stringResource(R.string.liquid_glass_description),
                    onClick = { vm.setLiquidGlass(!state.liquidGlass) },
                    trailing = {
                        DownlySwitch(
                            checked = state.liquidGlass,
                            onCheckedChange = vm::setLiquidGlass
                        )
                    }
                )

                AlignedDivider(hairlineColor)

                SettingsRow(
                    icon = Icons.Rounded.Palette,
                    title = stringResource(R.string.dynamic_color_title),
                    subtitle = stringResource(
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) R.string.dynamic_color_description
                        else R.string.dynamic_color_unavailable
                    ),
                    enabled = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S,
                    onClick = { vm.setDynamicColor(!state.dynamicColor) },
                    trailing = {
                        DownlySwitch(
                            checked = state.dynamicColor,
                            onCheckedChange = vm::setDynamicColor,
                            enabled = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
                        )
                    }
                )

                AlignedDivider(hairlineColor)

                AccentColorPickerSection(
                    selectedHex = state.accentColorHex,
                    enabled = !dynamicEnabled,
                    onSelectHex = vm::setAccentColorHex
                )
            }
        }

        Spacer(Modifier.height(12.dp))
    }

    if (showThemePreferences) {
        DownlyGlassDialogOverlay(
            onDismissRequest = { showThemePreferences = false },
            shape = DownlyUiShapes.dialog,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(
                        stringResource(R.string.theme_preference_title),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        stringResource(R.string.theme_preference_description),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ThemeOption(
                        title = stringResource(R.string.theme_system),
                        description = stringResource(R.string.theme_system_description),
                        icon = { Icon(Icons.Rounded.BrightnessAuto, contentDescription = null) },
                        selected = state.themeMode == "System",
                        onClick = {
                            vm.setThemeMode("System")
                            showThemePreferences = false
                        }
                    )
                    ThemeOption(
                        title = stringResource(R.string.theme_light),
                        description = stringResource(R.string.theme_light_description),
                        icon = { Icon(Icons.Rounded.LightMode, contentDescription = null) },
                        selected = state.themeMode == "Light",
                        onClick = {
                            vm.setThemeMode("Light")
                            showThemePreferences = false
                        }
                    )
                    ThemeOption(
                        title = stringResource(R.string.theme_dark),
                        description = stringResource(R.string.theme_dark_description),
                        icon = { Icon(Icons.Rounded.DarkMode, contentDescription = null) },
                        selected = state.themeMode == "Dark",
                        onClick = {
                            vm.setThemeMode("Dark")
                            showThemePreferences = false
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun PermissionsScreen(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    fun isNotificationsGranted(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED

    fun isBatteryUnrestricted(): Boolean =
        context.getSystemService(PowerManager::class.java)
            ?.isIgnoringBatteryOptimizations(context.packageName) == true

    fun canInstallUpdates(): Boolean =
        context.packageManager.canRequestPackageInstalls()

    var notificationsGranted by remember { mutableStateOf(isNotificationsGranted()) }
    var batteryGranted by remember { mutableStateOf(isBatteryUnrestricted()) }
    var installGranted by remember { mutableStateOf(canInstallUpdates()) }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        notificationsGranted = granted || isNotificationsGranted()
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                notificationsGranted = isNotificationsGranted()
                batteryGranted = isBatteryUnrestricted()
                installGranted = canInstallUpdates()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val hairlineColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.09f)
    val cardBorder = rememberGlassCardBorderStroke()
    val cardColor = rememberGlassCardTint()
    val allowedLabel = stringResource(R.string.permission_allowed)
    val allowLabel = stringResource(R.string.permission_allow)

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 760.dp),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = cardColor),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            border = cardBorder
        ) {
            Column {
                SettingsRow(
                    icon = Icons.Rounded.Notifications,
                    title = stringResource(R.string.permission_notifications_title),
                    subtitle = stringResource(R.string.permission_notifications_description),
                    onClick = {
                        if (!notificationsGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            try {
                                context.startActivity(
                                    Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                                        putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                    }
                                )
                            } catch (_: Exception) {
                            }
                        }
                    },
                    trailing = {
                        StatusPill(
                            text = if (notificationsGranted) allowedLabel else allowLabel,
                            highlighted = notificationsGranted
                        )
                    }
                )

                AlignedDivider(hairlineColor)

                SettingsRow(
                    icon = Icons.Rounded.BatteryChargingFull,
                    title = stringResource(R.string.permission_battery_title),
                    subtitle = stringResource(R.string.permission_battery_description),
                    onClick = {
                        try {
                            context.startActivity(
                                Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                                    data = Uri.parse("package:${context.packageName}")
                                }
                            )
                        } catch (_: Exception) {
                            try {
                                context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
                            } catch (_: Exception) {
                            }
                        }
                    },
                    trailing = {
                        StatusPill(
                            text = if (batteryGranted) allowedLabel else allowLabel,
                            highlighted = batteryGranted
                        )
                    }
                )

                AlignedDivider(hairlineColor)

                SettingsRow(
                    icon = Icons.Rounded.SystemUpdate,
                    title = stringResource(R.string.permission_install_title),
                    subtitle = stringResource(R.string.permission_install_description),
                    onClick = {
                        try {
                            context.startActivity(
                                Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES).apply {
                                    data = Uri.parse("package:${context.packageName}")
                                }
                            )
                        } catch (_: Exception) {
                        }
                    },
                    trailing = {
                        StatusPill(
                            text = if (installGranted) allowedLabel else allowLabel,
                            highlighted = installGranted
                        )
                    }
                )
            }
        }

        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun StatusPill(
    text: String,
    highlighted: Boolean
) {
    val color = if (highlighted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
    Surface(
        shape = CircleShape,
        color = color.copy(alpha = if (highlighted) 0.14f else 0.08f),
        border = BorderStroke(0.75.dp, color.copy(alpha = if (highlighted) 0.28f else 0.20f))
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            style = MaterialTheme.typography.labelMedium,
            color = color,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutScreen(
    modifier: Modifier = Modifier,
    onCheckForUpdates: () -> Unit = {}
) {
    val context = LocalContext.current
    var showSupportSheet by remember { mutableStateOf(false) }
    var showLicenseSheet by remember { mutableStateOf(false) }
    val primary = MaterialTheme.colorScheme.primary
    val hairlineColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.09f)
    val cardBorder = rememberGlassCardBorderStroke()
    val cardColor = rememberGlassCardTint()

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 760.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = cardColor,
                border = cardBorder
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.radialGradient(
                                colors = listOf(primary.copy(alpha = 0.14f), Color.Transparent),
                                radius = 620f
                            )
                        )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AndroidView(
                            factory = { viewContext ->
                                ImageView(viewContext).apply {
                                    setImageDrawable(
                                        viewContext.packageManager.getApplicationIcon(viewContext.packageName)
                                    )
                                }
                            },
                            modifier = Modifier
                                .size(62.dp)
                                .clip(RoundedCornerShape(18.dp))
                        )
                        Text(
                            stringResource(R.string.app_name),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Surface(
                            shape = CircleShape,
                            color = primary.copy(alpha = 0.14f),
                            border = BorderStroke(0.75.dp, primary.copy(alpha = 0.30f))
                        ) {
                            Text(
                                stringResource(R.string.about_version, BuildConfig.VERSION_NAME),
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = primary
                            )
                        }
                        Text(
                            stringResource(R.string.about_dialog_description),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )

                        Spacer(Modifier.height(4.dp))

                        DownlyConcentricButton(
                            onClick = onCheckForUpdates,
                            modifier = Modifier.fillMaxWidth(0.84f)
                        ) {
                            Icon(
                                Icons.Rounded.SystemUpdate,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                stringResource(R.string.about_check_updates),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Info,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                stringResource(R.string.about_update_hint),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            SectionLabel(stringResource(R.string.about_get_involved))

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = cardColor),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                border = cardBorder
            ) {
                Column {
                    val sourceUrl = stringResource(R.string.about_source_url)
                    val contactUrl = stringResource(R.string.about_contact_url)
                    AboutActionRow(
                        icon = ImageVector.vectorResource(R.drawable.ic_github),
                        title = stringResource(R.string.about_source_title),
                        subtitle = stringResource(R.string.about_source_description),
                        onClick = {
                            try {
                                context.startActivity(
                                    Intent(
                                        Intent.ACTION_VIEW,
                                        Uri.parse(sourceUrl)
                                    )
                                )
                            } catch (_: Exception) {
                            }
                        }
                    )

                    AlignedDivider(hairlineColor)

                    AboutActionRow(
                        icon = Icons.Rounded.BugReport,
                        title = stringResource(R.string.about_contact_title),
                        subtitle = stringResource(R.string.about_contact_description),
                        onClick = {
                            try {
                                context.startActivity(
                                    Intent(
                                        Intent.ACTION_VIEW,
                                        Uri.parse(contactUrl)
                                    )
                                )
                            } catch (_: Exception) {
                            }
                        }
                    )

                    AlignedDivider(hairlineColor)

                    AboutActionRow(
                        icon = Icons.Rounded.Favorite,
                        title = stringResource(R.string.about_support_title),
                        subtitle = stringResource(R.string.about_support_description),
                        onClick = { showSupportSheet = true }
                    )

                    AlignedDivider(hairlineColor)

                    AboutActionRow(
                        icon = Icons.Rounded.Description,
                        title = stringResource(R.string.about_license_title),
                        subtitle = stringResource(R.string.about_license_description),
                        onClick = { showLicenseSheet = true },
                        trailing = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(1.dp)
                                        .height(32.dp)
                                        .background(hairlineColor)
                                )
                                Text(
                                    stringResource(R.string.about_copyright),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 24.dp, bottom = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    stringResource(R.string.about_made_with),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                val heartDynamicProperties = rememberLottieDynamicProperties(
                    rememberLottieDynamicProperty(
                        LottieProperty.COLOR,
                        Color(0xFFFF4B4B).toArgb(),
                        "**"
                    )
                )
                val heartComposition by rememberLottieComposition(
                    LottieCompositionSpec.RawRes(R.raw.about_heart)
                )
                val heartProgress by animateLottieCompositionAsState(
                    composition = heartComposition,
                    iterations = LottieConstants.IterateForever,
                    isPlaying = true,
                    restartOnPlay = true
                )
                if (heartComposition != null) {
                    LottieAnimation(
                        composition = heartComposition,
                        progress = { heartProgress },
                        contentScale = ContentScale.Fit,
                        dynamicProperties = heartDynamicProperties,
                        modifier = Modifier.size(24.dp)
                    )
                } else {
                    Spacer(Modifier.width(24.dp))
                }
                Text(
                    stringResource(R.string.about_by_sipun),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }

    if (showSupportSheet) {
        DownlyGlassBottomSheetOverlay(
            onDismissRequest = { showSupportSheet = false },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    stringResource(R.string.about_support_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f),
                    border = cardBorder
                ) {
                    Column {
                        val upiUrl = stringResource(R.string.about_upi_url)
                        val paypalUrl = stringResource(R.string.about_paypal_url)
                        val kofiUrl = stringResource(R.string.about_kofi_url)
                        AboutActionRow(
                            icon = ImageVector.vectorResource(R.drawable.ic_upi),
                            title = stringResource(R.string.about_upi_title),
                            subtitle = stringResource(R.string.about_upi_description),
                            onClick = {
                                showSupportSheet = false
                                try {
                                    context.startActivity(
                                        Intent(
                                            Intent.ACTION_VIEW,
                                            Uri.parse(upiUrl)
                                        )
                                    )
                                } catch (_: Exception) {
                                }
                            }
                        )
                        AlignedDivider(hairlineColor)
                        AboutActionRow(
                            icon = ImageVector.vectorResource(R.drawable.ic_paypal),
                            title = stringResource(R.string.about_paypal_title),
                            subtitle = stringResource(R.string.about_paypal_description),
                            onClick = {
                                showSupportSheet = false
                                try {
                                    context.startActivity(
                                        Intent(
                                            Intent.ACTION_VIEW,
                                            Uri.parse(paypalUrl)
                                        )
                                    )
                                } catch (_: Exception) {
                                }
                            }
                        )
                        AlignedDivider(hairlineColor)
                        AboutActionRow(
                            icon = ImageVector.vectorResource(R.drawable.ic_kofi),
                            title = stringResource(R.string.about_kofi_title),
                            subtitle = stringResource(R.string.about_kofi_description),
                            onClick = {
                                showSupportSheet = false
                                try {
                                    context.startActivity(
                                        Intent(
                                            Intent.ACTION_VIEW,
                                            Uri.parse(kofiUrl)
                                        )
                                    )
                                } catch (_: Exception) {
                                }
                            }
                        )
                    }
                }
                SheetCloseButton(onClick = { showSupportSheet = false })
            }
        }
    }

    if (showLicenseSheet) {
        DownlyGlassBottomSheetOverlay(
            onDismissRequest = { showLicenseSheet = false },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    stringResource(R.string.about_license_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f),
                    border = cardBorder
                ) {
                    Text(
                        MIT_LICENSE_TEXT,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 360.dp)
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                SheetCloseButton(onClick = { showLicenseSheet = false })
            }
        }
    }
}

@Composable
private fun SheetCloseButton(onClick: () -> Unit) {
    DownlyConcentricButton(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            stringResource(R.string.about_close),
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun AccentColorPickerSection(
    selectedHex: String,
    enabled: Boolean,
    onSelectHex: (String) -> Unit
) {
    val activeColor = remember(selectedHex) { parseAccentColor(selectedHex) }
    val normalizedHex = selectedHex.uppercase(Locale.ROOT)
    val hsv = remember(activeColor) {
        FloatArray(3).also { android.graphics.Color.colorToHSV(activeColor.toArgb(), it) }
    }
    var hue by remember(normalizedHex) { mutableFloatStateOf(hsv[0]) }
    val hueStops = remember {
        (0..360 step 30).map { h ->
            Color(android.graphics.Color.HSVToColor(floatArrayOf(h.toFloat(), 0.78f, 0.92f)))
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.45f)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    stringResource(R.string.accent_color_title),
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    stringResource(
                        if (enabled) R.string.accent_color_description
                        else R.string.accent_color_dynamic_hint
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.width(12.dp))
            Surface(
                shape = CircleShape,
                color = activeColor.copy(alpha = 0.14f),
                border = BorderStroke(0.85.dp, activeColor.copy(alpha = 0.30f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(activeColor)
                            .border(0.5.dp, Color.White.copy(alpha = 0.45f), CircleShape)
                    )
                    Text(
                        normalizedHex,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AccentColorPresets.forEach { (hex, preset) ->
                val selected = normalizedHex.equals(hex, ignoreCase = true)
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .then(
                            if (selected) {
                                Modifier
                                    .background(preset.copy(alpha = 0.14f))
                                    .border(2.dp, preset, CircleShape)
                            } else Modifier
                        )
                        .clickable(enabled = enabled) { onSelectHex(hex) }
                        .padding(4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                            .background(preset)
                            .border(
                                0.85.dp,
                                if (selected) Color.White.copy(alpha = 0.35f)
                                else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f),
                                CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (selected) {
                            Icon(
                                Icons.Rounded.Check,
                                contentDescription = stringResource(R.string.theme_selected),
                                tint = contrastContentColor(preset),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(30.dp)
                .then(
                    if (enabled) {
                        Modifier
                            .pointerInput(Unit) {
                                detectTapGestures { offset ->
                                    val fraction = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                    val nextHue = fraction * 360f
                                    hue = nextHue
                                    onSelectHex(hueToHex(nextHue))
                                }
                            }
                            .pointerInput(Unit) {
                                detectHorizontalDragGestures { change, _ ->
                                    change.consume()
                                    val fraction = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                    val nextHue = fraction * 360f
                                    hue = nextHue
                                    onSelectHex(hueToHex(nextHue))
                                }
                            }
                    } else Modifier
                ),
            contentAlignment = Alignment.CenterStart
        ) {
            val density = LocalDensity.current
            val trackWidthPx = with(density) { (maxWidth - 26.dp).toPx().coerceAtLeast(0f) }
            val thumbOffsetX = ((hue / 360f).coerceIn(0f, 1f) * trackWidthPx).roundToInt()

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(14.dp)
                    .clip(CircleShape)
                    .background(Brush.horizontalGradient(hueStops))
                    .border(
                        0.75.dp,
                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f),
                        CircleShape
                    )
            )
            Box(
                modifier = Modifier
                    .offset { IntOffset(thumbOffsetX, 0) }
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(Color.White)
                    .border(2.5.dp, Color.White, CircleShape)
                    .padding(4.dp)
                    .clip(CircleShape)
                    .background(activeColor)
            )
        }
    }
}

private fun hueToHex(hue: Float): String {
    val rgb = android.graphics.Color.HSVToColor(floatArrayOf(hue.coerceIn(0f, 360f), 0.78f, 0.92f))
    return String.format(Locale.ROOT, "#%06X", rgb and 0xFFFFFF)
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 4.dp)
    )
}

@Composable
private fun AlignedDivider(color: Color) {
    HorizontalDivider(
        modifier = Modifier.padding(start = 74.dp, end = 16.dp),
        thickness = 0.75.dp,
        color = color
    )
}

@Composable
private fun SettingsRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    enabled: Boolean = true,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null
) {
    val rowModifier = Modifier
        .fillMaxWidth()
        .alpha(if (enabled) 1f else 0.55f)
        .then(if (onClick != null && enabled) Modifier.clickable(onClick = onClick) else Modifier)
        .padding(horizontal = 16.dp, vertical = 14.dp)
    Row(
        modifier = rowModifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Surface(
            modifier = Modifier.size(44.dp),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    icon,
                    contentDescription = null,
                    modifier = Modifier.size(22.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (trailing != null) trailing()
    }
}

@Composable
private fun AboutActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            modifier = Modifier.size(46.dp),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.primary
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (trailing != null) trailing()
    }
}

@Composable
private fun ThemeOption(
    title: String,
    description: String,
    icon: @Composable () -> Unit,
    selected: Boolean,
    onClick: () -> Unit
) {
    val containerColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
        else rememberGlassInnerContainerColor(),
        animationSpec = tween(180),
        label = "theme_option_container"
    )
    Card(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(),
        shape = DownlyUiShapes.card,
        border = downlyCardBorder(selected),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Surface(
                modifier = Modifier.size(44.dp),
                shape = RoundedCornerShape(14.dp),
                color = if (selected) MaterialTheme.colorScheme.primary
                else rememberGlassCardTint()
            ) {
                Box(contentAlignment = Alignment.Center) {
                    CompositionLocalProvider(
                        androidx.compose.material3.LocalContentColor provides
                                (if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant)
                    ) {
                        icon()
                    }
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (selected) {
                Surface(
                    modifier = Modifier.size(26.dp),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Rounded.Check,
                            contentDescription = stringResource(R.string.theme_selected),
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
            }
        }
    }
}
