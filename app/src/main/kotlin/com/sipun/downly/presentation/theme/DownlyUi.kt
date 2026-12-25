package com.sipun.downly.presentation.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.itshedimisawi.vitro.LocalGlassDarkTheme

object DownlyUiShapes {
    val card = RoundedCornerShape(20.dp)
    val nestedCard = RoundedCornerShape(16.dp)
    val dialog = RoundedCornerShape(28.dp)
}

@Composable
fun downlyCardBorder(selected: Boolean = false): BorderStroke {
    return rememberGlassCardBorderStroke(selected)
}

@Composable
fun Modifier.downlyDialogBorder(): Modifier {
    return border(
        rememberGlassCardBorderStroke(false),
        DownlyUiShapes.dialog
    )
}

@Composable
fun DownlyConcentricButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 48.dp,
    primaryFill: Boolean = false,
    neutral: Boolean = false,
    destructive: Boolean = false,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit
) {
    val primary = MaterialTheme.colorScheme.primary
    val onSurface = MaterialTheme.colorScheme.onSurface
    val danger = Color(0xFFEF4444)
    val outerColor = when {
        destructive -> danger.copy(alpha = 0.16f)
        neutral -> onSurface.copy(alpha = 0.05f)
        primaryFill -> primary.copy(alpha = 0.16f)
        else -> primary.copy(alpha = 0.08f)
    }
    val outerBorderColor = when {
        destructive -> danger.copy(alpha = 0.36f)
        neutral -> onSurface.copy(alpha = 0.14f)
        primaryFill -> primary.copy(alpha = 0.34f)
        else -> primary.copy(alpha = 0.24f)
    }
    val innerColor = when {
        destructive -> danger
        neutral -> onSurface.copy(alpha = 0.06f)
        primaryFill -> primary
        else -> primary.copy(alpha = 0.16f)
    }
    val contentColor = when {
        destructive -> Color.White
        neutral -> onSurface
        primaryFill -> MaterialTheme.colorScheme.onPrimary
        else -> primary
    }
    val outerRadius = height / 2f
    val innerRadius = (outerRadius - 4.dp - 0.85.dp).coerceAtLeast(outerRadius / 2f)

    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .height(height)
            .alpha(if (enabled) 1f else 0.45f),
        shape = RoundedCornerShape(outerRadius),
        color = outerColor,
        border = BorderStroke(0.85.dp, outerBorderColor),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(4.dp)
                .clip(RoundedCornerShape(innerRadius))
                .background(innerColor),
            contentAlignment = Alignment.Center
        ) {
            CompositionLocalProvider(LocalContentColor provides contentColor) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    content = content
                )
            }
        }
    }
}

@Composable
fun DownlySwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val isDark = LocalGlassDarkTheme.current ?: isSystemInDarkTheme()
    val primary = MaterialTheme.colorScheme.primary
    val trackColor by animateColorAsState(
        targetValue = when {
            checked -> primary
            isDark -> Color.White.copy(alpha = 0.12f)
            else -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f)
        },
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "downly_switch_track"
    )
    val borderColor by animateColorAsState(
        targetValue = when {
            checked -> primary.copy(alpha = 0.25f)
            isDark -> Color.White.copy(alpha = 0.18f)
            else -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f)
        },
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "downly_switch_border"
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 21.dp else 3.dp,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
        label = "downly_switch_thumb"
    )
    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .width(46.dp)
            .height(28.dp)
            .alpha(if (enabled) 1f else 0.42f)
            .clip(CircleShape)
            .background(trackColor, CircleShape)
            .border(0.85.dp, borderColor, CircleShape)
            .toggleable(
                value = checked,
                enabled = enabled,
                role = Role.Switch,
                interactionSource = interactionSource,
                indication = null,
                onValueChange = onCheckedChange
            ),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .width(22.dp)
                .height(22.dp)
                .clip(CircleShape)
                .background(Color.White, CircleShape)
                .border(0.5.dp, Color.Black.copy(alpha = 0.08f), CircleShape)
        )
    }
}
