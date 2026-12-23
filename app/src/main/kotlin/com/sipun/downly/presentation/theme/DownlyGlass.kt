package com.sipun.downly.presentation.theme

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import io.github.itshedimisawi.vitro.Glass
import io.github.itshedimisawi.vitro.GlassBackdrop
import io.github.itshedimisawi.vitro.GlassEffectState
import io.github.itshedimisawi.vitro.LocalGlassDarkTheme
import io.github.itshedimisawi.vitro.ScrollEdgeEffectStyle
import io.github.itshedimisawi.vitro.glassBackdrop
import io.github.itshedimisawi.vitro.glassEffect
import io.github.itshedimisawi.vitro.glassEffectContainer
import io.github.itshedimisawi.vitro.rememberGlassEffectState
import io.github.itshedimisawi.vitro.scrollEdgeEffect
import kotlinx.coroutines.launch

val LocalLiquidGlassEnabled = staticCompositionLocalOf { true }
val LocalGlassBackdrop = compositionLocalOf<GlassBackdrop?> { null }
val LocalInsideGlassBackdrop = staticCompositionLocalOf { false }
val LocalIsHighContrastDarkTheme = staticCompositionLocalOf { false }

class GlassOverlayHost {
    internal val entries = mutableStateMapOf<Any, @Composable () -> Unit>()
}

val LocalGlassOverlayHost = compositionLocalOf<GlassOverlayHost?> { null }

@Composable
fun GlassOverlayLayer(host: GlassOverlayHost) {
    host.entries.values.forEach { content ->
        content()
    }
}

@Composable
private fun HostGlassOverlay(content: @Composable () -> Unit) {
    val host = LocalGlassOverlayHost.current
    if (host == null) {
        content()
        return
    }
    val key = remember { Any() }
    val latestContent = rememberUpdatedState(content)
    DisposableEffect(host, key) {
        host.entries[key] = { latestContent.value() }
        onDispose { host.entries.remove(key) }
    }
}

@Composable
fun isDownlyGlassActive(): Boolean =
    LocalLiquidGlassEnabled.current && LocalGlassBackdrop.current != null

@Composable
fun rememberDownlyGlass(
    tint: Color = Color.Unspecified,
    interactive: Boolean = false,
    clear: Boolean = false,
    blurRadius: Dp? = null
): Glass {
    val enabled = LocalLiquidGlassEnabled.current
    val highContrastDark = LocalIsHighContrastDarkTheme.current
    val isDark = LocalGlassDarkTheme.current ?: isSystemInDarkTheme()
    return remember(enabled, highContrastDark, isDark, tint, interactive, clear, blurRadius) {
        if (!enabled) {
            Glass.Identity
        } else {
            val base = if (clear) Glass.Clear else Glass.Regular
            var glass = base.copy(
                blurRadius = blurRadius ?: if (clear) 8.dp else 12.dp,
                refractionHeight = if (clear) 12.dp else 14.dp,
                refractionAmount = if (clear) 22.dp else 28.dp,
                dispersion = 0.03f,
                saturation = if (clear) 1.18f else 1.24f,
                brightness = when {
                    isDark -> 0.02f
                    clear -> 0.04f
                    tint.isSpecified -> 0.06f
                    else -> 0.14f
                },
                highlightIntensity = if (isDark) {
                    if (highContrastDark) 1.35f else 1.25f
                } else 1.18f
            )
            glass = when {
                tint.isSpecified -> glass.tint(tint)
                !isDark && !clear -> glass.tint(Color.White.copy(alpha = 0.36f))
                isDark && !clear -> glass.tint(
                    Color.White.copy(alpha = if (highContrastDark) 0.08f else 0.06f)
                )
                else -> glass
            }
            if (interactive) glass = glass.interactive()
            if (!isDark) {
                glass = glass.copy(
                    shadowRadius = if (tint.isSpecified) 10.dp else 8.dp,
                    shadowOffset = if (tint.isSpecified) 3.dp else 2.dp,
                    shadowOpacity = if (tint.isSpecified) 0.09f else 0.055f
                )
            }
            glass
        }
    }
}

@Composable
fun Modifier.downlyGlassSurface(
    shape: CornerBasedShape = CircleShape,
    tint: Color = Color.Unspecified,
    interactive: Boolean = false,
    clear: Boolean = false,
    blurRadius: Dp? = null,
    state: GlassEffectState? = null,
    interactionSource: InteractionSource? = null,
    fallbackBackground: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    fallbackBorder: BorderStroke? = null
): Modifier {
    val enabled = LocalLiquidGlassEnabled.current
    val backdrop = LocalGlassBackdrop.current
    val insideBackdrop = LocalInsideGlassBackdrop.current
    return if (enabled && backdrop != null && !insideBackdrop) {
        glassEffect(
            backdrop = backdrop,
            glass = rememberDownlyGlass(tint, interactive, clear, blurRadius),
            shape = shape,
            state = state,
            interactionSource = interactionSource
        )
    } else {
        this
            .clip(shape)
            .background(fallbackBackground, shape)
            .let { mod -> if (fallbackBorder != null) mod.border(fallbackBorder, shape) else mod }
    }
}

