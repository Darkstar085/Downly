package com.sipun.downly.utils

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TorrentDownloaderTest {
    @Test
    fun detectsAndNormalizesMagnetLinks() {
        val magnet = "magnet:?xt=urn:btih:9F3A81C4D2E7F01234567890ABCDEF1234567890&dn=Ubuntu+24.04"
        assertTrue(isMagnetLink(magnet))
        assertEquals(magnet, normalizeUrl(magnet))
        assertEquals("Ubuntu 24.04", parseMagnetDisplayName(magnet))
        assertFalse(isMagnetLink("https://example.com/file.mkv"))
        assertFalse(isMagnetLink("magnet:?dn=MissingHash"))
    }

    @Test
    fun fallsBackToShortHashWhenDisplayNameMissing() {
        val magnet = "magnet:?xt=urn:btih:9F3A81C4D2E7F01234567890ABCDEF1234567890"
        assertEquals("Torrent (9F3A81C4)", parseMagnetDisplayName(magnet))
    }

    @Test
    fun buildAria2cArgsAppliesSeedAndSequentialFlags() {
        val args = buildAria2cArgs(
            source = "magnet:?xt=urn:btih:1234",
            outputDir = "/sdcard/Download/Downly/Torrents/test",
            dhtFilePath = "/data/cache/dht.dat",
            seedAfterComplete = false,
            sequential = true
        )

        assertTrue(args.contains("--enable-dht=true"))
        assertTrue(args.contains("--file-allocation=none"))
        assertTrue(args.contains("--seed-time=0"))
        assertTrue(args.contains("--seed-ratio=0.0"))
        assertTrue(args.contains("--bt-prioritize-piece=head,tail"))
        assertEquals("magnet:?xt=urn:btih:1234", args.last())
    }

    @Test
    fun buildAria2cArgsIncludesSelectFileWhenSpecified() {
        val args = buildAria2cArgs(
            source = "magnet:?xt=urn:btih:1234",
            outputDir = "/tmp",
            dhtFilePath = "/tmp/dht.dat",
            seedAfterComplete = false,
            sequential = false,
            selectedFileIndices = setOf(3, 1, 5)
        )
        assertTrue(args.contains("--select-file=1,3,5"))
    }

    @Test
    fun parsesAria2cShowFilesOutput() {
        val sample = """
            idx|path/length
            ===+===========================================================================
              1|./Series/ep01.mkv
               |120MiB (125,829,120)
            ---+---------------------------------------------------------------------------
              2|./Series/ep02.mkv
               |130MiB (136,314,880)
            ---+---------------------------------------------------------------------------
        """.trimIndent()
        val files = parseAria2cShowFiles(sample)
        assertEquals(2, files.size)
        assertEquals(1, files[0].index)
        assertEquals("ep01.mkv", files[0].name)
        assertEquals(125_829_120L, files[0].sizeBytes)
        assertEquals(2, files[1].index)
        assertEquals("ep02.mkv", files[1].name)
        assertEquals(136_314_880L, files[1].sizeBytes)
    }

    @Test
    fun parsesAria2cProgressLine() {
        val line = "[#a1b2c3 12MiB/100MiB(12%) CN:14 SD:8 DL:4.2MiB ETA:21s]"
        val progress = parseAria2cProgress(line)
        assertNotNull(progress)
        assertEquals(12f, progress!!.percent)
        assertEquals("12MiB", progress.downloaded)
        assertEquals("100MiB", progress.total)
        assertEquals(14, progress.peers)
        assertEquals(8, progress.seeds)
        assertEquals("4.2MiB", progress.speed)
        assertEquals("21s", progress.eta)
        assertEquals("12% of 100MiB at 4.2MiB/s 8S/14P ETA 21s", formatTorrentDetail(progress))
        assertNull(parseAria2cProgress("Some unrelated log line"))
    }
}
