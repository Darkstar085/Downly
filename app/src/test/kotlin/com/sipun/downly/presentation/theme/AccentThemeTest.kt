package com.sipun.downly.presentation.theme

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Test

class AccentThemeTest {
    @Test
    fun greenIsDefaultAndFirstPreset() {
        assertEquals("#22C55E", DefaultAccentHex)
        assertEquals(DefaultAccentHex, AccentColorPresets.first().first)
        assertEquals(8, AccentColorPresets.size)
    }

    @Test
    fun parseAccentColorHandlesValidAndInvalidHex() {
        assertEquals(Color(0xFF2196F3), parseAccentColor("#2196F3"))
        assertEquals(Color(0xFF2196F3), parseAccentColor("2196f3"))
        assertEquals(DefaultAccentColor, parseAccentColor(""))
        assertEquals(DefaultAccentColor, parseAccentColor("#ZZZ"))
    }

    @Test
    fun contrastContentColorChoosesReadableForeground() {
        assertEquals(Color.White, contrastContentColor(Color(0xFF15803D)))
        assertEquals(Color(0xFF0A1F12), contrastContentColor(Color(0xFF86EFAC)))
    }
}
