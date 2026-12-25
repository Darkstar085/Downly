package com.sipun.downly.utils

import com.sipun.downly.data.MediaMode
import org.junit.Assert.assertEquals
import org.junit.Test

class MediaUtilsAuditTest {
    @Test
    fun normalizeUrlPreservesPortsAndFixesMissingColon() {
        assertEquals("https://example.com:8080/video.mp4", normalizeUrl("https://example.com:8080/video.mp4"))
        assertEquals("http://127.0.0.1:9000/file.zip", normalizeUrl("http://127.0.0.1:9000/file.zip"))
        assertEquals("https://example.com/a", normalizeUrl("https//example.com/a"))
        assertEquals("http://example.com/a", normalizeUrl("http//example.com/a"))
        assertEquals("https://example.com/a", normalizeUrl("example.com/a"))
        assertEquals("https://example.md/page", normalizeUrl("https://example.md/page"))
        assertEquals("https://site.com/file.mp4a", normalizeUrl("https://site.com/file.mp4a"))
        assertEquals("https://site.com/archive.zipx", normalizeUrl("https://site.com/archive.zipx"))
        assertEquals("", normalizeUrl("   "))
    }

    @Test
    fun sha256HexMatchesKnownDigest() {
        val temp = java.io.File.createTempFile("downly-sha", ".bin")
        try {
            temp.writeBytes("abc".toByteArray())
            assertEquals(
                "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",
                sha256Hex(temp)
            )
        } finally {
            temp.delete()
        }
    }

    @Test
    fun sanitizeFileNameRemovesPathTraversalAndSeparators() {
        assertEquals("evil.apk", sanitizeFileName("../../evil.apk"))
        assertEquals("file.mp4", sanitizeFileName("folder\\sub\\file.mp4"))
        assertEquals("a_b_c.txt", sanitizeFileName("a:b*c.txt"))
        assertEquals("fallback", sanitizeFileName("   ", "fallback"))
        assertEquals("fallback", sanitizeFileName("...", "fallback"))
    }

    @Test
    fun resolveFileCategoryRoutesCommonTypes() {
        assertEquals("Download/Downly/Videos/", resolveFileCategory("mp4", "video/mp4", MediaMode.VIDEO).relativeDir)
        assertEquals("Download/Downly/Music/", resolveFileCategory("mp3", "audio/mpeg", MediaMode.AUDIO).relativeDir)
        assertEquals("Download/Downly/Photos/", resolveFileCategory("png", "image/png", MediaMode.FILE).relativeDir)
        assertEquals("Download/Downly/Documents/", resolveFileCategory("pdf", "application/pdf", MediaMode.FILE).relativeDir)
        assertEquals("Download/Downly/Compressed/", resolveFileCategory("zip", "application/zip", MediaMode.FILE).relativeDir)
        assertEquals("Download/Downly/Programs/", resolveFileCategory("apk", "application/vnd.android.package-archive", MediaMode.FILE).relativeDir)
        assertEquals("Download/Downly/Torrents/", resolveFileCategory("torrent", "", MediaMode.FILE).relativeDir)
        assertEquals("Download/Downly/", resolveFileCategory("bin", "application/octet-stream", MediaMode.FILE).relativeDir)
    }

    @Test
    fun formatBytesUsesBinaryUnitsConsistently() {
        assertEquals("512 B", formatBytes(512L))
        assertEquals("2 KB", formatBytes(2048L))
        assertEquals("1.5 MB", formatBytes(1_572_864L))
        assertEquals("1.00 GB", formatBytes(1_073_741_824L))
    }
}