fun Modifier.downlyGlassContainer(enabled: Boolean): Modifier =
    if (enabled) glassEffectContainer() else this

@Composable
fun DownlyGlassBackdropBox(
    backdrop: GlassBackdrop?,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    pageColor: Color = MaterialTheme.colorScheme.background,
    content: @Composable BoxScope.() -> Unit
) {
    val isDark = LocalGlassDarkTheme.current ?: isSystemInDarkTheme()
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    Box(
        modifier = modifier
            .let { if (enabled && backdrop != null) it.glassBackdrop(backdrop) else it }
            .background(pageColor)
            .let {
                if (enabled) {
                    it.scrollEdgeEffect(
                        top = statusTop,
                        bottom = navBottom,
                        style = if (isDark) ScrollEdgeEffectStyle.Automatic else ScrollEdgeEffectStyle.Soft,
                        color = pageColor
                    )
                } else it
            }
    ) {
        CompositionLocalProvider(LocalInsideGlassBackdrop provides true) {
            content()
        }
    }
}

@Composable
fun rememberGlassBarBorderStroke(): BorderStroke {
    val isDark = LocalGlassDarkTheme.current ?: isSystemInDarkTheme()
    val colors = if (isDark) {
        listOf(
            Color.White.copy(alpha = 0.42f),
            Color.White.copy(alpha = 0.14f),
            Color.White.copy(alpha = 0.06f)
        )
    } else {
        listOf(
            Color.White.copy(alpha = 0.98f),
            Color.White.copy(alpha = 0.45f),
            Color.Black.copy(alpha = 0.08f)
        )
    }
    return BorderStroke(
        width = 0.85.dp,
        brush = Brush.linearGradient(colors, Offset.Zero, Offset(420f, 420f))
    )
}

@Composable
fun rememberGlassCardTint(
    fallback: Color = MaterialTheme.colorScheme.surfaceContainerLow
): Color {
    if (!LocalLiquidGlassEnabled.current) return fallback
    val isDark = LocalGlassDarkTheme.current ?: isSystemInDarkTheme()
    val highContrastDark = LocalIsHighContrastDarkTheme.current
    return when {
        isDark && highContrastDark -> Color(0xFF131820).copy(alpha = 0.90f)
        isDark -> MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.72f)
        else -> Color.White.copy(alpha = 0.86f)
    }
}

@Composable
fun rememberGlassCardBorderStroke(
    selected: Boolean = false
): BorderStroke {
    if (selected) return BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
    if (!LocalLiquidGlassEnabled.current) {
        return BorderStroke(0.85.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f))
    }
    return rememberGlassBarBorderStroke()
}

@Composable
fun rememberGlassOverlayTint(): Color {
    val isDark = LocalGlassDarkTheme.current ?: isSystemInDarkTheme()
    val highContrastDark = LocalIsHighContrastDarkTheme.current
    return when {
        isDark && highContrastDark -> Color(0x8812161E)
        isDark -> MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.44f)
        else -> Color.White.copy(alpha = 0.34f)
    }
}

@Composable
fun rememberGlassOverlayBorderColor(): Color {
    val isDark = LocalGlassDarkTheme.current ?: isSystemInDarkTheme()
    return if (isDark) Color.White.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.85f)
}

@Composable
fun rememberGlassInnerContainerColor(): Color {
    val isDark = LocalGlassDarkTheme.current ?: isSystemInDarkTheme()
    return if (isDark) Color.White.copy(alpha = 0.08f) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.055f)
}

@Composable
fun DownlyGlassIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    if (isDownlyGlassActive()) {
        val interactionSource = remember { MutableInteractionSource() }
        val glassState = rememberGlassEffectState()
        val contentColor = if (glassState.contentColor.isSpecified) {
            glassState.contentColor
        } else {
            MaterialTheme.colorScheme.onSurface
        }
        Box(
            modifier = modifier
                .size(40.dp)
                .downlyGlassSurface(
                    shape = CircleShape,
                    interactive = true,
                    state = glassState,
                    interactionSource = interactionSource
                )
                .border(rememberGlassBarBorderStroke(), CircleShape)
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onClick
                ),
            contentAlignment = Alignment.Center
        ) {
            CompositionLocalProvider(LocalContentColor provides contentColor) {
                content()
            }
        }
    } else {
        IconButton(onClick = onClick, modifier = modifier, content = content)
    }
}

