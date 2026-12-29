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
        assertTrue(args.contains("--bt-save-metadata=true"))
        assertTrue(args.contains("--bt-remove-unselected-file=true"))
        assertTrue(args.contains("--file-allocation=none"))
        assertFalse(args.contains("--check-certificate=false"))
        assertTrue(args.contains("--seed-time=0"))
        assertTrue(args.contains("--seed-ratio=0.0"))
        assertTrue(args.contains("--bt-prioritize-piece=head,tail"))
        assertEquals("magnet:?xt=urn:btih:1234", args.last())
    }

    @Test
    fun parsesBtmhV2MagnetAndEmptyShowFiles() {
        val v2 = "magnet:?xt=urn:btmh:1220abcdef1234567890"
        assertTrue(isMagnetLink(v2))
        assertEquals("1220abcdef1234567890", parseMagnetInfoHash(v2))
        assertEquals("Torrent (1220abcd)", parseMagnetDisplayName(v2))
        assertTrue(parseAria2cShowFiles("").isEmpty())
        assertTrue(parseAria2cShowFiles("invalid output").isEmpty())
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
        assertEquals("Series/ep01.mkv", files[0].relativePath)
        assertEquals(125_829_120L, files[0].sizeBytes)
        assertEquals(2, files[1].index)
        assertEquals("ep02.mkv", files[1].name)
        assertEquals("Series/ep02.mkv", files[1].relativePath)
        assertEquals(136_314_880L, files[1].sizeBytes)
    }

    @Test
    fun groupsMultiFolderTorrentFilesAndStripsCommonRoot() {
        val sample = """
              1|./Batch/Season 1/ep01.mkv
               |100MiB (104,857,600)
              2|./Batch/Season 1/ep02.mkv
               |110MiB (115,343,360)
              3|./Batch/Season 2/ep01.mkv
               |120MiB (125,829,120)
              4|./Batch/README.txt
               |1KiB (1,024)
        """.trimIndent()
        val groups = groupTorrentFiles(parseAria2cShowFiles(sample))
        assertEquals(3, groups.size)
        assertEquals("Season 1", groups[0].folderPath)
        assertEquals(2, groups[0].files.size)
        assertEquals(220_200_960L, groups[0].totalBytes)
        assertEquals("Season 2", groups[1].folderPath)
        assertEquals(1, groups[1].files.size)
        assertEquals("", groups[2].folderPath)
        assertEquals("README.txt", groups[2].files[0].name)

        val singleFolder = parseAria2cShowFiles("1|./Only/ep01.mkv\n|10B (10)\n2|./Only/ep02.mkv\n|20B (20)")
        val flatGroups = groupTorrentFiles(singleFolder)
        assertEquals(1, flatGroups.size)
        assertEquals("", flatGroups[0].folderPath)
        assertTrue(groupTorrentFiles(emptyList()).isEmpty())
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

    @Test
    fun parsesAria2cSizesToBytesAndClampsEarly100Percent() {
        assertEquals(12_582_912L, parseAria2cSizeToBytes("12MiB"))
        assertEquals(2_000_000_000L, parseAria2cSizeToBytes("2GB"))
        assertNull(parseAria2cSizeToBytes("unknown"))
        val early100 = parseAria2cProgress("[#a1b2c3 204MiB/204MiB(100%) CN:12 SD:5 DL:2.9MiB ETA:59s]")
        assertEquals(99f, early100!!.percent)
    }

    @Test
    fun parsesAndFormatsTorrentPeersAndSeeds() {
        assertEquals(5 to 12, parseAria2cPeerCounts("[#a1b2c3 0B/0B CN:12 SD:5]"))
        assertEquals(0 to 3, parseAria2cPeerCounts("[#a1b2c3 1KiB/2KiB(50%) CN:3]"))
        assertNull(parseAria2cPeerCounts("unrelated log"))
        assertEquals("1 seed · 2 peers", formatTorrentPeers(1, 2))
        assertEquals("8 seeds · 14 peers", formatTorrentPeers(8, 14))
        assertEquals("8 seeds · 14 peers", parseTorrentDetailPeers("12% of 100MiB at 4.2MiB/s 8S/14P ETA 21s"))
        assertEquals("0 seeds · 5 peers", parseTorrentDetailPeers("0% of 100MiB 0S/5P"))
        assertNull(parseTorrentDetailPeers("Finding torrent info…"))
    }
}
