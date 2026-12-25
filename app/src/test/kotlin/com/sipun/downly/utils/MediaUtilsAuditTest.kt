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
    fun parseContentRangeAndDispositionWorkForPresignedUrls() {
        assertEquals(3436202862L, parseContentRangeTotal("bytes 0-0/3436202862"))
        assertEquals(null, parseContentRangeTotal("bytes */*"))
        assertEquals(
            "movie.mkv",
            parseContentDispositionFileName("""attachment; filename="movie.mkv"""")
        )
        assertEquals(
            "my movie.mkv",
            parseContentDispositionFileName("""attachment; filename*=UTF-8''my%20movie.mkv""")
        )
        assertEquals("24 Dec 2026", formatHttpDate("Thu, 24 Dec 2026 08:17:52 GMT"))
        assertEquals("", formatHttpDate(null))
    }

    @Test
    fun downloadTotalSizeHandlesApproximateAndBinaryUnits() {
        assertEquals("1.45 GB", downloadTotalSize("12.3% of ~1.45GiB at 5.2MiB/s ETA 03:45"))
        assertEquals("100.0 MB", downloadTotalSize("50.0% of 100.0MiB at 10.0MiB/s"))
        assertEquals("3.20 GB", downloadTotalSize("10.0% of 3.20 GB"))
        assertEquals(null, downloadTotalSize("Queued"))
    }

    @Test
    fun monotonicProgressNeverDropsBackwardsOrOnNegativeValues() {
        assertEquals(0.4f, monotonicProgressFraction(0.4f, -1f), 0.0001f)
        assertEquals(0.4f, monotonicProgressFraction(0.4f, 0f), 0.0001f)
        assertEquals(0.4f, monotonicProgressFraction(0.4f, 12.5f), 0.0001f)
        assertEquals(0.55f, monotonicProgressFraction(0.4f, 55f), 0.0001f)
        assertEquals(1f, monotonicProgressFraction(0.95f, 120f), 0.0001f)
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
        assertEquals("Download/Downly/Compressed/", resolveFileCategory("cbr", "", MediaMode.FILE).relativeDir)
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
