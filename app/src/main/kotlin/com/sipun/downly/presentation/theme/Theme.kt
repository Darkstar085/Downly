package com.sipun.downly.presentation.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import io.github.itshedimisawi.vitro.LocalGlassDarkTheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.unit.dp
import com.sipun.downly.R

val DefaultAccentHex = "#22C55E"
val DefaultAccentColor = Color(0xFF22C55E)

val AccentColorPresets = listOf(
    "#22C55E" to Color(0xFF22C55E),
    "#2196F3" to Color(0xFF2196F3),
    "#5E5CE6" to Color(0xFF5E5CE6),
    "#AF52DE" to Color(0xFFAF52DE),
    "#FF375F" to Color(0xFFFF375F),
    "#FF6B4A" to Color(0xFFFF6B4A),
    "#FF9F0A" to Color(0xFFFF9F0A),
    "#40C8E0" to Color(0xFF40C8E0),
)

fun parseAccentColor(hex: String): Color {
    val clean = hex.trim().removePrefix("#")
    if (clean.length != 6 || clean.any { it !in '0'..'9' && it !in 'a'..'f' && it !in 'A'..'F' }) {
        return DefaultAccentColor
    }
    return clean.toLongOrNull(16)?.let { Color((0xFF000000L or it).toInt()) } ?: DefaultAccentColor
}

fun contrastContentColor(background: Color): Color =
    if (background.luminance() > 0.52f) Color(0xFF0A1F12) else Color.White

@Composable
fun DownlyTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    pureBlack: Boolean = false,
    liquidGlass: Boolean = false,
    accentColor: Color = DefaultAccentColor,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val useDynamic = dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val lightPrimary = if (accentColor == DefaultAccentColor) colorResource(R.color.downly_light_primary)
        else lerp(accentColor, Color.Black, 0.14f)
    val darkPrimary = accentColor
    val colors = if (pureBlack && darkTheme) {
        val base = if (useDynamic) {
            dynamicDarkColorScheme(context)
        } else {
            darkColorScheme(
                primary = darkPrimary,
                onPrimary = contrastContentColor(darkPrimary),
                primaryContainer = lerp(darkPrimary, Color.Black, 0.62f),
                onPrimaryContainer = lerp(darkPrimary, Color.White, 0.80f),
                secondary = lerp(darkPrimary, Color.White, 0.35f),
                onSecondary = contrastContentColor(lerp(darkPrimary, Color.White, 0.35f)),
                onSurface = colorResource(R.color.downly_dark_on_surface),
                onSurfaceVariant = colorResource(R.color.downly_dark_on_surface_variant),
                onSecondaryContainer = lerp(darkPrimary, Color.White, 0.80f),
                secondaryContainer = lerp(darkPrimary, Color.Black, 0.68f),
                outline = colorResource(R.color.downly_dark_outline)
            )
        }
        base.copy(
            background = Color.Black,
            surface = Color.Black,
            surfaceContainerLowest = Color.Black,
            surfaceContainerLow = Color(0xFF0A0A0A),
            surfaceContainer = Color(0xFF121212),
            surfaceContainerHigh = Color(0xFF1A1A1A),
            surfaceContainerHighest = Color(0xFF222222),
            secondaryContainer = Color(0xFF141414),
            outline = Color(0xFF3A3A3A),
            outlineVariant = Color.White.copy(alpha = 0.14f)
        )
    } else if (useDynamic) {
        if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else if (darkTheme) {
        darkColorScheme(
            primary = darkPrimary,
            onPrimary = contrastContentColor(darkPrimary),
            primaryContainer = lerp(darkPrimary, Color.Black, 0.60f),
            onPrimaryContainer = lerp(darkPrimary, Color.White, 0.80f),
            secondary = lerp(darkPrimary, Color.White, 0.35f),
            onSecondary = contrastContentColor(lerp(darkPrimary, Color.White, 0.35f)),
            background = colorResource(R.color.downly_dark_background),
            surface = colorResource(R.color.downly_dark_surface),
            surfaceContainerLow = colorResource(R.color.downly_dark_surface_container_low),
            surfaceContainer = colorResource(R.color.downly_dark_surface_container),
            onSurface = colorResource(R.color.downly_dark_on_surface),
            onSurfaceVariant = colorResource(R.color.downly_dark_on_surface_variant),
            secondaryContainer = lerp(darkPrimary, Color.Black, 0.66f),
            onSecondaryContainer = lerp(darkPrimary, Color.White, 0.80f),
            outline = colorResource(R.color.downly_dark_outline),
            outlineVariant = colorResource(R.color.downly_dark_outline_variant)
        )
    } else {
        lightColorScheme(
            primary = lightPrimary,
            onPrimary = contrastContentColor(lightPrimary),
            primaryContainer = lerp(lightPrimary, Color.White, 0.84f),
            onPrimaryContainer = lerp(lightPrimary, Color.Black, 0.52f),
            secondary = lerp(lightPrimary, Color.Black, 0.12f),
            onSecondary = contrastContentColor(lerp(lightPrimary, Color.Black, 0.12f)),
            background = colorResource(R.color.downly_light_background),
            surface = colorResource(R.color.downly_light_surface),
            surfaceContainerLow = colorResource(R.color.downly_light_surface_container_low),
            surfaceContainer = colorResource(R.color.downly_light_surface_container),
            onSurface = colorResource(R.color.downly_light_on_surface),
            onSurfaceVariant = colorResource(R.color.downly_light_on_surface_variant),
            secondaryContainer = lerp(lightPrimary, Color.White, 0.86f),
            onSecondaryContainer = lerp(lightPrimary, Color.Black, 0.52f),
            outline = colorResource(R.color.downly_light_outline),
            outlineVariant = colorResource(R.color.downly_light_outline_variant)
        )
    }

    val shapes = Shapes(
        extraSmall = RoundedCornerShape(8.dp),
        small = RoundedCornerShape(12.dp),
        medium = RoundedCornerShape(18.dp),
        large = RoundedCornerShape(24.dp),
        extraLarge = RoundedCornerShape(32.dp)
    )

    CompositionLocalProvider(
        LocalGlassDarkTheme provides darkTheme,
        LocalLiquidGlassEnabled provides liquidGlass,
        LocalIsHighContrastDarkTheme provides false
    ) {
        MaterialTheme(
            colorScheme = colors,
            shapes = shapes,
            typography = Typography,
            content = content
        )
    }
}