@Composable
fun DownlyGlassDialogOverlay(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    shape: CornerBasedShape = RoundedCornerShape(28.dp),
    containerColor: Color = MaterialTheme.colorScheme.surface,
    dismissOnBackPress: Boolean = true,
    dismissOnClickOutside: Boolean = true,
    content: @Composable () -> Unit
) {
    if (isDownlyGlassActive()) {
        HostGlassOverlay {
            val isDark = LocalGlassDarkTheme.current ?: isSystemInDarkTheme()
            val progress = remember { Animatable(0f) }
            val noOpInteraction = remember { MutableInteractionSource() }
            val glassTint = rememberGlassOverlayTint()
            val glassBorder = BorderStroke(0.85.dp, rememberGlassOverlayBorderColor())

            LaunchedEffect(Unit) {
                progress.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 440f)
                )
            }

            BackHandler(enabled = dismissOnBackPress, onBack = onDismissRequest)

            Box(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = (if (isDark) 0.44f else 0.22f) * progress.value))
                        .clickable(
                            interactionSource = noOpInteraction,
                            indication = null,
                            onClick = { if (dismissOnClickOutside) onDismissRequest() }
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
                        .widthIn(max = 460.dp)
                        .then(modifier)
                        .graphicsLayer {
                            alpha = progress.value
                            val scale = 0.94f + (0.06f * progress.value)
                            scaleX = scale
                            scaleY = scale
                        }
                        .clip(shape)
                ) {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .downlyGlassSurface(
                                shape = shape,
                                tint = glassTint,
                                blurRadius = 18.dp,
                                fallbackBackground = containerColor
                            )
                            .border(glassBorder, shape)
                    )
                    CompositionLocalProvider(
                        LocalContentColor provides MaterialTheme.colorScheme.onSurface,
                        LocalInsideGlassBackdrop provides true
                    ) {
                        content()
                    }
                }
            }
        }
    } else {
        Dialog(
            onDismissRequest = onDismissRequest,
            properties = DialogProperties(
                dismissOnBackPress = dismissOnBackPress,
                dismissOnClickOutside = dismissOnClickOutside,
                usePlatformDefaultWidth = false
            )
        ) {
            Box(
                modifier = Modifier
                    .padding(horizontal = 20.dp)
                    .fillMaxWidth()
                    .widthIn(max = 460.dp)
                    .then(modifier)
                    .clip(shape)
                    .background(containerColor, shape)
                    .border(rememberGlassCardBorderStroke(), shape)
            ) {
                CompositionLocalProvider(
                    LocalContentColor provides MaterialTheme.colorScheme.onSurface
                ) {
                    content()
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DownlyGlassBottomSheetOverlay(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    content: @Composable ColumnScope.() -> Unit
) {
    if (isDownlyGlassActive()) {
        HostGlassOverlay {
            val isDark = LocalGlassDarkTheme.current ?: isSystemInDarkTheme()
            val progress = remember { Animatable(0f) }
            val dragOffset = remember { Animatable(0f) }
            val scope = rememberCoroutineScope()
            val density = LocalDensity.current
            val dismissThresholdPx = with(density) { 96.dp.toPx() }
            val noOpInteraction = remember { MutableInteractionSource() }
            val glassTint = rememberGlassOverlayTint()
            val glassBorder = BorderStroke(0.85.dp, rememberGlassOverlayBorderColor())
            val sheetShape = RoundedCornerShape(30.dp)

            LaunchedEffect(Unit) {
                progress.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow)
                )
            }

            BackHandler(onBack = onDismissRequest)

            Box(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = (if (isDark) 0.44f else 0.22f) * progress.value))
                        .clickable(
                            interactionSource = noOpInteraction,
                            indication = null,
                            onClick = onDismissRequest
                        )
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .widthIn(max = 560.dp)
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .imePadding()
                        .padding(horizontal = 8.dp, vertical = 8.dp)
                        .then(modifier)
                        .graphicsLayer {
                            alpha = progress.value
                            translationY = ((1f - progress.value) * 160f) + dragOffset.value
                        }
                ) {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .downlyGlassSurface(
                                shape = sheetShape,
                                tint = glassTint,
                                blurRadius = 18.dp,
                                fallbackBackground = containerColor
                            )
                            .border(glassBorder, sheetShape)
                    )
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(28.dp)
                                .draggable(
                                    orientation = Orientation.Vertical,
                                    state = rememberDraggableState { delta ->
                                        scope.launch {
                                            dragOffset.snapTo((dragOffset.value + delta).coerceAtLeast(0f))
                                        }
                                    },
                                    onDragStopped = { velocity ->
                                        if (dragOffset.value > dismissThresholdPx || velocity > 1200f) {
                                            onDismissRequest()
                                        } else {
                                            scope.launch {
                                                dragOffset.animateTo(
                                                    targetValue = 0f,
                                                    animationSpec = spring(
                                                        dampingRatio = 0.65f,
                                                        stiffness = Spring.StiffnessMediumLow
                                                    )
                                                )
                                            }
                                        }
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(36.dp)
                                    .height(4.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.36f))
                            )
                        }
                        CompositionLocalProvider(
                            LocalContentColor provides MaterialTheme.colorScheme.onSurface,
                            LocalInsideGlassBackdrop provides true
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                content = content
                            )
                        }
                    }
                }
            }
        }
    } else {
        val sheetState = rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)
        )
        ModalBottomSheet(
            onDismissRequest = onDismissRequest,
            sheetState = sheetState,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            containerColor = containerColor,
            dragHandle = {
                BottomSheetDefaults.DragHandle(
                    color = MaterialTheme.colorScheme.outlineVariant,
                    modifier = Modifier.padding(top = 10.dp, bottom = 4.dp)
                )
            },
            content = content
        )
    }
}
