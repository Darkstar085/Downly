package com.sipun.downly.presentation.theme

import androidx.compose.ui.graphics.Color
import com.sipun.downly.data.MediaMode
import org.junit.Assert.assertEquals
import org.junit.Test

class FileThumbnailTest {
    @Test
    fun resolvesDistinctBadgesAndColorsForCommonFileTypes() {
        assertEquals("PDF" to Color(0xFFEF4444), resolveFileVisual("report.pdf").let { it.badge to it.tint })
        assertEquals("DOCX" to Color(0xFF2563EB), resolveFileVisual("notes.docx").let { it.badge to it.tint })
        assertEquals("XLSX" to Color(0xFF16A34A), resolveFileVisual("sheet.xlsx").let { it.badge to it.tint })
        assertEquals("CSV" to Color(0xFF16A34A), resolveFileVisual("data.csv").let { it.badge to it.tint })
        assertEquals("PPTX" to Color(0xFFF97316), resolveFileVisual("deck.pptx").let { it.badge to it.tint })
        assertEquals("TXT" to Color(0xFF64748B), resolveFileVisual("readme.txt").let { it.badge to it.tint })
        assertEquals("JSON" to Color(0xFF06B6D4), resolveFileVisual("config.json").let { it.badge to it.tint })
        assertEquals("EPUB" to Color(0xFFA855F7), resolveFileVisual("book.epub").let { it.badge to it.tint })
        assertEquals("ZIP" to Color(0xFFF59E0B), resolveFileVisual("pack.zip").let { it.badge to it.tint })
        assertEquals("CBR" to Color(0xFFF59E0B), resolveFileVisual("comic.cbr").let { it.badge to it.tint })
        assertEquals("APK" to Color(0xFF10B981), resolveFileVisual("app.apk").let { it.badge to it.tint })
        assertEquals("EXE" to Color(0xFF6366F1), resolveFileVisual("setup.exe").let { it.badge to it.tint })
        assertEquals("TORR" to Color(0xFFA855F7), resolveFileVisual("linux.torrent").let { it.badge to it.tint })
        assertEquals("MP3" to Color(0xFF8B5CF6), resolveFileVisual("song.mp3", mode = MediaMode.AUDIO).let { it.badge to it.tint })
        assertEquals("PNG" to Color(0xFF14B8A6), resolveFileVisual("photo.png").let { it.badge to it.tint })
        assertEquals("MKV" to Color(0xFF22C55E), resolveFileVisual("movie.mkv", mode = MediaMode.VIDEO).let { it.badge to it.tint })
    }

    @Test
    fun fallsBackToMimeOrGenericFile() {
        assertEquals("PDF", resolveFileVisual("download", mime = "application/pdf").badge)
        assertEquals("APK", resolveFileVisual("build", mime = "application/vnd.android.package-archive").badge)
        assertEquals("FILE", resolveFileVisual("", mime = "application/octet-stream").badge)
    }
}
