package com.sipun.downly.presentation.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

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
